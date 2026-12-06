package app.bloomling.domain

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

/** The language the app speaks right now (set from the activity's locale). */
object Lang { @Volatile var ru = true }

fun tr(ru: String, en: String) = if (Lang.ru) ru else en

fun plural(n: Long, one: String, few: String, many: String): String {
    val a = abs(n) % 100; val b = a % 10
    return if (a in 11..14) many else when (b) { 1L -> one; 2L, 3L, 4L -> few; else -> many }
}

fun count(n: Int, one: String, few: String, many: String, en1: String, enN: String) =
    if (Lang.ru) "$n ${plural(n.toLong(), one, few, many)}" else "$n ${if (n == 1) en1 else enN}"

fun days(n: Int) = count(n, "день", "дня", "дней", "day", "days")
fun years(n: Int) = count(n, "год", "года", "лет", "year", "years")

/** Minutes of the day as «23:40». */
fun hm(min: Int): String { val m = ((min % 1440) + 1440) % 1440; return "%d:%02d".format(m / 60, m % 60) }



val MONTHS = listOf("январь", "февраль", "март", "апрель", "май", "июнь", "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь")
val MONTHS_OF = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private val WD = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")
private val WD_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
val WD_SHORT = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
val WD_SHORT_EN = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

fun monthName(m: Int) = if (Lang.ru) MONTHS[m - 1].replaceFirstChar { it.uppercase() } else MONTHS_EN[m - 1]

/** «14 марта» / «14 March», with the year when it isn't this one. */
fun date(day: Long, today: Long = LocalDate.now().toEpochDay()): String {
    val d = LocalDate.ofEpochDay(day)
    val y = if (d.year != LocalDate.ofEpochDay(today).year) " ${d.year}" else ""
    return if (Lang.ru) "${d.dayOfMonth} ${MONTHS_OF[d.monthValue - 1]}$y" else "${d.dayOfMonth} ${MONTHS_EN[d.monthValue - 1]}$y"
}

fun weekday(day: Long): String {
    val i = LocalDate.ofEpochDay(day).dayOfWeek.value - 1
    return if (Lang.ru) WD[i].replaceFirstChar { it.uppercase() } else WD_EN[i]
}

fun monday(day: Long): Long = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()

/** «через 3 дня», «завтра», «сегодня». */
fun inDays(n: Int) = when {
    n <= 0 -> tr("сегодня", "today")
    n == 1 -> tr("завтра", "tomorrow")
    else -> tr("через ", "in ") + days(n)
}

/** A name that may wrap after its hyphen («Колокольчик-|тихоня») instead of in the middle of a word. */
fun soft(s: String) = s.replace("-", "-​")
