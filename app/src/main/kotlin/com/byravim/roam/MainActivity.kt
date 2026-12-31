package com.byravim.roam

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.byravim.roam.ui.BackupActions
import com.byravim.roam.ui.Loading
import com.byravim.roam.ui.RoamRoot
import com.byravim.roam.ui.RoamTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Dark icons over the page at the top, light ones over the cover at the bottom.
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val store = (application as RoamApp).store
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        val actions = BackupActions(
            choose = store::chooseBackup,
            now = store::backUpNow,
            stop = store::stopBackup,
            read = store::readBackup,
            restore = { restored -> store.update { restored } },
            import = { uri ->
                val found = store.readAdventureLog(uri)
                val before = store.current().regions
                store.update { it.copy(regions = it.regions + found.regions) }
                val added = found.regions - before
                val countries = found.regions.map { it.substringBefore('-') }.distinct().size
                buildString {
                    append(if (added.isEmpty()) "All ${found.regions.size} regions were already here." else "Added ${added.size} regions. The backup covers $countries countries.")
                    if (found.unknown.isNotEmpty()) append(" ${found.unknown.size} couldn't be matched: ${found.unknown.take(5).joinToString()}.")
                }
            },
        )
        setContent {
            RoamTheme {
                val travels by store.travels.collectAsStateWithLifecycle()
                val backup by store.backup.collectAsStateWithLifecycle()
                val problem by store.problem.collectAsStateWithLifecycle()
                // The countdown moves on when the app is reopened on another day.
                var today by remember { mutableStateOf(LocalDate.now()) }
                LifecycleResumeEffect(Unit) {
                    today = LocalDate.now()
                    onPauseOrDispose { }
                }
                val ready = travels
                if (ready == null) Loading()
                else RoamRoot(ready, store.countries, today, backup, actions, version, store::update, problem, { store.problem.value = null })
            }
        }
    }
}
