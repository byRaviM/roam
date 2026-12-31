package com.byravim.roam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.Country
import com.byravim.roam.data.LooseDate
import com.byravim.roam.data.Plan
import com.byravim.roam.data.Visit
import com.byravim.roam.data.matching
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(onClose: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Pass.Paper) {
        content()
    }
}

@Composable
private fun SheetTitle(text: String, flag: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (flag != null) Flag(flag, 30.sp)
        Text(text, Modifier.semantics { heading() }, style = Title.copy(fontSize = 28.sp, lineHeight = 32.sp))
    }
}

@Composable
private fun Choice(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, label: String = text) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(shape).background(if (on) Pass.Ink else Color.White).border(1.2.dp, if (on) Pass.Ink else Pass.Edge, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick).padding(horizontal = 12.dp).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Strong, color = if (on) Color.White else Pass.Ink, maxLines = 1, textAlign = TextAlign.Center) }
}

@Composable
private fun YearRow(years: List<Int>, selected: Int?, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState((years.indexOf(selected) - 1).coerceAtLeast(0))
    LazyRow(Modifier.fillMaxWidth().selectableGroup(), state, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(years) { year -> Choice("$year", year == selected, { onSelect(year) }) }
    }
}

@Composable
private fun MonthGrid(selected: Int?, allowed: (Int) -> Boolean, onSelect: (Int?) -> Unit) {
    val locale = Locale.getDefault()
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..12).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { m ->
                    if (allowed(m)) Choice(
                        Month.of(m).getDisplayName(TextStyle.SHORT_STANDALONE, locale), m == selected, { onSelect(if (m == selected) null else m) },
                        Modifier.weight(1f), Month.of(m).getDisplayName(TextStyle.FULL_STANDALONE, locale),
                    ) else Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NoteField(value: String, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value, { onChange(it.take(200)) }, Modifier.fillMaxWidth().semantics { contentDescription = "Note, optional" }, textStyle = Body, cursorBrush = SolidColor(Pass.Red), maxLines = 3,
        decorationBox = { field ->
            Box(Modifier.heightIn(min = 48.dp).background(Color.White, shape).border(1.2.dp, Pass.Edge, shape).padding(12.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text("Note, optional", style = Body, color = Pass.Soft)
                field()
            }
        },
    )
}

/** Add or change a visit. [onSave] gets a null date when it isn't remembered. */
@Composable
fun VisitSheet(country: Country, visit: Visit?, today: LocalDate, onSave: (LooseDate?, String) -> Unit, onDelete: (() -> Unit)?, onClose: () -> Unit) {
    var year by rememberSaveable { mutableStateOf(if (visit == null) today.year else visit.date?.year) }
    var month by rememberSaveable { mutableStateOf(visit?.date?.month) }
    var note by rememberSaveable { mutableStateOf(visit?.note.orEmpty()) }
    Sheet(onClose) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitle(if (visit == null) "When were you in ${country.name}?" else "Change this visit", country.flag)
            Text("Year", style = Heading)
            YearRow((today.year downTo 1930).toList(), year) { year = it; if (it == today.year && (month ?: 0) > today.monthValue) month = null }
            if (year != null) {
                Text("Month, if you remember", style = Heading)
                MonthGrid(month, { year != today.year || it <= today.monthValue }) { month = it }
            }
            Choice("I don't remember the year", year == null, { year = null; month = null }, Modifier.fillMaxWidth())
            NoteField(note) { note = it }
            SolidButton(if (visit == null) "Add stamp" else "Save changes", { onSave(year?.let { LooseDate(it, month, visit?.date?.day?.takeIf { _ -> visit.date.year == year && visit.date.month == month }) }, note.trim()) }, Modifier.fillMaxWidth())
            if (onDelete != null) LineButton("Delete visit", onDelete, Modifier.fillMaxWidth(), color = Pass.Red)
        }
    }
}

private enum class Precision(val label: String) { Day("Day"), Month("Month"), Year("Year"), Someday("Someday") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSheet(country: Country, plan: Plan?, today: LocalDate, onSave: (LooseDate?, String) -> Unit, onWent: (() -> Unit)?, onDelete: (() -> Unit)?, onClose: () -> Unit) {
    val old = plan?.date
    var precision by rememberSaveable {
        mutableStateOf(if (plan == null) Precision.Day else when { old == null -> Precision.Someday; old.month == null -> Precision.Year; old.day == null -> Precision.Month; else -> Precision.Day })
    }
    var year by rememberSaveable { mutableStateOf(maxOf(old?.year ?: 0, today.year + if (today.monthValue == 12) 1 else 0)) }
    var month by rememberSaveable { mutableStateOf(old?.month) }
    var day by rememberSaveable { mutableStateOf(old?.takeIf { it.day != null }?.start?.toEpochDay()) }
    var note by rememberSaveable { mutableStateOf(plan?.note.orEmpty()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val date = when (precision) {
        Precision.Day -> day?.let(LocalDate::ofEpochDay)?.let { LooseDate(it.year, it.monthValue, it.dayOfMonth) }
        Precision.Month -> month?.let { LooseDate(year, it) }
        Precision.Year -> LooseDate(year)
        Precision.Someday -> null
    }
    Sheet(onClose) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitle(country.name, country.flag)
            Text("How exact is the date?", style = Heading)
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Precision.entries.forEach { p ->
                    Choice(p.label, p == precision, { precision = p }, Modifier.weight(if (p == Precision.Someday) 1.5f else 1f))
                }
            }
            if (precision == Precision.Day) LineButton(date?.label() ?: "Choose the day you leave", { picking = true }, Modifier.fillMaxWidth(), Icons.Plans)
            if (precision == Precision.Month || precision == Precision.Year) YearRow((today.year..today.year + 25).toList(), year) { year = it; if (it == today.year && (month ?: 12) < today.monthValue) month = null }
            if (precision == Precision.Month) MonthGrid(month, { year != today.year || it >= today.monthValue }) { month = it }
            NoteField(note) { note = it }
            val ready = date != null || precision == Precision.Someday
            SolidButton(if (plan == null) "Add to wishlist" else "Save changes", { onSave(date, note.trim()) }, Modifier.fillMaxWidth(), enabled = ready)
            if (onWent != null) LineButton("I went, stamp it", onWent, Modifier.fillMaxWidth())
            if (onDelete != null) LineButton("Remove from wishlist", onDelete, Modifier.fillMaxWidth(), color = Pass.Red)
        }
    }
    if (picking) {
        fun millis(d: LocalDate) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = day?.let { millis(LocalDate.ofEpochDay(it)) },
            initialDisplayedMonthMillis = millis(day?.let(LocalDate::ofEpochDay)?.takeIf { it.isAfter(today) } ?: today),
            yearRange = today.year..today.year + 25,
            selectableDates = remember(today) {
                object : androidx.compose.material3.SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= millis(today)
                }
            },
        )
        DatePickerDialog(
            { picking = false },
            confirmButton = {
                TextLink("Choose", {
                    state.selectedDateMillis?.let { day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                    picking = false
                }, Modifier.padding(end = 12.dp))
            },
            dismissButton = { TextLink("Cancel", { picking = false }, Modifier.padding(end = 12.dp)) },
        ) { DatePicker(state) }
    }
}

/** Choose the country for a new plan. */
@Composable
fun PickCountrySheet(countries: List<Country>, visited: Set<String>, onPick: (Country) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query) { countries.matching(query) }
    Sheet(onClose) {
        Column(Modifier.padding(horizontal = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetTitle("Where do you want to go?")
            SearchField(query, { query = it })
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(found, key = { it.code }) { CountryRow(it.flag, it.name, if (it.code in visited) "Visited before" else it.capital) { onPick(it) } }
                if (found.isEmpty()) item { Text("No country matches \"${query.trim()}\".", Modifier.padding(vertical = 16.dp), style = Body) }
            }
        }
    }
}
