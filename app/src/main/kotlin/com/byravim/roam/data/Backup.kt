package com.byravim.roam.data

import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

class BackupProblem(message: String) : Exception(message)

fun encodeTravels(travels: Travels): String = json.encodeToString(Travels.serializer(), travels)

/** Reads a Roam file, dropping anything the bundled world list doesn't know. */
fun decodeTravels(text: String, countries: List<Country>): Travels {
    val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
    if (root == null || "version" !in root || "visits" !in root) {
        throw BackupProblem("This isn't a Roam backup. Choose a file that Roam saved.")
    }
    val version = (root["version"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
    if (version > 1) throw BackupProblem("This backup is from a newer version of Roam. Update the app, then restore it.")
    val travels = runCatching { json.decodeFromJsonElement(Travels.serializer(), root) }
        .getOrElse { throw BackupProblem("This backup is damaged and can't be read.") }
    val codes = countries.mapTo(HashSet()) { it.code }
    val regions = countries.flatMapTo(HashSet()) { c -> c.regions.map { it.id } }
    return travels.copy(
        visits = travels.visits.filter { it.country in codes && it.date?.valid != false }.distinctBy { it.id },
        plans = travels.plans.filter { it.country in codes && it.date?.valid != false }.distinctBy { it.id },
        regions = travels.regions.filterTo(LinkedHashSet()) { it in regions },
    )
}

data class RegionImport(val regions: Set<String>, val unknown: List<String>)

/** Enough for any account's data file, while a broken archive can't fill the phone's memory. */
private const val MaxJsonBytes = 64 * 1024 * 1024

/**
 * Finds the visited regions in an AdventureLog backup (Settings, Backup & Restore on the website).
 * It is a zip holding one JSON file with `"visited_regions": [{"region": "FR-IDF"}, ...]` next to photos.
 */
fun readAdventureLogBackup(input: InputStream, countries: List<Country>): RegionImport {
    val known = countries.flatMapTo(HashSet()) { c -> c.regions.map { it.id } }
    ZipInputStream(input).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory || !entry.name.endsWith(".json", true)) continue
            val bytes = zip.readNBytesCompat(MaxJsonBytes)
            val root = runCatching { json.parseToJsonElement(bytes.decodeToString()) }.getOrNull() as? JsonObject ?: continue
            val list = root["visited_regions"] as? JsonArray ?: continue
            val ids = list.mapNotNull { row ->
                ((row as? JsonObject)?.get("region") as? JsonPrimitive)?.jsonPrimitive?.content
            }
            val (found, unknown) = ids.partition { it in known }
            return RegionImport(found.toSet(), unknown)
        }
    }
    throw BackupProblem("No visited regions found. Choose the zip file that AdventureLog's Download Backup gives you.")
}

private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val n = read(buffer)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > limit) throw BackupProblem("This backup's data file is too large to read.")
        out.write(buffer, 0, n)
    }
}
