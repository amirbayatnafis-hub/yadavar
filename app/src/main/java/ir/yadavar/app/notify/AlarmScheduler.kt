package ir.yadavar.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.yadavar.app.data.AppDatabase
import ir.yadavar.app.data.PersianCalendar
import ir.yadavar.app.data.Plan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** زمان‌بندی یادآوری‌ها با AlarmManager */
object AlarmScheduler {

    private const val REQ_BASE = 100000

    fun schedule(context: Context, plan: Plan) {
        if (!plan.reminderEnabled) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // زمان دقیق یادآوری: JDN روز برنامه در ساعت timeMinutes
        // JDN → میلی‌ثانیه: JDN 2440588 = 1970-01-01
        val dayStartMillis = (plan.jdn - 2440588L) * 24L * 60L * 60L * 1000L
        val triggerAt = dayStartMillis + plan.timeMinutes * 60L * 1000L
        if (triggerAt <= System.currentTimeMillis()) {
            // اگر گذشته و تکرار دارد، زمان بعدی تکرار را پیدا کن
            if (plan.repeat == 0) return
            val next = nextOccurrence(plan, System.currentTimeMillis())
            scheduleAt(context, plan, next, plan.id.toInt())
            return
        }
        scheduleAt(context, plan, triggerAt, plan.id.toInt())
    }

    private fun scheduleAt(context: Context, plan: Plan, triggerAt: Long, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ID, plan.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, "🔔 ${plan.title}")
            putExtra(ReminderReceiver.EXTRA_TEXT, plan.note.ifBlank { plan.kind })
        }
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                am.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, 10 * 60 * 1000L, pending)
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    /** اولین وقوع آینده‌ی برنامه با درنظرگرفتن تکرار */
    fun nextOccurrence(plan: Plan, afterMillis: Long): Long {
        val dayStart = (plan.jdn - 2440588L) * 86400000L + plan.timeMinutes * 60000L
        var t = dayStart
        when (plan.repeat) {
            1 -> { // روزانه
                val day = 86400000L
                if (t < afterMillis) {
                    val steps = (afterMillis - t) / day + 1
                    t += steps * day
                }
            }
            2 -> { // هفتگی
                val week = 7L * 86400000L
                if (t < afterMillis) {
                    val steps = (afterMillis - t) / week + 1
                    t += steps * week
                }
            }
            3 -> { // ماهانه شمسی — تقریبی با میانگین ماه (۲۹.۵ روز جلالی => ۳۰ روز)
                val month = 30L * 86400000L
                if (t < afterMillis) {
                    val steps = (afterMillis - t) / month + 1
                    t += steps * month
                }
            }
        }
        return t
    }

    fun scheduleAll(context: Context) {
        val db = AppDatabase.get(context)
        CoroutineScope(Dispatchers.IO).launch {
            val plans = db.planDao().withReminder()
            plans.forEach { schedule(context, it) }
        }
    }

    fun cancel(context: Context, plan: Plan) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, plan.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pending)
    }

    /** بعد از نمایش اعلان، تکرار بعدی را زمان‌بندی کن */
    fun rescheduleRepeating(context: Context, planId: Long) {
        val db = AppDatabase.get(context)
        CoroutineScope(Dispatchers.IO).launch {
            val plan = db.planDao().byId(planId) ?: return@launch
            if (plan.repeat == 0) return@launch
            val next = nextOccurrence(plan, System.currentTimeMillis())
            scheduleAt(context, plan, next, plan.id.toInt())
        }
    }
}
