package com.foldcalendar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.MONTHS
import com.foldcalendar.app.model.WEEKDAYS_SHORT
import com.foldcalendar.app.model.clock
import com.foldcalendar.app.model.columns
import com.foldcalendar.app.model.nameDay
import com.foldcalendar.app.model.weekNumber
import java.time.LocalDate
import kotlin.math.max

/** Left page: Monday to Wednesday by hours. Right page: Thursday and Friday by hours, the weekend in one column. */
@Composable
fun WeekPage(monday: LocalDate, right: Boolean, b: Book) {
    val week = (0..6).map { monday.plusDays(it.toLong()) }
    // The same hours on both pages, so the lines meet over the spine.
    val timed = week.take(5).flatMap { d -> b.on(d).filter { !it.whole(d) }.map { minutes(it, d) } }
    val from = minOf(b.prefs.dayFrom, timed.minOfOrNull { it.first / 60 } ?: 24).coerceIn(0, 23)
    val to = maxOf(b.prefs.dayTo, timed.maxOfOrNull { (it.second + 59) / 60 } ?: 0).coerceIn(from + 1, 24)
    Column(Modifier.fillMaxSize().padding(horizontal = u(4f)).padding(top = u(4f), bottom = u(3f))) {
        val sunday = week[6]
        val nav = LocalNav.current
        if (right && nav != null) Row(Modifier.fillMaxWidth().height(u(9f)), verticalAlignment = Alignment.CenterVertically) {
            Caps(if (b.prefs.weekNumbers) "${monday.weekNumber()}. týždeň" else "${sunday.year}", 3.4f, color = C.Print); Spacer(Modifier.weight(1f)); nav()
        } else Row(Modifier.fillMaxWidth().height(u(9f)), verticalAlignment = Alignment.Bottom) {
            if (!right) T("${monday.dayOfMonth}. ${monday.monthValue}. – ${sunday.dayOfMonth}. ${sunday.monthValue}.", 7f, font = Serif, weight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (right) Caps(if (b.prefs.weekNumbers) "${monday.weekNumber()}. týždeň" else "${sunday.year}", 3.4f, Modifier.padding(bottom = u(1.2f)), C.Print) else Caps(MONTHS[monday.monthValue - 1], 3.4f, Modifier.padding(bottom = u(1.2f)), C.Print)
        }
        Rule(Modifier.padding(top = u(1f)), C.Print, 1.5.dp)
        Row(Modifier.weight(1f).fillMaxWidth().padding(top = u(1.5f))) {
            val days = if (right) week.subList(3, 5) else week.subList(0, 3)
            Column(Modifier.weight(days.size.toFloat())) {
                Row { Spacer(Modifier.width(u(5.5f))); days.forEach { DayHead(it, b, Modifier.weight(1f).height(u(29f)).padding(start = u(1.2f))) } }
                Row(Modifier.weight(1f)) {
                    BoxWithConstraints(Modifier.width(u(5.5f)).fillMaxHeight()) {
                        val h = maxHeight / (to - from)
                        for (i in from until to) T("$i", 3.2f, Modifier.offset(y = h * (i - from)).width(u(4.6f)), C.Muted, weight = FontWeight.SemiBold, align = TextAlign.End, line = 1.1f)
                    }
                    days.forEach { d -> HourColumn(d, from, to, b, Modifier.weight(1f).fillMaxHeight().padding(start = u(1.2f))) }
                }
            }
            if (right) Column(Modifier.weight(1f).fillMaxHeight().padding(start = u(1.8f))) {
                week.subList(5, 7).forEach { d ->
                    if (d == week[6]) Rule()
                    Weekend(d, b, Modifier.weight(1f).fillMaxWidth().padding(top = if (d == week[6]) u(1.5f) else 0.dp))
                }
            }
        }
    }
}

private fun minutes(e: Ev, d: LocalDate): Pair<Int, Int> {
    val a = if (e.firstDay < d) 0 else e.start.hour * 60 + e.start.minute
    val z = if (e.stop.toLocalDate() > d) 1440 else e.stop.hour * 60 + e.stop.minute
    return a to max(a, z)
}

@Composable
private fun DayHead(d: LocalDate, b: Book, modifier: Modifier, whole: Boolean = true) {
    val red = b.red(d); val today = d == b.today
    Column(modifier.clipToBounds().tap("Otvoriť deň") { b.onDay(d) }) {
        Caps(WEEKDAYS_SHORT[d.dayOfWeek.value - 1], 3.4f, color = if (red) C.Red else if (today) C.Print else C.Muted)
        T("${d.dayOfMonth}", 9f, Modifier.padding(start = u(if (today) 1.8f else 0f), top = u(0.6f), bottom = u(0.8f)).circled(today, 0.62f), if (red) C.Red else C.Ink, Serif, FontWeight.SemiBold, line = 1f, ellipsis = false)
        val h = b.holiday(d)
        if (h != null) T(h.name, 3f, color = if (h.off) C.Red else C.Muted, weight = FontWeight.SemiBold)
        else if (b.prefs.nameDays) T(nameDay(d), 3.2f, color = C.Print)
        if (whole) {
            val l = b.on(d).filter { it.whole(d) }
            l.take(if (l.size > 2) 1 else 2).forEach { e -> HandText(e.name, 4.2f, b, Modifier.tap { b.onEvent(e) }, b.ink(e)) }
            if (l.size > 2) T("+${l.size - 1}", 3.2f, color = C.Muted)
        }
    }
}

@Composable
private fun HourColumn(d: LocalDate, from: Int, to: Int, b: Book, modifier: Modifier) {
    val n = to - from
    val list = b.on(d).filter { !it.whole(d) }
    BoxWithConstraints(modifier) {
        val h = maxHeight / n
        val w = maxWidth
        val least = (u(5f) / h * 60).toInt()
        val spans = list.map { minutes(it, d).let { (a, z) -> a to max(z, a + least) } }
        val cols = columns(spans)
        val add = rememberUpdatedState { y: Float -> val m = ((y * n * 2).toInt() * 30 + from * 60).coerceIn(0, 1410); b.onNew(d.atTime(m / 60, m % 60), false) }
        val today = d == b.today
        val time = b.now.hour * 60 + b.now.minute
        Box(
            Modifier.fillMaxSize().background(if (today) C.Soft else C.Page)
                .drawBehind {
                    for (i in 0..n) { val y = size.height * i / n; drawLine(C.Line, Offset(0f, y), Offset(size.width, y), 1f) }
                    if (today && time in from * 60..to * 60) { val y = size.height * (time - from * 60) / (n * 60f); drawLine(C.Red, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx()); drawCircle(C.Red, 3.dp.toPx(), Offset(0f, y)) }
                }
                .pointerInput(d) { detectTapGestures(onTap = { add.value(it.y / size.height) }) }
        )
        // The second look writes the time on its line.
        if (b.prefs.style == 1 && today && time in from * 60..to * 60) Box(
            Modifier.offset(y = h * ((time - from * 60) / 60f) - u(2.4f)).height(u(4.8f)).clip(CircleShape).background(C.Red).padding(horizontal = u(1.4f)), contentAlignment = Alignment.Center,
        ) { T(clock(b.now), 3.4f, color = if (C.p.dark) C.Page else Color.White, weight = FontWeight.SemiBold, ellipsis = false) }
        list.forEachIndexed { i, e ->
            val (a, z) = spans[i]; val (c, of) = cols[i]
            val ink = b.ink(e)
            val top = h * ((a - from * 60) / 60f); val tall = minOf(h * ((z - a) / 60f), maxHeight - top)
            Box(
                Modifier.offset(x = w * (c / of.toFloat()), y = top).width(w / of - 1.dp).height(tall).padding(vertical = 0.5.dp).clipToBounds()
                    .background(ink.copy(alpha = 0.13f)).drawBehind { drawRect(ink, size = size.copy(width = 2.dp.toPx())) }
                    .tap("Udalosť") { b.onEvent(e) }.padding(start = 4.dp)
            ) {
                val lines = (tall / u(4.6f)).toInt().coerceIn(1, 6)
                HandText(e.name, 3.9f, b, color = ink, lines = lines, line = 1.02f)
            }
        }
    }
}

@Composable
private fun Weekend(d: LocalDate, b: Book, modifier: Modifier) = Column(modifier) {
    DayHead(d, b, Modifier.fillMaxWidth(), whole = false)
    Spacer(Modifier.height(u(1f)))
    val list = b.on(d)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().tap("Nová udalosť") { b.onNew(d.atTime(suggest(d, b)), false) }) {
        val fit = (maxHeight / u(5.4f)).toInt()
        val shown = if (list.size <= fit) list else list.take((fit - 1).coerceAtLeast(0))
        Column {
            shown.forEach { e ->
                Row(Modifier.fillMaxWidth().height(u(5.4f)).tap("Udalosť") { b.onEvent(e) }, verticalAlignment = Alignment.CenterVertically) {
                    if (!e.allDay && e.firstDay == d) T("${e.time} ", 3.1f, color = C.Muted, weight = FontWeight.SemiBold)
                    HandText(e.name, 4.3f, b, Modifier.wrapContentHeight(unbounded = true), b.ink(e))
                }
            }
            if (list.size > shown.size) T("+${list.size - shown.size}", 3.2f, color = C.Muted)
        }
    }
}
