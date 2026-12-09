package ir.yadavar.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import ir.yadavar.app.notify.AlarmScheduler
import ir.yadavar.app.ui.AppNav
import ir.yadavar.app.ui.YadavarTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val ctx = LocalContext.current
            val prefs = remember { ctx.getSharedPreferences("yadavar_prefs", 0) }

            // تم: پیش‌فرض از سیستم، ولی انتخاب کاربر همیشه برنده است
            var darkMode by remember {
                mutableStateOf(prefs.getBoolean("dark_theme", false))
            }

            // استاتوس‌بار و ناوبری‌بار همیشه با تم اپ هماهنگ باشند
            LaunchedEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode }
                )
            }

            YadavarTheme(darkTheme = darkMode) {
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    AlarmScheduler.scheduleAll(ctx)
                }
                AppNav(
                    darkMode = darkMode,
                    onToggleTheme = {
                        darkMode = !darkMode
                        prefs.edit().putBoolean("dark_theme", darkMode).apply()
                    }
                )
            }
        }
    }
}
