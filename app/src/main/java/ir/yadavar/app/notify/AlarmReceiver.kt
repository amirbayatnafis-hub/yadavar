package ir.yadavar.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * این دریافت‌کننده آلارم را می‌گیرد و AlarmActivity را باز می‌کند.
 * AlarmActivity خودش زنگ می‌زند و صفحه تمام‌صفحه نمایش می‌دهد.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val launch = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(AlarmActivity.EXTRA_TITLE, intent.getStringExtra(ReminderReceiver.EXTRA_TITLE) ?: "یادآوری برنامه")
            putExtra(AlarmActivity.EXTRA_TEXT, intent.getStringExtra(ReminderReceiver.EXTRA_TEXT) ?: "")
            putExtra(AlarmActivity.EXTRA_LINK, intent.getStringExtra(ReminderReceiver.EXTRA_LINK) ?: "")
        }
        context.startActivity(launch)
    }
}
