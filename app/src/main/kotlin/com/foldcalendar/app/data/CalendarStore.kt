package com.foldcalendar.app.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import android.provider.CalendarContract.Reminders
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.foldcalendar.app.model.Cal
import com.foldcalendar.app.model.Draft
import com.foldcalendar.app.model.Ev
import com.foldcalendar.app.model.Holidays
import com.foldcalendar.app.model.Repeat
import com.foldcalendar.app.model.nameDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Events of the phone's calendar provider: everything Google or Samsung Calendar shows, and changes go back the same way. */
class CalendarStore(private val ctx: Context, private val prefs: Prefs, private val scope: CoroutineScope) {
    private val cr = ctx.contentResolver
    var granted by mutableStateOf(allowed()); private set
    var calendars by mutableStateOf<List<Cal>>(emptyList()); private set
    /** Events by day; an event over several days is listed on each of them. */
    var days by mutableStateOf<Map<LocalDate, List<Ev>>>(emptyMap()); private set
    var message by mutableStateOf<String?>(null)

    private var year = LocalDate.now().year
    private var job: Job? = null
    private var watching = false
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = reload(300)
    }

    private fun allowed() = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        .all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    fun start() {
        granted = allowed()
        if (!granted) return
        if (!watching) { cr.registerContentObserver(CalendarContract.CONTENT_URI, true, observer); watching = true }
        reload()
    }

    fun close() { if (watching) cr.unregisterContentObserver(observer); watching = false }

    /** Keeps the year around [day] loaded. */
    fun around(day: LocalDate) { if (day.year != year) { year = day.year; reload() } }

    fun reload(wait: Long = 0) {
        if (!granted) return
        job?.cancel()
        job = scope.launch {
            delay(wait)
            val y = year
            val hidden = prefs.hidden
            val r = withContext(Dispatchers.IO) { runCatching { readCalendars() to readDays(y, hidden) }.onFailure { Log.w("FoldCalendar", "read", it) }.getOrNull() } ?: return@launch
            calendars = r.first; days = r.second
        }
    }

    private fun readCalendars(): List<Cal> {
        val out = ArrayList<Cal>()
        cr.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_COLOR, Calendars.CALENDAR_ACCESS_LEVEL, Calendars.IS_PRIMARY),
            "${Calendars.VISIBLE}=1", null, null,
        )?.use { c ->
            while (c.moveToNext()) out += Cal(
                c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getInt(3) or 0xFF000000.toInt(),
                c.getInt(4) >= Calendars.CAL_ACCESS_CONTRIBUTOR, c.getInt(5) == 1,
            )
        }
        return out.sortedWith(compareBy({ !it.primary }, { !it.writable }, { it.name.lowercase() }))
    }

    private fun readDays(y: Int, hidden: Set<Long>): Map<LocalDate, List<Ev>> {
        val zone = ZoneId.systemDefault()
        val from = LocalDate.of(y - 1, 1, 1); val to = LocalDate.of(y + 2, 1, 1)
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from.atStartOfDay(zone).toInstant().toEpochMilli())
            ContentUris.appendId(it, to.atStartOfDay(zone).toInstant().toEpochMilli())
        }.build()
        val map = HashMap<LocalDate, MutableList<Ev>>()
        // Cancelled days of a series; the provider keeps showing them in calendars that were never synced.
        val cancelled = HashSet<Pair<Long, Long>>()
        cr.query(Events.CONTENT_URI, arrayOf(Events.ORIGINAL_ID, Events.ORIGINAL_INSTANCE_TIME), "${Events.STATUS}=${Events.STATUS_CANCELED} AND ${Events.ORIGINAL_ID} IS NOT NULL", null, null)
            ?.use { while (it.moveToNext()) cancelled += it.getLong(0) to it.getLong(1) }
        cr.query(
            uri,
            arrayOf(
                Instances.EVENT_ID, Instances.BEGIN, Instances.END, Instances.ALL_DAY, Instances.TITLE, Instances.EVENT_LOCATION,
                Instances.DESCRIPTION, Instances.DISPLAY_COLOR, Instances.CALENDAR_ID, Instances.RRULE, Instances.RDATE, Instances.ORIGINAL_ID, Instances.OWNER_ACCOUNT, Instances.STATUS,
            ),
            "${Instances.VISIBLE}=1", null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val cal = c.getLong(8)
                if (cal in hidden || (!c.isNull(13) && c.getInt(13) == Events.STATUS_CANCELED) || (c.getLong(0) to c.getLong(1)) in cancelled) continue
                val e = Ev(
                    c.getLong(0), c.getLong(1), c.getLong(2), c.getInt(3) == 1, c.getString(4).orEmpty(), c.getString(5).orEmpty(), c.getString(6).orEmpty(),
                    c.getInt(7) or 0xFF000000.toInt(), cal, !c.getString(9).isNullOrEmpty() || !c.getString(10).isNullOrEmpty(), !c.isNull(11),
                )
                if (e.allDay && printed(e, c.getString(12).orEmpty())) continue
                var d = maxOf(e.firstDay, from); val last = minOf(e.lastDay, to)
                while (d <= last) { map.getOrPut(d) { ArrayList(4) } += e; d = d.plusDays(1) }
            }
        }
        map.values.forEach { l -> l.sortWith(compareBy({ !it.allDay }, { it.begin }, { it.title })) }
        return map
    }

    /** Holidays and name days are printed on the page already, so the same entry from another calendar is left out. */
    private fun printed(e: Ev, owner: String): Boolean {
        if (e.firstDay != e.lastDay || !prefs.noDoubles) return false
        val h = if (prefs.holidays) Holidays.of(e.firstDay) else null
        if (h != null && (owner.contains("#holiday") || h.name.equals(e.title.trim(), true))) return true
        return prefs.nameDays && nameDay(e.firstDay).split(", ").any { it.equals(e.title.trim(), true) }
    }

    /** Calendar for new events: the one used last, else the main one. */
    fun defaultCalendar(): Long {
        val w = calendars.filter { it.writable }
        return (w.firstOrNull { it.id == prefs.newCalendar } ?: w.firstOrNull { it.id == prefs.lastCalendar } ?: w.firstOrNull { it.primary } ?: w.firstOrNull())?.id ?: -1
    }

    suspend fun reminderOf(e: Ev): Int? = withContext(Dispatchers.IO) {
        runCatching {
            cr.query(Reminders.CONTENT_URI, arrayOf(Reminders.MINUTES), "${Reminders.EVENT_ID}=?", arrayOf(e.id.toString()), "${Reminders.MINUTES} ASC")
                ?.use { if (it.moveToFirst()) it.getInt(0) else null }
        }.getOrNull()
    }

    /** [reminderChanged] keeps several reminders set elsewhere when this one was not touched. */
    fun save(d: Draft, reminderChanged: Boolean) = change("Udalosť sa nepodarilo uložiť.") {
        val v = ContentValues()
        v.put(Events.TITLE, d.title.trim()); v.put(Events.EVENT_LOCATION, d.place.trim()); v.put(Events.DESCRIPTION, d.note.trim())
        val zone: ZoneId = if (d.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
        fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
        val begin = if (d.allDay) d.from.toLocalDate().atStartOfDay() else d.from
        val end = if (d.allDay) maxOf(d.to, d.from).toLocalDate().plusDays(1).atStartOfDay() else maxOf(d.to, d.from)
        val seconds = (ms(end) - ms(begin)) / 1000
        val length = if (d.allDay) "P${seconds / 86400}D" else "P${seconds}S"
        val src = d.source
        val id: Long
        if (src == null) {
            v.put(Events.CALENDAR_ID, if (d.calendar >= 0) d.calendar else localCalendar())
            v.put(Events.ALL_DAY, if (d.allDay) 1 else 0); v.put(Events.EVENT_TIMEZONE, zone.zoneName()); v.put(Events.DTSTART, ms(begin))
            if (d.repeat.rule == null) v.put(Events.DTEND, ms(end)) else { v.put(Events.RRULE, d.repeat.rule); v.put(Events.DURATION, length) }
            id = ContentUris.parseId(cr.insert(Events.CONTENT_URI, v) ?: error("insert"))
            if (d.calendar >= 0) prefs.lastCalendar = d.calendar
        } else {
            id = src.id
            val uri = ContentUris.withAppendedId(Events.CONTENT_URI, id)
            val moved = begin != src.start || ms(end) != src.end || d.allDay != src.allDay
            if (moved && src.repeats) {
                // The whole series moves by the same step on the clock, so it survives changes of summer time.
                val first = cr.query(uri, arrayOf(Events.DTSTART), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null } ?: error("series")
                val old = java.time.Instant.ofEpochMilli(first).atZone(zone).toLocalDateTime()
                v.put(Events.DTSTART, ms(old.plus(Duration.between(src.start, begin)))); v.put(Events.DURATION, length); v.putNull(Events.DTEND)
                v.put(Events.EVENT_TIMEZONE, zone.zoneName()); v.put(Events.ALL_DAY, if (d.allDay) 1 else 0)
                cr.query(uri, arrayOf(Events.RRULE), null, null, null)?.use { if (it.moveToFirst()) v.put(Events.RRULE, it.getString(0)) }
            } else if (moved) {
                v.put(Events.DTSTART, ms(begin)); v.put(Events.DTEND, ms(end)); v.put(Events.EVENT_TIMEZONE, zone.zoneName()); v.put(Events.ALL_DAY, if (d.allDay) 1 else 0)
            }
            if (cr.update(uri, v, null, null) == 0) error("update")
        }
        if (reminderChanged || src == null) {
            if (src != null) cr.delete(Reminders.CONTENT_URI, "${Reminders.EVENT_ID}=?", arrayOf(id.toString()))
            d.reminder?.let { m ->
                cr.insert(Reminders.CONTENT_URI, ContentValues().apply {
                    put(Reminders.EVENT_ID, id); put(Reminders.MINUTES, m); put(Reminders.METHOD, Reminders.METHOD_ALERT)
                })
            }
        }
    }

    /** [onlyThis] leaves the rest of a repeating series in place. */
    fun delete(e: Ev, onlyThis: Boolean) = change("Udalosť sa nepodarilo vymazať.") {
        val uri = ContentUris.withAppendedId(Events.CONTENT_URI, e.id)
        when {
            // A series the account doesn't know yet can't carry exceptions; the day is left out of its rule instead.
            e.repeats && onlyThis && !synced(e.id) -> {
                val day = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(java.time.Instant.ofEpochMilli(e.begin))
                // The provider works out the days again only when it gets the start and the rule as well.
                val v = ContentValues()
                cr.query(uri, arrayOf(Events.EXDATE, Events.DTSTART, Events.RRULE, Events.DURATION, Events.EVENT_TIMEZONE, Events.ALL_DAY), null, null, null)?.use { c ->
                    if (!c.moveToFirst()) error("series")
                    val old = c.getString(0).orEmpty()
                    v.put(Events.EXDATE, if (old.isBlank()) day else "$old,$day")
                    v.put(Events.DTSTART, c.getLong(1)); v.put(Events.RRULE, c.getString(2)); v.put(Events.DURATION, c.getString(3)); v.put(Events.EVENT_TIMEZONE, c.getString(4)); v.put(Events.ALL_DAY, c.getInt(5))
                }
                if (cr.update(uri, v, null, null) == 0) error("exdate")
            }
            e.repeats && onlyThis -> cr.insert(
                ContentUris.withAppendedId(Events.CONTENT_EXCEPTION_URI, e.id),
                ContentValues().apply { put(Events.ORIGINAL_INSTANCE_TIME, e.begin); put(Events.STATUS, Events.STATUS_CANCELED) },
            ) ?: error("exception")
            // Deleting a changed occurrence would bring the original one back.
            e.exception -> if (cr.update(uri, ContentValues().apply { put(Events.STATUS, Events.STATUS_CANCELED) }, null, null) == 0) error("cancel")
            else -> if (cr.delete(uri, null, null) == 0) error("delete")
        }
    }

    private fun synced(id: Long) = cr.query(ContentUris.withAppendedId(Events.CONTENT_URI, id), arrayOf(Events._SYNC_ID), null, null, null)
        ?.use { it.moveToFirst() && !it.isNull(0) } == true

    private fun change(failed: String, block: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching(block).onFailure { Log.w("FoldCalendar", "write", it) }.isSuccess }
            if (!ok) message = failed
            reload()
        }
    }

    private fun ZoneId.zoneName() = if (this == ZoneOffset.UTC) "UTC" else id

    /** A phone without any account still gets a calendar of its own. */
    private fun localCalendar(): Long {
        val name = "FoldCalendar"
        cr.query(Calendars.CONTENT_URI, arrayOf(Calendars._ID), "${Calendars.ACCOUNT_TYPE}=? AND ${Calendars.ACCOUNT_NAME}=?", arrayOf(CalendarContract.ACCOUNT_TYPE_LOCAL, name), null)
            ?.use { if (it.moveToFirst()) return it.getLong(0) }
        val uri = Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME, name).appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build()
        return ContentUris.parseId(cr.insert(uri, ContentValues().apply {
            put(Calendars.ACCOUNT_NAME, name); put(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL); put(Calendars.NAME, name)
            put(Calendars.CALENDAR_DISPLAY_NAME, "V telefóne"); put(Calendars.CALENDAR_COLOR, 0xFF2F5BEA.toInt())
            put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_OWNER); put(Calendars.OWNER_ACCOUNT, name)
            put(Calendars.VISIBLE, 1); put(Calendars.SYNC_EVENTS, 1); put(Calendars.CALENDAR_TIME_ZONE, ZoneId.systemDefault().id)
        }) ?: error("calendar"))
    }
}
