package com.akhm.study.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object StudyTime {
    const val SCHEMA_VERSION = 3
    const val BACKUP_FORMAT_V3 = "study-hour-flow-backup"
    const val BACKUP_APP_V2 = "study-hour-timer"
    const val TIMEZONE_ID = "Asia/Kolkata"

    val IST_ZONE: ZoneId = ZoneId.of(TIMEZONE_ID)
    private val INDIA_LOCALE: Locale = Locale("en", "IN")

    const val DAY_MS = 86_400_000L
    const val MIN_SESSION_MS = 1_000L
    const val MIN_STREAK_DAY_MS = 60_000L
    const val STALE_SESSION_GAP_MS = 2L * 60_000L
    const val MAX_BLOCKS = 100_000
    const val MAX_INTERVALS = 2_000
    const val MAX_PHOTOS = 2
    const val MAX_PHOTO_BYTES = 2 * 1024 * 1024
    const val MAX_PHOTO_DATA_URL_LEN = 3 * 1024 * 1024
    const val MAX_RAW_PHOTO_BYTES = 10 * 1024 * 1024L
    const val MAX_BACKUP_BYTES = 25L * 1024L * 1024L
    const val MAX_MISSED_BLOCK_MS = 7L * DAY_MS
    const val FUTURE_SKEW_MS = 60_000L
    const val MAX_PROFILE_TEXT = 60
    const val MAX_SUBJECT_TEXT = 80
    const val PHOTO_MAX_DIMENSION = 1000
    const val PHOTO_JPEG_QUALITY = 80

    private val STRICT_LOCAL_DT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm[:ss]")
            .withResolverStyle(ResolverStyle.STRICT)

    private val DATE_FULL: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, d MMMM uuuu", INDIA_LOCALE)

    private val DATE_SHORT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", INDIA_LOCALE)

    private val TIME_12H_SEC: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm:ss a", INDIA_LOCALE)

    private val TIME_12H_SHORT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", INDIA_LOCALE)

    private val MONTH_YEAR: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM uuuu", INDIA_LOCALE)

    fun dayKey(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(IST_ZONE).toLocalDate()

    fun hourOfDayIst(epochMs: Long): Int =
        Instant.ofEpochMilli(epochMs).atZone(IST_ZONE).hour

    fun monthKey(date: LocalDate): YearMonth = YearMonth.from(date)

    fun startOfDayMs(date: LocalDate): Long =
        date.atStartOfDay(IST_ZONE).toInstant().toEpochMilli()

    fun startOfNextDayMs(date: LocalDate): Long =
        date.plusDays(1).atStartOfDay(IST_ZONE).toInstant().toEpochMilli()

    fun formatIndiaDate(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(IST_ZONE).format(DATE_FULL)

    fun formatIndiaDate(date: LocalDate): String = date.format(DATE_FULL)

    fun formatIndiaDateShort(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(IST_ZONE).format(DATE_SHORT)

    fun formatIndiaTime(epochMs: Long, includeSeconds: Boolean = true): String {
        val fmt = if (includeSeconds) TIME_12H_SEC else TIME_12H_SHORT
        return Instant.ofEpochMilli(epochMs).atZone(IST_ZONE).format(fmt).lowercase(INDIA_LOCALE)
    }

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(MONTH_YEAR)

    fun parseIndiaLocal(input: String): Long? = runCatching {
        LocalDateTime.parse(input.trim(), STRICT_LOCAL_DT)
            .atZone(IST_ZONE)
            .toInstant()
            .toEpochMilli()
    }.getOrNull()

    fun splitByIstDay(startMs: Long, endMs: Long, consumer: (LocalDate, Long) -> Unit) {
        if (endMs <= startMs) return
        var cursor = startMs
        while (cursor < endMs) {
            val day = dayKey(cursor)
            val nextMidnight = startOfNextDayMs(day)
            val sliceEnd = minOf(endMs, nextMidnight)
            consumer(day, sliceEnd - cursor)
            cursor = sliceEnd
        }
    }

    fun clockParts(ms: Long): Triple<String, String, String> {
        val totalSeconds = ms.coerceAtLeast(0L) / 1000L
        val h = (totalSeconds / 3600L).toString().padStart(2, '0')
        val m = ((totalSeconds / 60L) % 60L).toString().padStart(2, '0')
        val s = (totalSeconds % 60L).toString().padStart(2, '0')
        return Triple(h, m, s)
    }

    fun formatClock(ms: Long): String {
        val (h, m, s) = clockParts(ms)
        return "$h:$m:$s"
    }

    /** Exact second-level precision matching CHRONO//GLASS (zero minute-floor drift). */
    fun formatDuration(ms: Long): String {
        val safeSeconds = if (ms <= 0L) 0L else kotlin.math.round(ms / 1000.0).toLong()
        val h = safeSeconds / 3600L
        val m = (safeSeconds % 3600L) / 60L
        val s = safeSeconds % 60L
        return String.format(Locale.US, "%d h %02d m %02d s", h, m, s)
    }

    /** Deterministic FNV-1a 64-bit hex checksum matching CHRONO//GLASS reports & backups. */
    fun checksumHex(input: String): String {
        var h1 = 0x811c9dc5.toInt()
        var h2 = 0x01000193
        for (i in input.indices) {
            val ch = input[i].code
            h1 = (h1 xor ch) * 0x01000193
            h2 = (h2 xor (ch + i)) * 0x85ebca6b.toInt()
        }
        return String.format(Locale.US, "%08x%08x", h1.toUInt().toLong(), h2.toUInt().toLong())
    }
}
