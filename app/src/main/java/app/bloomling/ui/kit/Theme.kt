package app.bloomling.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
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

/** A garden in daylight: cream paper, sage and moss, ink of dark walnut; colour comes from the flowers. */
object C {
    val paper = Color(0xFFF7F1E3)
    val paper2 = Color(0xFFEDE3CC)
    val paper3 = Color(0xFFE2D5B8)
    val edge = Color(0xFFD3C5A6)
    val ink = Color(0xFF3B3328)
    val ink2 = Color(0xFF6B604E)
    val faint = Color(0xFFA0947D)
    val moss = Color(0xFF5E7A4C)
    val moss2 = Color(0xFF7E9A68)
    val sage = Color(0xFFB9C7A3)
    val butter = Color(0xFFE9C46A)
    val rose = Color(0xFFC98A7D)
    val sky = Color(0xFF9FB8CC)
    val dew = Color(0xFF6FA3C4)
    val white = Color(0xFFFFFCF4)
    val scrim = Color(0x77302818)
    val bubble = Color(0xF2FFFCF4)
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
    val big = TextStyle(fontFamily = Display, fontSize = 30.sp, lineHeight = 36.sp, color = C.ink)
    val title = TextStyle(fontFamily = Display, fontSize = 24.sp, lineHeight = 29.sp, color = C.ink)
    val h3 = TextStyle(fontFamily = Display, fontSize = 19.sp, lineHeight = 24.sp, color = C.ink)
    val name = TextStyle(fontFamily = Display, fontSize = 15.sp, lineHeight = 18.sp, color = C.ink)
    val body = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 24.sp, color = C.ink)
    val italic = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = C.ink2)
    val ui = TextStyle(fontFamily = Sans, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val uiM = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val small = TextStyle(fontFamily = Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = C.ink2)
    val tiny = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 15.sp, color = C.ink2)
    val btn = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.3.sp)
}

@Composable
fun GardenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.moss, onPrimary = C.white, background = C.paper, surface = C.paper, onSurface = C.ink, onBackground = C.ink,
            surfaceContainerHigh = C.paper2, surfaceContainerHighest = C.paper2, secondaryContainer = C.sage, onSecondaryContainer = C.ink,
            primaryContainer = C.sage, onPrimaryContainer = C.ink,
        ),
        content = content,
    )
}
