package com.foldcalendar.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush as Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.model.View

/** What lies between the two pages. */
val SPINES = listOf("Pôvodný tieň", "Jemný ohyb", "Dva listy", "Krúžková väzba", "Červená niť")

/** Shape of the paper: [style] 0 = pocket calendar with tabs, 1 = floating round controls; [spine] is one of [SPINES]. */
data class Fold(val style: Int, val spine: Int) {
    val floating get() = style == 1
    /** Two separate leaves. */
    val split get() = spine == 2 || spine == 3
    val outer: Dp get() = if (floating) 25.dp else 7.dp
    val inner: Dp get() = when (spine) { 2 -> outer; 3 -> 7.dp; else -> 0.dp }
    /** Half of the space between the leaves. */
    val gap: Dp get() = when (spine) { 2 -> 4.dp; 3 -> 5.dp; else -> 0.dp }
    /** Room the print keeps from the fold. */
    val room: Dp get() = when (spine) { 2 -> 0.dp; 3 -> 6.dp; else -> 9.dp }
    /** The first look needs no cutting of the turning leaf. */
    val plain get() = !floating && !split

    /** Outline of the leaf that hangs on the spine at [x]. */
    fun DrawScope.leaf(x: Float, w: Float, spread: Boolean): Path {
        val o = CornerRadius(outer.toPx()); val i = if (spread) CornerRadius(inner.toPx()) else o
        val a = x + if (spread) gap.toPx() else 0f
        return Path().apply { addRoundRect(RoundRect(a, 0f, x + w, size.height, i, o, o, i)) }
    }
}

fun foldOf(p: Prefs): Fold = if (p.style == 1) Fold(1, p.spine2.coerceIn(SPINES.indices)) else Fold(0, p.spine1.coerceIn(SPINES.indices))

fun DrawScope.drawSpine(kind: Int, x: Float, strength: Float = 1f) {
    val a = strength.coerceIn(0f, 1f)
    if (a == 0f) return
    fun shade(half: Dp, vararg stops: Pair<Float, Color>) {
        val w = half.toPx()
        drawRect(Paint.horizontalGradient(*stops, startX = x - w, endX = x + w), Offset(x - w, 0f), Size(2 * w, size.height), alpha = a)
    }
    fun black(k: Float) = Color.Black.copy(alpha = k)
    when (kind) {
        0 -> shade(15.dp, 0f to Color.Transparent, 0.25f to Color(0x1A000000), 0.5f to Color(0x40000000), 0.75f to Color(0x1A000000), 1f to Color.Transparent)
        1 -> {
            shade(42.dp, 0f to Color.Transparent, 0.25f to black(0.035f), 0.5f to black(0.15f), 0.75f to black(0.035f), 1f to Color.Transparent)
            drawLine(C.Muted.copy(alpha = 0.5f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx(), alpha = a)
        }
        3 -> {
            val n = (size.height / 80.dp.toPx()).toInt().coerceAtLeast(2)
            val w = 36.dp.toPx(); val h = 7.dp.toPx()
            for (i in 0 until n) {
                val y = size.height * (i + 0.5f) / n
                for (s in listOf(-1, 1)) drawCircle(C.Muted.copy(alpha = 0.4f), 4.7.dp.toPx(), Offset(x + s * 15.5.dp.toPx(), y), alpha = a)
                drawRoundRect(C.Card, Offset(x - w / 2, y - h / 2), Size(w, h), CornerRadius(h / 2), alpha = a)
                drawRoundRect(C.Muted, Offset(x - w / 2, y - h / 2), Size(w, h), CornerRadius(h / 2), Stroke(1.2.dp.toPx()), alpha = a)
            }
        }
        4 -> {
            shade(11.dp, 0f to Color.Transparent, 0.5f to black(0.14f), 1f to Color.Transparent)
            // Whole stitches only, the same space above and below.
            val s = 20.dp.toPx(); val g = 12.dp.toPx(); val n = ((size.height - 24.dp.toPx() + g) / (s + g)).toInt().coerceAtLeast(1)
            var y = (size.height - n * s - (n - 1) * g) / 2
            repeat(n) { drawLine(C.Red, Offset(x, y), Offset(x, y + s), 2.3.dp.toPx(), alpha = a); y += s + g }
        }
    }
}

/** Arrows and "Dnes" printed in the head of a right page, when the page has to carry them. */
val LocalNav = compositionLocalOf<(@Composable () -> Unit)?> { null }
val NAV_WIDTH = 122.dp

@Composable
fun NavPill(back: Boolean, onToday: () -> Unit, onTurn: (Int) -> Unit) = Row(
    Modifier.width(NAV_WIDTH).height(36.dp).clip(CircleShape).background(C.Card).border(1.dp, C.Line, CircleShape), verticalAlignment = Alignment.CenterVertically,
) {
    @Composable fun arrow(icon: ImageVector, label: String, on: Boolean, d: Int) =
        Box(Modifier.size(38.dp, 36.dp).clickable(enabled = on) { onTurn(d) }, contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(22.dp), if (on) C.Ink else C.Line) }
    arrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Predošlá strana", back, -1)
    Box(Modifier.weight(1f).height(36.dp).clickable(onClick = onToday), contentAlignment = Alignment.Center) { Small("Dnes", 16.dp, C.Red, FontWeight.Bold) }
    arrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Ďalšia strana", true, 1)
}

/** A label on a control of fixed size; it doesn't grow with the phone's font size. */
@Composable
private fun Small(text: String, size: Dp, color: Color, weight: FontWeight = FontWeight.SemiBold, modifier: Modifier = Modifier) =
    Text(text, modifier, fontFamily = Sans, fontWeight = weight, fontSize = with(LocalDensity.current) { size.toSp() * F.label.label }, color = color, maxLines = 1, softWrap = false)

/** Text running from top to bottom; it takes its room turned as well. */
private fun Modifier.sideways() = layout { m, _ ->
    val p = m.measure(Constraints())
    layout(p.height, p.width) { p.place((p.height - p.width) / 2, (p.width - p.height) / 2) }
}.rotate(90f)

/** All controls in one column beside the book. With [arrows] the pages can be turned here too. */
@Composable
fun Rail(
    view: View, pen: Pen, pages: PageStore, arrows: Boolean, today: Boolean, back: Boolean, modifier: Modifier,
    onSearch: () -> Unit, onSettings: () -> Unit, onView: (View) -> Unit, onToday: () -> Unit, onTurn: (Int) -> Unit, onNew: () -> Unit,
) = BoxWithConstraints(modifier.padding(vertical = 4.dp)) {
    val count = 3 + (if (arrows) 2 else 0) + (if (today) 1 else 0)
    // What the round buttons leave is shared by the four views.
    val part = ((maxHeight - 47.dp * count - 42.dp - 24.dp) / 4).coerceIn(50.dp, 81.dp)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        RoundButton(Icons.Default.Search, "Hľadať", onClick = onSearch)
        RoundButton(Icons.Default.Brush, "Písať perom", selected = pen.on) { if (pen.on) pen.close() else pen.on = true }
        RoundButton(Icons.Default.Settings, "Nastavenia", onClick = onSettings)
        if (arrows) {
            RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Predošlá strana", enabled = back) { onTurn(-1) }
            RoundButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Ďalšia strana") { onTurn(1) }
        }
        if (today) Box(Modifier.size(40.dp).clip(CircleShape).background(C.Card.copy(alpha = 0.86f)).border(1.dp, C.Line, CircleShape).clickable(onClick = onToday), contentAlignment = Alignment.Center) { Small("Dnes", 14.dp, C.Red, FontWeight.Bold) }
        if (pen.on) Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) { Column(Modifier.verticalScroll(rememberScrollState())) { PenTray(pen, pages, tall = true) } }
        else {
            Spacer(Modifier.weight(1f))
            Column(Modifier.width(40.dp).clip(CircleShape).background(C.Soft).border(1.dp, C.Line, CircleShape).padding(3.dp)) {
                View.entries.forEach { v ->
                    val on = v == view
                    Box(
                        Modifier.fillMaxWidth().height(part).clip(CircleShape).background(if (on) C.Card else Color.Transparent).border(1.dp, if (on) C.Line else Color.Transparent, CircleShape).clickable { if (!on) onView(v) },
                        contentAlignment = Alignment.Center,
                    ) { Small(v.label, 16.5.dp, if (on) C.Print else C.Muted, modifier = Modifier.sideways()) }
                }
            }
            Box(Modifier.size(42.dp).clip(CircleShape).background(C.Print).clickable(onClick = onNew), contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, "Pridať udalosť", Modifier.size(24.dp), C.OnPrint) }
        }
    }
}

/** Border of leaves that float on the desk; on black paper nothing else would show them. */
@Composable
fun edge(f: Fold) = if (f.plain) null else BorderStroke(1.dp, C.Line)

@Composable
fun leafShape(f: Fold, spread: Boolean, right: Boolean): RoundedCornerShape = when {
    !spread -> RoundedCornerShape(f.outer)
    right -> RoundedCornerShape(topStart = f.inner, bottomStart = f.inner, topEnd = f.outer, bottomEnd = f.outer)
    else -> RoundedCornerShape(topStart = f.outer, bottomStart = f.outer, topEnd = f.inner, bottomEnd = f.inner)
}
