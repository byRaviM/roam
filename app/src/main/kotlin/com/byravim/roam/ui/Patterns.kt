package com.byravim.roam.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Security printing: every pattern is a family of phase-shifted sine waves, in two-colour rainbow ink.

private const val Turn = (2 * PI).toFloat()

/** A ring of [strands] around ([cx], [cy]), swinging [swing] either side of [radius], with [lobes] petals. */
fun Path.guilloche(cx: Float, cy: Float, radius: Float, swing: Float, lobes: Int, strands: Int) {
    val steps = lobes * 20
    for (s in 0 until strands) {
        val phase = Turn * s / strands
        for (i in 0..steps) {
            val a = Turn * i / steps
            val r = radius + swing * sin(lobes * a + phase)
            val x = cx + r * cos(a)
            val y = cy + r * sin(a)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private fun Path.waves(width: Float, height: Float, d: Float, swing: Float, length: Float, ripple: Float, rippleLength: Float) {
    var y = -40 * d
    var row = 0
    while (y < height + 40 * d) {
        var x = -10 * d
        moveTo(x, y)
        while (x < width + 10 * d) {
            x += 5 * d
            lineTo(x, y + d * (swing * sin(x / d / length + row * .19f) + ripple * sin(x / d / rippleLength - row * .33f)))
        }
        y += 8 * d
        row++
    }
}

private fun Path.braid(width: Float, y: Float, d: Float, swell: Float) {
    for (s in 0 until 12) {
        val phase = Turn * s / 12
        var x = -10 * d
        fun at(x: Float) = y + 46 * d * (.55f + .45f * cos(x / d / swell)) * sin(x / d / (swell * .42f) + phase)
        moveTo(x, at(x))
        while (x < width + 10 * d) {
            x += 4 * d
            lineTo(x, at(x))
        }
    }
}

enum class Pattern { Halo, Waves, WideWaves, Rose, Braid, Visa }

private val Rainbow = listOf(Pass.Mint, Pass.Sky, Pass.Lilac)

private fun build(pattern: Pattern, w: Float, h: Float, density: Density): Path = with(density) {
    val d = 1.dp.toPx()
    fun Path.rings(cx: Float, cy: Float, vararg rings: Triple<Int, Int, Int>) =
        rings.forEach { (r, swing, lobes) -> guilloche(cx, cy, r * d, swing * d, lobes, 12) }
    Path().apply {
        when (pattern) {
            Pattern.Halo -> rings(
                w / 2, h * .42f, Triple(196, 15, 30), Triple(234, 26, 24), Triple(292, 36, 30), Triple(368, 44, 36), Triple(452, 44, 42),
            )
            Pattern.Rose -> rings(
                112 * d, 243 * d, Triple(98, 36, 18), Triple(170, 38, 24), Triple(248, 42, 30), Triple(334, 46, 36),
                Triple(428, 50, 42), Triple(530, 54, 48), Triple(640, 58, 54),
            )
            Pattern.Visa -> rings(
                w - 66 * d, 66 * d, Triple(72, 18, 18), Triple(116, 28, 24), Triple(176, 34, 30), Triple(246, 38, 36), Triple(322, 40, 42),
            )
            Pattern.Waves -> waves(w, h, d, 13f, 58f, 5f, 21f)
            Pattern.WideWaves -> waves(w, h, d, 20f, 74f, 4f, 17f)
            Pattern.Braid -> {
                var y = 30 * d
                var i = 0
                while (y < h + 60 * d) { braid(w, y, d, 62f + (i % 2) * 9); y += 84 * d; i++ }
            }
        }
    }
}

/** Drawn once into its own layer, so that scrolling over it costs nothing. */
@Composable
fun SecurityPattern(pattern: Pattern, modifier: Modifier = Modifier, strength: Float = .4f) {
    Spacer(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; clip = true }
            .drawWithCache {
                val path = build(pattern, size.width, size.height, this)
                val ink = Brush.linearGradient(Rainbow, Offset.Zero, Offset(size.width, size.height))
                val line = Stroke(.7.dp.toPx())
                onDrawBehind { drawPath(path, ink, alpha = strength, style = line) }
            },
    )
}

val PageBrush = Brush.linearGradient(0f to Pass.PaperMint, .46f to Pass.Paper, 1f to Pass.PaperLilac)
val VisaPaper = Color.White
