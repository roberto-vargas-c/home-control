package app.homecontrol.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.homecontrol.data.Brand
import app.homecontrol.data.Device
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Little hand-drawn pictures, so the app needs no icon library. */
enum class Glyph { BULB, PLUG, STRIP, SUN, MOON, HOUSE, CLOCK, SLIDERS }

/** Picks a picture from the brand and model: Tapo P* are plugs, L9* are strips, other L* bulbs. */
fun Device.glyph(): Glyph = when (brand) {
    Brand.HUE -> Glyph.BULB
    Brand.GOVEE -> Glyph.STRIP
    Brand.TAPO -> {
        val m = model.uppercase()
        when {
            m.startsWith("L9") -> Glyph.STRIP
            m.startsWith("L") -> Glyph.BULB
            else -> Glyph.PLUG
        }
    }
}

@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawGlyph(glyph, tint) }
}

fun DrawScope.drawGlyph(glyph: Glyph, tint: Color) {
    val s = min(size.width, size.height)
    val ox = (size.width - s) / 2
    val oy = (size.height - s) / 2
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun box(l: Float, t: Float, r: Float, b: Float, radius: Float) = drawRoundRect(
        tint, topLeft = p(l, t), size = Size((r - l) * s, (b - t) * s), cornerRadius = CornerRadius(radius * s),
    )
    when (glyph) {
        Glyph.BULB -> {
            drawCircle(tint, radius = 0.29f * s, center = p(0.5f, 0.39f))
            box(0.37f, 0.56f, 0.63f, 0.78f, 0.05f)
            box(0.41f, 0.81f, 0.59f, 0.90f, 0.04f)
        }
        Glyph.PLUG -> {
            box(0.34f, 0.10f, 0.42f, 0.34f, 0.04f)
            box(0.58f, 0.10f, 0.66f, 0.34f, 0.04f)
            box(0.20f, 0.30f, 0.80f, 0.74f, 0.14f)
            box(0.45f, 0.72f, 0.55f, 0.92f, 0.04f)
        }
        Glyph.STRIP -> {
            val path = Path()
            val steps = 40
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val pt = p(0.12f + 0.76f * t, 0.5f + 0.17f * sin(t * 3f * PI).toFloat())
                if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(path, tint, style = Stroke(width = 0.11f * s, cap = StrokeCap.Round))
            listOf(0f, 0.333f, 0.667f, 1f).forEach { t ->
                drawCircle(tint, radius = 0.085f * s, center = p(0.12f + 0.76f * t, 0.5f + 0.17f * sin(t * 3f * PI).toFloat()))
            }
        }
        Glyph.SUN -> {
            drawCircle(tint, radius = 0.21f * s, center = p(0.5f, 0.5f))
            for (i in 0 until 8) {
                val a = i * PI / 4
                val c = cos(a).toFloat()
                val sn = sin(a).toFloat()
                drawLine(
                    tint, p(0.5f + 0.31f * c, 0.5f + 0.31f * sn), p(0.5f + 0.43f * c, 0.5f + 0.43f * sn),
                    strokeWidth = 0.08f * s, cap = StrokeCap.Round,
                )
            }
        }
        Glyph.HOUSE -> {
            val body = Path().apply {
                val pts = listOf(0.5f to 0.10f, 0.92f to 0.48f, 0.80f to 0.48f, 0.80f to 0.88f, 0.20f to 0.88f, 0.20f to 0.48f, 0.08f to 0.48f)
                pts.forEachIndexed { i, (x, y) -> val o = p(x, y); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
                close()
            }
            val door = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p(0.41f, 0.60f), p(0.59f, 0.90f)), CornerRadius(0.05f * s))) }
            drawPath(Path().apply { op(body, door, PathOperation.Difference) }, tint)
        }
        Glyph.CLOCK -> {
            drawCircle(tint, radius = 0.36f * s, center = p(0.5f, 0.5f), style = Stroke(width = 0.1f * s))
            drawLine(tint, p(0.5f, 0.5f), p(0.5f, 0.30f), strokeWidth = 0.09f * s, cap = StrokeCap.Round)
            drawLine(tint, p(0.5f, 0.5f), p(0.65f, 0.58f), strokeWidth = 0.09f * s, cap = StrokeCap.Round)
        }
        Glyph.SLIDERS -> {
            listOf(0.26f to 0.34f, 0.5f to 0.66f, 0.74f to 0.44f).forEach { (y, knob) ->
                drawLine(tint, p(0.12f, y), p(0.88f, y), strokeWidth = 0.08f * s, cap = StrokeCap.Round)
                drawCircle(tint, radius = 0.11f * s, center = p(knob, y))
            }
        }
        Glyph.MOON -> {
            val full = Path().apply { addOval(Rect(p(0.5f, 0.5f), 0.36f * s)) }
            val bite = Path().apply { addOval(Rect(p(0.68f, 0.36f), 0.30f * s)) }
            drawPath(Path().apply { op(full, bite, PathOperation.Difference) }, tint)
        }
    }
}

/** A four-pointed twinkle, for stars and celebrations. */
fun DrawScope.drawTwinkle(center: Offset, radius: Float, color: Color) {
    val w = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + w * 0.4f, center.y - w * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + w * 0.4f, center.y + w * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - w * 0.4f, center.y + w * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - w * 0.4f, center.y - w * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

/** The colour of the sky at a given hour, which the home header and schedule cards borrow. */
data class Sky(val top: Color, val bottom: Color, val content: Color, val night: Boolean, val greeting: String)

fun skyAt(hour: Int): Sky = when (hour) {
    in 5..10 -> Sky(Color(0xFFFF9A8B), Color(0xFFFFE0A3), Color(0xFF3A1F04), false, "Good morning")
    in 11..16 -> Sky(Color(0xFF5AB8F0), Color(0xFFC6EBFF), Color(0xFF0B2545), false, "Good afternoon")
    in 17..20 -> Sky(Color(0xFF6A3093), Color(0xFFFF8A65), Color.White, false, "Good evening")
    else -> Sky(Color(0xFF0F0C29), Color(0xFF302B63), Color.White, true, "Good night")
}

/** Lets screenshots pick the hour of the sky. Null, as in the app, means the real time. */
val LocalHourOverride = staticCompositionLocalOf<Int?> { null }

@Composable
fun currentHour(): Int = LocalHourOverride.current ?: LocalTime.now().hour
