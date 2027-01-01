package com.foldcalendar.app.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.foldcalendar.app.data.CalendarStore
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.model.Draft
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.MONTHS
import com.foldcalendar.app.model.Pages
import com.foldcalendar.app.model.View
import com.foldcalendar.app.model.long
import com.foldcalendar.app.model.monday
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs

@Composable
fun RoundButton(icon: ImageVector, label: String, size: Int = 40, selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) = Box(
    Modifier.size(size.dp).clip(CircleShape).background(if (selected) C.Print else C.Card.copy(alpha = 0.86f)).border(1.dp, if (selected) C.Print else C.Line, CircleShape)
        .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(icon, label, tint = if (selected) C.OnPrint else if (enabled) C.Ink else C.Line, modifier = Modifier.size((size * 0.55f).dp)) }

/** [jump] is a day asked for from outside (a launcher or a clock). */
@Composable
fun BookScreen(prefs: Prefs, events: CalendarStore, pages: PageStore, jump: LocalDate?, onJumped: () -> Unit, onGrant: () -> Unit, onSettings: () -> Unit, onClose: () -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(60_000L - System.currentTimeMillis() % 60_000 + 50) } }
    val today = now.toLocalDate()

    var viewId by rememberSaveable { mutableIntStateOf(prefs.opening.coerceIn(0, 3)) }
    val view = View.entries[viewId]
    /** The day the owner is looking at; switching the view stays with it. */
    var anchorDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val anchor = LocalDate.ofEpochDay(anchorDay)
    var page by rememberSaveable { mutableIntStateOf(Pages.of(view, anchor)) }
    LaunchedEffect(anchor.year) { events.around(anchor) }

    /** Where each day in sight is scrolled to; kept here so that a leaf being turned doesn't jump. */
    val scrolls = remember { HashMap<Int, ScrollState>() }
    fun show(v: View, d: LocalDate) { scrolls.clear(); val day = d.coerceIn(Pages.START, Pages.END); page = Pages.of(v, day); viewId = v.ordinal; anchorDay = day.toEpochDay() }
    LaunchedEffect(jump) { if (jump != null) { show(View.DAY, jump); onJumped() } }

    val pen = remember { Pen() }
    var event by remember { mutableStateOf<Ev?>(null) }
    var draft by remember { mutableStateOf<Draft?>(null) }
    var note by remember { mutableStateOf<Pair<String, String>?>(null) }
    var search by remember { mutableStateOf(false) }

    fun new(t: LocalDateTime, allDay: Boolean) {
        if (!events.granted) { onGrant(); return }
        draft = Draft(from = t, to = t.plusMinutes(prefs.length.coerceIn(5, 1440).toLong()), allDay = allDay, calendar = events.defaultCalendar(), reminder = prefs.reminder.takeIf { it >= 0 })
    }

    BackHandler {
        when {
            pen.on -> pen.close()
            viewId != prefs.opening -> show(View.entries[prefs.opening.coerceIn(0, 3)], anchor)
            else -> onClose()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(C.Desk).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val fold = foldOf(prefs)
        val spread = maxWidth >= 600.dp && maxHeight >= 440.dp && maxWidth > maxHeight * 1.05f
        val wide = maxWidth >= 600.dp
        /** Everything stands beside the book; small displays keep the bars above and below. */
        val rail = fold.floating && wide && maxHeight >= 480.dp
        val stepOf = { v: View -> if (spread) 2 else Pages.step(v) }
        val step = stepOf(view)
        val target = if (step == 2) page - page % 2 else page
        val month = { p: Int -> LocalDate.of(1900, 1, 1).plusMonths((p / 2).toLong()) }
        fun chosen(p: Int): LocalDate = when { Pages.contains(View.MONTH, p, anchor) -> anchor; Pages.contains(View.MONTH, p, today) -> today; else -> month(p) }

        /** The book now lies open at [p]; the day in mind moves along unless it is still in sight. */
        fun landed(p: Int) {
            page = p
            val shown = p until p + step
            scrolls.keys.retainAll((shown.map { Pages.of(View.DAY, Pages.first(view, it)) } + Pages.of(View.DAY, anchor)).toSet()) // other days open from the top
            if (shown.none { Pages.contains(view, it, anchor) }) anchorDay = (if (shown.any { Pages.contains(view, it, today) }) today else Pages.first(view, p)).toEpochDay()
        }
        fun go(delta: Int) { val p = target + delta * step; if (p in 0..Pages.max(view)) landed(p) }

        val b = Book(
            prefs, events, pages, now, handOf(prefs.font, prefs.handSize), handOf(prefs.eventFont, prefs.eventSize),
            // On a spread a tap in the month table brings the day to the right page, a second one opens it.
            onDay = { d -> if (view == View.MONTH && spread && d != chosen(target)) { page = Pages.of(View.MONTH, d); anchorDay = d.toEpochDay() } else show(View.DAY, d) },
            onMonth = { show(View.MONTH, if (it.year == anchor.year && it.month == anchor.month) anchor else if (it.year == today.year && it.month == today.month) today else it) },
            onEvent = { event = it }, onNew = ::new, onNote = { k, t -> note = k to t },
        )

        fun add() {
            val d = if (view == View.MONTH && spread) chosen(target) else if ((target until target + step).any { Pages.contains(view, it, anchor) }) anchor else Pages.first(view, target)
            new(d.atTime(suggest(d, b)), false)
        }

        Column(Modifier.fillMaxSize()) {
            // Top bar
            if (!rail) Row(Modifier.fillMaxWidth().height(if (wide) 56.dp else 50.dp).padding(horizontal = if (wide) 18.dp else 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                val inSight = (target until target + step).any { Pages.contains(view, it, today) } && (view != View.MONTH || !spread || chosen(target) == today)
                Text(
                    "Dnes ${today.dayOfMonth}. ${today.monthValue}.", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = (17 * F.head.head).sp, color = if (inSight) C.Muted else C.Red, maxLines = 1,
                    modifier = Modifier.clip(CircleShape).then(if (inSight) Modifier else Modifier.background(C.Card)).clickable { show(view, today) }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
                Spacer(Modifier.weight(1f))
                RoundButton(Icons.Default.Search, "Hľadať") { search = true }
                RoundButton(Icons.Default.Brush, "Písať perom", selected = pen.on) { if (pen.on) pen.close() else pen.on = true }
                RoundButton(Icons.Default.Settings, "Nastavenia") { onSettings() }
                RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Predošlá strana", enabled = target > 0) { go(-1) }
                RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Ďalšia strana") { go(1) }
            }

            // The book with its index of months on the left.
            Row(Modifier.weight(1f).fillMaxWidth().zIndex(1f)) {
                val at = if (view == View.MONTH && !spread) month(target) else if (view == View.MONTH) chosen(target) else if (view == View.YEAR) null else Pages.first(view, target).let { if (Pages.contains(view, target, anchor) || Pages.contains(view, target + step - 1, anchor)) anchor else it }
                val year = (at ?: Pages.first(view, target)).year
                val jumpTo = { m: Int -> show(if (view == View.YEAR) View.MONTH else view, LocalDate.of(year, m, 1).let { if (it.year == today.year && it.month == today.month) today else it }) }
                // The year table has no month of its own, so it points to the present one.
                val current = at?.monthValue ?: today.monthValue.takeIf { year == today.year }
                if (prefs.tabs && fold.floating) Circles(current, Modifier.width(if (wide) SIDE else 34.dp).fillMaxHeight(), jumpTo)
                else if (prefs.tabs) Tabs(current, if (spread) 7.dp else 0.dp, Modifier.width(if (wide) 50.dp else 30.dp).fillMaxHeight(), jumpTo) else Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f).fillMaxHeight().stack(spread, fold)) {
                    AnimatedContent(view, transitionSpec = { (fadeIn(tween(240)) + scaleIn(tween(240), 0.965f)) togetherWith fadeOut(tween(140)) }, label = "view") { v ->
                        val turner = remember { PageTurner() }
                        val turn = rememberUpdatedState { d: Int -> go(d) }
                        val live = v == view
                        val target2 = if (live) target else Pages.of(v, anchor).let { if (stepOf(v) == 2) it - it % 2 else it }
                        val limits = rememberUpdatedState(stepOf(v) to Pages.max(v))
                        Box(Modifier.fillMaxSize().then(if (pen.on || !prefs.swipe) Modifier else Modifier.turns(turner, prefs.curl, { limits.value }, { turn.value(it) }))) {
                            CurlFlipper(
                                target = target2, spread = spread, single = Pages.step(v), animate = prefs.curl, paperColor = { C.Page }, turner = turner,
                                onDragTurn = { landed(it) }, onDragBack = {}, fold = fold,
                            ) { i, interactive, m ->
                                Sheet(spread, i % 2 == 1, m, fold, if (rail && spread && i % 2 == 1) ({ NavPill(target > 0, { show(view, today) }, ::go) }) else null) {
                                    var key = pages.key(v, i)
                                    // Room for the fold.
                                    val inner = if (spread) fold.room else 0.dp
                                    val left = if (i % 2 == 1) inner else 0.dp; val right = inner - left
                                    // Day pages scroll and carry their ink along, so they take care of both themselves.
                                    val day = v == View.DAY || (v == View.MONTH && spread && i % 2 == 1)
                                    Box(Modifier.fillMaxSize().then(if (day) Modifier else Modifier.padding(start = left, end = right))) {
                                    when (v) {
                                        View.DAY -> DayPage(Pages.first(v, i), b, scrolls.getOrPut(i) { ScrollState(0) }, pen, interactive, left, right)
                                        View.WEEK -> WeekPage(Pages.first(v, i).monday(), i % 2 == 1, b)
                                        View.MONTH -> if (spread && i % 2 == 1) { val d = chosen(i); val n = Pages.of(View.DAY, d); DayPage(d, b, scrolls.getOrPut(n) { ScrollState(0) }, pen, interactive, left, right) { show(View.DAY, d) } }
                                            else MonthPage(month(i), if (spread) chosen(i) else null, b)
                                        View.YEAR -> { val y = Pages.first(v, i).year; if (spread) YearPage(y, if (i % 2 == 0) 1..6 else 7..12, b) else { key += "all"; YearPage(y, 1..12, b) } }
                                    }
                                    }
                                    if (!day) InkLayer(pages.byKey(key), pen, pages, interactive)
                                }
                            }
                        }
                    }
                }
                if (rail) Rail(
                    view, pen, pages, arrows = !spread || pen.on, today = !spread, back = target > 0, modifier = Modifier.width(SIDE).fillMaxHeight(),
                    onSearch = { search = true }, onSettings = onSettings, onView = { show(it, anchor) }, onToday = { show(view, today) }, onTurn = ::go, onNew = ::add,
                ) else Spacer(Modifier.width(12.dp))
            }

            // Bottom bar
            if (rail) Spacer(Modifier.height(9.dp)) else Box(Modifier.fillMaxWidth().height(if (wide) 72.dp else 68.dp), contentAlignment = Alignment.Center) {
                if (pen.on) PenTray(pen, pages)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.clip(CircleShape).background(C.Soft).border(1.dp, C.Line, CircleShape).padding(4.dp)) {
                        View.entries.forEach { v ->
                            val on = v == view
                            Box(
                                Modifier.height(40.dp).clip(CircleShape).background(if (on) C.Card else Color.Transparent).border(1.dp, if (on) C.Line else Color.Transparent, CircleShape)
                                    .clickable { if (!on) show(v, anchor) }.padding(horizontal = if (wide) 20.dp else 14.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(v.label, fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = (17 * F.label.label).sp, color = if (on) C.Print else C.Muted, maxLines = 1) }
                        }
                    }
                    Box(Modifier.size(50.dp).clip(CircleShape).background(C.Print).clickable { add() }, contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, "Pridať udalosť", tint = C.OnPrint, modifier = Modifier.size(26.dp)) }
                }
            }
        }

        if (!events.granted) Row(
            Modifier.align(Alignment.BottomCenter).zIndex(2f).padding(bottom = 80.dp, start = 16.dp, end = 16.dp).shadow(8.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(C.Card)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Povoľ kalendár, aby sa sem zapísali tvoje udalosti.", fontSize = 14.sp, color = C.Ink, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            Chip("Povoliť", true, onClick = onGrant)
        }
        events.message?.let { m ->
            LaunchedEffect(m) { delay(3500); events.message = null }
            Box(Modifier.align(Alignment.BottomCenter).zIndex(3f).padding(bottom = 84.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xF21C1D21)).padding(horizontal = 18.dp, vertical = 12.dp)) { Text(m, color = Color.White, fontSize = 14.sp) }
        }
    }

    event?.let { e -> EventSheet(e, events, onEdit = { event = null; draft = it }, onDismiss = { event = null }) }
    draft?.let { d -> EditSheet(d, events, onDismiss = { draft = null }) }
    note?.let { (k, t) -> NoteSheet(pages, k, t, handOf(prefs.font, prefs.handSize)) { note = null } }
    if (search) SearchSheet(events, today, onPick = { search = false; show(View.DAY, it) }) { search = false }
}

/** One sheet of paper; print is measured in hundredths of its width and ignores the phone's font size. */
@Composable
private fun Sheet(spread: Boolean, right: Boolean, modifier: Modifier, fold: Fold, nav: (@Composable () -> Unit)?, content: @Composable () -> Unit) {
    val shape = leafShape(fold, spread, right)
    val gap = if (spread) fold.gap else 0.dp
    val line = edge(fold)
    // The line lies over the print, so that coloured fields don't cover it.
    BoxWithConstraints(modifier.fillMaxSize().padding(start = if (right) gap else 0.dp, end = if (right) 0.dp else gap).then(if (line == null) Modifier else Modifier.border(line, shape)).clip(shape).background(C.Page)) {
        val u = minOf(maxWidth.value, maxHeight.value * 0.78f) / 100f
        CompositionLocalProvider(LocalU provides u, LocalNav provides nav, LocalDensity provides Density(LocalDensity.current.density, 1f), content = content)
    }
}

/** Edges of the pages lying underneath. */
private fun Modifier.stack(spread: Boolean, fold: Fold) = if (fold.floating) this else drawBehind {
    if (spread && fold.split) {
        // Each leaf has its own pile.
        val g = fold.gap.toPx(); val r = CornerRadius(7.dp.toPx()); val w = size.width / 2 - g
        for (i in 3 downTo 1) { val o = i * 2.dp.toPx(); val y = i * 0.7.dp.toPx(); val s = Size(w + o, size.height)
            for (x in listOf(-o, size.width / 2 + g)) { drawRoundRect(C.Page, Offset(x, y), s, r); drawRoundRect(C.Line, Offset(x, y), s, r, style = Stroke(1f)) } }
        return@drawBehind
    }
    for (i in 3 downTo 1) {
        val o = i * 2.dp.toPx(); val r = CornerRadius(7.dp.toPx())
        val x = if (spread) -o else 0f
        val s = Size(size.width + if (spread) 2 * o else o, size.height)
        drawRoundRect(C.Page, Offset(x, i * 0.7.dp.toPx()), s, r); drawRoundRect(C.Line, Offset(x, i * 0.7.dp.toPx()), s, r, style = Stroke(1f))
    }
}

/** Thumb index: all months in one column on the left, the open one in colour. [reach] is how far the page edges stick out. */
@Composable
private fun Tabs(current: Int?, reach: Dp, modifier: Modifier, onPick: (Int) -> Unit) = BoxWithConstraints(modifier) {
    val gap = 14.dp; val big = maxWidth > 36.dp
    val h = (maxHeight - gap * 2) / 12
    val shape = RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp)
    for (m in 1..12) {
        val on = m == current
        val w = maxWidth - reach - if (on) 0.dp else 4.dp
        Box(
            Modifier.offset(x = maxWidth - reach - w, y = gap + h * (m - 1)).size(w, h - 2.dp)
                .clip(shape).background(if (on) C.Red else C.Soft).border(1.dp, if (on) C.Red else C.Line, shape).clickable { onPick(m) }.semantics { contentDescription = MONTHS[m - 1]; selected = on },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                SHORT[m - 1], fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = with(LocalDensity.current) { (if (big) 14.5.dp else 11.dp).toSp() * F.label.label },
                color = if (!on) C.Muted else if (C.p.dark) C.Page else Color.White, maxLines = 1, softWrap = false,
            )
        }
    }
}

/** Width of the columns beside the book. */
private val SIDE = 51.dp

/** Months in circles that keep off the paper. The space between them answers too. */
@Composable
private fun Circles(current: Int?, modifier: Modifier, onPick: (Int) -> Unit) = BoxWithConstraints(modifier.padding(vertical = 4.dp)) {
    val d = minOf(40.dp, maxWidth - 6.dp, maxHeight / 12 - 2.dp)
    val way = (maxHeight - d) / 11
    for (m in 1..12) {
        val on = m == current
        Box(
            Modifier.offset(y = way * (m - 1) - (way - d) / 2).size(maxWidth, way).tap(MONTHS[m - 1]) { onPick(m) }.semantics { contentDescription = MONTHS[m - 1]; selected = on },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(d).clip(CircleShape).background(if (on) C.Red else C.Soft).border(1.dp, if (on) C.Red else C.Line, CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    SHORT[m - 1], fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = with(LocalDensity.current) { (d * 0.35f).toSp() * F.label.label },
                    color = if (!on) C.Muted else if (C.p.dark) C.Page else Color.White, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

private val SHORT = listOf("JAN", "FEB", "MAR", "APR", "MÁJ", "JÚN", "JÚL", "AUG", "SEP", "OKT", "NOV", "DEC")

/** A finger moved to the side takes the leaf and holds it until it is let go. */
private fun Modifier.turns(turner: PageTurner, follow: Boolean, limits: () -> Pair<Int, Int>, go: (Int) -> Unit) = pointerInput(turner, follow) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var holding = false; var turned = false; var grabbed = 0f; var heading = 0f; var far = 0f; var movedAt = 0L
        val t0 = SystemClock.uptimeMillis()
        try {
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                val x = ch.position.x
                val dx = x - down.position.x; val dy = ch.position.y - down.position.y
                if (movedAt == 0L && abs(dx) + abs(dy) > 12.dp.toPx()) movedAt = SystemClock.uptimeMillis()
                if (holding) {
                    // The side the finger moved to last decides; a trembling finger doesn't change it.
                    if ((x - far) * heading > 0) far = x else if (abs(x - far) > 10.dp.toPx()) { heading = -heading; far = x }
                    turner.drag(dx - grabbed)
                } else if (!turned && abs(dx) > 18.dp.toPx() && abs(dx) > abs(dy) * 1.6f && movedAt - t0 < 390) {
                    turned = true
                    val forward = dx < 0
                    turner.land()
                    val s = turner.shown(); val (step, max) = limits()
                    if ((if (forward) s + step <= max else s >= step)) {
                        if (follow && turner.begin(forward)) { holding = true; grabbed = dx; heading = if (forward) -1f else 1f; far = x } else go(if (forward) 1 else -1)
                    }
                }
                if (turned) ch.consume()
                if (!ch.pressed) break
            }
        } finally { if (holding) turner.release(heading < 0) }
    }
}
