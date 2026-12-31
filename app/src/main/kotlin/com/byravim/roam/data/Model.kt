package com.byravim.roam.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Region(@SerialName("i") val id: String, @SerialName("n") val name: String, @SerialName("t") val type: String = "")

@Serializable
data class Country(
    @SerialName("c") val code: String,
    @SerialName("n") val name: String,
    @SerialName("cap") val capital: String = "",
    @SerialName("k") val continent: String,
    @SerialName("lat") val latitude: Float,
    @SerialName("lon") val longitude: Float,
    @SerialName("r") val regions: List<Region>,
) {
    /** "JP" as the two regional-indicator letters that draw its flag. */
    val flag: String get() = code.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

/** A date known to the year, the month or the day. */
@Serializable
data class LooseDate(val year: Int, val month: Int? = null, val day: Int? = null) {
    val start: LocalDate get() = LocalDate.of(year, month ?: 1, day ?: 1)

    val end: LocalDate
        get() = when {
            month == null -> LocalDate.of(year, 12, 31)
            day == null -> YearMonth.of(year, month).atEndOfMonth()
            else -> start
        }

    /** False for dates no calendar has, which only a damaged or edited backup can hold. */
    val valid: Boolean
        get() = year in 1900..2200 && (month != null || day == null) && runCatching { start }.isSuccess

    fun label(locale: Locale = Locale.getDefault()): String = when {
        month == null -> year.toString()
        day == null -> start.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + year
        else -> start.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
    }
}

/** One stay in a country. [date] is null when it isn't remembered. */
@Serializable
data class Visit(val id: String, val country: String, val date: LooseDate? = null, val note: String = "")

/** A wishlist entry. [date] is null for "someday". */
@Serializable
data class Plan(val id: String, val country: String, val date: LooseDate? = null, val note: String = "")

/** Everything the user has entered. This is the whole file on disk and the whole backup. */
@Serializable
data class Travels(
    val version: Int = 1,
    val visits: List<Visit> = emptyList(),
    val regions: Set<String> = emptySet(),
    val plans: List<Plan> = emptyList(),
) {
    /** A country counts once it has a visit or a ticked region. */
    val visited: Set<String> by lazy {
        visits.mapTo(HashSet()) { it.country }.apply { regions.mapTo(this) { it.substringBefore('-') } }
    }
    val planned: Set<String> by lazy { plans.mapTo(HashSet()) { it.country } }
}

/** The plan that comes next, ignoring undated ones and those whose period is over. */
fun nextPlan(plans: List<Plan>, today: LocalDate): Plan? =
    plans.filter { it.date != null && !it.date.end.isBefore(today) }
        .minWithOrNull(compareBy({ it.date!!.start }, { it.date!!.end }))

/** Upcoming by date, then someday. Those whose date has passed sort first. */
fun sortedPlans(plans: List<Plan>): List<Plan> =
    plans.sortedWith(compareBy({ it.date == null }, { it.date?.start }, { it.date?.end }))

data class ContinentStat(val name: String, val visited: Int, val total: Int)

fun continentStats(countries: List<Country>, visited: Set<String>): List<ContinentStat> =
    countries.groupBy { it.continent }
        .map { (name, all) -> ContinentStat(name, all.count { it.code in visited }, all.size) }
        .sortedWith(compareByDescending<ContinentStat> { it.visited }.thenBy { it.name })

data class YearStat(val year: Int, val countries: List<String>, val firstTimes: Set<String>)

/** Newest year first. A first time is a country's earliest dated visit, unless an undated one may precede it. */
fun yearStats(visits: List<Visit>): List<YearStat> {
    val undated = visits.filter { it.date == null }.mapTo(HashSet()) { it.country }
    val first = visits.filter { it.date != null && it.country !in undated }
        .groupBy { it.country }.mapValues { (_, all) -> all.minOf { it.date!!.year } }
    return visits.filter { it.date != null }.groupBy { it.date!!.year }.toSortedMap(reverseOrder())
        .map { (year, all) ->
            val codes = all.sortedBy { it.date!!.start }.map { it.country }.distinct()
            YearStat(year, codes, codes.filterTo(HashSet()) { first[it] == year })
        }
}

fun List<Country>.matching(query: String): List<Country> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter {
        it.name.contains(q, true) || it.capital.contains(q, true) || it.code.equals(q, true)
    }.sortedByDescending { it.code.equals(q, true) || it.name.startsWith(q, true) }
}

/** What the dashed ring around a plan says: a large word or number, and a small one under it. */
fun badge(plan: Plan, today: LocalDate): Pair<String, String> {
    val date = plan.date ?: return "Someday" to ""
    val days = ChronoUnit.DAYS.between(today, date.start)
    return when {
        date.end.isBefore(today) -> "Past" to ""
        date.month == null -> date.year.toString() to ""
        days <= 0 -> (if (date.day == null) "This" else "Today") to (if (date.day == null) "month" else "")
        days == 1L && date.day != null -> "1" to "day"
        date.day == null -> days.toString() to "days or so"
        else -> days.toString() to "days"
    }
}

/** The same distance in the fewest words, for a list: "41 days", "9 months", "2 years". */
fun roughly(plan: Plan, today: LocalDate): String? {
    val date = plan.date ?: return null
    if (date.end.isBefore(today)) return null
    if (date.month == null) {
        val years = date.year - today.year
        return if (years <= 0) "This year" else if (years == 1) "Next year" else "$years years"
    }
    val days = ChronoUnit.DAYS.between(today, date.start)
    val months = ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.of(date.year, date.month))
    return when {
        date.day == null && months <= 0 -> "This month"
        date.day == null && months == 1L -> "Next month"
        days <= 0 -> "Today"
        days == 1L -> "Tomorrow"
        date.day != null && days < 60 -> "$days days"
        months < 24 -> "$months months"
        else -> "${months / 12} years"
    }
}
