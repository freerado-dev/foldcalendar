package com.foldcalendar.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.foldcalendar.app.model.View
import org.json.JSONObject
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Settings that the pages read directly; a change redraws them. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val all = ArrayList<P<*>>()

    private inner class P<T>(val read: () -> T, val write: SharedPreferences.Editor.(T) -> Unit) : ReadWriteProperty<Prefs, T> {
        var state by mutableStateOf(read())
        init { all += this }
        fun again() { state = read() }
        override fun getValue(thisRef: Prefs, property: KProperty<*>) = state
        override fun setValue(thisRef: Prefs, property: KProperty<*>, value: T) { state = value; sp.edit().apply { write(value) }.apply() }
    }
    private fun str(k: String, d: String) = P({ sp.getString(k, d) ?: d }) { putString(k, it) }
    private fun int(k: String, d: Int) = P({ sp.getInt(k, d) }) { putInt(k, it) }
    private fun bool(k: String, d: Boolean) = P({ sp.getBoolean(k, d) }) { putBoolean(k, it) }
    private fun long(k: String, d: Long) = P({ sp.getLong(k, d) }) { putLong(k, it) }

    // Look
    /** 0 = pocket calendar with tabs, 1 = floating round controls. */
    var style by int("style", 0)
    /** What lies between the pages; every style keeps its own choice. */
    var spine1 by int("spine1", 0)
    var spine2 by int("spine2", 2)
    /** 0 = like the phone, 1 = always the day theme, 2 = always the night theme. */
    var mode by int("mode", if (sp.getBoolean("autoNight", true)) 0 else 1)
    var paper by int("paper", 0)
    var nightPaper by int("nightPaper", 3)
    /** Colour of the second printing ink and of the pen, 0 = given by the theme. */
    var tint by int("tint", 0)
    var ink by int("ink", 0)
    /** Today: 0 = circled by pen, 1 = coloured in, 2 = underlined. */
    var mark by int("mark", 0)
    /** Paper of notes: 0 = lines, 1 = dots, 2 = squares, 3 = plain. */
    var rule by int("rule", 0)
    // Fonts
    var headFont by str("headFont", "source")
    var labelFont by str("labelFont", "barlow")
    /** Writing of notes, and separately of events. */
    var font by str("font", "caveat")
    var handSize by int("handSize", 1)
    var eventFont by str("eventFont", if (sp.getString("font", "") == "patrick") "kalam" else "patrick")
    var eventSize by int("eventSize", 1)
    // Cover
    var owner by str("owner", "")
    var coverTitle by str("coverTitle", "Kalendár")
    var showCover by bool("cover", true)
    var coverColor by int("coverColor", 0xFF5A1E28.toInt())
    var bandColor by int("bandColor", 0xFFF2C230.toInt())
    var opening by int("opening", View.MONTH.ordinal)
    // Print
    var nameDays by bool("nameDays", true)
    var holidays by bool("holidays", true)
    var sky by bool("sky", true)
    var city by int("city", 0)
    var weekNumbers by bool("weekNumbers", true)
    var weekend by bool("weekend", true)
    var dayFrom by int("dayFrom", 7)
    var dayTo by int("dayTo", 20)
    // Events
    /** Events in the colour of their calendar, or all in black like the print. */
    var colored by bool("eventColors", false)
    var faded by bool("faded", false)
    var places by bool("places", true)
    var noDoubles by bool("noDoubles", true)
    var length by int("length", 60)
    /** Minutes before the start, -1 = none. */
    var reminder by int("reminder", 30)
    /** Calendar for new events, -1 = the one used last. */
    var newCalendar by long("newCalendar", -1)
    var lastCalendar by long("lastCalendar", -1)
    var hidden: Set<Long> by P({ sp.getStringSet("hidden", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }) { s -> putStringSet("hidden", s.map { it.toString() }.toSet()) }
    // Handling
    var swipe by bool("swipe", true)
    var curl by bool("curl", true)
    var tabs by bool("tabs", true)
    var awake by bool("awake", false)

    /** Back to the first state; which calendars are shown stays. */
    fun reset() {
        sp.edit().apply { sp.all.keys.filter { it !in DEVICE }.forEach { remove(it) }; putBoolean("autoNight", true) }.apply()
        all.forEach { it.again() }
    }

    fun export(): JSONObject = JSONObject().apply { sp.all.forEach { (k, v) -> if (k !in DEVICE && (v is String || v is Int || v is Boolean)) put(k, v) } }

    fun import(o: JSONObject) {
        val known = sp.edit()
        // Only values of the kind the app itself writes; anything else in the file is ignored.
        o.keys().forEach { k -> if (k in TEXT) (o.opt(k) as? String)?.let { known.putString(k, it.take(60)) } else if (k in NUMBERS) (o.opt(k) as? Int)?.let { known.putInt(k, it) } else if (k in SWITCHES) (o.opt(k) as? Boolean)?.let { known.putBoolean(k, it) } }
        known.apply(); all.forEach { it.again() }
    }

    private companion object {
        /** Numbers of calendars differ from phone to phone. */
        val DEVICE = setOf("hidden", "lastCalendar", "newCalendar")
        val TEXT = setOf("owner", "coverTitle", "headFont", "labelFont", "font", "eventFont")
        val NUMBERS = setOf("style", "spine1", "spine2", "mode", "paper", "nightPaper", "tint", "ink", "mark", "rule", "handSize", "eventSize", "coverColor", "bandColor", "opening", "city", "dayFrom", "dayTo", "length", "reminder")
        val SWITCHES = setOf("cover", "nameDays", "holidays", "sky", "weekNumbers", "weekend", "eventColors", "faded", "places", "noDoubles", "swipe", "curl", "tabs", "awake")
    }
}
