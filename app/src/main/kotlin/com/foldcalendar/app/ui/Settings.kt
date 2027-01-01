package com.foldcalendar.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.data.CalendarStore
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.model.CITIES
import com.foldcalendar.app.model.View
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate

private enum class Group(val title: String, val about: String, val icon: ImageVector) {
    LOOK("Vzhľad", "Štýl, stred, téma, farby", Icons.Default.Palette),
    TYPE("Písmo", "Nadpisy, popisky, udalosti, poznámky", Icons.Default.TextFields),
    COVER("Obálka a otvorenie", "Názov, meno, koža, prvá strana", Icons.Default.Book),
    PRINT("Čo je vytlačené", "Meniny, sviatky, slnko, hodiny", Icons.Default.Print),
    EVENTS("Udalosti", "Dĺžka, pripomienka, farby", Icons.Default.Event),
    CALENDARS("Kalendáre", "Ktoré sa ukážu a kam sa píše", Icons.Default.CalendarMonth),
    HANDLING("Ovládanie", "Listovanie, chlopne, displej", Icons.Default.TouchApp),
    BACKUP("Záloha a obnovenie", "Poznámky, kresby a nastavenia", Icons.Default.Save),
    ABOUT("O aplikácii", "Verzia, nová verzia, pomoc", Icons.Default.Info),
}

/** Settings: a list of topics; on the open phone the chosen one lies beside it. */
@Composable
fun SettingsScreen(p: Prefs, store: CalendarStore, pages: PageStore, onGrant: () -> Unit, onClose: () -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(-1) }
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Desk).tap {}.windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth >= 600.dp
        BackHandler { if (!wide && chosen >= 0) chosen = -1 else onClose() }
        val list = @Composable { m: Modifier ->
            Column(m) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Title("Nastavenia") }
                    RoundButton(Icons.Default.Close, "Zavrieť nastavenia", onClick = onClose)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
                    // Three blocks: how it looks, what it holds, the rest.
                    listOf(Group.entries.subList(0, 4), Group.entries.subList(4, 6), Group.entries.subList(6, 9)).forEach { part ->
                        Column(Modifier.padding(bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Page).border(1.dp, C.Line, RoundedCornerShape(16.dp))) {
                            part.forEachIndexed { i, g ->
                                if (i > 0) Rule(Modifier.padding(start = 62.dp))
                                val on = wide && g.ordinal == chosen.coerceAtLeast(0)
                                Row(Modifier.fillMaxWidth().background(if (on) C.Print.copy(alpha = 0.12f) else Color.Transparent).clickable { chosen = g.ordinal }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) C.Print else C.Soft), contentAlignment = Alignment.Center) { Icon(g.icon, null, Modifier.size(20.dp), if (on) C.OnPrint else C.Print) }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(g.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(g.about, fontSize = 13.sp, lineHeight = 16.sp, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (!wide) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        val detail = @Composable { g: Group, m: Modifier ->
            key(g) {
                Column(m) {
                    if (!wide) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Späť na nastavenia") { chosen = -1 }; Spacer(Modifier.width(12.dp)); Title(g.title)
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(start = if (wide) 0.dp else 12.dp, end = 12.dp, top = if (wide) 12.dp else 0.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(16.dp)).background(C.Page).border(1.dp, C.Line, RoundedCornerShape(16.dp))
                    ) { Detail(g, p, store, pages, wide, onGrant) }
                }
            }
        }
        if (wide) Row(Modifier.fillMaxSize()) { list(Modifier.width(330.dp).fillMaxHeight()); detail(Group.entries[chosen.coerceAtLeast(0)], Modifier.weight(1f).fillMaxHeight()) }
        else if (chosen < 0) list(Modifier.fillMaxSize()) else detail(Group.entries[chosen], Modifier.fillMaxSize())
    }
}

@Composable
private fun ColumnScope.Detail(g: Group, p: Prefs, store: CalendarStore, pages: PageStore, wide: Boolean, onGrant: () -> Unit) {
    // What is being changed stays in sight while the choices scroll.
    if (g == Group.TYPE || g == Group.LOOK) { Preview(p); Rule() }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp, top = if (wide && g != Group.TYPE && g != Group.LOOK) 14.dp else 0.dp)) {
        if (wide && g != Group.TYPE && g != Group.LOOK) Title(g.title)
        when (g) {
            Group.LOOK -> Look(p)
            Group.TYPE -> Type(p)
            Group.COVER -> Cover(p)
            Group.PRINT -> Printed(p, store)
            Group.EVENTS -> Events(p, store)
            Group.CALENDARS -> Calendars(p, store, onGrant)
            Group.HANDLING -> Handling(p)
            Group.BACKUP -> Backup(p, pages)
            Group.ABOUT -> About()
        }
    }
}

@Composable
private fun Hint(t: String) = Text(t, Modifier.padding(vertical = 4.dp), fontSize = 14.sp, lineHeight = 18.sp, color = C.Muted)

@Composable
private fun <V> Options(items: List<Pair<V, String>>, on: V, onPick: (V) -> Unit) = Chips { items.forEach { (v, t) -> Chip(t, v == on) { onPick(v) } } }

/** A corner of a day page with the present choice of theme and type. */
@Composable
private fun Preview(p: Prefs) {
    val hand = handOf(p.font, p.handSize); val eventHand = handOf(p.eventFont, p.eventSize)
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "24", Modifier.padding(horizontal = 8.dp).circled(true, 0.6f).padding(horizontal = 4.dp), fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = (50 * F.head.head).sp, lineHeight = 56.sp, color = C.Ink,
                style = TextStyle(fontFeatureSettings = FIGURES),
            )
            Spacer(Modifier.width(18.dp))
            Column {
                Text("Štvrtok", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = (22 * F.head.head).sp, color = C.Ink, maxLines = 1)
                Text("DECEMBER 2026", fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = (13 * F.label.label).sp, letterSpacing = 1.sp, color = C.Muted, maxLines = 1)
                Text("Štedrý deň", fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = (15 * F.label.label).sp, color = C.Red, maxLines = 1)
            }
        }
        Rule(Modifier.padding(top = 8.dp), C.Print, 1.5.dp)
        listOf(Triple("18:00", "Večera u rodičov", eventHand), Triple("", "Kúpiť ešte sviečky", hand)).forEach { (t, e, f) ->
            Row(Modifier.fillMaxWidth().height(30.dp).drawBehind { paperRow(size.height, size.height) }, verticalAlignment = Alignment.CenterVertically) {
                if (t.isNotEmpty()) Text(t, Modifier.width(48.dp), fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = (15 * F.label.label).sp, color = C.Muted, maxLines = 1)
                Text(e, fontFamily = f.family, fontSize = (20 * f.scale).sp, color = if (t.isNotEmpty()) C.Ink else C.Hand, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ThemeCard(x: Paper, on: Boolean, onClick: () -> Unit) = Column(Modifier.width(92.dp).tap(x.name, onClick).semantics { contentDescription = "Téma ${x.name}" }, horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
        Modifier.size(92.dp, 104.dp).clip(RoundedCornerShape(12.dp)).background(x.desk).border(if (on) 3.dp else 1.dp, if (on) C.Print else C.Line, RoundedCornerShape(12.dp)).padding(11.dp)
    ) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(x.page).padding(horizontal = 7.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("28", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 28.sp, color = x.ink); Spacer(Modifier.weight(1f)); Box(Modifier.size(7.dp).clip(CircleShape).background(x.red))
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(x.print))
            listOf(0.8f, 0.55f, 0f).forEach { w -> Spacer(Modifier.height(7.dp)); Box(Modifier.fillMaxWidth(w).height(3.dp).background(x.hand)); Spacer(Modifier.height(2.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(x.line)) }
        }
        if (on) Box(Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(C.Print), contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, null, Modifier.size(15.dp), C.OnPrint) }
    }
    Text(x.name, Modifier.padding(top = 4.dp), fontSize = 14.sp, color = if (on) C.Print else C.Ink, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
}

@Composable
private fun Thumb(name: String, about: String?, on: Boolean, width: Dp, draw: DrawScope.() -> Unit, onClick: () -> Unit) =
    Column(Modifier.width(width).tap(name, onClick).semantics { contentDescription = name; selected = on }, horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(12.dp)
        Box(Modifier.fillMaxWidth().height(if (about == null) 76.dp else 98.dp).clip(shape).background(C.Desk)) {
            Canvas(Modifier.fillMaxSize()) { draw() }
            Box(Modifier.fillMaxSize().border(if (on) 3.dp else 1.dp, if (on) C.Print else C.Line, shape))
            if (on) Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(20.dp).clip(CircleShape).background(C.Print), contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, null, Modifier.size(14.dp), C.OnPrint) }
        }
        Text(name, Modifier.padding(top = 4.dp), fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, color = if (on) C.Print else C.Ink, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
        if (about != null) Text(about, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, color = C.Muted)
    }

/** The open calendar in small. */
private fun DrawScope.styleThumb(style: Int) {
    val w = size.width; val h = size.height
    fun page(x: Float, y: Float, pw: Float, ph: Float, r: Float) {
        drawRoundRect(C.Page, Offset(x, y), Size(pw, ph), CornerRadius(r)); drawRoundRect(C.Line, Offset(x, y), Size(pw, ph), CornerRadius(r), style = Stroke(1f))
        drawLine(C.Print, Offset(x + pw * 0.1f, y + ph * 0.17f), Offset(x + pw * 0.9f, y + ph * 0.17f), 1.dp.toPx())
        for (i in 0..5) { val l = y + ph * (0.36f + i * 0.1f); drawLine(C.Line, Offset(x + pw * 0.1f, l), Offset(x + pw * 0.9f, l), 1f) }
    }
    if (style == 0) {
        page(w * 0.14f, h * 0.22f, w * 0.39f, h * 0.54f, 3.dp.toPx()); page(w * 0.53f, h * 0.22f, w * 0.39f, h * 0.54f, 3.dp.toPx())
        for (i in 0..5) drawRect(if (i == 0) C.Red else C.Soft, Offset(w * 0.08f, h * (0.25f + i * 0.08f)), Size(w * 0.06f, h * 0.07f))
        for (i in 0..3) drawCircle(C.Card, h * 0.04f, Offset(w * (0.70f + i * 0.065f), h * 0.125f))
        drawRoundRect(C.Soft, Offset(w * 0.32f, h * 0.82f), Size(w * 0.3f, h * 0.1f), CornerRadius(h * 0.05f)); drawCircle(C.Print, h * 0.055f, Offset(w * 0.68f, h * 0.87f))
    } else {
        page(w * 0.13f, h * 0.1f, w * 0.36f, h * 0.8f, 7.dp.toPx()); page(w * 0.51f, h * 0.1f, w * 0.36f, h * 0.8f, 7.dp.toPx())
        for (i in 0..6) drawCircle(if (i == 0) C.Red else C.Soft, h * 0.042f, Offset(w * 0.07f, h * (0.15f + i * 0.117f)))
        for (i in 0..1) drawCircle(C.Card, h * 0.042f, Offset(w * 0.93f, h * (0.15f + i * 0.117f)))
        drawRoundRect(C.Soft, Offset(w * 0.93f - h * 0.042f, h * 0.38f), Size(h * 0.084f, h * 0.36f), CornerRadius(h * 0.042f)); drawCircle(C.Print, h * 0.048f, Offset(w * 0.93f, h * 0.85f))
    }
}

/** The middle of the book in its real size. */
private fun DrawScope.spineThumb(f: Fold) {
    val x = size.width / 2; val g = f.gap.toPx(); val far = 60.dp.toPx(); val top = 9.dp.toPx(); val r = CornerRadius(f.inner.toPx())
    for (s in listOf(x - g - far, x + g)) {
        drawRoundRect(C.Page, Offset(s, top), Size(far, size.height * 2), r)
        if (!f.plain) drawRoundRect(C.Line, Offset(s, top), Size(far, size.height * 2), r, style = Stroke(1.dp.toPx()))
    }
    clipRect(top = top) { drawSpine(f.spine, x) }
}

/** Colour dots; 0 stands for the colour of the theme. */
@Composable
private fun Dots(colors: List<Int>, on: Int, theme: Color? = null, onPick: (Int) -> Unit) = Chips {
    colors.forEach { c ->
        if (c == 0) Chip("Podľa témy", on == 0, dot = theme) { onPick(0) }
        else Box(Modifier.size(38.dp).clip(CircleShape).border(if (c == on) 2.5.dp else 1.dp, if (c == on) C.Print else C.Line, CircleShape).padding(5.dp).clip(CircleShape).background(Color(c)).clickable { onPick(c) })
    }
}

@Composable
private fun Look(p: Prefs) {
    Section("Štýl")
    Chips { listOf("Štýl 1" to "Záložky a lišty", "Štýl 2" to "Kruhy po stranách").forEachIndexed { i, (n, t) -> Thumb(n, t, p.style == i, 132.dp, { styleThumb(i) }) { p.style = i } } }
    Section("Stred medzi stranami")
    val fold = foldOf(p)
    Chips { SPINES.forEachIndexed { i, n -> Thumb(n, null, fold.spine == i, 96.dp, { spineThumb(Fold(p.style, i)) }) { if (p.style == 1) p.spine2 = i else p.spine1 = i } } }
    Hint("Stred vidno na rozloženom telefóne. Každý štýl si pamätá svoj.")
    Section("Kedy ktorá téma")
    Options(listOf(0 to "Podľa telefónu", 1 to "Stále denná", 2 to "Stále nočná"), p.mode) { p.mode = it }
    Section("Denná téma")
    Chips { PAPERS.forEachIndexed { i, x -> if (!x.dark) ThemeCard(x, p.paper == i) { p.paper = i; if (p.mode == 2) p.mode = 1 } } }
    Section("Nočná téma")
    Chips { PAPERS.forEachIndexed { i, x -> if (x.dark) ThemeCard(x, p.nightPaper == i) { p.nightPaper = i } } }
    if (p.mode == 0) Hint("Nočná téma sa zapne, keď je telefón v tmavom režime.") else if (p.mode == 1) Hint("Nočná téma sa teraz nepoužíva.")
    Section("Farba tlače")
    Dots(TINTS, p.tint, C.p.print) { p.tint = it }
    Section("Farba atramentu")
    Dots(TINTS, p.ink, C.p.hand) { p.ink = it }
    Section("Dnešný deň")
    Options(listOf(0 to "Krúžok perom", 1 to "Vyfarbený", 2 to "Podčiarknutý"), p.mark) { p.mark = it }
    Section("Papier na poznámky")
    Options(listOf(0 to "Linky", 1 to "Bodky", 2 to "Štvorčeky", 3 to "Čistý"), p.rule) { p.rule = it }
}

@Composable
private fun FontRow(name: String, sample: String, family: FontFamily, scale: Float, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) C.Print.copy(alpha = 0.12f) else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(sample, fontFamily = family, fontWeight = FontWeight.Medium, fontSize = (22 * scale).sp, lineHeight = 30.sp, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(name, fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 15.sp, color = C.Muted)
        }
        if (on) Icon(Icons.Default.Check, "Vybrané", tint = C.Print)
    }
}

@Composable
private fun Type(p: Prefs) {
    Section("Hotové kombinácie")
    Chips { SETS.forEach { (n, h, l, e, w) -> Chip(n, p.headFont == h && p.labelFont == l && p.eventFont == e && p.font == w) { p.headFont = h; p.labelFont = l; p.eventFont = e; p.font = w } } }
    Section("Vlastný výber")
    var part by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(C.Soft).border(1.dp, C.Line, CircleShape).padding(4.dp)) {
        listOf("Nadpisy", "Celá apka", "Udalosti", "Poznámky").forEachIndexed { i, t ->
            Box(Modifier.weight(1f).height(38.dp).clip(CircleShape).background(if (part == i) C.Card else Color.Transparent).clickable { part = i }, contentAlignment = Alignment.Center) {
                Text(t, fontSize = (16 * F.label.label).sp, fontWeight = FontWeight.SemiBold, color = if (part == i) C.Print else C.Muted, maxLines = 1)
            }
        }
    }
    Hint(listOf("Veľké dátumy, mesiace a nadpisy.", "Popisky, meniny, tlačidlá, formuláre aj nastavenia.", "Udalosti z kalendára vo všetkých pohľadoch.", "Tvoje poznámky a meno na obálke.")[part])
    when (part) {
        0 -> PRINTS.forEach { f -> FontRow(f.name, "Štvrtok 24. december", f.family, f.head, p.headFont == f.id) { p.headFont = f.id } }
        1 -> PRINTS.forEach { f -> FontRow(f.name, "Štefánia · Nová udalosť 18:30", f.family, f.label.coerceAtLeast(0.8f), p.labelFont == f.id) { p.labelFont = f.id } }
        2 -> {
            Section("Veľkosť")
            Options(listOf(0 to "Malé", 1 to "Stredné", 2 to "Veľké"), p.eventSize) { p.eventSize = it }
            Spacer(Modifier.height(10.dp))
            (listOf(handOf("label"), handOf("head")) + HANDS).forEach { h -> FontRow(h.name, "Stretnutie u zubára", h.family, h.scale, p.eventFont == h.id) { p.eventFont = h.id } }
        }
        else -> {
            Section("Veľkosť")
            Options(listOf(0 to "Malé", 1 to "Stredné", 2 to "Veľké"), p.handSize) { p.handSize = it }
            Spacer(Modifier.height(10.dp))
            (HANDS + handOf("label")).forEach { h -> FontRow(h.name, "Kúpiť čerstvý chlieb a kvety", h.family, h.scale, p.font == h.id) { p.font = h.id } }
        }
    }
}

@Composable
private fun Cover(p: Prefs) {
    Section("Otvoriť na")
    Options(View.entries.map { it.ordinal to it.label }, p.opening) { p.opening = it }
    Section("Obálka")
    Toggle("Ukázať obálku pri spustení", p.showCover) { p.showCover = it }
    if (p.showCover) {
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Small copy of the cover.
            Box(Modifier.size(104.dp, 150.dp).clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp, topStart = 3.dp, bottomStart = 3.dp)).background(Color(p.coverColor))) {
                Box(Modifier.padding(start = 83.dp).width(6.dp).fillMaxHeight().background(Color(p.bandColor)))
                Column(Modifier.align(Alignment.BottomStart).padding(bottom = 24.dp).width(94.dp).background(Color(0xFFF7F6F2)).padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text(p.coverTitle.uppercase(), fontSize = 8.sp, lineHeight = 10.sp, color = Color(0xFF6E6A63), maxLines = 1)
                    Text("${LocalDate.now().year}", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 24.sp, color = Color(0xFF151515))
                    Text(p.owner.ifBlank { " " }, fontFamily = handOf(p.font).family, fontSize = 11.sp, lineHeight = 14.sp, color = Color(0xFF2A2A2A), maxLines = 1)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(p.coverTitle, "Názov") { p.coverTitle = it.take(24) }
                Field(p.owner, "Tvoje meno") { p.owner = it.take(40) }
            }
        }
        Section("Koža")
        Dots(COVER_COLORS, p.coverColor) { p.coverColor = it }
        Section("Gumička")
        Dots(BAND_COLORS, p.bandColor) { p.bandColor = it }
    }
}

@Composable
private fun Printed(p: Prefs, store: CalendarStore) {
    Section("Na stranách")
    Toggle("Meniny", p.nameDays) { p.nameDays = it; store.reload() }
    Toggle("Slovenské sviatky", p.holidays) { p.holidays = it; store.reload() }
    Toggle("Číslo týždňa", p.weekNumbers) { p.weekNumbers = it }
    Toggle("Podfarbený víkend v mesiaci", p.weekend) { p.weekend = it }
    Toggle("Východ a západ slnka, mesiac", p.sky) { p.sky = it }
    if (p.sky) { Section("Slnko pre mesto"); Options(CITIES.indices.map { it to CITIES[it].name }, p.city) { p.city = it } }
    Section("Týždeň začína hodinou")
    Options((5..10).map { it to "$it:00" }, p.dayFrom) { p.dayFrom = it }
    Section("a končí o")
    Options((17..24).map { it to if (it == 24) "polnoci" else "$it:00" }, p.dayTo) { p.dayTo = it }
    Hint("Keď máš udalosť skôr alebo neskôr, hodiny sa v tom týždni samy pridajú.")
}

@Composable
private fun Events(p: Prefs, store: CalendarStore) {
    Section("Dĺžka novej udalosti")
    Options(listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 90 to "1,5 h", 120 to "2 h"), p.length) { p.length = it }
    Section("Pripomienka novej udalosti")
    Options(TIMED.map { (it ?: -1) to label(it, false) }, p.reminder) { p.reminder = it }
    Hint("Upozornenie zobrazí Google alebo Samsung kalendár.")
    Section("Na strane")
    Toggle("Vo farbe kalendára (inak čierne)", p.colored) { p.colored = it }
    Toggle("Miesto pri udalosti", p.places) { p.places = it }
    Toggle("Prejdené udalosti vyblednú", p.faded) { p.faded = it }
    Toggle("Skryť sviatky a meniny, ktoré sú už vytlačené", p.noDoubles) { p.noDoubles = it; store.reload() }
}

@Composable
private fun Calendars(p: Prefs, store: CalendarStore, onGrant: () -> Unit) {
    if (!store.granted) { Section("Prístup"); Hint("Apka zatiaľ nesmie čítať kalendár."); Chips { Chip("Povoliť", true, onClick = onGrant) }; return }
    if (store.calendars.isEmpty()) { Hint("V telefóne nie je žiadny kalendár. Prvá udalosť vytvorí vlastný."); return }
    store.calendars.groupBy { it.account }.forEach { (account, list) ->
        Section(account.ifBlank { "V telefóne" })
        list.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(13.dp).clip(CircleShape).background(Color(c.color))); Spacer(Modifier.width(12.dp))
                Toggle(c.name, c.id !in p.hidden) { on -> p.hidden = if (on) p.hidden - c.id else p.hidden + c.id; store.reload() }
            }
        }
    }
    Section("Nové udalosti zapisovať do")
    Chips {
        Chip("Naposledy použitý", p.newCalendar == -1L) { p.newCalendar = -1 }
        store.calendars.filter { it.writable }.forEach { c -> Chip(c.name, p.newCalendar == c.id, dot = Color(c.color)) { p.newCalendar = c.id } }
    }
}

@Composable
private fun Handling(p: Prefs) {
    Section("Listovanie")
    Toggle("Otáčať potiahnutím prsta", p.swipe) { p.swipe = it }
    Toggle("List sa ohýba ako papier", p.curl) { p.curl = it }
    Section("Displej")
    Toggle("Bočné chlopne s mesiacmi", p.tabs) { p.tabs = it }
    Toggle("Nezhasínať displej, keď je kalendár otvorený", p.awake) { p.awake = it }
    Section("Skratky")
    Hint("Podržanie dňa v mesiaci pridá udalosť.\nŤuknutie na hodinu v týždni pridá udalosť na ten čas.\nŤuknutie na „Dnes“ vráti knihu na dnešok.")
}

@Composable
private fun Backup(p: Prefs, pages: PageStore) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var said by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<JSONObject?>(null) }
    var reset by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            said = runCatching {
                val o = JSONObject().put("app", "FoldCalendar").put("version", 1).put("settings", p.export()).put("pages", pages.export())
                withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(o.toString().toByteArray()) } }
                "Záloha je uložená (strán: ${o.getJSONObject("pages").length()})."
            }.getOrDefault("Zálohu sa nepodarilo uložiť.")
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val o = runCatching { withContext(Dispatchers.IO) { JSONObject(ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }.decodeToString()) } }.getOrNull()
            if (o?.optString("app") == "FoldCalendar") found = o else said = "Toto nie je záloha z FoldCalendar."
        }
    }
    Section("Záloha do súboru")
    Hint("Uloží poznámky, kresby (popísané strany: ${pages.count}) a nastavenia. Udalosti v nej nie sú, tie sú v kalendári telefónu a v účte.")
    Spacer(Modifier.height(6.dp))
    Chips {
        Chip("Uložiť zálohu", true) { save.launch("FoldCalendar ${LocalDate.now()}.json") }
        Chip("Obnoviť zo zálohy") { open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
    }
    said?.let { Text(it, Modifier.padding(top = 12.dp), fontSize = 15.sp, color = C.Print, fontWeight = FontWeight.SemiBold) }
    Section("Pôvodné nastavenia")
    Hint("Vráti vzhľad, písmo a voľby na začiatok. Poznámky a udalosti ostanú.")
    Spacer(Modifier.height(6.dp))
    Chips { Chip("Obnoviť pôvodné") { reset = true } }

    found?.let { o ->
        Ask("Obnoviť zálohu?", "Strany zo zálohy (${o.optJSONObject("pages")?.length() ?: 0}) prepíšu rovnaké strany v telefóne. Ostatné zostanú. Nastavenia sa zmenia podľa zálohy.", "Obnoviť", { found = null }) {
            found = null
            scope.launch {
                said = runCatching { val n = o.optJSONObject("pages")?.let { pages.import(it) } ?: 0; o.optJSONObject("settings")?.let { p.import(it) }; "Hotovo, obnovené strany: $n." }.getOrDefault("Zálohu sa nepodarilo prečítať.")
            }
        }
    }
    if (reset) Ask("Vrátiť pôvodné nastavenia?", "Zmení sa téma, písmo, obálka aj ostatné voľby.", "Vrátiť", { reset = false }) { reset = false; p.reset(); said = "Nastavenia sú ako na začiatku." }
}

@Composable
private fun Ask(title: String, text: String, ok: String, onDismiss: () -> Unit, onOk: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss, containerColor = C.Card,
    title = { Text(title, fontFamily = Serif, fontWeight = FontWeight.SemiBold, color = C.Ink) }, text = { Text(text, color = C.Ink) },
    confirmButton = { TextButton(onOk) { Text(ok) } }, dismissButton = { TextButton(onDismiss) { Text("Zrušiť") } },
)

@Composable
private fun About() {
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?" }
    fun web(u: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } }
    Section("FoldCalendar $version")
    Hint("Vreckový kalendár pre Galaxy Z Fold.")
    Spacer(Modifier.height(6.dp))
    Chips {
        Chip("Stiahnuť najnovšiu verziu", true) { web("https://github.com/freerado-dev/foldcalendar/releases/download/latest/FoldCalendar.apk") }
        Chip("Zmeny a kód") { web("https://github.com/freerado-dev/foldcalendar") }
    }
    Section("Kde čo je")
    Hint("Udalosti: v kalendári telefónu a v účte Google alebo Samsung.\nPoznámky a kresby: len v tejto apke, ulož si zálohu.\nUpozornenia: zobrazuje ich Google alebo Samsung kalendár.")
    Section("Písma")
    Hint("Všetky písma sú voľne šíriteľné pod licenciou OFL, texty licencií sú v priečinku licenses v repozitári.")
}
