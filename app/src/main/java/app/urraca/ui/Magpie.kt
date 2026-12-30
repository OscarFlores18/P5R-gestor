package app.urraca.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

private val body = Path().apply {
    moveTo(205f, 62f); cubicTo(170f, 58f, 150f, 82f, 146f, 108f)
    cubicTo(120f, 124f, 98f, 150f, 92f, 184f); cubicTo(112f, 206f, 158f, 208f, 186f, 184f)
    cubicTo(212f, 162f, 220f, 132f, 224f, 104f); cubicTo(232f, 84f, 226f, 66f, 205f, 62f); close()
}
private val belly = Path().apply {
    moveTo(212f, 130f); cubicTo(206f, 160f, 186f, 190f, 150f, 196f); cubicTo(150f, 168f, 170f, 138f, 212f, 130f); close()
}
private val shoulder = Path().apply {
    moveTo(150f, 116f); cubicTo(168f, 122f, 172f, 138f, 160f, 154f); cubicTo(146f, 150f, 140f, 134f, 150f, 116f); close()
}
private val wing = Path().apply {
    moveTo(142f, 124f); cubicTo(164f, 150f, 152f, 184f, 74f, 214f); cubicTo(80f, 178f, 104f, 142f, 142f, 124f); close()
}
private val tail = Path().apply {
    moveTo(112f, 176f); lineTo(16f, 262f); lineTo(30f, 272f); lineTo(44f, 270f); lineTo(134f, 196f); close()
}
private val beak = Path().apply { moveTo(224f, 80f); lineTo(262f, 92f); lineTo(223f, 102f); close() }

/** La protagonista: una urraca posada en el cable, con algo brillante en el pico. */
@Composable
fun Magpie(modifier: Modifier = Modifier, shiny: Boolean = true) {
    val t = rememberInfiniteTransition(label = "urraca")
    val sway by t.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(1900, easing = EaseInOutSine), RepeatMode.Reverse), label = "vaivén")
    val blink by t.animateFloat(1f, 1f, infiniteRepeatable(keyframes { durationMillis = 4200; 1f at 3900; 0.1f at 4010; 1f at 4120 }), label = "parpadeo")
    Canvas(modifier) {
        val k = minOf(size.width, size.height) / 280f
        translate((size.width - 280f * k) / 2, 0f) {
            scale(k, k, Offset.Zero) {
                rotate(sway, Offset(160f, 204f)) {
                    drawPath(tail, Cobalt); drawLine(Teal, Offset(122f, 188f), Offset(38f, 262f), 6f)
                    drawPath(body, Color(0xFF05060C)); drawPath(belly, Paper)
                    drawPath(wing, Cobalt); drawPath(shoulder, Paper)
                    for (i in 0..2) drawLine(Teal, Offset(132f - i * 13, 152f + i * 9), Offset(98f - i * 6, 194f + i * 5), 4f, StrokeCap.Round)
                    drawPath(beak, PaperDim)
                    drawOval(Paper, Offset(197f, 85f - 9f * blink), Size(16f, 18f * blink))
                    drawCircle(Ink, 4f * blink, Offset(207f, 85f))
                    if (shiny) rotate(-sway * 4, Offset(250f, 92f)) {
                        drawLine(Paper, Offset(250f, 92f), Offset(250f, 112f), 2.5f)
                        drawCircle(Color.White, 14f, Offset(250f, 124f)); drawCircle(Cobalt, 8f, Offset(250f, 124f), style = Stroke(3f))
                    }
                }
                for (x in listOf(142f, 164f)) drawLine(Saffron, Offset(x, 192f), Offset(x + 2, 212f), 5f, StrokeCap.Round)
            }
        }
    }
}
