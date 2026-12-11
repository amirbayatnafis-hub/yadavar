package ir.yadavar.app.notify

import android.app.Notification
import android.app.NotificationManager
import android.content.*
import ir.yadavar.app.data.AppDatabase
import kotlinx.coroutines.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        // AlarmManager holds the CPU only during onReceive, not our asynchronous Room lookup.
        val power = ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val wake = power.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Yadavar:alarmDelivery").apply {
            setReferenceCounted(false)
            acquire(10_000L)
        }
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val plan = AppDatabase.get(ctx).planDao().byId(intent.getLongExtra("planId", -1)) ?: return@launch
                if (!plan.reminderEnabled) return@launch
                if (plan.repeat != 0) AlarmScheduler.schedule(ctx, plan)
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!nm.areNotificationsEnabled()) return@launch
                val ring = Intent(ctx, RingService::class.java).putExtra("planId", plan.id)
                    .putExtra(AlarmActivity.EXTRA_TITLE, plan.title).putExtra(AlarmActivity.EXTRA_TEXT, plan.note.ifBlank { plan.kind })
                    .putExtra(AlarmActivity.EXTRA_LINK, plan.link)
                val fallback = RingService.buildNotification(ctx, ring)
                if (nm.getNotificationChannel(fallback.channelId)?.importance == NotificationManager.IMPORTANCE_NONE) return@launch
                try { ctx.startForegroundService(ring) } catch (_: IllegalStateException) {
                    // An inexact alarm may not be allowed to start a foreground service.
                    fallback.flags = fallback.flags or Notification.FLAG_INSISTENT
                    nm.notify(RingService.NOTICE, fallback)
                } catch (_: SecurityException) { nm.notify(RingService.NOTICE, fallback) }
            } finally {
                try { if (wake.isHeld) wake.release() } finally { result.finish() }
            }
        }
    }
}
