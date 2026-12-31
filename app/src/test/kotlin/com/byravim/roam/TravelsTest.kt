package com.byravim.roam

import com.byravim.roam.data.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.time.LocalDate
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class TravelsTest {
    private val assets = File(System.getProperty("roam.assets") ?: "src/main/assets")
    private val world = Json.decodeFromString(ListSerializer(Country.serializer()), File(assets, "world.json").readText())
    private val today = LocalDate.of(2026, 12, 31)

    private fun plan(code: String, y: Int, m: Int? = null, d: Int? = null) = Plan("$code$y$m$d", code, LooseDate(y, m, d))
    private fun visit(code: String, y: Int?, m: Int? = null) = Visit("$code$y$m", code, y?.let { LooseDate(it, m) })

    @Test fun worldIsComplete() {
        assertEquals(250, world.size)
        assertEquals(250, world.map { it.code }.toSet().size)
        assertTrue(world.all { it.regions.isNotEmpty() && it.regions.all { r -> r.id.startsWith(it.code + "-") } })
        val ids = world.flatMap { c -> c.regions.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(47, world.first { it.code == "JP" }.regions.size)
    }

    @Test fun globeKnowsAlmostEveryCountry() {
        val drawn = GZIPInputStream(File(assets, "earth.dat").inputStream()).use {
            val header = ByteArray(512); DataInputStream(it).readFully(header); String(header, Charsets.US_ASCII).chunked(2).toSet()
        }
        assertEquals(setOf("BV", "GI", "UM"), world.map { it.code }.toSet() - drawn)
    }

    @Test fun countdownWording() {
        assertEquals("73" to "days", badge(plan("IS", 2027, 3, 14), today))
        assertEquals("1" to "day", badge(plan("IS", 2027, 1, 1), today))
        assertEquals("Today" to "", badge(plan("IS", 2026, 12, 31), today))
        assertEquals("This" to "month", badge(plan("IS", 2026, 12), today))
        assertEquals("274" to "days or so", badge(plan("VN", 2027, 10), today))
        assertEquals("2028" to "", badge(plan("PE", 2028), today))
        assertEquals("3 months", roughly(plan("IS", 2027, 3, 14), today))
        assertEquals("45 days", roughly(plan("IS", 2027, 2, 14), today))
        assertEquals("10 months", roughly(plan("VN", 2027, 10), today))
        assertEquals("Tomorrow", roughly(plan("IS", 2027, 1, 1), today))
        assertEquals("Next month", roughly(plan("IS", 2027, 1), today))
        assertEquals("2 years", roughly(plan("PE", 2028), today))
        assertEquals("Next year", roughly(plan("PE", 2027), today))
        assertNull(roughly(plan("IS", 2026, 11), today))
        assertNull(roughly(Plan("x", "NZ"), today))
    }

    @Test fun nextPlanSkipsPastAndUndated() {
        val plans = listOf(Plan("x", "NZ"), plan("FR", 2025, 5), plan("PE", 2028), plan("VN", 2027, 3), plan("IS", 2027, 3, 1))
        assertEquals("IS", nextPlan(plans, today)?.country)
        assertNull(nextPlan(plans.take(2), today))
        assertEquals(listOf("FR", "IS", "VN", "PE", "NZ"), sortedPlans(plans).map { it.country })
    }

    @Test fun dateLabelsAndLimits() {
        assertEquals("2017", LooseDate(2017).label(Locale.ENGLISH))
        assertEquals("April 2024", LooseDate(2024, 4).label(Locale.ENGLISH))
        assertEquals("14 March 2027", LooseDate(2027, 3, 14).label(Locale.ENGLISH))
        assertFalse(LooseDate(2027, 2, 30).valid)
        assertFalse(LooseDate(2027, 13).valid)
        assertFalse(LooseDate(2027, null, 3).valid)
    }

    @Test fun regionOrVisitCountsAsVisited() {
        val t = Travels(visits = listOf(visit("JP", 2024)), regions = setOf("FR-IDF", "JP-13"))
        assertEquals(setOf("JP", "FR"), t.visited)
    }

    @Test fun yearsCountFirstTimesOnce() {
        val s = yearStats(listOf(visit("JP", 2017), visit("JP", 2024, 4), visit("FR", 2024, 1), visit("BE", null), visit("BE", 2024)))
        assertEquals(listOf(2024, 2017), s.map { it.year })
        assertEquals(setOf("FR"), s[0].firstTimes)
        assertEquals(setOf("JP"), s[1].firstTimes)
    }

    @Test fun backupRoundTripsAndDropsUnknown() {
        val t = Travels(visits = listOf(visit("JP", 2024, 4), visit("BE", null)), regions = setOf("JP-13"), plans = listOf(plan("IS", 2027, 3, 14)))
        assertEquals(t, decodeTravels(encodeTravels(t), world))
        val odd = t.copy(visits = t.visits + visit("ZZ", 2020) + Visit("bad", "FR", LooseDate(2024, 14)), regions = t.regions + "ZZ-1")
        assertEquals(t, decodeTravels(encodeTravels(odd), world))
    }

    @Test fun wrongFilesAreRefused() {
        for (text in listOf("", "hello", "[]", "{}", "{\"version\":9,\"visits\":[]}", "{\"version\":1,\"visits\":[{}]}")) {
            assertThrows(BackupProblem::class.java) { decodeTravels(text, world) }
        }
    }

    private fun zip(vararg files: Pair<String, String>) = ByteArrayInputStream(ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { z -> files.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
    }.toByteArray())

    @Test fun adventureLogBackupGivesRegions() {
        val data = """{"version":"v0.14.0","visited_cities":[{"city":"FR-IDF-1"}],"visited_regions":[{"region":"FR-IDF"},{"region":"JP-13"},{"region":"XX-9"}]}"""
        val got = readAdventureLogBackup(zip("images/a.jpg" to "x", "data.json" to data), world)
        assertEquals(setOf("FR-IDF", "JP-13"), got.regions)
        assertEquals(listOf("XX-9"), got.unknown)
        assertThrows(BackupProblem::class.java) { readAdventureLogBackup(zip("a.json" to "{}"), world) }
        assertThrows(BackupProblem::class.java) { readAdventureLogBackup("no zip".byteInputStream(), world) }
    }

    @Test fun searchPrefersCodeAndPrefix() {
        assertEquals("OM", world.matching("om").first().code)
        assertEquals("JP", world.matching("tokyo").single().code)
    }
}
