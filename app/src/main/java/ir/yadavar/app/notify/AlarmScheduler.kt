package ir.yadavar.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.yadavar.app.data.AppDatabase
import ir.yadavar.app.data.Plan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * زمان‌بندی یادآوری‌ها با AlarmManager.
 *
 * ⚠️ باگ مهم که اینجا رفع شد: قبلاً زمان آلارم از JDN با فرض UTC محاسبه می‌شد،
 * یعنی یادآوری‌ها ۳:۳۰ ساعت با ساعت ایران اختلاف داشتند (یا هرگز فایر نمی‌شدند).
 * الان زمان دقیق با LocalDateTime + ZoneId "Asia/Tehran" محاسبه می‌شود.
 */
object AlarmScheduler {

    private val TZ: ZoneId = ZoneId.of("Asia/Tehran")

    /** روز (JDN) + دقیقه‌ی روز → میلی‌ثانیه‌ی واقعی با منطقه‌ی زمانی ایران */
    private fun jdnMinuteToMillis(jdn: Int, minutes: Int): Long {
        // JDN 2440588 = 1970-01-01 (میلادی) — روز میلادی معادل را می‌گیریم و ساعت محلی می‌سازیم
        val (gy, gm, gd) = ir.yadavar.app.data.PersianCalendar.d2g(jdn)
        val ldt = LocalDateTime.of(gy, gm, gd, minutes / 60, minutes % 60)
        return ldt.atZone(TZ).toInstant().toEpochMilli()
    }

    fun schedule(context: Context, plan: Plan) {
        if (!plan.reminderEnabled) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val triggerAt = jdnMinuteToMillis(plan.jdn, plan.timeMinutes)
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
            putExtra(ReminderReceiver.EXTRA_LINK, plan.link)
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

    /** اولین وقوع آینده‌ی برنامه با درنظرگرفتن تکرار (تقویم شمسی واقعی) */
    fun nextOccurrence(plan: Plan, afterMillis: Long): Long {
        if (plan.repeat == 0) return jdnMinuteToMillis(plan.jdn, plan.timeMinutes)

        // جستجوی روزهای بعدی روی تقویم واقعی (شمسی) — دقیق و بدون تقریب
        var jdn = plan.jdn
        val limit = 1000 // حداکثر ~۳ سال جستجو
        repeat(limit) {
            when (plan.repeat) {
                1 -> jdn += 1          // روزانه
                2 -> jdn += 7          // هفتگی
                3 -> {                  // ماهانه‌ی شمسی: همان روزِ ماه بعد
                    val (jy, jm, jd) = ir.yadavar.app.data.PersianCalendar.d2j(jdn)
                    var njy = jy; var njm = jm + 1
                    if (njm > 12) { njy += 1; njm = 1 }
                    val len = ir.yadavar.app.data.PersianCalendar.jalaliMonthLength(njy, njm)
                    jdn = ir.yadavar.app.data.PersianCalendar.j2d(njy, njm, minOf(jd, len))
                }
                else -> return jdnMinuteToMillis(plan.jdn, plan.timeMinutes)
            }
            val t = jdnMinuteToMillis(jdn, plan.timeMinutes)
            if (t > afterMillis) return t
        }
        return jdnMinuteToMillis(plan.jdn, plan.timeMinutes)
    }

    fun scheduleAll(context: Context) {
        val db = AppDatabase.get(context)
        CoroutineScope(Dispatchers.IO).launch {
            val plans = db.planDao().withReminder()
            plans.forEach { schedule(context, it) }
        }
    }

    /** همه‌ی یادآوری‌های فعال از امروز به بعد را دوباره زمان‌بندی می‌کند */
    fun rescheduleUpcoming(context: Context) {
        val db = AppDatabase.get(context)
        CoroutineScope(Dispatchers.IO).launch {
            val today = ir.yadavar.app.data.PersianCalendar.todayJdn()
            val plans = db.planDao().plansFromDay(today)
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
