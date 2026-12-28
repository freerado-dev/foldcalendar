package com.foldcalendar.app

import com.foldcalendar.app.model.Holidays
import com.foldcalendar.app.model.Pages
import com.foldcalendar.app.model.Sky
import com.foldcalendar.app.model.View
import com.foldcalendar.app.model.columns
import com.foldcalendar.app.model.nameDay
import com.foldcalendar.app.model.weekNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private fun d(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    @Test fun pagesCoverEveryDay() {
        var x = d(2023, 12, 1)
        while (x < d(2029, 2, 1)) {
            for (v in View.entries) { val p = Pages.of(v, x); assertTrue("$v $x", Pages.contains(v, p, x)) }
            assertEquals(Pages.of(View.DAY, x) + 1, Pages.of(View.DAY, x.plusDays(1)))
            x = x.plusDays(1)
        }
    }

    @Test fun periodsHaveTheRightEnds() {
        val w = Pages.of(View.WEEK, d(2026, 12, 28))
        assertEquals(0, w % 2); assertEquals(w + 1, Pages.of(View.WEEK, d(2026, 12, 31)))
        assertEquals(d(2026, 12, 28) to d(2026, 12, 30), Pages.first(View.WEEK, w) to Pages.last(View.WEEK, w))
        assertEquals(d(2026, 12, 31) to d(2027, 1, 3), Pages.first(View.WEEK, w + 1) to Pages.last(View.WEEK, w + 1))
        for (v in listOf(View.MONTH, View.YEAR)) assertEquals(0, Pages.of(v, d(2027, 6, 1)) % 2)
        val y = Pages.of(View.YEAR, d(2027, 6, 1))
        for (p in listOf(y, y + 1)) { assertEquals(d(2027, 1, 1), Pages.first(View.YEAR, p)); assertEquals(d(2027, 12, 31), Pages.last(View.YEAR, p)) }
        assertEquals(d(2028, 2, 29), Pages.last(View.MONTH, Pages.of(View.MONTH, d(2028, 2, 3))))
        assertEquals(53, d(2026, 12, 28).weekNumber()); assertEquals(1, d(2027, 1, 4).weekNumber())
    }

    @Test fun sunAndMoon() {
        fun near(want: Int, got: java.time.LocalTime?) = assertTrue("$got", kotlin.math.abs(got!!.toSecondOfDay() / 60 - want) <= 4)
        val z = java.time.ZoneId.of("Europe/Bratislava")
        val (rise, set) = Sky.sun(d(2026, 12, 28), 48.15, 17.11, z)
        near(7 * 60 + 43, rise); near(16 * 60 + 5, set)
        // New moon on 9 December 2026, full moon on 24 December 2026.
        assertTrue(Sky.moon(d(2026, 12, 9)).let { it < 0.07 || it > 0.93 }); assertEquals(0.5, Sky.moon(d(2026, 12, 24)), 0.05)
    }

    @Test fun holidays() {
        assertEquals(d(2026, 4, 5), Holidays.easter(2026))
        assertEquals(d(2027, 3, 28), Holidays.easter(2027))
        assertEquals("Veľký piatok", Holidays.of(d(2027, 3, 26))?.name)
        assertTrue(Holidays.of(d(2027, 9, 15))!!.off); assertFalse(Holidays.of(d(2026, 9, 15))!!.off)
        assertTrue(Holidays.of(d(2027, 5, 8))!!.off); assertFalse(Holidays.of(d(2026, 5, 8))!!.off)
        assertFalse(Holidays.of(d(2027, 9, 1))!!.off); assertFalse(Holidays.of(d(2027, 11, 17))!!.off)
        // 13 days off by law in 2027 plus Easter Sunday, which is printed red as every Sunday.
        assertEquals(13, Holidays.inRange(d(2027, 1, 1), d(2027, 12, 31)).count { it.second.off && it.second.name != "Veľkonočná nedeľa" })
    }

    @Test fun nameDays() {
        assertEquals("Ivana, Ivona", nameDay(d(2026, 12, 28)))
        assertEquals("Radomír", nameDay(d(2028, 2, 29)))
        assertEquals("Silvester", nameDay(d(2026, 12, 31)))
        var x = d(2028, 1, 1); while (x.year == 2028) { nameDay(x); x = x.plusDays(1) }
    }

    @Test fun overlaps() {
        assertEquals(listOf(0 to 1, 0 to 2, 1 to 2, 0 to 1), columns(listOf(0 to 60, 60 to 120, 90 to 150, 150 to 200)))
        assertEquals(listOf(0 to 2, 1 to 2, 1 to 2), columns(listOf(0 to 200, 0 to 60, 60 to 120)))
    }
}
