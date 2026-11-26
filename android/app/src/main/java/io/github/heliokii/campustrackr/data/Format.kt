package io.github.heliokii.campustrackr.data

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

object Format {
    private val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val manilaOffset: ZoneOffset = ZoneOffset.ofHours(8)

    /** [text] ending in one full stop, or in its own punctuation: for labels a screen reader reads. */
    fun sentence(text: String): String = if (text.lastOrNull() in listOf('.', '?', '!', '…')) text else "$text."

    private val steps = listOf(
        60.0 to "second",
        60.0 to "minute",
        24.0 to "hour",
        7.0 to "day",
        4.35 to "week",
        12.0 to "month",
    )

    /** 1st, 2nd, 3rd, 4th, 11th, 12th, 13th, 21st, 111th. */
    fun ordinal(n: Int): String {
        val lastTwo = n % 100
        val suffix = if (lastTwo in 11..13) {
            "th"
        } else {
            when (n % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$n$suffix"
    }

    /** Parses Postgres ISO-8601 timestamps with either `Z` or `+00:00` offsets (safe on API 26–33). */
    fun parseInstant(raw: String): Instant = OffsetDateTime.parse(raw).toInstant()

    /** Manila has no daylight saving time, so UTC+8 all year. */
    fun toManila(t: Instant): ZonedDateTime = t.atZone(manilaOffset)

    /** "Nov 20, 3:42 PM" in Manila time. */
    fun formatWhen(t: Instant): String = "${formatDay(t)}, ${formatTime(t)}"

    /** "Nov 20" in Manila time. */
    fun formatDay(t: Instant): String {
        val m = toManila(t)
        return "${months[m.monthValue - 1]} ${m.dayOfMonth}"
    }

    /** "3:42 PM" in Manila time. */
    fun formatTime(t: Instant): String {
        val m = toManila(t)
        val hour = if (m.hour % 12 == 0) 12 else m.hour % 12
        val min = m.minute.toString().padStart(2, '0')
        val amPm = if (m.hour < 12) "AM" else "PM"
        return "$hour:$min $amPm"
    }

    /** "2 hours ago", "yesterday", "last week". */
    fun relativeTime(t: Instant, now: Instant = Instant.now()): String {
        var value = (t.toEpochMilli() - now.toEpochMilli()) / 1000.0
        var unit = "year"
        for ((size, name) in steps) {
            if (abs(value) < size) {
                unit = name
                break
            }
            value /= size
        }
        val n = value.roundToInt()
        if (n == 0) return "now"
        if (abs(n) == 1 && unit == "day") return if (n < 0) "yesterday" else "tomorrow"
        if (abs(n) == 1 && unit != "second" && unit != "minute" && unit != "hour") {
            return "${if (n < 0) "last" else "next"} $unit"
        }
        val absN = abs(n)
        val count = "$absN $unit${if (absN == 1) "" else "s"}"
        return if (n < 0) "$count ago" else "in $count"
    }

    /** "CICS · 3F" for cards and tickets. */
    fun placeShort(b: Building?, floor: Int): String {
        val parts = buildList {
            if (b != null) add(b.abbr.ifEmpty { b.name })
            add("${floor}F")
        }
        return parts.joinToString(" · ")
    }

    /** "CICS Building, 3rd floor" for sentences and screen readers; one-floor buildings drop the floor. */
    fun placeLong(b: Building?, floor: Int): String {
        val parts = buildList {
            add(b?.name ?: "Unknown building")
            if ((b?.levels ?: 2) > 1) add("${ordinal(floor)} floor")
        }
        return parts.joinToString(", ")
    }
}
