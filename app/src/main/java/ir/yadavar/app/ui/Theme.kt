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

// ---------- پالت جدید: بنفش مدرن + آبی + مرجانی ----------
val Primary = Color(0xFF7C4DFF)
val PrimaryDark = Color(0xFFB385FF)
val Accent = Color(0xFFFF6D8E)
val HolidayRed = Color(0xFFE53935)
val GradStart = Color(0xFF7C4DFF)
val GradEnd = Color(0xFF4F8CFF)

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    secondary = Color(0xFF5B4B8A),
    tertiary = Accent,
    background = Color(0xFFF8F6FC),
    onBackground = Color(0xFF1C1B1F),
    surface = Color.White,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFECE6F6),
    onSurfaceVariant = Color(0xFF6B6675),
    outlineVariant = Color(0xFFDDD5EC),
)

private val DarkColors = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = Color(0xFF2A1B4D),
    secondary = Color(0xFFCCC2DC),
    tertiary = Color(0xFFFF8FA6),
    background = Color(0xFF15121B),
    surface = Color(0xFF1E1A28),
    surfaceVariant = Color(0xFF2C2637),
    onSurfaceVariant = Color(0xFFB9B2C6),
    outlineVariant = Color(0xFF3A3348),
)

@Composable
fun YadavarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
