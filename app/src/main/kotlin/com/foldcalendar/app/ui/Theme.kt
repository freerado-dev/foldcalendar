package com.foldcalendar.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.foldcalendar.app.R

/** Paper with the two printing inks that go with it. */
class Paper(
    val name: String, val desk: Color, val page: Color, val ink: Color, val print: Color, val red: Color,
    val muted: Color, val line: Color, val soft: Color, val card: Color, val hand: Color, val dark: Boolean = false,
)

val PAPERS = listOf(
    Paper("Krémový", Color(0xFFE9E6DF), Color(0xFFFBF8F1), Color(0xFF1C1D21), Color(0xFF2B4478), Color(0xFFC63C30), Color(0xFF706C64), Color(0xFFD5D0C5), Color(0xFFF1EDE2), Color.White, Color(0xFF1D3C8F)),
    Paper("Ľadový", Color(0xFFDBDFE6), Color(0xFFF7F9FC), Color(0xFF2E3138), Color(0xFF50678F), Color(0xFFC2453B), Color(0xFF686B71), Color(0xFFCFD4DA), Color(0xFFEAEFF4), Color.White, Color(0xFF28478F)),
    Paper("Biely", Color(0xFFE4E4E4), Color(0xFFFFFFFF), Color(0xFF18191C), Color(0xFF1F3A6B), Color(0xFFD02F25), Color(0xFF6B6B6B), Color(0xFFD4D4D4), Color(0xFFF2F2F2), Color.White, Color(0xFF1D3C8F)),
    Paper("Nočný", Color(0xFF121317), Color(0xFF1D1F25), Color(0xFFECEAE4), Color(0xFF9DB4E6), Color(0xFFF08A7F), Color(0xFFA19E97), Color(0xFF3B3E46), Color(0xFF272A32), Color(0xFF2A2C33), Color(0xFFC9D8FF), dark = true),
)

/** Colours of the paper in use. */
object C {
    var p by mutableStateOf(PAPERS[0])
    val Desk get() = p.desk
    val Page get() = p.page
    val Ink get() = p.ink
    val Print get() = p.print
    val Red get() = p.red
    val Muted get() = p.muted
    val Line get() = p.line
    val Soft get() = p.soft
    val Card get() = p.card
    val Hand get() = p.hand
    val OnPrint get() = if (p.dark) Color(0xFF16203A) else Color.White

    /** A calendar's colour turned into an ink that can be read on this paper. */
    fun ink(argb: Int): Color {
        var c = Color(argb)
        repeat(12) {
            val l = c.luminance()
            if (p.dark && l < 0.45f) c = lerp(c, Color.White, 0.18f) else if (!p.dark && l > 0.13f) c = lerp(c, Color.Black, 0.14f) else return c
        }
        return c
    }
}

val Serif = FontFamily(Font(R.font.serif_regular, FontWeight.Normal), Font(R.font.serif_semibold, FontWeight.SemiBold))
val Sans = FontFamily(Font(R.font.print_medium, FontWeight.Medium), Font(R.font.print_semibold, FontWeight.SemiBold), Font(R.font.print_bold, FontWeight.Bold))

/** Handwriting; [scale] evens out the different sizes of letters. */
class HandFont(val id: String, val name: String, val family: FontFamily, val scale: Float)

val HANDS = listOf(
    HandFont("caveat", "Caveat", FontFamily(Font(R.font.hand_caveat)), 1.18f),
    HandFont("patrick", "Patrick Hand", FontFamily(Font(R.font.hand_patrick)), 1.02f),
    HandFont("kalam", "Kalam", FontFamily(Font(R.font.hand_kalam)), 0.92f),
    HandFont("playwrite", "Playwrite SK", FontFamily(Font(R.font.hand_playwrite)), 0.76f),
    HandFont("indie", "Indie Flower", FontFamily(Font(R.font.hand_indie)), 0.96f),
    HandFont("marck", "Marck Script", FontFamily(Font(R.font.hand_marck)), 1.05f),
)

val COVER_COLORS = listOf(0xFF5A1E28, 0xFF1B1C1F, 0xFF1E2B45, 0xFF22392E, 0xFF7A4A2B, 0xFFCDBB9C, 0xFF1F5C63, 0xFF43284F, 0xFFD9A0A8, 0xFFEDEBE6).map { it.toInt() }
val BAND_COLORS = listOf(0xFFF2C230, 0xFFE0483E, 0xFF2F5BEA, 0xFF2E9B5F, 0xFFF4F1EA, 0xFF1C1D21).map { it.toInt() }

@Composable
fun FoldCalendarTheme(content: @Composable () -> Unit) {
    val base = if (C.p.dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = C.Print, onPrimary = C.OnPrint, background = C.Desk, surface = C.Page, surfaceContainer = C.Card, surfaceContainerHigh = C.Card, surfaceContainerLow = C.Page,
            surfaceContainerHighest = C.Soft, onSurface = C.Ink, onBackground = C.Ink, surfaceVariant = C.Soft, onSurfaceVariant = C.Muted, outline = C.Line,
        ),
        content = content,
    )
}
