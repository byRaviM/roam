package com.byravim.roam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.Country
import com.byravim.roam.data.Region
import com.byravim.roam.data.Travels
import com.byravim.roam.data.Visit

/** Newest first; visits without a date come last, since nobody knows where they belong. */
fun visitsOf(travels: Travels, code: String): List<Visit> =
    travels.visits.filter { it.country == code }.sortedWith(compareByDescending<Visit> { it.date != null }.thenByDescending { it.date?.start })

@Composable
fun CountryScreen(
    country: Country, travels: Travels, onBack: () -> Unit, onAddVisit: () -> Unit, onEditVisit: (Visit) -> Unit,
    onPlan: () -> Unit, onRegion: (Region, Boolean) -> Unit,
) {
    val visits = visitsOf(travels, country.code)
    val plans = travels.plans.count { it.country == country.code }
    val ticked = country.regions.count { it.id in travels.regions }
    var all by rememberSaveable(country.code) { mutableStateOf(false) }
    // The order holds still while the screen is open, so a tick never makes its row jump away.
    val brief = remember(country.code) {
        (country.regions.filter { it.id in travels.regions } + country.regions.filter { it.id !in travels.regions }).take(8)
    }
    val groups = remember(country.code) {
        country.regions.groupBy { it.type }.toList().sortedBy { (_, list) -> list.size }
    }
    Column(Modifier.fillMaxSize().background(PageBrush), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            SecurityPattern(Pattern.Rose, Modifier.fillMaxSize(), .36f)
            LazyColumn(
                Modifier.widthIn(max = MaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                ),
            ) {
                item(key = "head") {
                    RoundButton(Icons.Back, "Back", onBack, Modifier.offset(x = (-12).dp), bare = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Flag(country.flag, 60.sp)
                        Column(Modifier.weight(1f)) {
                            val size = if (country.name.length > 16) 28 else 40
                            Text(country.name, Modifier.semantics { heading() }, style = Title.copy(fontSize = size.sp, lineHeight = (size + 4).sp))
                            val count = when {
                                visits.size == 1 -> "1 visit"
                                visits.isNotEmpty() -> "${visits.size} visits"
                                ticked > 0 -> "Visited, no date yet"
                                else -> "Not visited yet"
                            }
                            Text(count, style = Small)
                        }
                    }
                }
                item(key = "stamps") { Stamps(country, visits, ticked > 0, onAddVisit, onEditVisit) }
                // A country without regions has a single stand-in with its own name.
                if (country.regions.size > 1) {
                    item(key = "regions") {
                        HeadingRow("Regions", Modifier.padding(top = 18.dp, bottom = 4.dp)) { Text("$ticked of ${country.regions.size}", style = Small) }
                    }
                    if (all && groups.size > 1) groups.forEach { (type, list) ->
                        item(key = "type-$type") {
                            Text(
                                type.ifEmpty { "other" }.replaceFirstChar { it.uppercase() }, Modifier.padding(top = 14.dp).semantics { heading() },
                                style = Small.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(list.chunked(2), key = { it.first().id }) { RegionPair(it, travels.regions, onRegion) }
                    } else items((if (all) country.regions else brief).chunked(2), key = { it.first().id }) { RegionPair(it, travels.regions, onRegion) }
                    if (country.regions.size > 8) item(key = "all") {
                        TextLink(if (all) "Show fewer" else "Show all ${country.regions.size} regions", { all = !all })
                    }
                }
            }
        }
        Row(
            Modifier.widthIn(max = MaxWidth).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LineButton(if (plans > 0) "On wishlist" else "Add to wishlist", onPlan, Modifier.weight(1f), Icons.Bookmark)
            SolidButton("Add visit", onAddVisit, Modifier.weight(1f), Icons.Add)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Stamps(country: Country, visits: List<Visit>, ticked: Boolean, onAdd: () -> Unit, onEdit: (Visit) -> Unit) {
    if (visits.isEmpty()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            EmptyStamp(StampShape.Round, Pass.Red, Modifier.size(120.dp).clip(RoundedCornerShape(60.dp)).clickable(role = Role.Button, onClick = onAdd)) {
                Text("Add\nvisit", style = Strong.copy(color = Pass.Red), textAlign = TextAlign.Center)
            }
            Text(
                if (ticked) "You've ticked regions here. Add the month and year you went to get the stamp."
                else "Been here? Add the month and year to get the stamp.",
                Modifier.weight(1f), style = Body,
            )
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        val large = (maxWidth * .54f).coerceAtMost(230.dp)
        val small = (maxWidth * .44f).coerceAtMost(190.dp)
        FlowRow(horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            visits.forEachIndexed { i, visit ->
                val base = StampLook.of(country.code, i)
                val look = when {
                    i == 0 -> base.copy(shape = StampShape.Round)
                    base.shape == StampShape.Round -> base.copy(shape = StampShape.Rect)
                    else -> base
                }
                val number = visits.size - i
                val label = "Visit $number, ${visit.date?.label() ?: "no date"}. Tap to change."
                Box(
                    (if (i == 0) Modifier.size(large) else Modifier.size(small, small * .76f))
                        .align(Alignment.CenterVertically).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { onEdit(visit) }
                        .clearAndSetSemantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) { VisitStamp(country.name, visit.date, number, look, Modifier.matchParentSize().padding(7.dp)) }
            }
        }
    }
    val notes = visits.filter { it.note.isNotBlank() }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        notes.forEach { Text("${it.date?.label() ?: "No date"}: ${it.note}", style = Small) }
        Text("Tap a stamp to change it", style = Small)
    }
}

@Composable
private fun RegionPair(pair: List<Region>, ticked: Set<String>, onRegion: (Region, Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        pair.forEach { RegionTick(it, it.id in ticked, Modifier.weight(1f)) { on -> onRegion(it, on) } }
        if (pair.size == 1) Box(Modifier.weight(1f))
    }
}

@Composable
private fun RegionTick(region: Region, on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    Column(modifier.toggleable(on, role = Role.Checkbox, onValueChange = onChange)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(24.dp)) {
                val d = 1.dp.toPx()
                val corner = CornerRadius(4 * d)
                val box = androidx.compose.ui.geometry.Size(20 * d, 20 * d)
                drawRoundRect(Color.White, Offset(2 * d, 2 * d), box, corner)
                drawRoundRect(Pass.Soft, Offset(2 * d, 2 * d), box, corner, Stroke(1.4f * d))
                if (on) drawPath(
                    Path().apply { moveTo(6 * d, 12.5f * d); lineTo(11 * d, 18 * d); lineTo(21 * d, 3 * d) },
                    Pass.Red, style = Stroke(3 * d, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            Text(region.name, style = if (on) Strong else Body)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Pass.Rule))
    }
}
