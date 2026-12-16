package app.bloomling.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.bloomling.R
import app.bloomling.domain.Mood

/**
 * A garden in daylight: cream paper, sage and moss, ink of dark walnut; colour comes from the flowers.
 * At night (#5) the same garden by lamplight: warm dark earth, the paper dimmed, the ink pale.
 */
object C {
    /** The dark theme is on; read by every colour, so the screens follow it at once. */
    var dark by mutableStateOf(false)
    private fun c(day: Long, night: Long) = Color(if (dark) night else day)

    val paper get() = c(0xFFF7F1E3, 0xFF211E19)
    val paper2 get() = c(0xFFEDE3CC, 0xFF2D2922)
    val paper3 get() = c(0xFFE2D5B8, 0xFF39342B)
    val edge get() = c(0xFFD3C5A6, 0xFF4A4337)
    val ink get() = c(0xFF3B3328, 0xFFEDE4D0)
    val ink2 get() = c(0xFF6B604E, 0xFFBDB199)
    val faint get() = c(0xFFA0947D, 0xFF827764)
    val moss get() = c(0xFF5E7A4C, 0xFF6E8C59)
    val moss2 get() = c(0xFF7E9A68, 0xFF8FAB78)
    val sage get() = c(0xFFB9C7A3, 0xFF4B5A40)
    val butter get() = c(0xFFE9C46A, 0xFFD9B45E)
    val rose get() = c(0xFFC98A7D, 0xFFC98A7D)
    val sky get() = c(0xFF9FB8CC, 0xFF7F9AB0)
    val dew get() = c(0xFF6FA3C4, 0xFF5F93B4)
    /** A card or a slip of paper: white by day, a lighter earth at night. */
    val white get() = c(0xFFFFFCF4, 0xFF34302A)
    /** Text and rims on a coloured button or badge: always light. */
    val onAccent = Color(0xFFFFFCF4)
    val scrim get() = c(0x77302818, 0xAA0E0C09)
    val bubble get() = c(0xF2FFFCF4, 0xF2302C25)
    fun mood(m: Mood) = Color(m.color)
}

val Display = FontFamily(Font(R.font.kurale, FontWeight.Normal))
val Serif = FontFamily(
    Font(R.font.serif_regular, FontWeight.Normal),
    Font(R.font.serif_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.serif_bold, FontWeight.Bold),
)
val Sans = FontFamily(
    Font(R.font.sans_regular, FontWeight.Normal),
    Font(R.font.sans_medium, FontWeight.Medium),
    Font(R.font.sans_bold, FontWeight.Bold),
)

object T {
    val big get() = TextStyle(fontFamily = Display, fontSize = 30.sp, lineHeight = 36.sp, color = C.ink)
    val title get() = TextStyle(fontFamily = Display, fontSize = 24.sp, lineHeight = 29.sp, color = C.ink)
    val h3 get() = TextStyle(fontFamily = Display, fontSize = 19.sp, lineHeight = 24.sp, color = C.ink)
    val name get() = TextStyle(fontFamily = Display, fontSize = 15.sp, lineHeight = 18.sp, color = C.ink)
    val body get() = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 24.sp, color = C.ink)
    val italic get() = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = C.ink2)
    val ui get() = TextStyle(fontFamily = Sans, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val uiM get() = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val small get() = TextStyle(fontFamily = Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = C.ink2)
    val tiny get() = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 15.sp, color = C.ink2)
    val btn get() = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.3.sp)
}

@Composable
fun GardenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = (if (C.dark) darkColorScheme() else lightColorScheme()).copy(
            primary = C.moss, onPrimary = C.onAccent, background = C.paper, surface = C.paper, onSurface = C.ink, onBackground = C.ink,
            surfaceContainerHigh = C.paper2, surfaceContainerHighest = C.paper2, secondaryContainer = C.sage, onSecondaryContainer = C.ink,
            primaryContainer = C.sage, onPrimaryContainer = C.ink,
        ),
        content = content,
    )
}
