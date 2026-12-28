package com.foldcalendar.app.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class City(val name: String, val lat: Double, val lon: Double)

val CITIES = listOf(
    City("Bratislava", 48.15, 17.11), City("Trnava", 48.38, 17.59), City("Nitra", 48.31, 18.09), City("Trenčín", 48.89, 18.04),
    City("Žilina", 49.22, 18.74), City("Banská Bystrica", 48.74, 19.15), City("Prešov", 49.00, 21.24), City("Košice", 48.72, 21.26),
)

/** Almanac facts computed offline, as old pocket calendars printed them. */
object Sky {
    private const val RAD = PI / 180

    /** Sunrise and sunset on the clock of [zone]. */
    fun sun(d: LocalDate, lat: Double, lon: Double, zone: ZoneId): Pair<LocalTime?, LocalTime?> {
        val n = d.toEpochDay() - 10957.0 // days since 1 January 2000
        val noon = n - lon / 360 + 0.0008
        val m = (357.5291 + 0.98560028 * noon) % 360
        val c = 1.9148 * sin(m * RAD) + 0.02 * sin(2 * m * RAD) + 0.0003 * sin(3 * m * RAD)
        val l = (m + c + 180 + 102.9372) % 360
        val transit = noon + 0.0053 * sin(m * RAD) - 0.0069 * sin(2 * l * RAD)
        val decl = asin(sin(l * RAD) * sin(23.44 * RAD))
        val cosH = (sin(-0.833 * RAD) - sin(lat * RAD) * sin(decl)) / (cos(lat * RAD) * cos(decl))
        if (cosH !in -1.0..1.0) return null to null
        val h = acos(cosH) / RAD / 360
        fun at(j: Double): LocalTime {
            // Day numbers count from noon.
            val s = ((j + 0.5) * 86400).toLong() + 10957L * 86400
            return java.time.Instant.ofEpochSecond(s).atZone(zone).toLocalTime()
        }
        return at(transit - h) to at(transit + h)
    }

    /** Age of the moon at midday: 0 = new, 0.5 = full, towards 1 = new again. */
    fun moon(d: LocalDate): Double {
        val t = d.atTime(12, 0).toEpochSecond(ZoneOffset.UTC) / 86400.0 - 10962.7597
        val p = t / 29.530588853
        return p - floor(p)
    }
}
