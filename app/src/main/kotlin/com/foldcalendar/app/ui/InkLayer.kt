package com.foldcalendar.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.foldcalendar.app.data.PageData
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Stroke
import kotlin.math.hypot
import androidx.compose.ui.graphics.drawscope.Stroke as Line

enum class Nib { PEN, MARKER, ERASER }

val PEN_COLORS = listOf(0xFF1C1D21, 0xFF2F5BEA, 0xFFD9483B, 0xFF2E9B5F, 0xFFF2A230).map { it.toInt() }

/** The pen in hand and the page it wrote on last (for undo). */
class Pen {
    var on by mutableStateOf(false)
    var nib by mutableStateOf(Nib.PEN)
    var color by mutableIntStateOf(PEN_COLORS[1])
    private val history = ArrayDeque<Pair<PageData, List<Stroke>>>()
    var undos by mutableIntStateOf(0); private set
    fun remember(p: PageData) { history.addLast(p to p.strokes); if (history.size > 60) history.removeFirst(); undos = history.size }
    fun forget() { history.removeLastOrNull(); undos = history.size }
    fun undo(store: PageStore) { val (p, s) = history.removeLastOrNull() ?: return; store.setStrokes(p, s); undos = history.size }
    fun close() { on = false; history.clear(); undos = 0 }
}

private fun DrawScope.draw(s: Stroke, tall: Float) {
    val n = s.points.size / 2
    if (n == 0) return
    fun at(i: Int) = Offset(s.points[2 * i] * size.width, s.points[2 * i + 1] * tall)
    // Black ink on night paper would disappear.
    val c = Color(s.color).let { if (C.p.dark && s.color == PEN_COLORS[0]) C.Ink else it }.copy(alpha = if (s.marker) 0.32f else 1f)
    val w = s.width * size.width
    if (n == 1) { drawCircle(c, w / 2, at(0)); return }
    val p = Path().apply {
        moveTo(at(0).x, at(0).y)
        for (i in 1 until n - 1) { val a = at(i); val m = (a + at(i + 1)) / 2f; quadraticTo(a.x, a.y, m.x, m.y) }
        lineTo(at(n - 1).x, at(n - 1).y)
    }
    drawPath(p, c, style = Line(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Drawings of one page; takes the finger only while the pen is in hand. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun InkLayer(data: PageData, pen: Pen, store: PageStore, active: Boolean, place: Modifier = Modifier.fillMaxSize()) {
    // Print on a day page is laid out from the top in units of its width, so ink follows it on both displays;
    // the page grows when a drawing reaches lower than the display. Tables fill the page, their ink stretches along.
    val day = data.key.startsWith("D")
    fun tall(w: Float, h: Float) = if (day) w else h
    var live by remember(data) { mutableStateOf<Stroke?>(null) }
    val m = if (!active || !pen.on) Modifier else Modifier.pointerInput(data) {
        awaitEachGesture {
            val down = awaitFirstDown(); down.consume()
            val nib = pen.nib
            pen.remember(data)
            val pts = ArrayList<Float>()
            val t = tall(size.width.toFloat(), size.height.toFloat())
            fun add(o: Offset) { pts += (o.x / size.width).coerceIn(0f, 1f); pts += o.y.coerceIn(0f, size.height.toFloat()) / t }
            fun rub(o: Offset) {
                val r = 14.dp.toPx(); val y = tall(size.width.toFloat(), size.height.toFloat())
                val keep = data.strokes.filterNot { s -> (0 until s.points.size / 2).any { hypot(s.points[2 * it] * size.width - o.x, s.points[2 * it + 1] * y - o.y) < r } }
                if (keep.size != data.strokes.size) store.setStrokes(data, keep)
            }
            fun now() = Stroke(pen.color, if (nib == Nib.MARKER) 0.035f else 0.0065f, nib == Nib.MARKER, pts.toFloatArray())
            add(down.position); if (nib == Nib.ERASER) rub(down.position) else live = now()
            while (true) {
                val ev = awaitPointerEvent()
                // A second finger moves the page; what the first one began doesn't count.
                if (ev.changes.count { it.pressed } >= 2) {
                    live = null
                    if (nib != Nib.ERASER) pen.forget()
                    do { val rest = awaitPointerEvent() } while (rest.changes.any { it.pressed })
                    return@awaitEachGesture
                }
                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (nib == Nib.ERASER) rub(c.position) else {
                    c.historical.forEach { add(it.position) }; add(c.position); live = now()
                }
                c.consume()
                if (!c.pressed) break
            }
            if (nib != Nib.ERASER) store.setStrokes(data, data.strokes + now())
            live = null
        }
    }
    if (data.strokes.isNotEmpty() || (active && pen.on)) Canvas(place.then(m).clipToBounds()) {
        val t = tall(size.width, size.height)
        data.strokes.forEach { draw(it, t) }
        live?.let { draw(it, t) }
    }
}

@Composable
fun PenTray(pen: Pen, store: PageStore, modifier: Modifier = Modifier, tall: Boolean = false) {
    val m = modifier.shadow(if (tall) 0.dp else 8.dp, CircleShape).clip(CircleShape).background(C.Card)
    if (tall) Column(m.border(1.dp, C.Line, CircleShape).padding(horizontal = 2.5.dp, vertical = 5.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) { PenTools(pen, store) }
    else Row(m.padding(horizontal = 8.dp, vertical = 6.dp), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) { PenTools(pen, store) }
}

@Composable
private fun PenTools(pen: Pen, store: PageStore) {
    RoundButton(Icons.Default.Edit, "Pero", 35, pen.nib == Nib.PEN) { pen.nib = Nib.PEN }
    RoundButton(Icons.Default.BorderColor, "Zvýrazňovač", 35, pen.nib == Nib.MARKER) { pen.nib = Nib.MARKER }
    RoundButton(Icons.Default.AutoFixNormal, "Guma", 35, pen.nib == Nib.ERASER) { pen.nib = Nib.ERASER }
    PEN_COLORS.forEachIndexed { i, c ->
        val on = pen.color == c && pen.nib != Nib.ERASER
        Box(
            Modifier.size(26.dp).clip(CircleShape).border(if (on) 2.5.dp else 0.dp, if (on) C.Ink else Color.Transparent, CircleShape).padding(5.dp).clip(CircleShape).background(Color(c))
                .clickable { pen.color = c; if (pen.nib == Nib.ERASER) pen.nib = Nib.PEN }.semantics { contentDescription = listOf("Čierna", "Modrá", "Červená", "Zelená", "Oranžová")[i] }
        )
    }
    RoundButton(Icons.AutoMirrored.Filled.Undo, "Späť", 35, enabled = pen.undos > 0) { pen.undo(store) }
    RoundButton(Icons.Default.Check, "Hotovo", 35, true) { pen.close() }
}
