package com.byravim.roam.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.byravim.roam.R

/** Paper, ink and cover. A passport looks the same day and night, so there is one palette. */
object Pass {
    val Ink = Color(0xFF232659)
    val Soft = Color(0xFF525779)
    val Paper = Color(0xFFF8FAFB)
    val PaperMint = Color(0xFFE6F6F1)
    val PaperLilac = Color(0xFFEFE8F9)
    val Rule = Color(0xFFC9C4E0)
    val Edge = Color(0xFF8D84B8)
    val Empty = Color(0xFF8A90B0)
    val Cover = Color(0xFF5B1429)
    val CoverLight = Color(0xFF73203A)
    val CoverText = Color(0xFFE3BFAE)
    val Foil = Color(0xFFECCA86)
    val Red = Color(0xFFB3233E)
    val Blue = Color(0xFF1F55A5)
    val Violet = Color(0xFF6A3DA3)
    val Green = Color(0xFF1B6C4E)
    val Slate = Color(0xFF3D4463)
    val Mint = Color(0xFF58C0A4)
    val Sky = Color(0xFF7FB7D8)
    val Lilac = Color(0xFFB48AE0)
    val Inks = listOf(Red, Blue, Violet, Green, Slate)
}

@OptIn(ExperimentalTextApi::class)
private fun variable(id: Int, vararg weights: Int) = FontFamily(
    weights.map { Font(id, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

val Marcellus = FontFamily(Font(R.font.marcellus))
val Sofia = variable(R.font.sofia_sans, 400, 500, 600, 700)
val StampFace = variable(R.font.sofia_sans_extra_condensed, 600, 700, 800)
val Machine = FontFamily(Font(R.font.share_tech_mono))

val Title = TextStyle(fontFamily = Marcellus, fontSize = 36.sp, lineHeight = 40.sp, color = Pass.Ink)
val Heading = TextStyle(fontFamily = Sofia, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, color = Pass.Ink)
val Body = TextStyle(fontFamily = Sofia, fontSize = 16.sp, lineHeight = 21.sp, color = Pass.Ink)
val Small = TextStyle(fontFamily = Sofia, fontSize = 15.sp, lineHeight = 20.sp, color = Pass.Soft)
val Strong = Body.copy(fontWeight = FontWeight.SemiBold)
val StampType = TextStyle(fontFamily = StampFace, fontWeight = FontWeight(800), fontSize = 15.5.sp, lineHeight = 14.5.sp, letterSpacing = 0.5.sp)

@Composable
fun RoamTheme(content: @Composable () -> Unit) {
    val base = Typography()
    fun TextStyle.sofia() = copy(fontFamily = Sofia)
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pass.Ink, onPrimary = Color.White,
            primaryContainer = Pass.PaperLilac, onPrimaryContainer = Pass.Ink,
            secondary = Pass.Red, onSecondary = Color.White,
            secondaryContainer = Pass.PaperLilac, onSecondaryContainer = Pass.Ink,
            tertiary = Pass.Green, error = Pass.Red,
            background = Pass.Paper, onBackground = Pass.Ink,
            surface = Pass.Paper, onSurface = Pass.Ink, onSurfaceVariant = Pass.Soft,
            surfaceContainerLowest = Color.White, surfaceContainerLow = Pass.Paper, surfaceContainer = Pass.Paper,
            surfaceContainerHigh = Pass.Paper, surfaceContainerHighest = Pass.PaperLilac,
            outline = Pass.Edge, outlineVariant = Pass.Rule,
            inverseSurface = Pass.Cover, inverseOnSurface = Color.White, inversePrimary = Pass.Foil,
        ),
        typography = Typography(
            displayLarge = base.displayLarge.copy(fontFamily = Marcellus),
            displayMedium = base.displayMedium.copy(fontFamily = Marcellus),
            displaySmall = base.displaySmall.copy(fontFamily = Marcellus),
            headlineLarge = base.headlineLarge.copy(fontFamily = Marcellus),
            headlineMedium = base.headlineMedium.copy(fontFamily = Marcellus),
            headlineSmall = base.headlineSmall.copy(fontFamily = Marcellus),
            titleLarge = base.titleLarge.sofia(), titleMedium = base.titleMedium.sofia(), titleSmall = base.titleSmall.sofia(),
            bodyLarge = base.bodyLarge.sofia(), bodyMedium = base.bodyMedium.sofia(), bodySmall = base.bodySmall.sofia(),
            labelLarge = base.labelLarge.sofia(), labelMedium = base.labelMedium.sofia(), labelSmall = base.labelSmall.sofia(),
        ),
        content = content,
    )
}
