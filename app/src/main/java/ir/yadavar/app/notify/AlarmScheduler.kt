package ir.yadavar.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.yadavar.app.data.AppDatabase
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import java.time.LocalDate
import java.time.ZoneId

object AlarmScheduler {
    private fun operation(ctx: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(ctx, id.toInt(),
        Intent(ctx, AlarmReceiver::class.java).putExtra("planId", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun nextOccurrence(plan: Plan, now: Long): Long? {
        val zone = ZoneId.systemDefault()
        val lead = plan.leadMinutes * 60_000L
        val today = java.time.Instant.ofEpochMilli(now + lead).atZone(zone).toLocalDate()
        val start = Cal.toLocalDate(plan.jdn)
        fun time(d: LocalDate) = d.atTime(plan.timeMinutes / 60, plan.timeMinutes % 60).atZone(zone).toInstant().toEpochMilli() - lead
        if (time(start) > now) return time(start)
        when (plan.repeat) {
            1, 2 -> {
                val step = if (plan.repeat == 1) 1L else 7L
                val days = today.toEpochDay() - start.toEpochDay()
                val candidate = start.plusDays(days / step * step)
                return time(candidate).takeIf { it > now } ?: time(candidate.plusDays(step))
            }
            3 -> {
                val (_, _, day) = Cal.d2j(plan.jdn)
                val (y, m, _) = Cal.d2j(Cal.jdnFromLocalDate(today.year, today.monthValue, today.dayOfMonth))
                fun monthly(year: Int, month: Int) = time(Cal.toLocalDate(Cal.j2d(year, month, minOf(day, Cal.jalaliMonthLength(year, month)))))
                return monthly(y,m).takeIf { it > now } ?: monthly(if (m == 12) y+1 else y, m % 12 + 1)
            }
            4 -> {
                val (_, month, day) = Cal.d2j(plan.jdn)
                val year = Cal.d2j(Cal.jdnFromLocalDate(today.year, today.monthValue, today.dayOfMonth)).first
                fun yearly(y: Int) = time(Cal.toLocalDate(Cal.j2d(y, month, minOf(day, Cal.jalaliMonthLength(y, month)))))
                return yearly(year).takeIf { it > now } ?: yearly(year + 1)
            }
            else -> return null
        }
    }

    fun schedule(ctx: Context, plan: Plan) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val t = if (plan.reminderEnabled) nextOccurrence(plan, System.currentTimeMillis()) else null
        if (t == null) { cancel(ctx, plan); return }
        val op = operation(ctx, plan.id)
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            val show = PendingIntent.getActivity(ctx, 0, Intent(ctx, ir.yadavar.app.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
            try {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), op)
                return
            } catch (_: SecurityException) { /* permission changed */ }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, op)
    }
    suspend fun scheduleAll(ctx: Context) = AppDatabase.get(ctx).planDao().withReminder().forEach { schedule(ctx, it) }
    fun cancel(ctx: Context, plan: Plan) = (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(operation(ctx, plan.id))
}
