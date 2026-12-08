package app.bloomling.domain

import java.time.LocalDate

/** The chronicle of a year: what the garden and the valley saw. */
data class Year(
    val year: Int,
    val days: Int,
    val moods: Map<Mood, Int>,
    val flower: Pair<Mood, Shade>?,
    val bestMonth: Int?,
    val notes: Int,
    val photos: Int,
    val met: Int,
    val friends: Int,
    val firstGuest: String?,
    val brightest: Mark?,
)

object Chronicle {
    fun years(w: World): List<Int> = w.marks.map { LocalDate.ofEpochDay(it.day).year }.distinct().sortedDescending()

    fun of(w: World, year: Int): Year {
        val ms = w.marks.filter { LocalDate.ofEpochDay(it.day).year == year }
        val byDay = ms.groupBy { it.day }
        val dayFlowers = byDay.values.mapNotNull { dayMark(it) }   // the day's flower (#3)
        val moods = dayFlowers.groupingBy { it.mood }.eachCount()
        val flower = dayFlowers.groupingBy { it.mood to it.shade }.eachCount().maxByOrNull { it.value }?.key
        val months = dayFlowers.groupBy { LocalDate.ofEpochDay(it.day).monthValue }
            .filter { it.value.size >= 5 }
            .maxByOrNull { (_, l) -> l.count { it.mood.good }.toDouble() / l.size }?.key
        val metYear = w.met.filter { LocalDate.ofEpochDay(it.value).year == year }
        val first = metYear.minByOrNull { it.value }?.key
        val brightest = ms.filter { it.mood == Mood.JOY && it.note.isNotBlank() }.maxByOrNull { it.energy * 1000 + it.note.length }
        return Year(
            year, byDay.size, moods, flower, months,
            byDay.count { (_, l) -> l.any { it.note.isNotBlank() } },
            byDay.count { (_, l) -> l.any { it.photo.isNotBlank() } },
            metYear.size,
            w.pets.count { Engine.level(it.trust) >= 2 },
            first, brightest,
        )
    }
}
