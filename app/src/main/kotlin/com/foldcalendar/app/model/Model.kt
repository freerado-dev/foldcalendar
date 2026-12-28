package com.foldcalendar.app.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** One occurrence of an event from the phone's calendar. */
data class Ev(
    val id: Long, val begin: Long, val end: Long, val allDay: Boolean,
    val title: String, val place: String, val note: String,
    val color: Int, val calendar: Long,
    /** Part of a repeating series. */
    val repeats: Boolean,
    /** A single changed occurrence of a series. */
    val exception: Boolean = false,
) {
    private val zone: ZoneId get() = if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val start: LocalDateTime get() = LocalDateTime.ofInstant(Instant.ofEpochMilli(begin), zone)
    val stop: LocalDateTime get() = LocalDateTime.ofInstant(Instant.ofEpochMilli(end), zone)
    val firstDay: LocalDate get() = start.toLocalDate()
    val lastDay: LocalDate get() = if (end <= begin) firstDay else LocalDateTime.ofInstant(Instant.ofEpochMilli(end - 1), zone).toLocalDate()
    /** Fills the whole of day [d]: marked so, or a long event that began earlier and ends later. */
    fun whole(d: LocalDate) = allDay || (firstDay < d && stop.toLocalDate() > d)
    val time: String get() = clock(start)
    val name: String get() = title.ifBlank { "Bez názvu" }
}

fun clock(t: LocalDateTime) = "%d:%02d".format(t.hour, t.minute)

data class Cal(val id: Long, val name: String, val account: String, val color: Int, val writable: Boolean, val primary: Boolean)

enum class Repeat(val label: String, val rule: String?) {
    NONE("Neopakovať", null), DAILY("Každý deň", "FREQ=DAILY"), WEEKLY("Každý týždeň", "FREQ=WEEKLY"),
    MONTHLY("Každý mesiac", "FREQ=MONTHLY"), YEARLY("Každý rok", "FREQ=YEARLY"),
}

/** What the event form holds. For whole days [to] is the last day itself. */
data class Draft(
    val source: Ev? = null,
    val title: String = "", val place: String = "", val note: String = "",
    val allDay: Boolean = false,
    val from: LocalDateTime, val to: LocalDateTime,
    val calendar: Long = -1, val repeat: Repeat = Repeat.NONE,
    /** Minutes before the start, null = no reminder. */
    val reminder: Int? = 30,
)

/** Places overlapping events side by side: returns (column, number of columns) per event, minutes in, order kept. */
fun columns(spans: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val out = MutableList(spans.size) { 0 to 1 }
    var group = ArrayList<Int>()
    var until = Int.MIN_VALUE
    fun close() { val n = (group.maxOfOrNull { out[it].first } ?: 0) + 1; group.forEach { out[it] = out[it].first to n }; group = ArrayList() }
    for (i in spans.indices.sortedWith(compareBy({ spans[it].first }, { -spans[it].second }))) {
        val (a, b) = spans[i]
        if (a >= until) { close(); until = Int.MIN_VALUE }
        val taken = group.filter { spans[it].second > a }.map { out[it].first }.toSet()
        out[i] = generateSequence(0) { it + 1 }.first { it !in taken } to 1
        group.add(i); until = maxOf(until, b)
    }
    close()
    return out
}
