package com.foldcalendar.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.foldcalendar.app.R

/** Paper with the two printing inks that go with it. */
class Paper(
    val name: String, val desk: Color, val page: Color, val ink: Color, val print: Color, val red: Color,
    val muted: Color, val line: Color, val soft: Color, val card: Color, val hand: Color, val dark: Boolean = false,
)

/** The number of a theme is saved in settings: add new ones at the end only. */
val PAPERS = listOf(
    Paper("Krémová", Color(0xFFE9E6DF), Color(0xFFFBF8F1), Color(0xFF1C1D21), Color(0xFF2B4478), Color(0xFFC63C30), Color(0xFF706C64), Color(0xFFD5D0C5), Color(0xFFF1EDE2), Color(0xFFFFFFFF), Color(0xFF1D3C8F)),
    Paper("Ľadová", Color(0xFFDBDFE6), Color(0xFFF7F9FC), Color(0xFF2E3138), Color(0xFF50678F), Color(0xFFC2453B), Color(0xFF686B71), Color(0xFFCFD4DA), Color(0xFFEAEFF4), Color(0xFFFFFFFF), Color(0xFF28478F)),
    Paper("Biela", Color(0xFFE4E4E4), Color(0xFFFFFFFF), Color(0xFF18191C), Color(0xFF1F3A6B), Color(0xFFD02F25), Color(0xFF6B6B6B), Color(0xFFD4D4D4), Color(0xFFF2F2F2), Color(0xFFFFFFFF), Color(0xFF1D3C8F)),
    Paper("Nočná", Color(0xFF121317), Color(0xFF1D1F25), Color(0xFFECEAE4), Color(0xFF9DB4E6), Color(0xFFF08A7F), Color(0xFFA19E97), Color(0xFF3B3E46), Color(0xFF272A32), Color(0xFF2A2C33), Color(0xFFC9D8FF), dark = true),
    Paper("Kraft", Color(0xFFCDB48E), Color(0xFFE8D6B6), Color(0xFF3A2918), Color(0xFF74441B), Color(0xFFA82C1B), Color(0xFF6F5A40), Color(0xFFC9B086), Color(0xFFDEC9A3), Color(0xFFF4E7CE), Color(0xFF3E2A6B)),
    Paper("Ružová", Color(0xFFEFDCDD), Color(0xFFFDF4F4), Color(0xFF33242A), Color(0xFF99395A), Color(0xFFCC3344), Color(0xFF7B656B), Color(0xFFE3CDD0), Color(0xFFF7E8E9), Color(0xFFFFFFFF), Color(0xFF7A2E6B)),
    Paper("Šalviová", Color(0xFFD8E1D1), Color(0xFFF4F8F0), Color(0xFF232B24), Color(0xFF3C6A48), Color(0xFFBF4030), Color(0xFF667061), Color(0xFFCBD7C4), Color(0xFFE7EFE1), Color(0xFFFFFFFF), Color(0xFF1F5B4A)),
    Paper("Levanduľová", Color(0xFFDFD9EC), Color(0xFFF8F5FD), Color(0xFF29243A), Color(0xFF5B4796), Color(0xFFC43B55), Color(0xFF6D677E), Color(0xFFD5CDE4), Color(0xFFECE7F6), Color(0xFFFFFFFF), Color(0xFF4A2F9A)),
    Paper("Slnečná", Color(0xFFF1E3B0), Color(0xFFFFFAE4), Color(0xFF2F2814), Color(0xFF875E00), Color(0xFFC4391D), Color(0xFF776B48), Color(0xFFE3D5A2), Color(0xFFF9EFC8), Color(0xFFFFFFFF), Color(0xFF1D3C8F)),
    Paper("Morská", Color(0xFFCFE1E3), Color(0xFFF2F9F9), Color(0xFF1E2C2F), Color(0xFF1C6873), Color(0xFFC74436), Color(0xFF5E7073), Color(0xFFC3D7D9), Color(0xFFE2EFF0), Color(0xFFFFFFFF), Color(0xFF12507E)),
    Paper("Noviny", Color(0xFFD3D0C8), Color(0xFFF1EFE8), Color(0xFF111111), Color(0xFF111111), Color(0xFFA80F1E), Color(0xFF5F5C55), Color(0xFFC2BEB4), Color(0xFFE5E2D9), Color(0xFFFAF9F5), Color(0xFF222222)),
    Paper("Polnoc", Color(0xFF0B1222), Color(0xFF152038), Color(0xFFE8ECF6), Color(0xFF8FB2FF), Color(0xFFFF8F86), Color(0xFF96A2BD), Color(0xFF2E3B58), Color(0xFF1D2A46), Color(0xFF22304E), Color(0xFFBFD3FF), dark = true),
    Paper("Tabuľa", Color(0xFF12241F), Color(0xFF1E3A33), Color(0xFFEEF3EC), Color(0xFFA6E3C6), Color(0xFFFFA08C), Color(0xFFA3B8AE), Color(0xFF35544B), Color(0xFF274840), Color(0xFF2C4F46), Color(0xFFFFF3B8), dark = true),
    Paper("Espresso", Color(0xFF18110E), Color(0xFF2A1F1A), Color(0xFFF2E8DD), Color(0xFFE2B68C), Color(0xFFF48C74), Color(0xFFB09E90), Color(0xFF493931), Color(0xFF36291F), Color(0xFF3E3027), Color(0xFFFFDDB0), dark = true),
    Paper("Čierna", Color(0xFF000000), Color(0xFF000000), Color(0xFFEDEDED), Color(0xFF8FB2FF), Color(0xFFFF7F73), Color(0xFF9A9A9A), Color(0xFF2C2C2C), Color(0xFF141414), Color(0xFF1C1C1C), Color(0xFFCFE0FF), dark = true),
)

/** Colours of the paper in use. */
object C {
    var p by mutableStateOf(PAPERS[0])
    /** Own choice of the second ink and of the pen, 0 = as the theme has it. */
    var tint by mutableIntStateOf(0)
    var pen by mutableIntStateOf(0)
    var mark by mutableIntStateOf(0)
    var rule by mutableIntStateOf(0)
    val Desk get() = p.desk
    val Page get() = p.page
    val Ink get() = p.ink
    val Print get() = if (tint == 0) p.print else ink(tint)
    val Red get() = p.red
    val Muted get() = p.muted
    val Line get() = p.line
    val Soft get() = p.soft
    val Card get() = p.card
    val Hand get() = if (pen == 0) p.hand else ink(pen)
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

private fun family(regular: Int, bold: Int) = FontFamily(Font(regular, FontWeight.Normal), Font(bold, FontWeight.SemiBold))

/** Printing type. [head] and [label] even out widths, so that every type fits the same page. */
class PrintFont(val id: String, val name: String, val family: FontFamily, val head: Float, val label: Float)

val PRINTS = listOf(
    PrintFont("source", "Source Serif", family(R.font.serif_regular, R.font.serif_semibold), 1f, 0.79f),
    PrintFont("barlow", "Barlow Condensed", FontFamily(Font(R.font.print_medium, FontWeight.Medium), Font(R.font.print_semibold, FontWeight.SemiBold), Font(R.font.print_bold, FontWeight.Bold)), 1.1f, 1f),
    PrintFont("playfair", "Playfair Display", family(R.font.playfair_r, R.font.playfair_b), 1.08f, 0.81f),
    PrintFont("lora", "Lora", family(R.font.lora_r, R.font.lora_b), 1.06f, 0.79f),
    PrintFont("garamond", "EB Garamond", family(R.font.garamond_r, R.font.garamond_b), 1.08f, 0.91f),
    PrintFont("bitter", "Bitter", family(R.font.bitter_r, R.font.bitter_b), 1.04f, 0.78f),
    PrintFont("robotoslab", "Roboto Slab", family(R.font.robotoslab_r, R.font.robotoslab_b), 1.04f, 0.78f),
    PrintFont("oswald", "Oswald", family(R.font.oswald_r, R.font.oswald_b), 1.10f, 0.98f),
    PrintFont("nunito", "Nunito", family(R.font.nunito_r, R.font.nunito_b), 1.05f, 0.82f),
    PrintFont("montserrat", "Montserrat", family(R.font.montserrat_r, R.font.montserrat_b), 0.91f, 0.81f),
    PrintFont("quicksand", "Quicksand", family(R.font.quicksand_r, R.font.quicksand_b), 1.00f, 0.79f),
    PrintFont("dmsans", "DM Sans", family(R.font.dmsans_r, R.font.dmsans_b), 1.00f, 0.79f),
    PrintFont("josefin", "Josefin Sans", family(R.font.josefin_r, R.font.josefin_b), 1.06f, 0.83f),
    PrintFont("comfortaa", "Comfortaa", family(R.font.comfortaa_r, R.font.comfortaa_b), 0.90f, 0.81f),
    PrintFont("courier", "Courier Prime", family(R.font.courier_r, R.font.courier_b), 0.94f, 0.81f),
    PrintFont("jetbrains", "JetBrains Mono", family(R.font.jetbrains_r, R.font.jetbrains_b), 0.94f, 0.81f),
    PrintFont("system", "Písmo telefónu", FontFamily.SansSerif, 0.98f, 0.80f),
)

/** Type used across the whole app. */
object F {
    var head by mutableStateOf(PRINTS[0])
    var label by mutableStateOf(PRINTS[1])
    fun of(id: String, other: Int) = PRINTS.firstOrNull { it.id == id } ?: PRINTS[other]
}
/** Headings and big figures. */
val Serif get() = F.head.family
/** Labels, small print, menus and settings. */
val Sans get() = F.label.family
/** Figures of one height; some types have old-style ones by default. */
const val FIGURES = "lnum"

/** Handwriting; [scale] evens out the different sizes of letters. */
class HandFont(val id: String, val name: String, val family: FontFamily, val scale: Float)

val HANDS = listOf(
    HandFont("caveat", "Caveat", FontFamily(Font(R.font.hand_caveat)), 1.18f),
    HandFont("patrick", "Patrick Hand", FontFamily(Font(R.font.hand_patrick)), 1.02f),
    HandFont("kalam", "Kalam", FontFamily(Font(R.font.hand_kalam)), 0.92f),
    HandFont("playwrite", "Playwrite SK", FontFamily(Font(R.font.hand_playwrite)), 0.76f),
    HandFont("indie", "Indie Flower", FontFamily(Font(R.font.hand_indie)), 0.96f),
    HandFont("marck", "Marck Script", FontFamily(Font(R.font.hand_marck)), 1.05f),
    HandFont("dancing", "Dancing Script", FontFamily(Font(R.font.hand_dancing)), 1.05f),
    HandFont("sacramento", "Sacramento", FontFamily(Font(R.font.hand_sacramento)), 1.3f),
    HandFont("greatvibes", "Great Vibes", FontFamily(Font(R.font.hand_greatvibes)), 1.18f),
    HandFont("amatic", "Amatic SC", FontFamily(Font(R.font.hand_amatic)), 1.2f),
    HandFont("reenie", "Reenie Beanie", FontFamily(Font(R.font.hand_reenie)), 1.3f),
    HandFont("pangolin", "Pangolin", FontFamily(Font(R.font.hand_pangolin)), 0.96f),
)

/** Writing for events and notes; "label" = printed in the type of the labels. */
fun handOf(id: String, size: Int = 1): HandFont {
    val h = if (id == "head") HandFont("head", "Ako nadpisy", F.head.family, 0.86f * F.head.head)
        else if (id == "label") HandFont("label", "Ako popisky", F.label.family, 1f * F.label.label.coerceAtLeast(0.82f)) else HANDS.firstOrNull { it.id == id } ?: HANDS[0]
    val k = when (size) { 0 -> 0.88f; 2 -> 1.12f; else -> 1f }
    return if (k == 1f) h else HandFont(h.id, h.name, h.family, h.scale * k)
}

/** Ready-made sets: name, headings, labels, events, notes. */
val SETS = listOf(
    listOf("Klasika", "source", "barlow", "patrick", "caveat"), listOf("Elegancia", "playfair", "josefin", "head", "dancing"), listOf("Zápisník", "lora", "nunito", "kalam", "patrick"),
    listOf("Moderná", "dmsans", "dmsans", "label", "caveat"), listOf("Retro", "robotoslab", "oswald", "label", "reenie"), listOf("Písací stroj", "courier", "courier", "label", "indie"),
    listOf("Školská", "comfortaa", "quicksand", "pangolin", "playwrite"), listOf("Kniha", "garamond", "garamond", "head", "marck"),
)
val TINTS = listOf(0L, 0xFF2B4478, 0xFF2F5BEA, 0xFF1C6873, 0xFF2E7D4F, 0xFF5B4796, 0xFF99395A, 0xFF8C1C2C, 0xFFB8632E, 0xFF6B4E35, 0xFF1C1D21).map { it.toInt() }

val COVER_COLORS = listOf(0xFF5A1E28, 0xFF1B1C1F, 0xFF1E2B45, 0xFF22392E, 0xFF7A4A2B, 0xFFCDBB9C, 0xFF1F5C63, 0xFF43284F, 0xFFD9A0A8, 0xFFEDEBE6).map { it.toInt() }
val BAND_COLORS = listOf(0xFFF2C230, 0xFFE0483E, 0xFF2F5BEA, 0xFF2E9B5F, 0xFFF4F1EA, 0xFF1C1D21).map { it.toInt() }

@Composable
fun FoldCalendarTheme(content: @Composable () -> Unit) {
    val base = if (C.p.dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = C.Print, onPrimary = C.OnPrint, background = C.Desk, surface = C.Page, surfaceContainer = C.Card, surfaceContainerHigh = C.Card, surfaceContainerLow = C.Page,
            surfaceContainerHighest = C.Soft, surfaceTint = C.Page, onSurface = C.Ink, onBackground = C.Ink, surfaceVariant = C.Soft, onSurfaceVariant = C.Muted, outline = C.Line,
        ),
        typography = remember(F.label) {
            fun TextStyle.own() = copy(fontFamily = Sans, letterSpacing = 0.sp)
            Typography().let { it.copy(bodyLarge = it.bodyLarge.own(), bodyMedium = it.bodyMedium.own(), bodySmall = it.bodySmall.own(), labelLarge = it.labelLarge.own(), titleMedium = it.titleMedium.own(), headlineSmall = it.headlineSmall.own()) }
        },
        content = content,
    )
}
