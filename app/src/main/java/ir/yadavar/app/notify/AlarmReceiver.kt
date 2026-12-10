package ir.yadavar.app.notify

import android.app.*
import android.content.*
import android.os.Build
import androidx.core.app.NotificationCompat
import ir.yadavar.app.data.AppDatabase
import kotlinx.coroutines.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val plan = AppDatabase.get(ctx).planDao().byId(intent.getLongExtra("planId", -1)) ?: return@launch
                if (!plan.reminderEnabled) return@launch
                if (plan.repeat != 0) AlarmScheduler.schedule(ctx, plan)
                val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!manager.areNotificationsEnabled()) return@launch
                val channel = "reminders"
                manager.createNotificationChannel(NotificationChannel(channel, "یادآوری برنامه‌ها", NotificationManager.IMPORTANCE_HIGH))
                val show = Intent(ctx, AlarmActivity::class.java).putExtra("planId", plan.id)
                    .putExtra(AlarmActivity.EXTRA_TITLE, plan.title).putExtra(AlarmActivity.EXTRA_TEXT, plan.note.ifBlank { plan.kind })
                    .putExtra(AlarmActivity.EXTRA_LINK, plan.link)
                val tap = PendingIntent.getActivity(ctx, plan.id.toInt(), show, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val n = NotificationCompat.Builder(ctx, channel).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(plan.title).setContentText(plan.note.ifBlank { plan.kind }).setContentIntent(tap)
                    .setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_HIGH)
                if (Build.VERSION.SDK_INT < 34 || manager.canUseFullScreenIntent()) n.setFullScreenIntent(tap, true)
                manager.notify(plan.id.toInt(), n.build())
            } finally { result.finish() }
        }
    }
}
