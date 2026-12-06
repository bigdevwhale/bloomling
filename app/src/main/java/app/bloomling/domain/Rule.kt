package app.bloomling.domain

/** What the last seven days looked like: counts of days, not of marks. */
data class Week(
    val days: Int,
    val twice: Int,
    val moods: Map<Mood, Int>,
    val shades: Map<Shade, Int>,
    val tags: Map<Tag, Int>,
    val energy: Double,
    val notes: Int,
    val photos: Int,
    /** For arcs: the first and the last day each mood was seen (days ago reversed: 0 = oldest). */
    val first: Map<Mood, Int>,
    val last: Map<Mood, Int>,
) {
    val distinctMoods get() = moods.count { it.value > 0 }
    val distinctShades get() = shades.count { it.value > 0 }
    val same get() = moods.values.maxOrNull() ?: 0
    val top: Mood? get() = moods.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

    companion object {
        /** The seven days ending with [today]. */
        fun of(marks: List<Mark>, today: Long): Week {
            val from = today - 6
            val inWeek = marks.filter { it.day in from..today }
            val byDay = inWeek.groupBy { it.day }
            fun <K> daysWith(f: (Mark) -> Collection<K>): Map<K, Int> {
                val m = HashMap<K, Int>()
                for ((_, ms) in byDay) for (k in ms.flatMap(f).toSet()) m[k] = (m[k] ?: 0) + 1
                return m
            }
            val first = HashMap<Mood, Int>(); val last = HashMap<Mood, Int>()
            for (d in from..today) for (m in byDay[d].orEmpty()) {
                val i = (d - from).toInt()
                if (m.mood !in first) first[m.mood] = i
                last[m.mood] = i
            }
            return Week(
                days = byDay.size,
                twice = byDay.count { it.value.size >= 2 },
                moods = daysWith { listOf(it.mood) },
                shades = daysWith { listOf(it.shade) },
                tags = daysWith { it.tags },
                energy = if (inWeek.isEmpty()) 3.0 else inWeek.map { it.energy }.average(),
                notes = byDay.count { (_, ms) -> ms.any { it.note.isNotBlank() } },
                photos = byDay.count { (_, ms) -> ms.any { it.photo.isNotBlank() } },
                first = first, last = last,
            )
        }
    }
}

/**
 * A species' condition, like `mood:SAD>=2 & shade:LAZY>=2` or `arc:SAD>JOY & energy<=2`.
 * Clauses: mood: shade: tag: (days with), energy<= / energy>= (average), arc:A>B (A then later B),
 * notes photos moods shades same days twice (>= n).
 */
class Rule(val clauses: List<Clause>) {
    sealed class Clause {
        abstract fun ok(w: Week): Boolean
        data class Count(val what: String, val key: String, val op: String, val n: Double) : Clause() {
            override fun ok(w: Week): Boolean {
                val v: Double = when (what) {
                    "mood" -> (w.moods[Mood.valueOf(key)] ?: 0).toDouble()
                    "shade" -> (w.shades[Shade.valueOf(key)] ?: 0).toDouble()
                    "tag" -> (w.tags[Tag.valueOf(key)] ?: 0).toDouble()
                    "energy" -> w.energy
                    "notes" -> w.notes.toDouble()
                    "photos" -> w.photos.toDouble()
                    "moods" -> w.distinctMoods.toDouble()
                    "shades" -> w.distinctShades.toDouble()
                    "same" -> w.same.toDouble()
                    "days" -> w.days.toDouble()
                    "twice" -> w.twice.toDouble()
                    else -> return false
                }
                return when (op) { ">=" -> v >= n; "<=" -> v <= n; ">" -> v > n; "<" -> v < n; "=" , "==" -> v == n; else -> false }
            }
        }
        data class Arc(val a: Mood, val b: Mood) : Clause() {
            override fun ok(w: Week): Boolean {
                val fa = w.first[a] ?: return false
                val lb = w.last[b] ?: return false
                return lb > fa
            }
        }
        data object Never : Clause() { override fun ok(w: Week) = false }
    }

    fun ok(w: Week) = clauses.isNotEmpty() && clauses.all { it.ok(w) }

    /** The moods this rule asks for, to explain why a guest came. */
    val moods: List<Mood> get() = clauses.mapNotNull { c ->
        when (c) { is Clause.Count -> if (c.what == "mood") Mood.valueOf(c.key) else null; is Clause.Arc -> c.b; else -> null }
    }

    /** How hard the rule is to meet, roughly: the sum of what it asks. Easier ones come first for a newcomer. */
    val weight: Double get() = clauses.sumOf { c ->
        when (c) {
            is Clause.Count -> when (c.what) { "energy" -> 1.0; "days" -> c.n / 2; else -> c.n }
            is Clause.Arc -> 2.5
            Clause.Never -> 99.0
        }
    }

    companion object {
        private val COUNT = Regex("""^(mood|shade|tag):([A-Z]+)\s*(>=|<=|==|=|>|<)\s*(\d+(?:\.\d+)?)$""")
        private val PLAIN = Regex("""^(energy|notes|photos|moods|shades|same|days|twice)\s*(>=|<=|==|=|>|<)\s*(\d+(?:\.\d+)?)$""")
        private val ARC = Regex("""^arc:([A-Z]+)\s*>\s*([A-Z]+)$""")

        fun parse(s: String): Rule = Rule(s.split('&').map { it.trim() }.filter { it.isNotEmpty() }.map(::clause))

        fun clause(s: String): Clause {
            COUNT.find(s)?.let { m ->
                val (what, key, op, n) = m.destructured
                val valid = when (what) {
                    "mood" -> Mood.entries.any { it.name == key }
                    "shade" -> Shade.entries.any { it.name == key }
                    else -> Tag.entries.any { it.name == key }
                }
                return if (valid) Clause.Count(what, key, op, n.toDouble()) else Clause.Never
            }
            PLAIN.find(s)?.let { m -> val (what, op, n) = m.destructured; return Clause.Count(what, "", op, n.toDouble()) }
            ARC.find(s)?.let { m ->
                val (a, b) = m.destructured
                val ma = Mood.entries.firstOrNull { it.name == a }; val mb = Mood.entries.firstOrNull { it.name == b }
                return if (ma != null && mb != null) Clause.Arc(ma, mb) else Clause.Never
            }
            return Clause.Never
        }
    }
}
