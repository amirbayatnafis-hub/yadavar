package ir.yadavar.app.notify

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yadavar.app.ui.GradEnd
import ir.yadavar.app.ui.GradStart
import ir.yadavar.app.ui.Vazirmatn

/**
 * صفحه‌ی آلارم تمام‌صفحه: روی لاک‌اسکرین هم باز می‌شود،
 * زنگ می‌زند و ویبره می‌زند تا کاربر خاموشش کند.
 * اگر لینک جلسه داشته باشد، دکمه‌ی «ورود به جلسه» هم دارد.
 */
class AlarmActivity : ComponentActivity() {

    private fun dismiss() {
        RingService.dismiss(this, intent.getLongExtra("planId", -1))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // روشن نگه‌داشتن صفحه و نمایش روی لاک‌اسکرین
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(true)
            setShowWhenLocked(true)
        }

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "یادآوری برنامه"
        val text = intent.getStringExtra(EXTRA_TEXT) ?: ""
        val link = meetingUri(intent.getStringExtra(EXTRA_LINK))
        fun openMeeting() {
            if (link == null) return
            try {
                startActivity(Intent(Intent.ACTION_VIEW, link).addCategory(Intent.CATEGORY_BROWSABLE))
                dismiss()
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(this, "برای باز کردن لینک، مرورگر یا برنامهٔ جلسه را نصب کنید.", Toast.LENGTH_LONG).show()
            } catch (_: SecurityException) {
                Toast.makeText(this, "امکان باز کردن این لینک نیست.", Toast.LENGTH_LONG).show()
            }
        }
        if (intent.action == "JOIN" && savedInstanceState == null) { openMeeting(); if (isFinishing) return }

        setContent {
            BackHandler { dismiss() }
            MaterialTheme {
                AlarmScreen(
                    title = title,
                    text = text,
                    hasLink = link != null,
                    onOpenLink = { openMeeting() },
                    onDismiss = { dismiss() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_TITLE = "alarmTitle"
        const val EXTRA_TEXT = "alarmText"
        const val EXTRA_LINK = "alarmLink"
    }
}

@Composable
fun AlarmScreen(
    title: String,
    text: String,
    hasLink: Boolean,
    onOpenLink: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GradStart, GradEnd)))
            .padding(24.dp)
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Alarm, null,
                tint = Color.White,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "⏰ وقتش رسید!",
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                fontSize = 22.sp, color = Color.White.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                title.removePrefix("🔔 "),
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                fontSize = 30.sp, color = Color.White,
                textAlign = TextAlign.Center
            )
            if (text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text,
                    fontFamily = Vazirmatn, fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(40.dp))

            // ورود به جلسه — فقط اگر لینک داشته باشد
            if (hasLink) {
                Button(
                    onClick = onOpenLink,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = GradStart
                    ),
                    modifier = Modifier.fillMaxWidth().height(60.dp)
                ) {
                    Icon(Icons.Default.Link, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ورود به جلسه",
                        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            // خاموش کردن آلارم
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) {
                Text(
                    "✕ خاموش کردن",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 17.sp
                )
            }
        }
    }
}
