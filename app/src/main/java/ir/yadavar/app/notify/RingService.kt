package ir.yadavar.app.notify

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import androidx.core.app.NotificationCompat

internal fun meetingUri(raw: String?): Uri? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val uri = Uri.parse(if (Uri.parse(text).scheme == null) "https://$text" else text)
    return uri.takeIf { it.scheme?.lowercase() in setOf("http", "https") && !it.host.isNullOrBlank() }
}

class RingService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { stopSelf() }
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) { stopSelf(); return START_NOT_STICKY }
        activeId = intent.getLongExtra("planId", -1)
        val notification = buildNotification(this, intent)
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTICE, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(NOTICE, notification)
        releaseSound()
        val audio = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val sources = listOfNotNull(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), Uri.parse("android.resource://$packageName/${ir.yadavar.app.R.raw.alarm_tone}"))
        for (source in sources) {
            val p = MediaPlayer()
            try {
                p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK); p.setAudioAttributes(audio)
                p.setDataSource(this, source); p.isLooping = true; p.prepare(); p.start(); player = p; break
            } catch (_: Exception) { p.release() }
        }
        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 450, 600), 0), audio)
        handler.removeCallbacks(timeout); handler.postDelayed(timeout, 10 * 60_000L)
        return START_NOT_STICKY
    }
    private fun releaseSound() { player?.release(); player = null; vibrator?.cancel() }
    override fun onDestroy() { handler.removeCallbacks(timeout); releaseSound(); activeId = -1; stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy() }
    companion object {
        const val NOTICE = 48261
        private const val CHANNEL = "alarm_ring_v1"
        var activeId = -1L
            private set
        fun buildNotification(ctx: Context, data: Intent): Notification {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val audio = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "زنگ یادآور", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), audio)
            })
            val id = data.getLongExtra("planId", -1).toInt()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            fun screen(action: String) = PendingIntent.getActivity(ctx, id, Intent(ctx, AlarmActivity::class.java).apply {
                this.action = action; putExtras(data); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }, flags)
            val tap = screen("SHOW")
            val stop = PendingIntent.getBroadcast(ctx, id, Intent(ctx, StopAlarmReceiver::class.java).putExtras(data), flags)
            val b = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(data.getStringExtra(AlarmActivity.EXTRA_TITLE)).setContentText(data.getStringExtra(AlarmActivity.EXTRA_TEXT))
                .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_MAX)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE).setContentIntent(tap).setOngoing(true)
                .addAction(0, "قطع زنگ", stop)
            if (meetingUri(data.getStringExtra(AlarmActivity.EXTRA_LINK)) != null) b.addAction(0, "ورود به جلسه", screen("JOIN"))
            if (Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()) b.setFullScreenIntent(tap, true)
            return b.build()
        }
        fun dismiss(ctx: Context, id: Long) {
            if (id == activeId) ctx.stopService(Intent(ctx, RingService::class.java))
            else if (activeId == -1L) (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTICE)
        }
    }
}

class StopAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { RingService.dismiss(context, intent.getLongExtra("planId", -1)) }
}
