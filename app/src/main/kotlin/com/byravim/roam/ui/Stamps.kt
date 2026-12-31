package com.byravim.roam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.byravim.roam.R
import com.byravim.roam.data.LooseDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

enum class StampShape { Round, Rect, Hex, Oval }

/** A country keeps its shape, ink and tilt everywhere, so its stamp becomes recognisable. */
data class StampLook(val shape: StampShape, val ink: Color, val tilt: Float) {
    companion object {
        fun of(code: String, turn: Int = 0): StampLook {
            val seed = code[0].code * 31 + code[1].code * 7
            val shape = StampShape.entries[(seed + turn) % 4]
            val tilts = floatArrayOf(-6f, 4f, -3f, 6f, -5f, 3f)
            return StampLook(shape, Pass.Inks[(seed / 3 + turn * 2) % 5], tilts[(seed + turn) % 6])
        }
    }
}

private fun outlinePath(shape: StampShape, size: Size, inset: Float): Path = Path().apply {
    val box = Rect(inset, inset, size.width - inset, size.height - inset)
    when (shape) {
        StampShape.Round -> {
            val r = minOf(box.width, box.height) / 2
            addOval(Rect(box.center, r))
        }
        StampShape.Oval -> addOval(box)
        StampShape.Rect -> addRoundRect(RoundRect(box, CornerRadius(maxOf(2f, box.height * .13f - inset / 2))))
        StampShape.Hex -> {
            val c = box.width * .2f
            moveTo(box.left + c, box.top); lineTo(box.right - c, box.top); lineTo(box.right, box.center.y)
            lineTo(box.right - c, box.bottom); lineTo(box.left + c, box.bottom); lineTo(box.left, box.center.y); close()
        }
    }
}

/** Two worn lines, or a single dashed one where a stamp is still to come. */
fun DrawScope.stampOutline(shape: StampShape, ink: Color, weight: Float, size: Size = this.size, dashed: Boolean = false) {
    val d = 1.dp.toPx()
    val worn = floatArrayOf(61 * d, 1.3f * d, 97 * d, .9f * d, 38 * d, 1.7f * d)
    val dash = PathEffect.dashPathEffect(if (dashed) floatArrayOf(4.5f * d, 3.5f * d) else worn)
    drawPath(outlinePath(shape, size, weight / 2 + d / 2), ink, style = Stroke(weight, pathEffect = dash))
    if (!dashed && weight > 1.6f * d) {
        drawPath(outlinePath(shape, size, weight / 2 + 4.2f * d), ink, style = Stroke(.9f * d, pathEffect = dash))
    }
}

private val Plane by lazy {
    PathParser().parsePathString(
        "M0-11C1.3-11 1.9-9 1.9-6.5V-3L11 3.2V5.6L1.9 2.8V7.2L4.6 9.4V11L0 9.8-4.6 11V9.4L-1.9 7.2V2.8L-11 5.6V3.2L-1.9-3V-6.5C-1.9-9-1.3-11 0-11Z",
    ).toPath()
}

fun DrawScope.plane(center: Offset, scale: Float, ink: Color) = translate(center.x, center.y) {
    rotate(60f, Offset.Zero) { scale(scale, scale, Offset.Zero) { drawPath(Plane, ink) } }
}

/** An empty place waiting for a stamp. */
@Composable
fun EmptyStamp(shape: StampShape, ink: Color, modifier: Modifier = Modifier, weight: Float = 1.5f, content: @Composable () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { stampOutline(shape, ink, weight.dp.toPx(), dashed = true) }
        content()
    }
}

/** The stamp of one visit: country, month and year, as a border officer would leave it. */
@Composable
fun VisitStamp(country: String, date: LooseDate?, number: Int, look: StampLook, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val paints = remember(look.ink) {
        val face = context.resources.getFont(R.font.sofia_sans_extra_condensed)
        fun paint(weight: Int) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = face
            fontVariationSettings = "'wght' $weight"
            textAlign = android.graphics.Paint.Align.CENTER
            color = look.ink.toArgb()
        }
        paint(700) to paint(800)
    }
    val locale = Locale.getDefault()
    val name = country.uppercase(locale)
    val month = date?.month?.let { Month.of(it).getDisplayName(TextStyle.FULL_STANDALONE, locale).uppercase(locale) }
    val year = date?.year?.toString()
    Canvas(modifier) {
        val (medium, heavy) = paints
        rotate(look.tilt) {
            drawIntoCanvas { canvas ->
                val c = canvas.nativeCanvas
                // Shrinks to the room there is, so that long names and months never touch the edge.
                fun text(value: String, paint: android.graphics.Paint, y: Float, height: Float, room: Float, spacing: Float = .06f) {
                    paint.textSize = height
                    paint.letterSpacing = spacing
                    val wide = paint.measureText(value)
                    if (wide > room) paint.textSize = height * room / wide
                    c.drawText(value, center.x + paint.textSize * spacing / 2, y, paint)
                }
                if (look.shape == StampShape.Round) {
                    val u = size.minDimension / 204f
                    val top = Offset(center.x - 102 * u, center.y - 102 * u)
                    fun y(v: Float) = top.y + v * u
                    stampOutline(StampShape.Round, look.ink, 4 * u)
                    drawCircle(look.ink, 66 * u, style = Stroke(1.5f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(80 * u, 1.2f * u, 45 * u, 1.6f * u))))
                    fun arc(value: String, paint: android.graphics.Paint, radius: Float, height: Float, upper: Boolean) {
                        paint.textSize = height * u
                        paint.letterSpacing = .2f
                        val room = radius * u * 2.5f
                        val wide = paint.measureText(value)
                        if (wide > room) { paint.letterSpacing = .06f; paint.textSize *= minOf(1f, room / paint.measureText(value)) }
                        val box = android.graphics.RectF(center.x - radius * u, center.y - radius * u, center.x + radius * u, center.y + radius * u)
                        val path = android.graphics.Path().apply { if (upper) addArc(box, 180f, 180f) else addArc(box, 180f, -180f) }
                        // Smaller letters sit lower on the ring's upper half, to stay in the middle of it.
                        val shift = if (upper) -(height * u - paint.textSize) * .35f else (height * u - paint.textSize) * -.35f
                        c.drawTextOnPath(value, path, 0f, shift, paint)
                    }
                    arc(name, heavy, 75f, 25f, true)
                    arc("VISIT $number", medium, 88.5f, 21f, false)
                    for (x in floatArrayOf(27f, 177f)) {
                        val at = Offset(top.x + x * u, y(102f))
                        rotate(45f, at) { drawRect(look.ink, at - Offset(3.5f * u, 3.5f * u), Size(7 * u, 7 * u)) }
                    }
                    if (month != null) {
                        plane(Offset(center.x, y(58f)), u, look.ink)
                        text(month, heavy, y(104f), 40 * u, 112 * u, .08f)
                        drawLine(look.ink, Offset(top.x + 48 * u, y(112f)), Offset(top.x + 156 * u, y(112f)), 1.5f * u)
                        text(year!!, heavy, y(147f), 38 * u, 100 * u, .08f)
                    } else {
                        plane(Offset(center.x, y(62f)), u * 1.1f, look.ink)
                        text(year ?: "NO DATE", heavy, y(121f), (if (year != null) 48 else 34) * u, 116 * u)
                        text(if (year != null) "NO MONTH" else "YET", medium, y(145f), 18 * u, 80 * u)
                    }
                } else {
                    // Rectangle, hexagon and oval share one layout, on a 158 by 120 plate.
                    val u = minOf(size.width / 158f, size.height / 120f)
                    val plate = Size(158 * u, 120 * u)
                    val left = center.x - plate.width / 2
                    val top = center.y - plate.height / 2
                    fun y(v: Float) = top + v * u
                    translate(left, top) { stampOutline(look.shape, look.ink, 3 * u, plate) }
                    val slim = look.shape != StampShape.Rect
                    val rule = if (slim) 26f else 14f
                    text(name, medium, y(34f), 21 * u, (if (slim) 84 else 128) * u, .12f)
                    for (line in floatArrayOf(41f, 86f)) {
                        drawLine(look.ink, Offset(left + rule * u, y(line)), Offset(left + plate.width - rule * u, y(line)), 1.2f * u)
                    }
                    text(year ?: "NO DATE", heavy, y(79f), (if (year != null) 46 else 34) * u, 100 * u)
                    text(month ?: if (year != null) "NO MONTH" else "YET", medium, y(105f), 18 * u, (if (slim) 82 else 124) * u, .08f)
                }
            }
        }
    }
}

/** The little stamps that stand for one country each in Stats. */
fun DrawScope.tinyStamp(look: StampLook, topLeft: Offset, cell: Size) {
    val d = 1.dp.toPx()
    val s = if (look.shape == StampShape.Round) Size(28 * d, 28 * d) else Size(33 * d, 25 * d)
    val fit = minOf(1f, cell.width / (34 * d))
    val mid = topLeft + Offset(cell.width / 2, cell.height / 2)
    rotate(look.tilt * 1.4f, mid) {
        scale(fit, fit, mid) {
            translate(mid.x - s.width / 2, mid.y - s.height / 2) { stampOutline(look.shape, look.ink, 2.2f * d, s) }
            plane(mid, .62f * d, look.ink)
        }
    }
}

val InkBlend = BlendMode.Multiply
