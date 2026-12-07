package com.cashu.me.Core

import android.icu.util.ULocale
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import android.icu.text.DateFormat as IcuDateFormat
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.TimeZone as IcuTimeZone

internal object WalletDateFormat {
    private val solarLocale by lazy { ULocale.forLanguageTag("fa-IR-u-ca-persian-nu-arabext") }

    fun dateTime(
        epochMillis: Long,
        timeStyle: Int = DateFormat.SHORT,
        locale: Locale = BahaLocale.current,
    ): String {
        val date = Date(epochMillis)
        if (locale.language != "fa") {
            return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, timeStyle, locale).format(date)
        }
        return IcuDateFormat.getDateTimeInstance(IcuDateFormat.MEDIUM, timeStyle, solarLocale).format(date)
    }

    fun date(epochMillis: Long, locale: Locale = BahaLocale.current): String =
        if (locale.language == "fa") {
            IcuDateFormat.getDateInstance(IcuDateFormat.MEDIUM, solarLocale).format(Date(epochMillis))
        } else {
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(epochMillis))
        }

    fun solarYear(epochMillis: Long, zone: ZoneId): Int =
        solarCalendar(epochMillis, zone).get(IcuCalendar.YEAR)

    fun solarDayOfMonth(epochMillis: Long, zone: ZoneId): Int =
        solarCalendar(epochMillis, zone).get(IcuCalendar.DAY_OF_MONTH)

    private fun solarCalendar(epochMillis: Long, zone: ZoneId): IcuCalendar =
        IcuCalendar.getInstance(solarZone(zone), solarLocale).apply {
            timeInMillis = epochMillis
        }

    fun solarPart(epochMillis: Long, zone: ZoneId, skeleton: String): String =
        IcuDateFormat.getInstanceForSkeleton(skeleton, solarLocale).apply {
            timeZone = solarZone(zone)
        }.format(Date(epochMillis))

    private fun solarZone(zone: ZoneId): IcuTimeZone =
        IcuTimeZone.getTimeZone(TimeZone.getTimeZone(zone).id)
}
