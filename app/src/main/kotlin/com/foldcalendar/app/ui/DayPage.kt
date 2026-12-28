package com.foldcalendar.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.model.CITIES
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.Holidays
import com.foldcalendar.app.model.Pages
import com.foldcalendar.app.model.Sky
import com.foldcalendar.app.model.View
import com.foldcalendar.app.model.clock
import com.foldcalendar.app.model.monthName
import com.foldcalendar.app.model.nameDay
import com.foldcalendar.app.model.weekNumber
import com.foldcalendar.app.model.weekday
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val STEP = 8f

/** One day: a big date, almanac facts, events written on the lines and the rest of the page for notes. */
@Composable
fun DayPage(d: LocalDate, b: Book, onHead: (() -> Unit)? = null) {
    val red = b.red(d)
    val data = b.pages.get(View.DAY, Pages.of(View.DAY, d))
    Column(Modifier.fillMaxSize().padding(horizontal = u(6f)).padding(top = u(4f), bottom = u(3f))) {
        Row(if (onHead != null) Modifier.tap("Otvoriť deň", onHead) else Modifier, verticalAlignment = Alignment.CenterVertically) {
            T(
                "${d.dayOfMonth}", 27f, Modifier.padding(horizontal = u(1.5f)).circled(d == b.today, 0.55f).padding(horizontal = u(1f)), if (red) C.Red else C.Ink, Serif, FontWeight.SemiBold,
                spacing = (-LocalU.current * 0.6f).sp, line = 1.02f, ellipsis = false,
            )
            Spacer(Modifier.width(u(5f)))
            Column(Modifier.weight(1f)) {
                T(d.weekday(), 7.2f, color = if (red) C.Red else C.Ink, font = Serif, weight = FontWeight.SemiBold)
                Caps("${d.monthName()} ${d.year}", 3.4f)
                if (b.prefs.sky) Almanac(d, b)
                if (b.prefs.nameDays) nameDay(d).let { if (it.isNotEmpty()) T(it, 4.1f, color = C.Print, weight = FontWeight.SemiBold) }
            }
        }
        (b.holiday(d)?.let { it.name to it.off } ?: Holidays.remark(d)?.let { it to false })?.let { (name, off) -> T(name, 3.8f, Modifier.padding(top = u(0.5f)), if (off) C.Red else C.Muted, weight = FontWeight.SemiBold) }
        Spacer(Modifier.height(u(1.8f)))
        Rule(color = C.Print, thick = 1.5.dp)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val room = maxHeight
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.heightIn(max = room * 0.72f).verticalScroll(rememberScrollState())) {
                    val list = b.on(d)
                    list.forEach { EventLine(it, d, b) }
                    Row(Modifier.fillMaxWidth().height(u(STEP)).lineBelow().tap("Nová udalosť") { b.onNew(d.atTime(suggest(d, b)), false) }, verticalAlignment = Alignment.CenterVertically) {
                        T("+", 5f, Modifier.width(u(13f)), C.Print, align = TextAlign.Center)
                        T("Nová udalosť", 4f, color = C.Muted)
                    }
                }
                Notes(b, data.key, data.text, "Poznámky…", "${d.dayOfMonth}. ${d.monthValue}. ${d.year}", Modifier.weight(1f).fillMaxWidth(), STEP)
            }
        }
        Rule(color = C.Print)
        Row(Modifier.fillMaxWidth().padding(top = u(1.6f)), horizontalArrangement = Arrangement.SpaceBetween) {
            if (b.prefs.weekNumbers) Caps("${d.weekNumber()}. týždeň", 2.8f); Caps("${d.dayOfYear}. deň", 2.8f); Caps("do konca roka ${d.lengthOfYear() - d.dayOfYear}", 2.8f)
        }
    }
}

/** The next full hour today, nine o'clock on other days. */
fun suggest(d: LocalDate, b: Book): LocalTime = if (d == b.today && b.now.hour < 23) LocalTime.of(b.now.hour + 1, 0) else LocalTime.of(9, 0)

@Composable
private fun Almanac(d: LocalDate, b: Book) {
    val city = CITIES[b.prefs.city.coerceIn(CITIES.indices)]
    val sun = remember(d, city) { Sky.sun(d, city.lat, city.lon, ZoneId.systemDefault()) }
    fun f(t: LocalTime?) = t?.let { clock(d.atTime(it)) } ?: "–"
    Row(Modifier.padding(vertical = u(0.6f)), verticalAlignment = Alignment.CenterVertically) {
        val ink = C.Muted
        Canvas(Modifier.size(u(3.6f))) {
            drawCircle(ink, size.minDimension * 0.22f)
            for (i in 0..7) { val a = i * Math.PI.toFloat() / 4; val v = Offset(kotlin.math.cos(a), kotlin.math.sin(a)); drawLine(ink, center + v * (size.width * 0.34f), center + v * (size.width * 0.48f), 1.2.dp.toPx()) }
        }
        T(" ${f(sun.first)} – ${f(sun.second)}", 3.6f, color = ink)
        Spacer(Modifier.width(u(2.5f)))
        Moon(remember(d) { Sky.moon(d) }, Modifier.size(u(3.4f)))
    }
}

private fun Modifier.lineBelow() = drawBehind { paperRow(size.height, size.height) }

@Composable
private fun EventLine(e: Ev, d: LocalDate, b: Book) {
    val ink = b.ink(e)
    Row(Modifier.fillMaxWidth().height(u(STEP)).lineBelow().tap("Udalosť") { b.onEvent(e) }, verticalAlignment = Alignment.CenterVertically) {
        val time = when { e.allDay -> ""; e.firstDay == d -> e.time; e.lastDay == d -> "do ${clock(e.stop)}"; else -> "" }
        T(time, 3.9f, Modifier.width(u(10.5f)), C.Muted, weight = FontWeight.SemiBold, align = TextAlign.End, ellipsis = false)
        Canvas(Modifier.padding(horizontal = u(1.6f)).size(u(2.6f))) { drawCircle(ink, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.6.dp.toPx())) }
        HandText(e.name, 5.9f, b, Modifier.weight(1f, fill = false).wrapContentHeight(unbounded = true), ink, line = 1.9f)
        if (b.prefs.places && e.place.isNotBlank()) T("  ${e.place.lineSequence().first()}", 3.2f, Modifier.weight(0.5f, fill = false), C.Muted)
    }
}
