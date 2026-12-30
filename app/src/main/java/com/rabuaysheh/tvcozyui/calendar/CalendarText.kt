package com.rabuaysheh.tvcozyui.calendar

import com.rabuaysheh.tvcozyui.home.DateLine
import com.rabuaysheh.tvcozyui.home.HomeFormat
import com.rabuaysheh.tvcozyui.prayer.Countdown
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.util.Locale

/**
 * 0.10.0: the calendar's words in English or Arabic (the calendar's own Language setting), as in the
 * approved mock. Names come from java.time; Arabic gets Arabic-Indic digits. Hijri is Umm al-Qura.
 */
class CalendarText(val arabic: Boolean) {
    private val locale: Locale = if (arabic) Locale.forLanguageTag("ar") else Locale.UK

    val title = if (arabic) "تقويم العائلة" else "Family calendar"
    val subtitle = if (arabic) "Family calendar" else "تقويم العائلة"
    val week = if (arabic) "أسبوع" else "Week"
    val month = if (arabic) "شهر" else "Month"
    val today = if (arabic) "اليوم" else "Today"
    val nothing = if (arabic) "لا توجد مواعيد" else "Nothing planned"
    val allDay = if (arabic) "طوال اليوم" else "All day"
    val hijri = if (arabic) "التاريخ الهجري" else "Hijri dates"
    val language = if (arabic) "اللغة" else "Language"
    val back = if (arabic) "رجوع: يغلق اللوحة ثم الشاشة الرئيسية" else "Back: close panel, then Home"
    val connect = if (arabic) "ربط تقويم Google" else "Connect Google Calendar"
    val allow = if (arabic) "السماح بقراءة التقويم" else "Allow calendar access"
    val retry = if (arabic) "حاول مرة أخرى" else "Try again"
    val connecting = if (arabic) "جارٍ الاتصال…" else "Connecting…"
    val settings = if (arabic) "إعدادات التقويم" else "Calendar settings"
    val previous = if (arabic) "السابق" else "Previous"
    val next = if (arabic) "التالي" else "Next"

    fun theme(name: String) =
        if (arabic) "الألوان تتبع سمة الشاشة الرئيسية: $name. غيّرها من الإعدادات."
        else "Colours follow the Home theme: $name. Change it in Home Settings."

    fun updated(at: LocalTime) = if (arabic) "آخر تحديث ${time(at)}" else "Updated ${time(at)}"
    fun offline(at: LocalTime) = if (arabic) "لا يوجد إنترنت · مواعيد ${time(at)}" else "No internet · events from ${time(at)}"
    fun offlineNoCopy() = if (arabic) "لا يوجد إنترنت" else "No internet"
    fun failed(reason: String) = if (arabic) "رفض Google: $reason" else "Google said: $reason"
    fun more(n: Int) = if (arabic) "+${num(n)} أخرى" else "+$n more"

    fun num(n: Int): String = if (arabic) Countdown.toArabicIndic(n.toString()) else n.toString()

    /** "8:00 PM" / "٨:٠٠ م"; null = all day. [short]: "8 PM" on the hour (the Home chip, 0.10.4). */
    fun time(t: LocalTime?, short: Boolean = false): String {
        if (t == null) return allDay
        val s = if (short && t.minute == 0) HomeFormat.clock(t).substringBefore(':') else HomeFormat.clock(t)
        return if (arabic) Countdown.toArabicIndic(s) + if (t.hour < 12) " ص" else " م" else "$s ${HomeFormat.amPm(t)}"
    }

    fun weekday(d: LocalDate, long: Boolean = true): String =
        d.dayOfWeek.getDisplayName(if (long || arabic) TextStyle.FULL else TextStyle.SHORT, locale)

    fun monthName(m: YearMonth, short: Boolean = false): String =
        m.month.getDisplayName(if (short && !arabic) TextStyle.SHORT else TextStyle.FULL_STANDALONE, locale)
            .let { if (it.all { c -> c.isDigit() }) m.month.getDisplayName(TextStyle.FULL, locale) else it }

    fun monthYear(m: YearMonth) = "${monthName(m)} ${num(m.year)}"

    /** "Monday 28 December" / "الاثنين ٢٨ ديسمبر". */
    fun dayHeading(d: LocalDate) = "${weekday(d)} ${num(d.dayOfMonth)} ${monthName(YearMonth.from(d))}"

    companion object {
        /** "٢٤ جمادى الآخرة ١٤٤٨", or null outside the Umm al-Qura table. */
        fun hijriLong(d: LocalDate): String? = DateLine.hijri(d)

        /** The small Hijri number in a day cell: "١٣", or "١ رجب" on the first of a Hijri month. */
        fun hijriCell(d: LocalDate, withMonth: Boolean = false): String? = runCatching {
            val h = HijrahDate.from(d)
            val day = h.get(ChronoField.DAY_OF_MONTH)
            val name = DateLine.HIJRI_MONTHS[h.get(ChronoField.MONTH_OF_YEAR) - 1]
            Countdown.toArabicIndic(if (withMonth || day == 1) "$day $name" else "$day")
        }.getOrNull()
    }
}
