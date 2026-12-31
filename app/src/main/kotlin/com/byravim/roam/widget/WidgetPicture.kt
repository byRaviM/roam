package com.byravim.roam.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import com.byravim.roam.R
import com.byravim.roam.ui.Pass
import com.byravim.roam.ui.guilloche

data class WidgetContent(val big: String, val small: String, val place: String, val date: String) {
    val spoken get() = if (this === Empty) "No trip planned. Open Roam to plan one." else "$place, $big $small, $date"

    companion object {
        val Empty = WidgetContent("", "", "Next trip?", "Tap to plan one")
    }
}

/**
 * The passport's cover with foil lettering. It is drawn as one picture because a widget can't use the
 * app's own fonts. Sizes are in dp, at most two pixels a dp for very large widgets.
 */
fun drawWidget(context: Context, content: WidgetContent, widthDp: Int, heightDp: Int): Bitmap {
    val w = widthDp.coerceIn(80, 640).toFloat()
    val h = heightDp.coerceIn(48, 480).coerceAtMost((w * .75f).toInt()).toFloat()
    val scale = minOf(context.resources.displayMetrics.density, 1400f / w)
    val bitmap = Bitmap.createBitmap((w * scale).toInt(), (h * scale).toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap).apply { scale(scale, scale) }
    val title = context.resources.getFont(R.font.marcellus)
    val text = context.resources.getFont(R.font.sofia_sans)
    val foil = Pass.Foil.toArgb()

    val cover = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, w, h, Pass.CoverLight.toArgb(), Pass.Cover.toArgb(), Shader.TileMode.CLAMP)
    }
    val outline = android.graphics.Path().apply { addRoundRect(0f, 0f, w, h, 20f, 20f, android.graphics.Path.Direction.CW) }
    canvas.drawPath(outline, cover)
    val narrow = w < 150f
    canvas.save()
    canvas.clipPath(outline)
    val rosette = Path().apply {
        guilloche(w + 14f, h / 2, h * .2f, h * .11f, 10, 8)
        guilloche(w + 14f, h / 2, h * .46f, h * .15f, 16, 12)
    }
    // Under the text on a small widget, so it steps back there.
    if (!narrow) canvas.drawPath(rosette.asAndroidPath(), Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = .7f; color = foil; alpha = if (w < 280f) 55 else 130 })
    canvas.restore()

    fun paint(face: Typeface, size: Float, weight: Int? = null) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = size
        color = foil
        if (weight != null) fontVariationSettings = "'wght' $weight"
    }
    fun Paint.fit(value: String, room: Float, least: Float): String {
        val wide = measureText(value)
        if (wide > room) textSize = maxOf(least, textSize * room / wide)
        if (measureText(value) <= room) return value
        return value.take(breakText(value, true, room - measureText("…"), null)).trimEnd() + "…"
    }

    val pad = minOf(16f, h * .14f)
    val ring = minOf(h - 2 * pad, 104f, if (narrow) w - 2 * pad else w * .42f)
    val cx = if (narrow) w / 2 else pad + ring / 2
    val cy = h / 2
    canvas.save()
    canvas.rotate(-6f, cx, cy)
    canvas.drawCircle(cx, cy, ring / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.5f; color = foil; pathEffect = DashPathEffect(floatArrayOf(4.5f, 3.5f), 0f)
    })
    if (content.big.isEmpty()) {
        val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f; color = foil; strokeCap = Paint.Cap.ROUND }
        canvas.drawLine(cx - ring * .16f, cy, cx + ring * .16f, cy, plus)
        canvas.drawLine(cx, cy - ring * .16f, cx, cy + ring * .16f, plus)
    } else {
        val big = paint(title, ring * .42f).apply { textAlign = Paint.Align.CENTER }
        val shown = big.fit(content.big, ring * .78f, 8f)
        val line = if (content.small.isEmpty()) 0f else ring * .17f
        val base = cy + big.textSize * .35f - line * .55f
        canvas.drawText(shown, cx, base, big)
        if (content.small.isNotEmpty()) {
            val small = paint(text, line, 600).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(small.fit(content.small, ring * .7f, 7f), cx, base + line * 1.12f, small)
        }
    }
    canvas.restore()
    if (!narrow) {
        val left = pad + ring + 14f
        val room = w - left - 14f - h * .12f
        val name = paint(title, minOf(26f, h * .3f))
        val place = name.fit(content.place, room, 14f)
        val under = paint(text, minOf(15f, h * .19f), 500)
        canvas.drawText(place, left, cy + name.textSize * .1f, name)
        canvas.drawText(under.fit(content.date, room, 11f), left, cy + name.textSize * .1f + under.textSize * 1.35f, under)
    }
    return bitmap
}
