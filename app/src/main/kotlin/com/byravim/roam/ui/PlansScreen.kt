package com.byravim.roam.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.Country
import com.byravim.roam.data.Plan
import com.byravim.roam.data.Travels
import com.byravim.roam.data.badge
import com.byravim.roam.data.nextPlan
import com.byravim.roam.data.roughly
import com.byravim.roam.data.sortedPlans
import java.text.Normalizer
import java.time.LocalDate

@Composable
fun PlansScreen(
    travels: Travels, countries: Map<String, Country>, today: LocalDate, onAdd: () -> Unit, onOpen: (Plan) -> Unit, onWent: (Plan) -> Unit,
) {
    val next = nextPlan(travels.plans, today)
    val sorted = sortedPlans(travels.plans)
    val past = sorted.filter { it.date?.end?.isBefore(today) == true }
    val rest = sorted - past.toSet() - setOfNotNull(next)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SecurityPattern(Pattern.Braid, Modifier.fillMaxSize(), .36f)
        LazyColumn(
            Modifier.widthIn(max = MaxWidth).fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 24.dp, top = 16.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            ),
        ) {
            item(key = "head") {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Plans", Modifier.weight(1f), style = Title)
                    SolidButton("Add a plan", onAdd, icon = Icons.Add)
                }
            }
            if (travels.plans.isEmpty()) item(key = "empty") {
                Visa(onClick = onAdd) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Where to next?", style = Title.copy(fontSize = 28.sp, lineHeight = 32.sp))
                        Text("Add the countries you want to see. Give one a date and it counts down here and in the home screen widget.", style = Body)
                    }
                }
            }
            items(past, key = { "past-" + it.id }) { plan ->
                val country = countries.getValue(plan.country)
                Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                    CountryRow(country.flag, "Did you go to ${country.name}?", plan.date!!.label()) { onOpen(plan) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SolidButton("Yes, stamp it", { onWent(plan) }, Modifier.weight(1f))
                        LineButton("Change plan", { onOpen(plan) }, Modifier.weight(1f))
                    }
                }
            }
            if (next != null) item(key = "next") { NextVisa(next, countries.getValue(next.country), today) { onOpen(next) } }
            items(rest, key = { it.id }) { plan ->
                val country = countries.getValue(plan.country)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button) { onOpen(plan) }.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Flag(country.flag, 32.sp)
                    Column(Modifier.weight(1f)) {
                        Text(country.name, style = Heading, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(plan.date?.label() ?: "Someday", style = Small)
                        if (plan.note.isNotBlank()) Text(plan.note, style = Small, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    val left = roughly(plan, today)
                    if (left == null) Text("Set date", Modifier.padding(horizontal = 12.dp), style = Strong.copy(color = Pass.Blue))
                    else EmptyStamp(StampLook.of(country.code).shape.takeIf { it != StampShape.Round } ?: StampShape.Oval, Pass.Ink, Modifier.widthIn(min = 104.dp).heightIn(min = 46.dp).rotate(-3f)) {
                        Text(left, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = Small.copy(color = Pass.Ink, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
                HorizontalDivider(color = Pass.Rule)
            }
        }
    }
}

@Composable
private fun NextVisa(plan: Plan, country: Country, today: LocalDate, onClick: () -> Unit) {
    val date = plan.date!!
    Visa(Modifier.padding(bottom = 6.dp), onClick) {
        Column {
            Row(
                Modifier.padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Flag(country.flag, 32.sp)
                    Text(country.name, style = Title.copy(fontSize = 30.sp, lineHeight = 34.sp))
                    Text(date.label(), style = Body)
                    if (plan.note.isNotBlank()) Text(plan.note, style = Small)
                }
                val (big, small) = badge(plan, today)
                CountdownRing(big, small, Pass.Ink, Modifier.size(104.dp))
            }
            HorizontalDivider(color = Pass.Rule)
            Text(
                machineLine(country, plan), Modifier.fillMaxWidth().clearAndSetSemantics { }.padding(start = 16.dp, top = 7.dp, bottom = 7.dp),
                fontFamily = Machine, fontSize = 13.sp, lineHeight = 18.sp, color = Pass.Ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            )
        }
    }
}

/** The machine-readable strip along the foot of a visa. Decoration only. */
fun machineLine(country: Country, plan: Plan): String {
    val name = Normalizer.normalize(country.name, Normalizer.Form.NFD).uppercase().filter { it in 'A'..'Z' || it == ' ' }.trim().replace(Regex(" +"), "<")
    val date = plan.date!!
    val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    val stamp = (date.day?.toString()?.padStart(2, '0') ?: "") + (date.month?.let { months[it - 1] } ?: "") + date.year
    return "V<${country.code}<<$name<<$stamp".padEnd(80, '<')
}
