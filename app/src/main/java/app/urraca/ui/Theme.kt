package app.urraca.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF12131F)
val Night = Color(0xFF1E2036)
val Paper = Color(0xFFF5F0E3)
val PaperDim = Color(0xFFB9B6B0)
val Cobalt = Color(0xFF2F4DFF)
val Saffron = Color(0xFFFFB81C)
val Teal = Color(0xFF1CC8B0)
val Rose = Color(0xFFFF8FA3)
val StatColors = listOf(Saffron, Teal, Rose)

val Poster = FontFamily(Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Black), Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold))
val Title = TextStyle(fontFamily = Poster, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 36.sp)
val Heading = TextStyle(fontFamily = Poster, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp)

@Composable
fun UrracaTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Saffron, onPrimary = Ink, secondary = Teal, onSecondary = Ink,
        primaryContainer = Cobalt, onPrimaryContainer = Color.White, secondaryContainer = Cobalt, onSecondaryContainer = Color.White,
        background = Ink, onBackground = Paper, surface = Ink, onSurface = Paper, onSurfaceVariant = PaperDim,
        surfaceContainer = Night, surfaceContainerLow = Night, surfaceContainerHigh = Night, surfaceContainerHighest = Night,
        outline = Color(0xFF6B6E8C), error = Rose, onError = Ink,
    ),
    typography = Typography(),
) { CompositionLocalProvider(LocalContentColor provides Paper, content = content) }

/** Boleto de papel: dos mordiscos marcan dónde se corta el talón. */
class TicketShape(private val stub: Dp, private val bite: Dp = 8.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val x = size.width - stub.toPx()
        val paper = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val bites = Path().apply { listOf(0f, size.height).forEach { addOval(Rect(Offset(x, it), bite.toPx())) } }
        Outline.Generic(Path.combine(PathOperation.Difference, paper, bites))
    }
}
