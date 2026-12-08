package ir.yadavar.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.yadavar.app.R

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

val Primary = Color(0xFF6750A4)
val PrimaryDark = Color(0xFFD0BCFF)
val Accent = Color(0xFFE91E63)
val HolidayRed = Color(0xFFD32F2F)

private val LightColors = lightColorScheme(
    primary = Primary,
    secondary = Color(0xFF625B71),
    tertiary = Accent,
)

private val DarkColors = darkColorScheme(
    primary = PrimaryDark,
    secondary = Color(0xFFCCC2DC),
    tertiary = Color(0xFFEFB8C8),
)

@Composable
fun YadavarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MaterialTheme.typography.let { it }, // fonts set per-text below
        content = content
    )
}
