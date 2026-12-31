package com.byravim.roam.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byravim.roam.data.BackupState
import com.byravim.roam.data.Country
import com.byravim.roam.data.LooseDate
import com.byravim.roam.data.Plan
import com.byravim.roam.data.Travels
import com.byravim.roam.data.Visit
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch

private enum class Tab(val icon: ImageVector) { Globe(Icons.Globe), Flags(Icons.Flag), Plans(Icons.Plans), Stats(Icons.Stats) }

/** The date to keep when a planned trip has happened. A visit is stamped with its month, so the day goes. */
fun visitDate(plan: Plan): LooseDate? = plan.date?.copy(day = null)

@Composable
fun RoamRoot(
    travels: Travels, countries: List<Country>, today: LocalDate, backup: BackupState, backupActions: BackupActions, version: String,
    update: ((Travels) -> Travels) -> Unit, problem: String? = null, onProblemShown: () -> Unit = {}, startTab: String = Tab.Globe.name,
) {
    val byCode = remember(countries) { countries.associateBy { it.code } }
    var tab by rememberSaveable { mutableStateOf(startTab) }
    var country by rememberSaveable { mutableStateOf<String?>(null) }
    var backingUp by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Open editors: "new" or the id of what is being changed.
    var visitEditor by rememberSaveable { mutableStateOf<String?>(null) }
    var planEditor by rememberSaveable { mutableStateOf<String?>(null) }
    var planCountry by rememberSaveable { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val camera = rememberSaveable(stateSaver = CameraSaver) { mutableStateOf(HomeCamera) }
    val grid = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    var wantsSearch by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(problem) {
        if (problem != null) { snackbar.showSnackbar(problem, duration = SnackbarDuration.Long); onProblemShown() }
    }
    LaunchedEffect(wantsSearch, tab) {
        if (wantsSearch && tab == Tab.Flags.name) { runCatching { focus.requestFocus() }; wantsSearch = false }
    }
    fun removed(text: String, putBack: (Travels) -> Travels) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(text, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) update(putBack)
        }
    }
    fun went(plan: Plan) {
        val visit = Visit(UUID.randomUUID().toString(), plan.country, visitDate(plan), plan.note)
        update { it.copy(plans = it.plans.filterNot { p -> p.id == plan.id }, visits = it.visits + visit) }
        removed("${byCode[plan.country]?.name} stamped") {
            it.copy(visits = it.visits.filterNot { v -> v.id == visit.id }, plans = it.plans.filterNot { p -> p.id == plan.id } + plan)
        }
    }

    BackHandler(tab != Tab.Globe.name) { if (tab == Tab.Flags.name && query.isNotEmpty()) query = "" else tab = Tab.Globe.name }
    BackHandler(country != null) { country = null }
    BackHandler(backingUp) { backingUp = false }

    Box(Modifier.fillMaxSize().background(Pass.Cover)) {
        val shown = country?.let(byCode::get)
        when {
            backingUp -> BackupScreen(backup, travels, backupActions, version) { backingUp = false }
            shown != null -> CountryScreen(
                shown, travels, { country = null }, { visitEditor = "new" }, { visitEditor = it.id },
                onPlan = { planCountry = shown.code; planEditor = travels.plans.firstOrNull { it.country == shown.code }?.id ?: "new" },
                onRegion = { region, on -> update { it.copy(regions = if (on) it.regions + region.id else it.regions - region.id) } },
            )
            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)).background(PageBrush)) {
                    when (Tab.valueOf(tab)) {
                        Tab.Globe -> GlobeScreen(
                            travels, byCode, today, camera, { country = it }, { wantsSearch = true; tab = Tab.Flags.name }, { backingUp = true },
                            onPlan = { id -> planCountry = travels.plans.firstOrNull { it.id == id }?.country; planEditor = id }, onAddPlan = { picking = true },
                        )
                        Tab.Flags -> FlagsScreen(travels, countries, query, { query = it }, focus, grid) { country = it }
                        Tab.Plans -> PlansScreen(travels, byCode, today, { picking = true }, { planCountry = it.country; planEditor = it.id }, ::went)
                        Tab.Stats -> StatsScreen(travels, countries)
                    }
                }
                CoverNav(tab) { tab = it }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 76.dp))
    }

    val visited = country?.let(byCode::get)
    if (visitEditor != null && visited != null) {
        val editing = travels.visits.firstOrNull { it.id == visitEditor }
        VisitSheet(
            visited, editing, today,
            onSave = { date, note ->
                if (editing == null) update { it.copy(visits = it.visits + Visit(UUID.randomUUID().toString(), visited.code, date, note)) }
                else update { t -> t.copy(visits = t.visits.map { if (it.id == editing.id) it.copy(date = date, note = note) else it }) }
                visitEditor = null
            },
            onDelete = editing?.let { visit ->
                {
                    update { it.copy(visits = it.visits - visit) }
                    visitEditor = null
                    removed("Visit deleted") { it.copy(visits = it.visits + visit) }
                }
            },
            onClose = { visitEditor = null },
        )
    }
    val planned = planCountry?.let(byCode::get)
    if (planEditor != null && planned != null) {
        val editing = travels.plans.firstOrNull { it.id == planEditor }
        PlanSheet(
            planned, editing, today,
            onSave = { date, note ->
                if (editing == null) update { it.copy(plans = it.plans + Plan(UUID.randomUUID().toString(), planned.code, date, note)) }
                else update { t -> t.copy(plans = t.plans.map { if (it.id == editing.id) it.copy(date = date, note = note) else it }) }
                planEditor = null
            },
            onWent = editing?.takeIf { it.date != null && !it.date.start.isAfter(today) }?.let { plan -> { went(plan); planEditor = null } },
            onDelete = editing?.let { plan ->
                {
                    update { it.copy(plans = it.plans - plan) }
                    planEditor = null
                    removed("${planned.name} removed from your wishlist") { it.copy(plans = it.plans + plan) }
                }
            },
            onClose = { planEditor = null },
        )
    }
    if (picking) PickCountrySheet(countries, travels.visited, { picking = false; planCountry = it.code; planEditor = "new" }, { picking = false })
}

/** The burgundy cover, seen past the edge of the page. */
@Composable
private fun CoverNav(selected: String, onSelect: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Pass.Cover).navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = MaxWidth).fillMaxWidth().padding(8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEach { tab ->
                val on = tab.name == selected
                val color = if (on) Pass.Foil else Pass.CoverText
                val frame = RoundedCornerShape(12.dp)
                Column(
                    Modifier.weight(1f).heightIn(min = 60.dp).clip(frame)
                        .then(if (on) Modifier.border(1.2.dp, Pass.Foil, frame).padding(3.5.dp).border(.7.dp, Pass.Foil.copy(alpha = .55f), RoundedCornerShape(9.dp)) else Modifier.padding(3.5.dp))
                        .selectable(on, role = Role.Tab) { onSelect(tab.name) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Icon(tab.icon, null, tint = color)
                    Text(tab.name, style = Small.copy(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium), color = color, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun Loading() = Box(Modifier.fillMaxSize().background(PageBrush), contentAlignment = Alignment.Center) { Text("Opening your travels", style = Body, color = Color(0xFF525779)) }
