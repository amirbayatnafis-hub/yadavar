package ir.yadavar.app.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "یادآوری برنامه"
        val text = intent.getStringExtra(EXTRA_TEXT) ?: ""
        showNotification(context, id, title, text)
        // اگر برنامه تکرارشونده است، آلارم بعدی زمان‌بندی شود
        ir.yadavar.app.notify.AlarmScheduler.rescheduleRepeating(context, id)
    }

    private fun showNotification(ctx: Context, id: Long, title: String, text: String) {
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "یادآوری برنامه‌ها", NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "اعلان یادآوری جلسات و برنامه‌های روزانه" }
            manager.createNotificationChannel(channel)
        }

        val tapIntent = Intent(ctx, ir.yadavar.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            ctx, id.toInt(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(ctx, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(ctx)
        }
        val notification = builder
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(id.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "reminders"
        const val EXTRA_ID = "planId"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ir.yadavar.app.notify.AlarmScheduler.scheduleAll(context)
        }
    }
}
