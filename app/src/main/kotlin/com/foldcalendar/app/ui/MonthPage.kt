package com.foldcalendar.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.model.Holidays
import com.foldcalendar.app.model.MONTHS
import com.foldcalendar.app.model.Pages
import com.foldcalendar.app.model.View
import com.foldcalendar.app.model.WEEKDAYS_SHORT
import com.foldcalendar.app.model.long
import com.foldcalendar.app.model.monday
import com.foldcalendar.app.model.monthName
import com.foldcalendar.app.model.weekNumber
import java.time.LocalDate

/** The month table. [chosen] is the day shown on the right page of a spread. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MonthPage(first: LocalDate, chosen: LocalDate?, b: Book) {
    val start = first.monday()
    val weeks = ((first.toEpochDay() - start.toEpochDay() + first.lengthOfMonth() + 6) / 7).toInt()
    Column(Modifier.fillMaxSize().padding(horizontal = u(4f)).padding(top = u(4f), bottom = u(3f))) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            T(first.monthName(), 10f, font = Serif, weight = FontWeight.SemiBold, line = 1.15f)
            Spacer(Modifier.weight(1f))
            T("${first.year}", 6f, Modifier.padding(bottom = u(1f)), C.Print, Serif, FontWeight.Normal)
        }
        Rule(Modifier.padding(top = u(1f)), C.Print, 1.5.dp)
        Row(Modifier.fillMaxWidth().padding(vertical = u(1.2f))) {
            Spacer(Modifier.width(u(4.5f)))
            WEEKDAYS_SHORT.forEachIndexed { i, w -> Caps(w, 3.4f, Modifier.weight(1f), if (i == 6) C.Red else C.Muted, TextAlign.Center) }
        }
        for (w in 0 until weeks) {
            Rule()
            Row(Modifier.weight(1f).fillMaxWidth()) {
                T(if (b.prefs.weekNumbers) "${start.plusWeeks(w.toLong()).weekNumber()}" else "", 2.7f, Modifier.width(u(4.5f)).padding(top = u(1.4f)), C.Muted.copy(alpha = 0.8f))
                for (i in 0..6) {
                    val d = start.plusDays(w * 7L + i)
                    val inside = d.month == first.month
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clipToBounds()
                            .background(if (d == chosen) C.Print.copy(alpha = 0.10f) else if (i >= 5 && b.prefs.weekend) C.Soft.copy(alpha = 0.7f) else C.Page)
                            .drawBehind { if (i > 0) drawLine(C.Line.copy(alpha = 0.6f), Offset.Zero, Offset(0f, size.height), 1f) }
                            .semantics { contentDescription = d.long() }
                            .combinedClickable(remember { MutableInteractionSource() }, null, onLongClick = { b.onNew(d.atTime(suggest(d, b)), false) }) { b.onDay(d) }
                    ) { if (inside) Cell(d, b) else T("${d.dayOfMonth}", 4.4f, Modifier.padding(u(0.9f)), C.Muted.copy(alpha = 0.45f), Serif, FontWeight.Normal, line = 1.1f) }
                }
            }
        }
        Rule(color = C.Print)
        val list = if (b.prefs.holidays) Holidays.inRange(first, first.plusMonths(1).minusDays(1)) else emptyList()
        Column(Modifier.fillMaxWidth().padding(top = u(1.4f)), verticalArrangement = Arrangement.spacedBy(u(0.2f))) {
            if (list.isEmpty()) Caps("${first.lengthOfMonth()} dní", 2.8f)
            else T(list.joinToString("   ") { (d, h) -> "${d.dayOfMonth}. ${h.name}" }, 3.1f, color = C.Red, lines = 2)
        }
    }
}

@Composable
private fun Cell(d: LocalDate, b: Book) = Column(Modifier.fillMaxSize().padding(horizontal = u(0.7f), vertical = u(0.7f))) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T("${d.dayOfMonth}", 5f, Modifier.padding(start = u(0.6f)).circled(d == b.today, 0.62f), if (b.red(d)) C.Red else C.Ink, Serif, FontWeight.SemiBold, line = 1.1f, ellipsis = false)
        Spacer(Modifier.weight(1f))
        // Something is written on that day's page.
        if (b.pages.has(View.DAY, Pages.of(View.DAY, d))) Box(Modifier.padding(end = u(0.6f)).size(u(1.3f)).clip(CircleShape).background(C.Hand))
    }
    val list = b.on(d)
    if (list.isNotEmpty()) BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = u(0.5f))) {
        val row = u(4.4f)
        val fit = (maxHeight / row).toInt()
        val shown = if (list.size <= fit) list.size else (fit - 1).coerceAtLeast(0)
        Column {
            list.take(shown).forEach { HandText(it.name, 3.6f, b, Modifier.height(row).wrapContentHeight(unbounded = true), b.ink(it), ellipsis = false) }
            if (list.size > shown && fit > 0) T("+${list.size - shown}", 2.8f, color = C.Muted, line = 1.3f)
        }
    }
}

/** Half a year on a page of a spread, or the whole year when only one page is shown. */
@Composable
fun YearPage(year: Int, months: IntRange, b: Book) {
    val cols = if (months.count() > 6) 3 else 2
    Column(Modifier.fillMaxSize().padding(horizontal = u(4f)).padding(top = u(4f), bottom = u(3f))) {
        val right = months.first > 1
        val nav = LocalNav.current
        if (right && nav != null) Row(verticalAlignment = Alignment.CenterVertically) { T("$year", 10f, Modifier.weight(1f), C.Print, Serif, FontWeight.Normal, line = 1.15f); nav() }
        else T("$year", 10f, Modifier.fillMaxWidth(), if (right) C.Print else C.Ink, Serif, if (right) FontWeight.Normal else FontWeight.SemiBold, align = if (right) TextAlign.End else TextAlign.Start, line = 1.15f)
        Rule(Modifier.padding(top = u(1f), bottom = u(1.5f)), C.Print, 1.5.dp)
        months.toList().chunked(cols).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(u(4f))) {
                row.forEach { m -> MiniMonth(LocalDate.of(year, m, 1), b, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun MiniMonth(first: LocalDate, b: Book, modifier: Modifier) {
    val current = first.year == b.today.year && first.month == b.today.month
    Column(modifier.semantics { contentDescription = "${MONTHS[first.monthValue - 1]} ${first.year}" }.tap("Otvoriť mesiac") { b.onMonth(first) }.padding(bottom = u(1.5f))) {
        T(first.monthName(), 5f, color = if (current) C.Red else C.Ink, font = Serif, weight = FontWeight.SemiBold)
        val measurer = rememberTextMeasurer(48)
        val px = LocalU.current
        val events = b.events.days
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val cw = size.width / 7; val rh = size.height / 7
            val style = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontFeatureSettings = FIGURES, fontSize = (minOf(px * 3.4f, rh / density * 0.80f, cw / density * 0.82f) * F.label.label).sp)
            fun put(s: String, col: Int, row: Int, color: androidx.compose.ui.graphics.Color) {
                val l = measurer.measure(s, style)
                drawText(l, color, Offset(cw * (col + 0.5f) - l.size.width / 2f, rh * (row + 0.5f) - l.size.height / 2f))
            }
            WEEKDAYS_SHORT.forEachIndexed { i, w -> put(w.take(1), i, 0, C.Muted.copy(alpha = 0.7f)) }
            val lead = first.dayOfWeek.value - 1
            for (n in 1..first.lengthOfMonth()) {
                val d = first.withDayOfMonth(n); val i = lead + n - 1
                put("$n", i % 7, i / 7 + 1, if (b.red(d)) C.Red else C.Ink)
                val c = Offset(cw * (i % 7 + 0.5f), rh * (i / 7 + 1.5f))
                if (d in events) drawCircle(C.Print.copy(alpha = 0.75f), 1.2.dp.toPx(), Offset(c.x, c.y + rh * 0.46f))
                if (d == b.today) markToday(c, minOf(cw * 0.52f, rh * 0.7f), rh * 0.48f, 1.5.dp.toPx())
            }
        }
    }
}
