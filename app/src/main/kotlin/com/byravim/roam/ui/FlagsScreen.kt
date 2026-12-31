package com.byravim.roam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.Country
import com.byravim.roam.data.Travels
import com.byravim.roam.data.continentStats
import com.byravim.roam.data.matching

@Composable
fun FlagsScreen(
    travels: Travels, countries: List<Country>, query: String, onQuery: (String) -> Unit, focus: FocusRequester,
    grid: LazyGridState, onCountry: (String) -> Unit,
) {
    val visited = travels.visited
    var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val sections = remember(visited, countries) {
        // Continents with the most stamps first, and stamps before empty places.
        continentStats(countries, visited).map { stat ->
            stat to countries.filter { it.continent == stat.name }.sortedBy { it.code !in visited }
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SecurityPattern(Pattern.Waves, Modifier.fillMaxSize())
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp), Modifier.widthIn(max = 900.dp).fillMaxSize(), grid,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 24.dp, top = 16.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "head", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Flags", Modifier.weight(1f), style = Title)
                        Text("${visited.size} of ${countries.size} collected", style = Body)
                    }
                    SearchField(query, onQuery, focus = focus)
                }
            }
            if (query.isNotBlank()) {
                val found = countries.matching(query)
                if (found.isEmpty()) item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "No country matches \"${query.trim()}\". Try its English name, its capital or its two-letter code.",
                        Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = Body,
                    )
                }
                items(found, key = { it.code }) { FlagCell(it, it.code in visited) { onCountry(it.code) } }
            } else for ((stat, all) in sections) {
                item(key = stat.name, span = { GridItemSpan(maxLineSpan) }) {
                    HeadingRow(stat.name, Modifier.padding(top = 12.dp)) { Text("${stat.visited} of ${stat.total}", style = Small) }
                }
                // Empty places fill the row after the stamps, and the rest wait behind a link.
                val short = stat.visited + (if (stat.visited % 3 == 0) 2 else 5 - stat.visited % 3)
                val shown = if (stat.name in open || all.size <= short + 1) all else all.take(short)
                items(shown, key = { it.code }) { FlagCell(it, it.code in visited) { onCountry(it.code) } }
                if (all.size > short + 1) item(key = stat.name + "-more") {
                    val expanded = stat.name in open
                    Box(Modifier.fillMaxWidth().height(94.dp), contentAlignment = Alignment.Center) {
                        TextLink(if (expanded) "Show fewer" else "${all.size - short} more", { open = if (expanded) open - stat.name else open + stat.name })
                    }
                }
            }
        }
    }
}

private val StampSizes = mapOf(
    StampShape.Round to DpSize(92.dp, 92.dp), StampShape.Oval to DpSize(104.dp, 82.dp),
    StampShape.Rect to DpSize(100.dp, 78.dp), StampShape.Hex to DpSize(104.dp, 84.dp),
)

@Composable
fun FlagCell(country: Country, visited: Boolean, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 94.dp)
            .clickable(touch, ripple(bounded = false, radius = 52.dp), role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = country.name + if (visited) ", visited" else ", not visited" },
        contentAlignment = Alignment.Center,
    ) {
        if (visited) {
            val look = remember(country.code) { StampLook.of(country.code) }
            Box(Modifier.size(StampSizes.getValue(look.shape)).rotate(look.tilt), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) { stampOutline(look.shape, look.ink, 2.4.dp.toPx()) }
                val room = when (look.shape) { StampShape.Rect -> 84.dp; StampShape.Round -> 72.dp; else -> 76.dp }
                Column(Modifier.widthIn(max = room), horizontalAlignment = Alignment.CenterHorizontally) {
                    val long = country.name.length > 12
                    Flag(country.flag, if (long) 27.sp else 32.sp)
                    BasicText(
                        country.name.uppercase(), style = StampType.copy(color = look.ink, textAlign = TextAlign.Center),
                        maxLines = if (long) 2 else 1, overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(10.sp, 15.5.sp, .5.sp),
                    )
                }
            }
        } else {
            EmptyStamp(StampShape.Rect, Pass.Empty, Modifier.size(98.dp, 82.dp), 1.2f) {
                Column(
                    Modifier.padding(horizontal = 7.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Flag(country.flag, 24.sp, Modifier.ghosted())
                    Text(
                        country.name, style = Small.copy(fontSize = 13.sp, lineHeight = 14.sp), textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
