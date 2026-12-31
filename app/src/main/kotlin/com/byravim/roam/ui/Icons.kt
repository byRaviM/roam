package com.byravim.roam.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun line(data: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    .addPath(
        addPathNodes(data), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

object Icons {
    val Globe = line("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M3 12h18M12 3c5 5 5 13 0 18M12 3c-5 5-5 13 0 18")
    val Flag = line("M5 21V4c5-3 8 3 14 0v10c-6 3-9-3-14 0")
    val Plans = line("M6 5h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8.5 3v4M15.5 3v4")
    val Stats = line("M4 20.5h16M7 17v-5M12 17V5M17 17V9")
    val Search = line("M4 10.5a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0M15.5 15.5 21 21")
    val Back = line("M20 12H4M11 5l-7 7 7 7")
    val Add = line("M12 5v14M5 12h14")
    val Close = line("M6 6l12 12M18 6L6 18")
    val Bookmark = line("M6 3.5h12V21l-6-4.5L6 21z")
    val Backup = line("M7 18.5a4.5 4.5 0 0 1-.6-9a6 6 0 0 1 11.500 1.200a4 4 0 0 1-.4 7.800M12 20v-7.500M9 15l3-3 3 3")
}
