package com.byravim.roam

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.byravim.roam.data.*
import com.byravim.roam.ui.BackupActions
import com.byravim.roam.ui.RoamRoot
import com.byravim.roam.ui.RoamTheme
import com.byravim.roam.widget.WidgetContent
import com.byravim.roam.widget.drawWidget
import java.io.File
import java.time.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Walks through the app with made-up travels, checks what each step did, and leaves a picture of every screen in build/pictures. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-440dpi", application = android.app.Application::class)
class PicturesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 31)
    private val world by lazy { Json.decodeFromString(ListSerializer(Country.serializer()), File("src/main/assets/world.json").readText()) }

    private fun visit(code: String, year: Int?, month: Int? = null) = Visit("$code$year", code, year?.let { LooseDate(it, month) })
    private val sample = Travels(
        visits = listOf(
            visit("BE", 2017, 5), visit("NL", 2017, 8), visit("JP", 2017), visit("FR", 2018, 7), visit("DE", 2019, 3), visit("ES", 2019, 6),
            visit("PT", 2019, 6), visit("IT", 2019, 9), visit("GB", 2022, 4), visit("MA", 2022, 10), visit("IN", 2023, 1), visit("AE", 2023, 1),
            visit("JP", 2024, 4), visit("TH", 2024, 11), visit("FR", 2024, 8), visit("US", 2026, 9), visit("ES", 2026, 5),
        ),
        regions = setOf("JP-13", "JP-26", "JP-27", "JP-29", "JP-34"),
        plans = listOf(
            Plan("p1", "IS", LooseDate(2027, 3, 14)), Plan("p2", "VN", LooseDate(2027, 10)), Plan("p3", "PE", LooseDate(2028)), Plan("p4", "NZ"),
        ),
    )
    private var travels by mutableStateOf(Travels())

    private fun start(first: Travels, tab: String = "Globe") {
        travels = first
        rule.setContent {
            RoamTheme {
                RoamRoot(travels, world, today, BackupState("roam-backup.json", System.currentTimeMillis()), BackupActions(), "1.0.0", { travels = it(travels) }, startTab = tab)
            }
        }
    }

    private fun save(name: String, bitmap: Bitmap) {
        val out = File(System.getProperty("roam.pictures")!!, "$name.png").apply { parentFile!!.mkdirs() }
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun picture(name: String, dialog: Boolean = false) {
        rule.waitForIdle()
        save(name, (if (dialog) rule.onNode(isDialog()) else rule.onAllNodes(isRoot()).onFirst()).captureToImage().asAndroidBitmap())
    }

    @Test fun globe() { start(sample); picture("globe"); rule.onNodeWithText("Iceland").assertExists(); rule.onNodeWithText("73").assertExists() }

    @Test fun globeEmpty() { start(Travels()); picture("globe-empty"); rule.onNodeWithText("No trip planned").assertExists() }

    @Test fun flagsAndSearch() {
        start(sample, "Flags")
        rule.onNodeWithText("14 of 250 collected").assertExists()
        picture("flags")
        rule.onNode(hasSetTextAction()).performTextInput("tokyo")
        rule.onNodeWithContentDescription("Japan, visited").assertExists()
        picture("flags-search")
        rule.onNodeWithContentDescription("Japan, visited").performClick()
        rule.onNodeWithText("2 visits").assertExists()
        rule.onNodeWithText("5 of 47").assertExists()
        picture("country")
        rule.onNodeWithText("Hokkaidō", substring = true, useUnmergedTree = false).let { runCatching { it.performScrollTo() } }
        rule.onNodeWithContentDescription("Visit 2, April 2024. Tap to change.").performClick()
        rule.onNodeWithText("Change this visit").assertExists()
        picture("visit-sheet", true)
    }

    @Test fun addAndDeleteVisit() {
        start(sample, "Flags")
        rule.onNode(hasSetTextAction()).performTextInput("norway")
        rule.onNodeWithContentDescription("Norway, not visited").performClick()
        rule.onNodeWithText("Not visited yet").assertExists()
        picture("country-empty")
        rule.onAllNodesWithText("Add visit").onLast().performClick()
        rule.onNodeWithContentDescription("July").performScrollTo().performClick()
        rule.onNodeWithText("Add stamp").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(LooseDate(2026, 7), travels.visits.single { it.country == "NO" }.date)
        rule.onNodeWithContentDescription("Visit 1, July 2026. Tap to change.").performClick()
        rule.onNodeWithText("Delete visit").performScrollTo().performClick()
        rule.waitForIdle()
        assertFalse("NO" in travels.visited)
    }

    @Test fun plans() {
        start(sample, "Plans")
        picture("plans")
        rule.onNodeWithText("Vietnam").performClick()
        picture("plan-sheet", true)
        rule.onAllNodesWithText("Someday").onLast().performClick()
        rule.onNodeWithText("Save changes").performScrollTo().performClick()
        rule.waitForIdle()
        assertNull(travels.plans.single { it.country == "VN" }.date)
    }

    @Test fun pastPlanBecomesStamp() {
        start(sample.copy(plans = listOf(Plan("old", "NO", LooseDate(2026, 6, 3)))), "Plans")
        picture("plans-past")
        rule.onNodeWithText("Yes, stamp it").performClick()
        rule.waitForIdle()
        assertTrue(travels.plans.isEmpty())
        assertEquals(LooseDate(2026, 6), travels.visits.single { it.country == "NO" }.date)
    }

    @Test fun addPlan() {
        start(Travels(), "Plans")
        picture("plans-empty")
        rule.onNodeWithText("Add a plan").performClick()
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("peru")
        rule.onNodeWithText("Peru").performClick()
        rule.onNodeWithText("Year").performClick()
        rule.onNodeWithText("Add to wishlist").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(LooseDate(2027), travels.plans.single().date)
    }

    @Test fun stats() { start(sample, "Stats"); picture("stats") }

    @Test fun backup() {
        start(sample)
        rule.onNodeWithContentDescription("Backup and import").performClick()
        rule.onNodeWithText("Automatic backup").assertExists()
        picture("backup")
        rule.onNodeWithText("Licences").performScrollTo().performClick()
        rule.onNodeWithText("Copyright (c) 2026 byRaviM", substring = true).assertExists()
        picture("licences", true)
        rule.onNodeWithText("Close").performClick()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun smallPhoneLargeText() {
        start(sample); picture("small-globe")
        for (tab in listOf("Flags", "Plans", "Stats")) { rule.onAllNodesWithText(tab).onLast().performClick(); picture("small-" + tab.lowercase()) }
    }

    @Test fun widget() {
        val context = rule.activity
        val full = WidgetContent("73", "days", "Iceland", "14 March 2027")
        save("widget", drawWidget(context, full, 300, 100))
        save("widget-small", drawWidget(context, full, 110, 90))
        save("widget-long", drawWidget(context, WidgetContent("274", "days or so", "Saint Vincent and the Grenadines", "October 2027"), 220, 90))
        save("widget-year", drawWidget(context, WidgetContent("2028", "", "Peru", "Lima"), 220, 90))
        save("widget-empty", drawWidget(context, WidgetContent.Empty, 220, 90))
    }
}
