package com.byravim.roam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.ContinentStat
import com.byravim.roam.data.Country
import com.byravim.roam.data.Travels
import com.byravim.roam.data.YearStat
import com.byravim.roam.data.continentStats
import com.byravim.roam.data.yearStats
import kotlin.math.sin

@Composable
fun StatsScreen(travels: Travels, countries: List<Country>) {
    val years = remember(travels) { yearStats(travels.visits) }
    val continents = remember(travels) { continentStats(countries, travels.visited) }
    val undated = remember(travels) { travels.visited.size - travels.visits.filter { it.date != null }.map { it.country }.distinct().size }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SecurityPattern(Pattern.WideWaves, Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().widthIn(max = MaxWidth)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        ) {
            Text("Stats", style = Title)
            HeadingRow("Countries visited each year", Modifier.padding(top = 14.dp))
            if (years.isEmpty()) Text("Add the year of a visit and its stamp appears here.", Modifier.padding(vertical = 12.dp), style = Body)
            else Years(years)
            if (undated > 0 && years.isNotEmpty()) {
                Text(if (undated == 1) "1 visited country has no date yet" else "$undated visited countries have no date yet", Modifier.padding(top = 8.dp), style = Small)
            }
            HeadingRow("Countries by continent", Modifier.padding(top = 24.dp, bottom = 4.dp))
            continents.forEach { Continent(it) }
            val regions = travels.regions.size
            if (regions > 0) {
                val across = travels.regions.map { it.substringBefore('-') }.distinct().size
                HeadingRow("Regions", Modifier.padding(top = 24.dp))
                Text("$regions visited, in $across ${if (across == 1) "country" else "countries"}", Modifier.padding(top = 4.dp), style = Body)
            }
        }
    }
}

/** One stamp per country, stacked by year, with the gaps between trips left in. */
@Composable
private fun Years(stats: List<YearStat>) {
    val byYear = stats.associateBy { it.year }
    val last = stats.first().year
    val first = minOf(stats.last().year, last - 5)
    val all = (first..last).toList()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        val column = maxOf(maxWidth / all.size, 34.dp).coerceAtMost(56.dp)
        val scroll = rememberScrollState(Int.MAX_VALUE)
        val most = stats.maxOf { it.countries.size }
        // A busy year piles its stamps closer together rather than growing past the page.
        val pitch = minOf(35f, 190f / most)
        val tall = (pitch * (most - 1) + 32).dp
        Row(Modifier.horizontalScroll(scroll), verticalAlignment = Alignment.Bottom) {
            all.forEach { year ->
                val codes = byYear[year]?.countries.orEmpty()
                Column(
                    Modifier.width(column).clearAndSetSemantics { contentDescription = "$year: ${codes.size} countries" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (codes.isNotEmpty()) Text("${codes.size}", style = Strong.copy(fontWeight = FontWeight.Bold))
                    Canvas(Modifier.fillMaxWidth().height(if (codes.isEmpty()) 0.dp else (pitch * (codes.size - 1) + 32).dp.coerceAtMost(tall))) {
                        val cell = Size(size.width, 32.dp.toPx())
                        codes.forEachIndexed { i, code -> tinyStamp(StampLook.of(code), Offset(0f, size.height - cell.height - i * pitch.dp.toPx()), cell) }
                    }
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(1.2.dp).background(Pass.Ink))
                    Text("$year", Modifier.padding(top = 4.dp), style = StampType.copy(fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Pass.Ink), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Continent(stat: ContinentStat) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stat.name, Modifier.width(116.dp), style = Strong.copy(fontWeight = FontWeight.Medium))
        Canvas(Modifier.weight(1f).height(16.dp)) {
            val d = 1.dp.toPx()
            val corner = CornerRadius(3 * d)
            drawRoundRect(Color.White, cornerRadius = corner)
            val weave = Path().apply {
                for (s in 0 until 6) {
                    var x = 0f
                    fun at(x: Float) = size.height / 2 + 6 * d * sin(x / (9 * d) + s * 1.0472f)
                    moveTo(0f, at(0f))
                    while (x < size.width) { x += 3 * d; lineTo(x.coerceAtMost(size.width), at(x)) }
                }
            }
            drawPath(weave, Pass.Edge, .8f, Stroke(.7f * d))
            if (stat.visited > 0) drawRoundRect(Pass.Ink, size = Size(maxOf(size.width * stat.visited / stat.total, 3 * d), size.height), cornerRadius = corner)
            drawRoundRect(Pass.Edge, cornerRadius = corner, style = Stroke(d))
        }
        Text("${stat.visited} of ${stat.total}", Modifier.width(66.dp), style = Small.copy(fontWeight = FontWeight.SemiBold, color = Pass.Ink), textAlign = TextAlign.End)
    }
}
