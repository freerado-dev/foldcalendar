package com.foldcalendar.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.foldcalendar.app.model.View
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Settings that the pages read directly; a change redraws them. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private inner class P<T>(first: T, val write: SharedPreferences.Editor.(T) -> Unit) : ReadWriteProperty<Prefs, T> {
        var state by mutableStateOf(first)
        override fun getValue(thisRef: Prefs, property: KProperty<*>) = state
        override fun setValue(thisRef: Prefs, property: KProperty<*>, value: T) { state = value; sp.edit().apply { write(value) }.apply() }
    }
    private fun str(k: String, d: String) = P(sp.getString(k, d) ?: d) { putString(k, it) }
    private fun int(k: String, d: Int) = P(sp.getInt(k, d)) { putInt(k, it) }
    private fun bool(k: String, d: Boolean) = P(sp.getBoolean(k, d)) { putBoolean(k, it) }
    private fun long(k: String, d: Long) = P(sp.getLong(k, d)) { putLong(k, it) }

    var owner by str("owner", "")
    var showCover by bool("cover", true)
    var coverColor by int("coverColor", 0xFF5A1E28.toInt())
    var bandColor by int("bandColor", 0xFFF2C230.toInt())
    var paper by int("paper", 0)
    /** Night paper whenever the phone is in dark mode. */
    var autoNight by bool("autoNight", true)
    var city by int("city", 0)
    var font by str("font", "caveat")
    /** Events in the colour of their calendar, or all in blue ink. */
    var colored by bool("colored", true)
    var nameDays by bool("nameDays", true)
    var opening by int("opening", View.MONTH.ordinal)
    var lastCalendar by long("lastCalendar", -1)
    var hidden: Set<Long> by P(sp.getStringSet("hidden", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()) { s -> putStringSet("hidden", s.map { it.toString() }.toSet()) }
}
