package com.cashu.me.ui.components

import android.icu.text.RelativeDateTimeFormatter
import android.icu.util.ULocale
import com.cashu.me.Core.BahaLocale
import com.cashu.me.Core.WalletDateFormat
import com.cashu.me.Core.localizedDigits
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Smart relative timestamp matching iOS HistoryView.formatRelativeDate:
 *   < 1 min       → "Now"
 *   same day, < 1h → "$N min ago"
 *   same day, ≥ 1h → "HH:mm"  (e.g. "22:57")
 *   yesterday     → "Yesterday HH:mm"
 *   same year     → "MMM d"   (e.g. "May 22")
 *   older         → "MMM d yyyy"
 */
fun formatRelativeTimestamp(
    epochMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = BahaLocale.current,
): String {
    val deltaMs = (nowMillis - epochMillis).coerceAtLeast(0)
    val persian = locale.language == "fa"
    if (TimeUnit.MILLISECONDS.toSeconds(deltaMs) < 60) return if (persian) "همین حالا" else "Now"

    val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val thenZoned = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val nowDate: LocalDate = nowZoned.toLocalDate()
    val thenDate: LocalDate = thenZoned.toLocalDate()

    if (persian) {
        val time = { WalletDateFormat.solarPart(epochMillis, zone, "Hm") }
        val minutes = TimeUnit.MILLISECONDS.toMinutes(deltaMs)
        return when {
            thenDate == nowDate && minutes < 60 -> "${minutes.toString().localizedDigits(locale)} دقیقه پیش"
            thenDate == nowDate -> time()
            thenDate == nowDate.minusDays(1) -> "دیروز ${time()}"
            WalletDateFormat.solarYear(epochMillis, zone) == WalletDateFormat.solarYear(nowMillis, zone) ->
                WalletDateFormat.solarPart(epochMillis, zone, "MMMd")
            else -> WalletDateFormat.solarPart(epochMillis, zone, "yMMMd")
        }
    }

    val shortTime = DateTimeFormatter.ofPattern("HH:mm", locale)
    val sameYearDate = DateTimeFormatter.ofPattern("MMM d", locale)
    val differentYearDate = DateTimeFormatter.ofPattern("MMM d yyyy", locale)

    return when {
        thenDate == nowDate -> {
            val minutes = TimeUnit.MILLISECONDS.toMinutes(deltaMs)
            if (minutes < 60) "$minutes min ago" else shortTime.format(thenZoned)
        }
        thenDate == nowDate.minusDays(1) -> "Yesterday ${shortTime.format(thenZoned)}"
        thenDate.year == nowDate.year -> sameYearDate.format(thenZoned)
        else -> differentYearDate.format(thenZoned)
    }
}

/**
 * Abbreviated relative recency matching iOS RelativeDateTimeFormatter(.abbreviated),
 * used for "Updated X ago" beside the BTC price. Always relative (never clock or
 * calendar dates) so stale values stay accurate:
 *   0 s     → "now"
 *   < 1 min → "N sec ago"
 *   < 1 hr  → "N min ago"
 *   < 1 day → "N hr ago"
 *   < 1 wk  → "N day(s) ago"
 *   < 1 mo  → "N wk ago"
 *   < 1 yr  → "N mo ago"
 *   else    → "N yr ago"
 * Future timestamps (clock skew) clamp to "now".
 */
fun formatRelativeRecency(
    epochMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val then = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val now = Instant.ofEpochMilli(nowMillis.coerceAtLeast(epochMillis)).atZone(zone)

    var cursor = then
    val years = ChronoUnit.YEARS.between(cursor, now)
    cursor = cursor.plusYears(years)
    val months = ChronoUnit.MONTHS.between(cursor, now)
    cursor = cursor.plusMonths(months)
    val days = ChronoUnit.DAYS.between(cursor, now)
    cursor = cursor.plusDays(days)
    val hours = ChronoUnit.HOURS.between(cursor, now)
    cursor = cursor.plusHours(hours)
    val minutes = ChronoUnit.MINUTES.between(cursor, now)
    cursor = cursor.plusMinutes(minutes)
    val seconds = ChronoUnit.SECONDS.between(cursor, now)

    if (BahaLocale.current.language == "fa") {
        val formatter = RelativeDateTimeFormatter.getInstance(ULocale.forLanguageTag("fa-IR-u-nu-arabext"))
        val (value, relativeUnit) = when {
            years > 0 -> years to RelativeDateTimeFormatter.RelativeUnit.YEARS
            months > 0 -> months to RelativeDateTimeFormatter.RelativeUnit.MONTHS
            days >= 7 -> days / 7 to RelativeDateTimeFormatter.RelativeUnit.WEEKS
            days > 0 -> days to RelativeDateTimeFormatter.RelativeUnit.DAYS
            hours > 0 -> hours to RelativeDateTimeFormatter.RelativeUnit.HOURS
            minutes > 0 -> minutes to RelativeDateTimeFormatter.RelativeUnit.MINUTES
            seconds > 0 -> seconds to RelativeDateTimeFormatter.RelativeUnit.SECONDS
            else -> return "همین حالا"
        }
        return formatter.format(value.toDouble(), RelativeDateTimeFormatter.Direction.LAST, relativeUnit)
    }

    fun ago(value: Long, singular: String, plural: String = singular): String =
        "$value ${if (value == 1L) singular else plural} ago"

    return when {
        years > 0 -> ago(years, "yr")
        months > 0 -> ago(months, "mo")
        days >= 7 -> ago(days / 7, "wk")
        days > 0 -> ago(days, "day", "days")
        hours > 0 -> ago(hours, "hr")
        minutes > 0 -> ago(minutes, "min")
        seconds > 0 -> ago(seconds, "sec")
        else -> "now"
    }
}
