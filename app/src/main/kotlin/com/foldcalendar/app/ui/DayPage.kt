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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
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

/**
 * One day: a big date, almanac facts, events written on the lines and the rest of the page for notes.
 * A full day grows past the display and scrolls as a whole, drawings with it. [left] and [right] leave room for the fold.
 */
@Composable
fun DayPage(d: LocalDate, b: Book, scroll: ScrollState, pen: Pen, active: Boolean, left: Dp = 0.dp, right: Dp = 0.dp, onHead: (() -> Unit)? = null) {
    val data = b.pages.get(View.DAY, Pages.of(View.DAY, d))
    BoxWithConstraints(Modifier.fillMaxSize().twoFingers(scroll, active && pen.on).moreBelow(scroll)) {
        val view = maxHeight
        // A drawing low on the page keeps its place even when there is little text.
        val inked = remember(data.strokes) { data.strokes.maxOfOrNull { s -> (1 until s.points.size step 2).maxOf { s.points[it] } } ?: 0f }
        val whole = maxOf(view, maxWidth * inked)
        Box(Modifier.fillMaxWidth().verticalScroll(scroll, enabled = !pen.on).heightIn(min = whole)) {
            Filled(whole - u(4.6f), Modifier.padding(start = left, end = right).padding(horizontal = u(6f)).padding(top = u(2.2f), bottom = u(2.4f)), u(STEP * 4),
                top = { DayHeader(d, b, onHead); DayEvents(d, b) },
                notes = { Notes(b, data.key, data.text, "Poznámky…", "${d.dayOfMonth}. ${d.monthValue}. ${d.year}", Modifier.fillMaxWidth(), STEP) },
                bottom = {
                    Rule(color = C.Print)
                    Row(Modifier.fillMaxWidth().padding(top = u(1.6f)), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (b.prefs.weekNumbers) Caps("${d.weekNumber()}. týždeň", 2.8f); Caps("${d.dayOfYear}. deň", 2.8f); Caps("do konca roka ${d.lengthOfYear() - d.dayOfYear}", 2.8f)
                    }
                })
            InkLayer(data, pen, b.pages, active, Modifier.matchParentSize())
        }
    }
}

/** Notes take what is left of [whole], at least [least], and more when the text needs it. */
@Composable
private fun Filled(whole: Dp, modifier: Modifier, least: Dp, top: @Composable () -> Unit, notes: @Composable () -> Unit, bottom: @Composable () -> Unit) =
    Layout(content = { Column { top() }; Box(propagateMinConstraints = true) { notes() }; Column { bottom() } }, modifier = Modifier.fillMaxWidth().then(modifier)) { m, c ->
        val loose = c.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val a = m[0].measure(loose); val z = m[2].measure(loose)
        val room = maxOf(whole.roundToPx() - a.height - z.height, least.roundToPx())
        val n = m[1].measure(loose.copy(minHeight = room))
        layout(c.maxWidth, a.height + n.height + z.height) { a.place(0, 0); n.place(0, a.height); z.place(0, a.height + n.height) }
    }

/** With the pen in hand one finger draws, so the page is moved by two. */
private fun Modifier.twoFingers(scroll: ScrollState, on: Boolean) = if (!on) this else pointerInput(scroll) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            if (ev.changes.count { it.pressed } >= 2) { scroll.dispatchRawDelta(-ev.calculatePan().y); ev.changes.forEach { it.consume() } }
        } while (ev.changes.any { it.pressed })
    }
}

/** The page fades at the edge behind which it goes on, and a thin bar shows where it is. */
private fun Modifier.moreBelow(scroll: ScrollState) = drawWithContent {
    drawContent()
    // A pixel or two come from rounding, not from a page that goes on.
    if (scroll.maxValue <= 3 || scroll.maxValue == Int.MAX_VALUE) return@drawWithContent
    val h = 22.dp.toPx()
    if (scroll.canScrollForward) drawRect(Brush.verticalGradient(listOf(C.Page.copy(alpha = 0f), C.Page), size.height - h, size.height), Offset(0f, size.height - h), Size(size.width, h))
    if (scroll.canScrollBackward) drawRect(Brush.verticalGradient(listOf(C.Page, C.Page.copy(alpha = 0f)), 0f, h), Offset.Zero, Size(size.width, h))
    val bar = size.height * size.height / (size.height + scroll.maxValue)
    drawRoundRect(C.Muted.copy(alpha = 0.45f), Offset(size.width - 5.dp.toPx(), (size.height - bar) * scroll.value / scroll.maxValue), Size(3.dp.toPx(), bar), CornerRadius(2.dp.toPx()))
}

@Composable
private fun DayHeader(d: LocalDate, b: Book, onHead: (() -> Unit)?) {
    val red = b.red(d)
    val nav = LocalNav.current
    Box {
    Row(if (onHead != null) Modifier.tap("Otvoriť deň", onHead) else Modifier, verticalAlignment = Alignment.CenterVertically) {
        T(
            "${d.dayOfMonth}", 18f, Modifier.padding(horizontal = u(1.5f)).circled(d == b.today, 0.55f).padding(horizontal = u(1f)), if (red) C.Red else C.Ink, Serif, FontWeight.SemiBold,
            spacing = (-LocalU.current * 0.6f).sp, line = 1.02f, ellipsis = false,
        )
        Spacer(Modifier.width(u(5f)))
        Column(Modifier.weight(1f)) {
            // The arrows stand beside the first two lines.
            Column(Modifier.padding(end = if (nav != null) NAV_WIDTH + 4.dp else 0.dp)) {
                T(d.weekday(), 6f, color = if (red) C.Red else C.Ink, font = Serif, weight = FontWeight.SemiBold)
                Caps("${d.monthName()} ${d.year}", 3f)
            }
            if (b.prefs.sky) Almanac(d, b)
            if (b.prefs.nameDays) nameDay(d).let { if (it.isNotEmpty()) T(it, 3.6f, color = C.Print, weight = FontWeight.SemiBold) }
        }
    }
    if (nav != null) Box(Modifier.align(Alignment.TopEnd).padding(top = u(0.8f))) { nav() }
    }
    (b.holiday(d)?.let { it.name to it.off } ?: Holidays.remark(d)?.let { it to false })?.let { (name, off) -> T(name, 3.4f, Modifier.padding(top = u(0.3f)), if (off) C.Red else C.Muted, weight = FontWeight.SemiBold) }
    Spacer(Modifier.height(u(1f)))
    Rule(color = C.Print, thick = 1.5.dp)
}

@Composable
private fun DayEvents(d: LocalDate, b: Book) {
    b.on(d).forEach { EventLine(it, d, b) }
    Row(Modifier.fillMaxWidth().height(u(STEP)).lineBelow().tap("Nová udalosť") { b.onNew(d.atTime(suggest(d, b)), false) }, verticalAlignment = Alignment.CenterVertically) {
        T("+", 5f, Modifier.width(u(4f)), C.Print)
        T("Nová udalosť", 4f, color = C.Muted)
    }
}

/** The next full hour today, nine o'clock on other days. */
fun suggest(d: LocalDate, b: Book): LocalTime = if (d == b.today && b.now.hour < 23) LocalTime.of(b.now.hour + 1, 0) else LocalTime.of(9, 0)

@Composable
private fun Almanac(d: LocalDate, b: Book) {
    val city = CITIES[b.prefs.city.coerceIn(CITIES.indices)]
    val sun = remember(d, city) { Sky.sun(d, city.lat, city.lon, ZoneId.systemDefault()) }
    fun f(t: LocalTime?) = t?.let { clock(d.atTime(it)) } ?: "–"
    Row(Modifier.padding(vertical = u(0.3f)), verticalAlignment = Alignment.CenterVertically) {
        val ink = C.Muted
        Canvas(Modifier.size(u(3.2f))) {
            drawCircle(ink, size.minDimension * 0.22f)
            for (i in 0..7) { val a = i * Math.PI.toFloat() / 4; val v = Offset(kotlin.math.cos(a), kotlin.math.sin(a)); drawLine(ink, center + v * (size.width * 0.34f), center + v * (size.width * 0.48f), 1.2.dp.toPx()) }
        }
        T(" ${f(sun.first)} – ${f(sun.second)}", 3.2f, color = ink)
        Spacer(Modifier.width(u(2.5f)))
        Moon(remember(d) { Sky.moon(d) }, Modifier.size(u(3f)))
    }
}

private fun Modifier.lineBelow() = drawBehind { paperRow(size.height, size.height) }

@Composable
private fun EventLine(e: Ev, d: LocalDate, b: Book) {
    val ink = b.ink(e)
    Row(Modifier.fillMaxWidth().height(u(STEP)).lineBelow().tap("Udalosť") { b.onEvent(e) }, verticalAlignment = Alignment.CenterVertically) {
        // Every line starts at the edge with its time, whole days with "CD" (celý deň).
        val time = when { e.whole(d) -> "CD"; e.firstDay == d -> e.time; else -> "do ${clock(e.stop)}" }
        T(time, if (!e.whole(d) && e.firstDay != d) 2.9f else 3.9f, Modifier.width(u(9.4f)), C.Muted, weight = FontWeight.SemiBold, ellipsis = false)
        T("–", 4.4f, Modifier.width(u(3.6f)), ink, ellipsis = false)
        HandText(e.name, 5.9f, b, Modifier.weight(1f, fill = false).wrapContentHeight(unbounded = true), ink, line = 1.9f)
        if (b.prefs.places && e.place.isNotBlank()) T("  ${e.place.lineSequence().first()}", 3.2f, Modifier.weight(0.5f, fill = false), C.Muted)
    }
}
