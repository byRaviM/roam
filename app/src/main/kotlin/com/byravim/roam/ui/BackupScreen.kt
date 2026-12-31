package com.byravim.roam.ui

import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byravim.roam.data.BackupProblem
import com.byravim.roam.data.BackupState
import com.byravim.roam.data.Travels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** What the backup page needs from the store, so that it can be shown without one. */
class BackupActions(
    val choose: (Uri) -> Unit = {},
    val now: () -> Unit = {},
    val stop: () -> Unit = {},
    val read: suspend (Uri) -> Travels = { Travels() },
    val restore: (Travels) -> Unit = {},
    /** Returns the sentence to show once the regions are in. */
    val import: suspend (Uri) -> String = { "" },
)

@Composable
fun BackupScreen(state: BackupState, travels: Travels, actions: BackupActions, version: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var showLicences by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf<Travels?>(null) }
    fun attempt(block: suspend () -> Unit) {
        message = null
        scope.launch {
            try {
                block()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: BackupProblem) {
                message = failure.message
            } catch (failure: Exception) {
                message = "That file couldn't be read. Check that it has finished downloading, then try again."
            }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(actions.choose) }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) attempt { restoring = actions.read(uri) } }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) attempt { message = actions.import(uri) } }

    Box(Modifier.fillMaxSize().background(PageBrush), contentAlignment = Alignment.TopCenter) {
        SecurityPattern(Pattern.Waves, Modifier.fillMaxSize(), .3f)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().widthIn(max = MaxWidth)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Icons.Back, "Back", onBack, Modifier.offset(x = (-12).dp), bare = true)
                Text("Backup", style = Title)
            }
            message?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Strong.copy(color = Pass.Red)) }

            HeadingRow("Automatic backup")
            if (state.fileName == null) {
                Text("Choose where to keep a backup file, for example a folder in Google Drive. Roam then updates it after every change.", style = Body)
                SolidButton("Choose backup file", { create.launch("roam-backup.json") }, Modifier.fillMaxWidth(), Icons.Backup)
            } else {
                val status = when {
                    state.saving -> "Saving to ${state.fileName}"
                    System.currentTimeMillis() - state.lastSaved < DateUtils.MINUTE_IN_MILLIS -> "${state.fileName}, saved just now"
                    state.lastSaved > 0 -> "${state.fileName}, saved ${DateUtils.getRelativeTimeSpanString(state.lastSaved, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}"
                    else -> "${state.fileName}, not saved yet"
                }
                Text(status, style = Body)
                state.error?.let { Text(it, style = Strong.copy(color = Pass.Red)) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SolidButton("Back up now", actions.now, Modifier.weight(1f))
                    LineButton("Change file", { create.launch("roam-backup.json") }, Modifier.weight(1f))
                }
                TextLink("Stop automatic backup", actions.stop)
            }
            HorizontalDivider(color = Pass.Rule)

            HeadingRow("Restore")
            Text("Replace everything in Roam with what's in a backup file.", style = Body)
            LineButton("Restore from a file", { restore.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
            HorizontalDivider(color = Pass.Rule)

            HeadingRow("Bring your regions from AdventureLog")
            Text(
                "On your AdventureLog website, open Settings, then Backup & Restore, and tap Download Backup. Choose that zip file here. " +
                    "It only adds visited regions, and changes nothing you've already entered.",
                style = Body,
            )
            LineButton("Import AdventureLog backup", { import.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
            HorizontalDivider(color = Pass.Rule)

            HeadingRow("About")
            Text(
                "Roam $version never goes online. It is open source, and stands on the work of others: globe code by Antonio Corrales, " +
                    "maps from Natural Earth, and regions from the Countries States Cities Database.",
                style = Small,
            )
            TextLink("Licences", { showLicences = true })
        }
    }
    if (showLicences) {
        val context = LocalContext.current
        val text = remember { context.assets.open("licences.txt").bufferedReader().use { it.readText() } }
        AlertDialog(
            { showLicences = false },
            title = { Text("Licences") },
            text = { LazyColumn { items(text.split("\n\n")) { Text(it + "\n", style = Small) } } },
            confirmButton = { TextLink("Close", { showLicences = false }) },
        )
    }
    restoring?.let { found ->
        AlertDialog(
            { restoring = null },
            title = { Text("Replace your travels?") },
            text = {
                Text(
                    "The backup has ${found.visited.size} countries, ${found.regions.size} regions and ${found.plans.size} plans. " +
                        "It replaces the ${travels.visited.size} countries, ${travels.regions.size} regions and ${travels.plans.size} plans in Roam now.",
                )
            },
            confirmButton = { TextLink("Replace", { actions.restore(found); restoring = null; message = "Restored ${found.visited.size} countries." }, color = Pass.Red) },
            dismissButton = { TextLink("Cancel", { restoring = null }, Modifier.padding(end = 16.dp)) },
        )
    }
}
