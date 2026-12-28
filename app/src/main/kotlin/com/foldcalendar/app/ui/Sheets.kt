package com.foldcalendar.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.data.CalendarStore
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.model.CITIES
import com.foldcalendar.app.model.Draft
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.Repeat
import com.foldcalendar.app.model.View
import com.foldcalendar.app.model.WEEKDAYS_SHORT
import com.foldcalendar.app.model.clock
import com.foldcalendar.app.model.long
import com.foldcalendar.app.model.weekday
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun Chip(text: String, selected: Boolean = false, modifier: Modifier = Modifier, dot: Color? = null, onClick: () -> Unit) = Row(
    modifier.clip(CircleShape).background(if (selected) C.Print else C.Soft).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
) {
    if (dot != null) { Box(Modifier.size(10.dp).clip(CircleShape).background(dot).border(1.dp, C.Muted.copy(alpha = 0.5f), CircleShape)); Spacer(Modifier.width(7.dp)) }
    Text(text, fontSize = 14.sp, color = if (selected) C.OnPrint else C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Bottom(onDismiss: () -> Unit, head: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = ModalBottomSheet(
    onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = C.Page, contentColor = C.Ink,
) {
    Column(Modifier.fillMaxWidth().imePadding()) {
        // The buttons stay in reach above the keyboard.
        if (head != null) Box(Modifier.padding(horizontal = 22.dp).padding(bottom = 10.dp)) { head() }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 22.dp).padding(bottom = 20.dp), content = content)
    }
}

@Composable
private fun Title(t: String) = Text(t, fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 25.sp, color = C.Ink)

@Composable
private fun Section(t: String) = Text(t.uppercase(), Modifier.padding(top = 18.dp, bottom = 8.dp), fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.2.sp, color = C.Muted)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
private fun Field(value: String, hint: String, modifier: Modifier = Modifier, single: Boolean = true, size: Int = 17, onChange: (String) -> Unit) = Box(
    modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Soft).border(1.dp, C.Line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
) {
    if (value.isEmpty()) Text(hint, color = C.Muted, fontSize = size.sp)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth(), singleLine = single, textStyle = TextStyle(fontSize = size.sp, color = C.Ink), cursorBrush = SolidColor(C.Print),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

@Composable
private fun Toggle(text: String, on: Boolean, onChange: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(text, Modifier.weight(1f), fontSize = 16.sp, color = C.Ink); Switch(on, onChange)
}

private fun span(e: Ev): String = when {
    e.allDay && e.firstDay == e.lastDay -> "${e.firstDay.weekday()} ${e.firstDay.long()}, celý deň"
    e.allDay -> "${e.firstDay.long()} – ${e.lastDay.long()}"
    e.firstDay == e.stop.toLocalDate() -> "${e.firstDay.weekday()} ${e.firstDay.long()}, ${e.time} – ${clock(e.stop)}"
    else -> "${e.firstDay.long()} ${e.time} – ${e.stop.toLocalDate().long()} ${clock(e.stop)}"
}

@Composable
fun EventSheet(e: Ev, store: CalendarStore, onEdit: (Draft) -> Unit, onDismiss: () -> Unit) {
    val cal = store.calendars.firstOrNull { it.id == e.calendar }
    var ask by remember { mutableStateOf(false) }
    var reminder by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(e) { reminder = store.reminderOf(e) }
    Bottom(onDismiss) {
        Title(e.name)
        Text(span(e), Modifier.padding(top = 6.dp), fontSize = 16.sp, color = C.Ink)
        if (e.repeats) Text("Opakuje sa", Modifier.padding(top = 2.dp), fontSize = 14.sp, color = C.Muted)
        reminder?.let { Text("Pripomienka: ${label(it, e.allDay)}", Modifier.padding(top = 2.dp), fontSize = 14.sp, color = C.Muted) }
        if (e.place.isNotBlank()) { Section("Miesto"); Text(e.place, fontSize = 16.sp, color = C.Ink) }
        if (e.note.isNotBlank()) {
            Section("Poznámka")
            // Google stores descriptions as simple HTML.
            val plain = remember(e) { if (Regex("<[a-z/][^>]*>", RegexOption.IGNORE_CASE).containsMatchIn(e.note)) android.text.Html.fromHtml(e.note.replace("\n", "<br>"), 0).toString().trim() else e.note }
            Text(plain, fontSize = 16.sp, color = C.Ink)
        }
        if (cal != null) Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(11.dp).clip(CircleShape).background(Color(cal.color))); Spacer(Modifier.width(8.dp)); Text(cal.name, fontSize = 14.sp, color = C.Muted)
        }
        if (cal?.writable == true) Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("Upraviť", true) {
                val last = if (e.allDay) e.lastDay.atStartOfDay() else e.stop
                onEdit(Draft(e, e.title, e.place, e.note, e.allDay, e.start, last, e.calendar, Repeat.NONE, reminder))
            }
            Chip("Vymazať") { ask = true }
        }
    }
    if (ask) AlertDialog(
        onDismissRequest = { ask = false }, containerColor = C.Card,
        title = { Text("Vymazať udalosť?", fontFamily = Serif, fontWeight = FontWeight.SemiBold, color = C.Ink) },
        text = { Text(if (e.repeats) "„${e.name}“ sa opakuje. Vymazať len tento deň, alebo celú sériu?" else "„${e.name}“ zmizne aj z kalendára v telefóne a z účtu.", color = C.Ink) },
        confirmButton = {
            Row {
                if (e.repeats) TextButton({ store.delete(e, true); onDismiss() }) { Text("Len tento") }
                TextButton({ store.delete(e, false); onDismiss() }) { Text(if (e.repeats) "Celú sériu" else "Vymazať", color = C.Red) }
            }
        },
        dismissButton = { TextButton({ ask = false }) { Text("Zrušiť") } },
    )
}

private val TIMED = listOf(null, 0, 10, 30, 60, 1440)
// Whole days start at midnight; these fall on nine in the morning.
private val WHOLE = listOf(null, 900, 9540)

private fun label(m: Int?, allDay: Boolean): String = when {
    m == null -> "Bez pripomienky"
    allDay && m == 900 -> "Deň vopred o 9:00"
    allDay && m == 9540 -> "Týždeň vopred o 9:00"
    m == 0 -> "V čase udalosti"
    m % 10080 == 0 -> "${m / 10080} týž. vopred"
    m % 1440 == 0 -> if (m == 1440) "Deň vopred" else "${m / 1440} dni vopred"
    m % 60 == 0 -> "${m / 60} h vopred"
    else -> "$m min vopred"
}

private fun pickDate(ctx: Context, d: LocalDate, onPick: (LocalDate) -> Unit) =
    DatePickerDialog(ctx, { _, y, m, day -> onPick(LocalDate.of(y, m + 1, day)) }, d.year, d.monthValue - 1, d.dayOfMonth).apply { datePicker.firstDayOfWeek = java.util.Calendar.MONDAY }.show()

private fun pickTime(ctx: Context, t: LocalTime, onPick: (LocalTime) -> Unit) = TimePickerDialog(ctx, { _, h, m -> onPick(LocalTime.of(h, m)) }, t.hour, t.minute, true).show()

@Composable
fun EditSheet(start: Draft, store: CalendarStore, onDismiss: () -> Unit) {
    var d by remember { mutableStateOf(start) }
    val ctx = LocalContext.current
    val old = start.source
    val focus = remember { FocusRequester() }
    var title by remember { mutableStateOf(TextFieldValue(start.title, TextRange(start.title.length))) }
    LaunchedEffect(Unit) { if (old == null) { delay(350); runCatching { focus.requestFocus() } } }
    /** Moving the start keeps the length. */
    fun from(t: LocalDateTime) { d = d.copy(from = t, to = t.plus(Duration.between(d.from, d.to))) }
    fun day(t: LocalDateTime) = "${WEEKDAYS_SHORT[t.dayOfWeek.value - 1]} ${t.dayOfMonth}. ${t.monthValue}. ${t.year}"
    val ready = title.text.isNotBlank()
    Bottom(onDismiss, head = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Title(if (old == null) "Nová udalosť" else "Upraviť udalosť") }
            Chip("Uložiť", ready) { if (ready) { store.save(d.copy(title = title.text), d.reminder != start.reminder); onDismiss() } }
        }
    }) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Soft).border(1.dp, C.Line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (title.text.isEmpty()) Text("Čo máš v pláne?", color = C.Muted, fontSize = 20.sp)
            BasicTextField(
                title, { title = it }, Modifier.fillMaxWidth().focusRequester(focus), textStyle = TextStyle(fontSize = 20.sp, color = C.Ink), cursorBrush = SolidColor(C.Print), maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        Section("Kedy")
        if (old?.repeats == true) Text("Zmena platí pre celú sériu.", Modifier.padding(bottom = 6.dp), fontSize = 14.sp, color = C.Muted)
        else Toggle("Celý deň", d.allDay) { on ->
            d = if (on) d.copy(allDay = true, reminder = if (d.reminder == null) null else 900)
            else { val t = d.from.toLocalDate().atTime(9, 0); d.copy(allDay = false, from = t, to = d.to.toLocalDate().atTime(10, 0), reminder = if (d.reminder == null) null else 30) }
        }
        Chips {
            // A rule such as "every Monday" would not follow a new date, so series keep theirs.
            if (old?.repeats != true) Chip(day(d.from)) { pickDate(ctx, d.from.toLocalDate()) { from(it.atTime(d.from.toLocalTime())) } }
            if (!d.allDay) {
                Chip(clock(d.from)) { pickTime(ctx, d.from.toLocalTime()) { from(d.from.toLocalDate().atTime(it)) } }
                Text("–", Modifier.padding(top = 8.dp), color = C.Muted)
                Chip(clock(d.to)) { pickTime(ctx, d.to.toLocalTime()) { t -> val e = d.to.toLocalDate().atTime(t); d = d.copy(to = if (e < d.from) d.from.toLocalDate().atTime(t).let { x -> if (x < d.from) x.plusDays(1) else x } else e) } }
            } else if (old?.repeats != true) Text("–", Modifier.padding(top = 8.dp), color = C.Muted)
            if (old?.repeats != true) Chip(day(d.to)) { pickDate(ctx, d.to.toLocalDate()) { x -> val e = x.atTime(d.to.toLocalTime()); d = d.copy(to = maxOf(e, d.from)) } }
        }
        Section("Pripomenúť")
        val options = if (d.allDay) WHOLE else TIMED
        Chips { (if (d.reminder in options) options else options + d.reminder).forEach { m -> Chip(label(m, d.allDay), d.reminder == m) { d = d.copy(reminder = m) } } }
        if (old == null) {
            Section("Opakovanie")
            Chips { Repeat.entries.forEach { r -> Chip(r.label, d.repeat == r) { d = d.copy(repeat = r) } } }
            val w = store.calendars.filter { it.writable }
            if (w.size > 1) { Section("Kalendár"); Chips { w.forEach { c -> Chip(c.name, d.calendar == c.id, dot = Color(c.color)) { d = d.copy(calendar = c.id) } } } }
        }
        Section("Miesto a poznámka")
        Field(d.place, "Miesto") { d = d.copy(place = it) }
        Spacer(Modifier.height(8.dp))
        Field(d.note, "Poznámka", Modifier.heightIn(min = 92.dp), single = false) { d = d.copy(note = it) }
    }
}

/** Writing on a page: the same ruled paper and handwriting, above the keyboard. */
@Composable
fun NoteSheet(store: PageStore, key: String, title: String, hand: HandFont, onDismiss: () -> Unit) {
    val page = remember { store.byKey(key) }
    var v by remember { mutableStateOf(TextFieldValue(page.text, TextRange(page.text.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(350); runCatching { focus.requestFocus() } }
    Bottom(onDismiss, head = { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { Title(title) }; Chip("Hotovo", true, onClick = onDismiss) } }) {
        BasicTextField(
            v, { v = it; if (it.text != page.text) store.setText(page, it.text) },
            Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 240.dp).focusRequester(focus),
            textStyle = TextStyle(fontFamily = hand.family, fontSize = (22 * hand.scale).sp, lineHeight = 34.sp, color = C.Hand), cursorBrush = SolidColor(C.Print),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}

private fun fold(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

@Composable
fun SearchSheet(store: CalendarStore, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val found = remember(q, store.days) {
        val w = fold(q.trim())
        if (w.length < 2) emptyList() else store.days.values.asSequence().flatten().distinctBy { it.id to it.begin }
            .filter { w in fold(it.title) || w in fold(it.place) || w in fold(it.note) }.sortedBy { it.begin }.toList()
            // What is still ahead first, then the past from the newest.
            .partition { it.lastDay >= today }.let { (a, z) -> a + z.reversed() }.take(80)
    }
    Bottom(onDismiss) {
        Title("Hľadať")
        Spacer(Modifier.height(12.dp))
        Field(q, "Názov, miesto alebo poznámka") { q = it }
        Text("Prehľadáva rok dozadu a rok dopredu.", Modifier.padding(vertical = 8.dp), fontSize = 13.sp, color = C.Muted)
        if (q.trim().length >= 2 && found.isEmpty()) Text("Nič sa nenašlo.", Modifier.padding(vertical = 12.dp), fontSize = 16.sp, color = C.Ink)
        found.forEach { e ->
            Column(Modifier.fillMaxWidth().clickable { onPick(e.firstDay) }.padding(vertical = 9.dp)) {
                Text(e.name, fontSize = 17.sp, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(span(e), fontSize = 13.sp, color = C.Muted)
            }
            Rule()
        }
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun Dots(colors: List<Int>, on: Int, onPick: (Int) -> Unit) = Chips {
    colors.forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).border(if (c == on) 2.5.dp else 1.dp, if (c == on) C.Print else C.Line, CircleShape).padding(5.dp).clip(CircleShape).background(Color(c)).clickable { onPick(c) }) }
}

@Composable
fun SettingsSheet(p: Prefs, store: CalendarStore, onDismiss: () -> Unit) = Bottom(onDismiss) {
    Title("Nastavenia")
    Section("Papier")
    Chips { PAPERS.forEachIndexed { i, x -> Chip(x.name, p.paper == i, dot = x.page) { p.paper = i } } }
    Toggle("Nočný papier, keď je telefón v tmavom režime", p.autoNight) { p.autoNight = it }
    Section("Rukopis")
    Chips {
        HANDS.forEach { h ->
            Box(Modifier.clip(CircleShape).background(if (p.font == h.id) C.Print else C.Soft).clickable { p.font = h.id }.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text(h.name, fontFamily = h.family, fontSize = (18 * h.scale).sp, color = if (p.font == h.id) C.OnPrint else C.Ink)
            }
        }
    }
    Toggle("Udalosti vo farbe kalendára", p.colored) { p.colored = it }
    Section("Otvoriť na")
    Chips { View.entries.forEach { v -> Chip(v.label, p.opening == v.ordinal) { p.opening = v.ordinal } } }
    Section("Obálka")
    Toggle("Ukázať obálku pri spustení", p.showCover) { p.showCover = it }
    Field(p.owner, "Meno na obálke") { p.owner = it }
    Spacer(Modifier.height(10.dp))
    Dots(COVER_COLORS, p.coverColor) { p.coverColor = it }
    Spacer(Modifier.height(10.dp))
    Dots(BAND_COLORS, p.bandColor) { p.bandColor = it }
    Section("Tlač")
    Toggle("Meniny", p.nameDays) { p.nameDays = it; store.reload() }
    Text("Východ a západ slnka pre", Modifier.padding(vertical = 6.dp), fontSize = 16.sp, color = C.Ink)
    Chips { CITIES.forEachIndexed { i, c -> Chip(c.name, p.city == i) { p.city = i } } }
    if (store.calendars.isNotEmpty()) {
        Section("Zobrazené kalendáre")
        store.calendars.forEach { c -> Toggle(if (c.account.isBlank() || c.account == c.name) c.name else "${c.name}  ·  ${c.account}", c.id !in p.hidden) { on -> p.hidden = if (on) p.hidden - c.id else p.hidden + c.id; store.reload() } }
    }
}
