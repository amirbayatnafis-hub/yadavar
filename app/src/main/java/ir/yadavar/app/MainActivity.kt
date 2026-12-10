package ir.yadavar.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import ir.yadavar.app.notify.AlarmScheduler
import ir.yadavar.app.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("yadavar_prefs", MODE_PRIVATE)
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val am = getSystemService(ALARM_SERVICE) as AlarmManager
        val pkg = Uri.parse("package:$packageName")
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_theme", false)) }
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            YadavarTheme(darkTheme = dark) {
                AppNav(darkMode = dark, onToggleTheme = { dark = !dark; prefs.edit().putBoolean("dark_theme", dark).apply() })
                var step by rememberSaveable { mutableIntStateOf(0) }
                val open = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { step++ }
                val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { step++ }
                fun settings(intent: Intent) {
                    try { open.launch(intent) } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(this, "این گزینه را از تنظیمات گوشی بررسی کنید.", android.widget.Toast.LENGTH_LONG).show(); step++
                    }
                }
                val needed = when (step) {
                    0 -> !nm.areNotificationsEnabled()
                    1 -> Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()
                    2 -> Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()
                    else -> false
                }
                LaunchedEffect(step) {
                    if (!needed && step < 3) step++
                    if (step == 0 || step == 3) withContext(Dispatchers.IO) { AlarmScheduler.scheduleAll(applicationContext) }
                }
                if (needed) {
                    val message = when (step) {
                        0 -> "برای دیدن یادآوری‌ها، اعلان‌های یادآور را روشن کنید."
                        1 -> "برای زنگ در دقیقهٔ انتخاب‌شده، گزینهٔ زنگ‌ها و یادآورها را روشن کنید. بدون آن ممکن است زنگ دیر برسد."
                        else -> "برای دیدن صفحهٔ زنگ وقتی گوشی قفل است، نمایش تمام‌صفحه را فعال کنید. بدون آن یادآوری به شکل اعلان می‌آید."
                    }
                    AlertDialog(onDismissRequest = { step++ }, title = { Text("راه‌اندازی یادآور") }, text = { Text(message) },
                        confirmButton = { TextButton(onClick = {
                            when (step) {
                                0 -> if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && (!prefs.getBoolean("asked",false) || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
                                    prefs.edit().putBoolean("asked",true).apply(); notify.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else settings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                                1 -> settings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg))
                                2 -> settings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg))
                                else -> Unit
                            }
                        }) { Text("فعال‌سازی") } }, dismissButton = { TextButton(onClick = { step++ }) { Text("فعلاً نه") } })
                }
            }
        }
    }
}
