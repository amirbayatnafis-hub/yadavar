package ir.yadavar.app.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "یادآوری برنامه"
        val text = intent.getStringExtra(EXTRA_TEXT) ?: ""
        val link = intent.getStringExtra(EXTRA_LINK) ?: ""
        showNotification(context, id, title, text, link)
        // اگر برنامه تکرارشونده است، آلارم بعدی زمان‌بندی شود
        ir.yadavar.app.notify.AlarmScheduler.rescheduleRepeating(context, id)
    }

    private fun showNotification(ctx: Context, id: Long, title: String, text: String, link: String) {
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

        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(Notification.DEFAULT_ALL)

        // اگر لینک جلسه دارد، اکشن «ورود به جلسه» اضافه شود
        if (link.isNotBlank()) {
            val linkIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
            val linkPending = PendingIntent.getActivity(
                ctx, (id + 100000).toInt(), linkIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0, "🔗 ورود به جلسه", linkPending
            )
        }

        manager.notify(id.toInt(), builder.build())
    }

    companion object {
        const val CHANNEL_ID = "reminders"
        const val EXTRA_ID = "planId"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
        const val EXTRA_LINK = "link"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ir.yadavar.app.notify.AlarmScheduler.rescheduleUpcoming(context)
        }
    }
}
