package com.foldcalendar.app.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields

enum class View(val label: String) { DAY("Deň"), WEEK("Týždeň"), MONTH("Mesiac"), YEAR("Rok") }

val MONTHS = listOf("Január", "Február", "Marec", "Apríl", "Máj", "Jún", "Júl", "August", "September", "Október", "November", "December")
val MONTHS_OF = listOf("januára", "februára", "marca", "apríla", "mája", "júna", "júla", "augusta", "septembra", "októbra", "novembra", "decembra")
val WEEKDAYS = listOf("Pondelok", "Utorok", "Streda", "Štvrtok", "Piatok", "Sobota", "Nedeľa")
val WEEKDAYS_SHORT = listOf("Po", "Ut", "St", "Št", "Pi", "So", "Ne")

fun LocalDate.weekday() = WEEKDAYS[dayOfWeek.value - 1]
fun LocalDate.monthName() = MONTHS[monthValue - 1]
fun LocalDate.long() = "$dayOfMonth. ${MONTHS_OF[monthValue - 1]} $year"
fun LocalDate.weekNumber(): Int = get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
fun LocalDate.monday(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())

/**
 * The calendar is bound like a book: every view has numbered pages and even pages are on the left of an open spread.
 * Day: a page each. Week: Monday to Wednesday and Thursday to Sunday. Month: the table and, on a spread, the chosen day.
 * Year: two halves; on a single page the whole year stands on the even one.
 */
object Pages {
    val START: LocalDate = LocalDate.of(1900, 1, 1) // a Monday
    val END: LocalDate = LocalDate.of(2199, 12, 31)

    /** Pages turned at once when a single page is shown. */
    fun step(v: View) = if (v == View.MONTH || v == View.YEAR) 2 else 1

    fun of(v: View, day: LocalDate): Int {
        val d = day.coerceIn(START, END)
        val days = ChronoUnit.DAYS.between(START, d).toInt()
        return when (v) {
            View.DAY -> days
            View.WEEK -> days / 7 * 2 + if (days % 7 >= 3) 1 else 0
            View.MONTH -> ((d.year - START.year) * 12 + d.monthValue - 1) * 2
            View.YEAR -> (d.year - START.year) * 2
        }
    }

    fun first(v: View, page: Int): LocalDate = when (v) {
        View.DAY -> START.plusDays(page.toLong())
        View.WEEK -> START.plusDays(page / 2 * 7L + page % 2 * 3)
        View.MONTH -> START.plusMonths((page / 2).toLong())
        View.YEAR -> START.plusYears((page / 2).toLong())
    }

    fun last(v: View, page: Int): LocalDate = first(v, page + if (step(v) == 2) 2 else 1).minusDays(1)

    fun contains(v: View, page: Int, d: LocalDate) = d >= first(v, page) && d <= last(v, page)

    /** Last page; odd, so that a spread always has a right side. */
    fun max(v: View) = of(v, END) or 1
}

/** [off] = a day off work (printed red); other state holidays are only named. */
data class Holiday(val name: String, val off: Boolean)

object Holidays {
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100
        val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val n = h + l - 7 * m + 114
        return LocalDate.of(y, n / 31, n % 31 + 1)
    }

    /** Slovak holidays including the changes of 2024–2026 (1 September, 17 November; 8 May and 15 September only in 2026). */
    fun of(d: LocalDate): Holiday? {
        val y = d.year
        when (d.monthValue * 100 + d.dayOfMonth) {
            101 -> return Holiday("Deň vzniku Slovenskej republiky", true)
            106 -> return Holiday("Zjavenie Pána", true)
            501 -> return Holiday("Sviatok práce", true)
            508 -> return Holiday("Deň víťazstva nad fašizmom", y != 2026)
            705 -> return Holiday("Sviatok sv. Cyrila a Metoda", true)
            829 -> return Holiday("Výročie Slovenského národného povstania", true)
            901 -> return Holiday("Deň Ústavy Slovenskej republiky", y < 2024)
            915 -> return Holiday("Sedembolestná Panna Mária", y != 2026)
            1028 -> return if (y >= 2021) Holiday("Vznik Česko-Slovenska", false) else null
            1101 -> return Holiday("Sviatok Všetkých svätých", true)
            1117 -> return Holiday("Deň boja za slobodu a demokraciu", y < 2025)
            1224 -> return Holiday("Štedrý deň", true)
            1225 -> return Holiday("Prvý sviatok vianočný", true)
            1226 -> return Holiday("Druhý sviatok vianočný", true)
        }
        if (d.monthValue !in 3..4) return null
        val e = easter(y)
        return when (d) {
            e.minusDays(2) -> Holiday("Veľký piatok", true)
            e -> Holiday("Veľkonočná nedeľa", true)
            e.plusDays(1) -> Holiday("Veľkonočný pondelok", true)
            else -> null
        }
    }

    fun red(d: LocalDate) = d.dayOfWeek == DayOfWeek.SUNDAY || of(d)?.off == true

    /** Small printed remarks that are not holidays. */
    fun remark(d: LocalDate): String? {
        val sunday = d.dayOfWeek == DayOfWeek.SUNDAY
        return when {
            d.monthValue == 11 && d.dayOfMonth == 2 -> "Pamiatka zosnulých"
            d.monthValue == 3 && sunday && d.dayOfMonth > 24 -> "Začína letný čas"
            d.monthValue == 10 && sunday && d.dayOfMonth > 24 -> "Končí letný čas"
            d.monthValue == 5 && sunday && d.dayOfMonth in 8..14 -> "Deň matiek"
            d.monthValue == 6 && sunday && d.dayOfMonth in 15..21 -> "Deň otcov"
            else -> null
        }
    }

    fun inRange(from: LocalDate, to: LocalDate): List<Pair<LocalDate, Holiday>> =
        generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.mapNotNull { d -> of(d)?.let { d to it } }.toList()
}

fun nameDay(d: LocalDate): String = NAME_DAYS[d.monthValue - 1][d.dayOfMonth - 1]
