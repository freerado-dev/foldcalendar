package com.foldcalendar.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.data.CalendarStore
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.Holidays
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Everything a page needs to print itself and to answer taps. */
class Book(
    val prefs: Prefs, val events: CalendarStore, val pages: PageStore,
    val now: LocalDateTime, val hand: HandFont, val eventHand: HandFont,
    val onDay: (LocalDate) -> Unit, val onMonth: (LocalDate) -> Unit,
    val onEvent: (Ev) -> Unit, val onNew: (LocalDateTime, Boolean) -> Unit, val onNote: (String, String) -> Unit,
) {
    val today: LocalDate = now.toLocalDate()
    fun on(d: LocalDate): List<Ev> = events.days[d].orEmpty()
    private val millis = now.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun past(e: Ev) = if (e.allDay) e.lastDay < today else e.end < millis
    fun ink(e: Ev): Color = (if (prefs.colored) C.ink(e.color) else C.Hand).let { if (prefs.faded && past(e)) it.copy(alpha = 0.45f) else it }
    fun holiday(d: LocalDate) = if (prefs.holidays) Holidays.of(d) else null
    fun red(d: LocalDate) = d.dayOfWeek == java.time.DayOfWeek.SUNDAY || holiday(d)?.off == true
}

/** A hundredth of the page width in dp: all print is measured in it, so pages look the same on both displays. */
val LocalU = compositionLocalOf { 4f }

@Composable
fun u(n: Float): Dp = (LocalU.current * n).dp

@Composable
fun T(
    text: String, size: Float, modifier: Modifier = Modifier, color: Color = C.Ink, font: FontFamily? = null, weight: FontWeight = FontWeight.Medium,
    spacing: TextUnit = 0.sp, align: TextAlign? = null, lines: Int = 1, line: Float = 1.2f, ellipsis: Boolean = true,
    /** Labels and headings each have their own type; writing comes in its final size. */
    scale: Float = if (font == null) F.label.label else F.head.head,
) = Text(
    text, modifier, color = color, fontSize = (LocalU.current * size * scale).sp, fontFamily = font ?: Sans, fontWeight = weight, letterSpacing = spacing, textAlign = align,
    maxLines = lines, softWrap = lines > 1, overflow = if (ellipsis) TextOverflow.Ellipsis else TextOverflow.Visible, lineHeight = (LocalU.current * size * line).sp,
    style = TextStyle(fontFeatureSettings = FIGURES, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
)

/** Small spaced capitals used for all labels. */
@Composable
fun Caps(text: String, size: Float = 3.1f, modifier: Modifier = Modifier, color: Color = C.Muted, align: TextAlign? = null) =
    T(text.uppercase(), size, modifier, color, weight = FontWeight.SemiBold, spacing = (LocalU.current * size * 0.09f).sp, align = align)

@Composable
fun HandText(text: String, size: Float, b: Book, modifier: Modifier = Modifier, color: Color = C.Hand, lines: Int = 1, line: Float = 1.15f, ellipsis: Boolean = true, hand: HandFont = b.eventHand) =
    // Slanted letters lean out of their box; a hard space keeps the last one whole.
    T(if (lines == 1) "$text\u00A0" else text, size * hand.scale, modifier, color, hand.family, FontWeight.Normal, lines = lines, line = line / hand.scale, ellipsis = ellipsis, scale = 1f)

@Composable
fun Rule(modifier: Modifier = Modifier, color: Color = C.Line, thick: Dp = 1.dp) = Box(modifier.fillMaxWidth().height(thick).background(color))

/** Today, circled by hand with a red pen. */
fun DrawScope.penCircle(c: Offset, rx: Float, ry: Float, color: Color, width: Float) {
    val p = Path()
    for (i in 0..44) {
        val t = i / 44f
        val a = (-2.3f + t * 2.13f * PI.toFloat())
        val k = 1f + 0.09f * sin(a * 1.5f + 0.6f) + 0.10f * t
        val o = Offset(c.x + cos(a) * rx * k, c.y + sin(a) * ry * k)
        if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y)
    }
    drawPath(p, color, style = Stroke(width, cap = StrokeCap.Round))
}

fun Modifier.circled(on: Boolean, grow: Float = 0.62f): Modifier = if (!on) this else drawBehind {
    // Sized by the figures themselves: a tight oval that never leaves the page.
    val r = maxOf(size.width, size.height * 0.62f) * grow
    markToday(center, r, minOf(r, size.height * 0.47f), 1.7.dp.toPx())
}

fun DrawScope.markToday(c: Offset, rx: Float, ry: Float, width: Float) = when (C.mark) {
    1 -> drawOval(C.Red.copy(alpha = 0.22f), Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2))
    2 -> drawLine(C.Red, Offset(c.x - rx * 0.8f, c.y + ry * 0.88f), Offset(c.x + rx * 0.8f, c.y + ry * 0.82f), width * 2f, StrokeCap.Round)
    else -> penCircle(c, rx, ry, C.Red, width)
}

/** One row of the chosen paper ending at [y]. */
fun DrawScope.paperRow(y: Float, step: Float) {
    if (C.rule == 0 || C.rule == 2) drawLine(C.Line, Offset(0f, y), Offset(size.width, y), 1f)
    val gap = step / 2
    if (C.rule == 1) { var x = gap / 2; while (x < size.width) { drawCircle(C.Muted.copy(alpha = 0.55f), 0.9.dp.toPx(), Offset(x, y)); x += gap } }
    if (C.rule == 2) {
        drawLine(C.Line, Offset(0f, y - gap), Offset(size.width, y - gap), 1f)
        var x = 0f; while (x < size.width) { drawLine(C.Line, Offset(x, y - step), Offset(x, y), 1f); x += gap }
    }
}

/** Ruled lines of a notes area. */
fun Modifier.ruled(step: Dp): Modifier = drawBehind {
    val s = step.toPx()
    var y = s
    while (y <= size.height + 0.5f) { paperRow(y, s); y += s }
}

@Composable
fun Modifier.tap(label: String? = null, onClick: () -> Unit): Modifier = clickable(remember { MutableInteractionSource() }, null, onClickLabel = label, onClick = onClick)

/** Handwritten notes on ruled paper; a tap opens them for writing. */
@Composable
fun Notes(b: Book, key: String, text: String, hint: String, title: String, modifier: Modifier = Modifier, step: Float = 7.4f) {
    val s = u(step)
    Box(modifier.clipToBounds().ruled(s).tap("Upraviť poznámky") { b.onNote(key, title) }) {
        if (text.isBlank()) T(hint, 3.6f, color = C.Muted.copy(alpha = 0.75f), line = step / 3.6f)
        else HandText(text, 5.6f, b, Modifier.padding(bottom = s), lines = Int.MAX_VALUE, line = step / 5.6f, ellipsis = false, hand = b.hand)
    }
}

/** The moon as printed in almanacs: the lit part stays white, the rest is filled. */
@Composable
fun Moon(age: Double, modifier: Modifier) {
    val ink = C.Muted
    Canvas(modifier) {
        val r = size.minDimension / 2 - 1f
        val c = center
        val p = Path()
        // The dark side: one half of the rim and the terminator back.
        val waxing = age < 0.5
        val k = cos(2 * PI * age).toFloat() // 1 new, -1 full
        val side = if (waxing) -1f else 1f
        for (i in 0..24) { val a = -PI.toFloat() / 2 + PI.toFloat() * i / 24; val o = Offset(c.x + side * cos(a) * r, c.y + sin(a) * r); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
        for (i in 24 downTo 0) { val a = -PI.toFloat() / 2 + PI.toFloat() * i / 24; p.lineTo(c.x - side * cos(a) * r * k, c.y + sin(a) * r) }
        p.close()
        drawPath(p, ink)
        drawCircle(ink, r, c, style = Stroke(1.dp.toPx()))
    }
}

