package com.byravim.roam

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.byravim.roam.data.*
import com.byravim.roam.widget.CountdownWidget
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-440dpi")
class StoreTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<RoamApp>()
    private val saved get() = File(app.filesDir, "travels.json")
    private val trip = Visit("a", "JP", LooseDate(2024, 4))

    private fun Store.waitFor(check: (Travels) -> Boolean) = runBlocking { withTimeout(10_000) { travels.first { it != null && check(it) }!! } }

    @Test fun changesSurviveARestart() {
        val store = Store(app)
        store.update { it.copy(visits = it.visits + trip, regions = setOf("FR-IDF")) }
        store.waitFor { it.visits.isNotEmpty() }
        assertEquals(setOf("JP", "FR"), runBlocking { Store(app).current() }.visited)
    }

    @Test fun unreadableFileIsKeptAside() {
        saved.writeText("{ not json")
        val store = Store(app)
        assertTrue(runBlocking { store.current() }.visited.isEmpty())
        assertNotNull(store.problem.value)
        assertEquals("{ not json", app.filesDir.listFiles()!!.single { it.name.startsWith("travels-unreadable") }.readText())
    }

    @Test fun backupFileFollowsChangesAndRestores() {
        val target = File(app.cacheDir, "backup.json").apply { createNewFile() }
        val store = Store(app)
        store.chooseBackup(Uri.fromFile(target))
        runBlocking { withTimeout(10_000) { store.backup.first { it.lastSaved > 0 } } }
        store.update { it.copy(visits = listOf(trip)) }
        val until = System.currentTimeMillis() + 10_000
        while ("JP" !in target.readText() && System.currentTimeMillis() < until) Thread.sleep(50)
        assertEquals(listOf(trip), runBlocking { store.readBackup(Uri.fromFile(target)) }.visits)
    }

    @Test fun failedBackupSaysSo() {
        val store = Store(app)
        store.chooseBackup(Uri.parse("content://nobody.home/backup"))
        runBlocking { withTimeout(10_000) { store.backup.first { it.error != null } } }
    }

    @Test fun appOpensAndWidgetAnswers() {
        app.store.update { it.copy(plans = listOf(Plan("p", "IS", LooseDate.of(LocalDate.now().plusDays(12))))) }
        app.store.waitFor { it.plans.isNotEmpty() }
        ActivityScenario.launch(MainActivity::class.java).use {
            rule.onNodeWithText("Iceland").assertExists()
            rule.onNodeWithText("12").assertExists()
        }
        app.sendBroadcast(Intent(app, CountdownWidget::class.java).setAction("com.byravim.roam.REFRESH_WIDGET"))
        shadowOf(app.mainLooper).idle()
    }

    private fun LooseDate.Companion.of(day: LocalDate) = LooseDate(day.year, day.monthValue, day.dayOfMonth)
}
