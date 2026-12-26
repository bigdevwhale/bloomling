package app.bloomling.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** What happened after a mark: the companion's answer and everything it brought. */
data class Reaction(
    val line: String,
    val pose: Int,
    val help: String?,
    val dew: Int,
    val flower: String,
    val guest: Boolean,
    val letter: Boolean,
    val badges: List<String>,
    /** The trust level the companion just reached, or -1. */
    val level: Int,
    /** The week gathered into a bouquet with this mark. */
    val bouquet: Boolean = false,
    /** The first mark of the day: the flower is planted and the companion goes for its walk. */
    val first: Boolean = true,
)

/** The pictures on every resident's sheet. */
object Pose {
    const val SIT = 0
    const val HAPPY = 1
    const val CARE = 2
    const val ASLEEP = 3
}

/** A part of the valley. */
data class Area(val key: String, val ru: String, val en: String, val opens: Int) {
    val title get() = tr(ru, en)
    val pic get() = "area_$key"
}

object Engine {
    /** Trust needed for each level: знакомый, приятель, друг (builds a house), родная душа (tells its story). */
    val LEVELS = intArrayOf(0, 12, 40, 100)
    val LEVEL_RU = listOf("Знакомый", "Приятель", "Друг", "Родная душа")
    val LEVEL_EN = listOf("Acquaintance", "Pal", "Friend", "Kindred spirit")
    fun level(trust: Int) = LEVELS.indexOfLast { trust >= it }.coerceAtLeast(0)
    /** How far the pet is toward its next level (0..1) and at most how many evenings are left; null at the last level. */
    fun toNext(p: Pet): Pair<Float, Int>? {
        val l = level(p.trust)
        if (l >= LEVELS.size - 1) return null
        val a = LEVELS[l]; val b = LEVELS[l + 1]
        return (p.trust - a).toFloat() / (b - a) to (b - p.trust + 1) / 2
    }
    fun levelName(l: Int) = tr(LEVEL_RU[l], LEVEL_EN[l])

    const val PER_AREA = 8
    val AREAS = listOf(
        Area("meadow", "Луг", "Meadow", 0), Area("brook", "Ручей", "Brook", 5), Area("grove", "Роща", "Grove", 12),
        Area("hills", "Холмы", "Hills", 20), Area("lake", "Озеро", "Lake", 30), Area("rocks", "Скалы", "Rocks", 40),
    )
    fun openAreas(w: World) = AREAS.count { w.pets.size >= it.opens }.coerceAtLeast(1)
    fun capacity(w: World) = openAreas(w) * PER_AREA

    /** Which moods pull which gifts, for the guests that come when nothing else fits. */
    private val PULL = mapOf(
        Mood.JOY to listOf(Gift.THANKS, Gift.PLAY, Gift.PEOPLE, Gift.DREAM, Gift.MAKE),
        Mood.CALM to listOf(Gift.QUIET, Gift.THOUGHT, Gift.WONDER, Gift.MAKE),
        Mood.LOVE to listOf(Gift.KIND, Gift.PEOPLE, Gift.THANKS, Gift.MEMORY),
        Mood.SPARK to listOf(Gift.MAKE, Gift.DREAM, Gift.WONDER, Gift.COURAGE, Gift.PLAY),
        Mood.SAD to listOf(Gift.REST, Gift.KIND, Gift.MEMORY, Gift.QUIET),
        Mood.ANXIOUS to listOf(Gift.WORRY, Gift.QUIET, Gift.BODY, Gift.COURAGE),
        Mood.ANGRY to listOf(Gift.STEAM, Gift.BODY, Gift.COURAGE, Gift.PLAY),
        Mood.APATHY to listOf(Gift.REST, Gift.KIND, Gift.BODY, Gift.WONDER),
    )

    fun hard(m: Mark) = !m.mood.good || m.energy <= 1

    /** The guest stays a silhouette until the day is told: a mark on or after the day it came. */
    fun guestHidden(w: World) = w.guest?.let { g -> w.marks.none { it.day >= g.came } } ?: false

    private fun rnd(vararg k: Long): Long {
        var h = 1469598103934665603L
        for (x in k) { h = h xor x; h *= 1099511628211L }
        return abs(h)
    }

    fun now() = System.currentTimeMillis()
    fun dayOf(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    fun at(day: Long, min: Int) = LocalDate.ofEpochDay(day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + min * 60_000L

    // ——— the companion ———

    /** A greeting for the hour (#16): nobody can tell in the morning how the day went. */
    fun greet(hour: Int) = when (hour) {
        in 5..11 -> tr("Как ты?", "How are you?")
        in 12..16 -> tr("Как настроение?", "How are you feeling?")
        else -> tr("Как прошёл день?", "How was the day?")
    }

    /** The question of the day, asked by the companion. */
    fun question(w: World, day: Long): String {
        val p = w.buddy ?: return tr("Как прошёл день?", "How was the day?")
        val qs = Catalog.sp(p.species)?.gift?.text?.questions.orEmpty()
        if (qs.isEmpty()) return tr("Как прошёл день?", "How was the day?")
        return qs[(rnd(day, p.species.hashCode().toLong()) % qs.size).toInt()].text
    }

    /** What the companion says to an answer (#12); an answer can be about anything, so the words stay quiet. */
    private val HEARD = listOf(
        Words("Спасибо. Теперь я знаю тебя чуточку лучше.", "Thank you. Now I know you a little better."),
        Words("Запомню. Мне важно такое о тебе знать.", "I'll remember. Things like that about you matter to me."),
        Words("Хорошо, что мы об этом поговорили.", "I'm glad we talked about it."),
        Words("Я ещё подумаю об этом на прогулке.", "I'll think about it on my walk."),
        Words("Люблю, когда ты мне что-нибудь рассказываешь.", "I love it when you tell me things."),
        Words("Сохраню твой ответ в книге, рядом с этим днём.", "I'll keep your answer in the book, next to this day."),
    )

    /**
     * Answers the question of [day] (#12), with no flower planted. The first answer of today brings the companion closer;
     * a changed one is only rewritten. Returns the companion's reply, or null when nothing new was heard.
     */
    fun answer(w0: World, text: String, day: Long, today: Long, at: Long = now()): Pair<World, Reaction?> {
        val t = text.trim()
        if (t.isEmpty()) return w0 to null
        val old = w0.answerOn(day)
        if (old != null) return w0.copy(answers = w0.answers.map { if (it.day == day) it.copy(text = t) else it }) to null
        if (day != today) return w0 to null
        val buddy = w0.buddy
        var w = w0.copy(answers = w0.answers + Answer(day, at, question(w0, day), t, buddy?.species.orEmpty()))
        var level = -1
        var dew = 0
        if (w.count("answerDay") != day.toInt()) { // an answer deleted and written again is not a second one
            dew = 2
            w = earn(w.copy(counters = w.counters + ("answerDay" to day.toInt())), dew)
            if (buddy != null) trust(w, buddy.id, 2, today).let { (w2, l) -> w = w2; level = l }
        }
        w = tick(w, today)
        val pose = if (w.flower(day)?.let { hard(it) } == true) Pose.CARE else Pose.HAPPY
        return w to Reaction(HEARD[(rnd(day, 23) % HEARD.size).toInt()].text, pose, null, dew, "", false, false,
            (w.badges.keys - w0.badges.keys).toList(), level, first = false)
    }

    fun deleteAnswer(w: World, day: Long) = w.copy(answers = w.answers.filter { it.day != day })

    /** Until this hour of the night the evening is not over: a day not told yet is told as yesterday (#10). */
    const val LATE = 5

    /** The day a talk starts with: after midnight it is still yesterday, unless yesterday is told or the garden is brand new (#10). */
    fun dayToTell(w: World, today: Long, hour: Int) =
        if (hour < LATE && w.marks.any { it.day < today } && w.marksOn(today - 1).isEmpty() && w.marksOn(today).isEmpty()) today - 1 else today

    /** The companion is on its walk: from the evening of the day until the small hours are over. */
    fun out(w: World, today: Long, hour: Int): Boolean {
        val d = w.walk?.day ?: return false
        return (d == today && (hour >= 17 || hour < LATE)) || (d == today - 1 && hour < LATE)
    }

    // ——— marks ———

    fun mark(w0: World, m0: Mark, today: Long, late: Boolean = false): Pair<World, Reaction> {
        var w = w0
        val buddy = w.buddy
        val m = m0.copy(id = w.nextId, by = buddy?.species.orEmpty())
        val before = w.marksOn(m.day)
        val firstToday = before.isEmpty()
        val firstNote = m.note.isNotBlank() && before.none { it.note.isNotBlank() }
        val firstPhoto = m.photo.isNotBlank() && before.none { it.photo.isNotBlank() }
        var dew = when { firstToday -> 3; before.size <= 3 -> 1; else -> 0 }
        if (firstNote) dew += 2
        if (firstPhoto) dew += 1
        w = w.copy(marks = (w.marks + m).sortedBy { it.at }, nextId = w.nextId + 1)
        w = earn(w, dew)
        // the companion grows closer: being there for the day, and hearing the answer
        var level = -1
        if (buddy != null) {
            var plus = 0
            if (buddy.sat != m.day) plus += 2
            if (firstNote) plus += 2
            if (plus > 0) {
                val (w2, l) = trust(w, buddy.id, plus, m.day)
                w = w2.copy(pets = w2.pets.map { if (it.id == buddy.id) it.copy(sat = m.day) else it })
                level = l
            }
        }
        val sp = buddy?.let { Catalog.sp(it.species) }
        val lines = sp?.gift?.text?.react?.get(m.mood).orEmpty()
        val line = if (lines.isEmpty()) tr("Я рядом.", "I'm here.") else lines[(rnd(m.id, m.day) % lines.size).toInt()].text
        val pose = when {
            m.mood.good && m.energy >= 3 -> Pose.HAPPY
            hard(m) -> Pose.CARE
            else -> Pose.SIT
        }
        val helps = sp?.gift?.text?.help.orEmpty()
        val help = if (hard(m) && helps.isNotEmpty()) helps[(rnd(m.id, 7) % helps.size).toInt()].text else null
        // a letter from a good day, on a hard one
        val lettersBefore = w.letters.size
        if (hard(m)) w = letter(w, today)
        // the companion's walk tonight: far on a day with a line. Yesterday told this morning (#2) sends no walk;
        // told past midnight ([late], #10) it is still the same evening.
        if (buddy != null && (m.day >= today || (late && (w.walk?.day ?: 0) <= m.day))) {
            val wk = w.walk
            if (wk == null || wk.day != m.day) {
                if (wk != null) w = walkBack(w) // a postcard never read: its find is kept anyway
                w = w.copy(walk = walk(w, m.day, m.note.isNotBlank(), buddy))
            } else if (!wk.far && m.note.isNotBlank()) w = w.copy(walk = walk(w, m.day, true, buddy))
        }
        // seven told days since the last bouquet gather into one
        val since = w.bouquets.lastOrNull() ?: Long.MIN_VALUE
        val bouquet = firstToday && w.marks.map { it.day }.filter { it in (since + 1)..m.day }.distinct().size >= 7
        if (bouquet) w = w.copy(bouquets = w.bouquets + m.day)
        val guestBefore = w.guest
        val hiddenBefore = guestHidden(w0) // before this mark: the mark itself is what reveals it
        w = tick(w, today)
        val newBadges = w.badges.keys - w0.badges.keys
        val guest = w.guest != null && (w.guest != guestBefore || (hiddenBefore && !guestHidden(w)))
        return w to Reaction(line, pose, help, dew, Flowers.name(m.mood, m.shade), guest,
            w.letters.size > lettersBefore, newBadges.toList(), level, bouquet, firstToday)
    }

    // ——— the walk ———

    /** Plans the companion's walk for the evening of [day]: the area, who it meets there and what it brings back. */
    fun walk(w: World, day: Long, far: Boolean, buddy: Pet): Walk {
        val open = openAreas(w)
        val half = (open + 1) / 2
        val areas = if (far && open > 1) (half until open).toList().ifEmpty { listOf(open - 1) } else (0 until half).toList()
        val r = rnd(day, buddy.id, if (far) 3 else 5)
        val area = areas[(r % areas.size).toInt()]
        val others = w.pets.filter { it.id != buddy.id }
        val here = others.filter { it.area == area }.ifEmpty { others }
        val met = here.getOrNull(((r / 7) % here.size.coerceAtLeast(1)).toInt())?.species
            ?: w.met.keys.filter { it != buddy.species }.sorted().let { it.getOrNull(((r / 7) % it.size.coerceAtLeast(1)).toInt()) }.orEmpty()
        val rare = (Shop.hats + Shop.decor).map { it.key }.filter { it !in w.owned }
        val treats = Treat.entries
        val find = if (far && rare.isNotEmpty() && r % 2 == 0L) rare[((r / 11) % rare.size).toInt()]
            else treats[((r / 13) % treats.size).toInt()].name
        return Walk(day, far, area, met, find)
    }

    /** The companion is back: its find is kept, and a little dew with it. */
    fun walkBack(w: World): World {
        val wk = w.walk ?: return w
        val f = wk.find
        val got = when {
            f.startsWith("hat_") || f.startsWith("decor_") -> if (f in w.owned) w else w.copy(owned = w.owned + f)
            f.isNotEmpty() -> w.copy(treats = w.treats + (f to (w.treats[f] ?: 0) + 1))
            else -> w
        }
        return earn(got.copy(walk = null), 3)
    }

    /** A line of a good day some time ago, for the companion to remember on its way back; bad days are left alone (#18). */
    fun memory(w: World, today: Long): Mark? {
        val old = w.marks.filter { it.note.isNotBlank() && it.day <= today - 7 && it.mood.good && it.day !in w.forgot && goodDay(w.marksOn(it.day)) }
        if (old.isEmpty()) return null
        return old[(rnd(today, 41) % old.size).toInt()]
    }

    /** The user asked not to be reminded of [day] any more (#18), or changed their mind. */
    fun forget(w: World, day: Long, yes: Boolean) = w.copy(forgot = if (yes) (w.forgot + day).distinct() else w.forgot - day)

    /** The flowers of the last bouquet: one per told day, the seven days up to [day]. */
    fun bouquetOf(w: World, day: Long): List<Mark> {
        val prev = w.bouquets.filter { it < day }.maxOrNull() ?: Long.MIN_VALUE
        return w.marks.map { it.day }.filter { it in (prev + 1)..day }.distinct().sorted().takeLast(7).mapNotNull { w.flower(it) }
    }

    fun addOwn(w: World, t: OwnTag) = if (t.name.isBlank() || w.settings.own.any { it.name.equals(t.name, true) }) w
        else w.copy(settings = w.settings.copy(own = w.settings.own + t))
    fun dropOwn(w: World, name: String) = w.copy(settings = w.settings.copy(own = w.settings.own.filter { it.name != name }))

    /** Renames or repaints one's own thing; its old marks follow the new name (#5). */
    fun editOwn(w: World, old: String, t: OwnTag): World {
        val name = t.name.trim()
        if (name.isEmpty() || (name != old && w.settings.own.any { it.name.equals(name, true) })) return w
        return w.copy(
            settings = w.settings.copy(own = w.settings.own.map { if (it.name == old) OwnTag(name, t.pic) else it }),
            marks = if (name == old) w.marks else w.marks.map { m -> if (old in m.own) m.copy(own = m.own.map { if (it == old) name else it }) else m },
        )
    }

    /** A built-in thing renamed, repainted or put back as it was (#5). */
    fun editTag(w: World, t: Tag, edit: OwnTag?): World {
        val e = edit?.takeIf { (it.name.isNotBlank() && it.name.trim() != t.title) || (it.pic.isNotBlank() && it.pic != t.pic) }
            ?.let { OwnTag(it.name.trim().takeIf { n -> n != t.title }.orEmpty(), it.pic.takeIf { p -> p != t.pic }.orEmpty()) }
        return w.copy(settings = w.settings.copy(tagEdits = if (e == null) w.settings.tagEdits - t.name else w.settings.tagEdits + (t.name to e)))
    }

    fun hideTag(w: World, t: Tag, hide: Boolean) = w.copy(settings = w.settings.copy(
        hidden = if (hide) (w.settings.hidden + t.name).distinct() else w.settings.hidden - t.name))

    /** One's own feeling or state, filed under a mood (#5). */
    fun addFeel(w: World, f: OwnFeel): World {
        val name = f.name.trim()
        if (name.isEmpty() || w.settings.feels.any { it.name.equals(name, true) } || Feelings.all.any { it.title.equals(name, true) }) return w
        return w.copy(settings = w.settings.copy(feels = w.settings.feels + OwnFeel(name, f.mood)))
    }
    fun dropFeel(w: World, name: String) = w.copy(settings = w.settings.copy(feels = w.settings.feels.filter { it.name != name }))

    /**
     * A rest (#5): from [today] the garden waits – no reminders, the guest at the gate stays, the days off are kept
     * as rest in the calendar. Ending it brings everything back as it was left.
     */
    fun rest(w: World, on: Boolean, today: Long): World {
        val s = w.settings
        if (on) return if (s.restFrom > 0) w else w.copy(settings = s.copy(restFrom = today))
        if (s.restFrom == 0L) return w
        val told = w.marks.map { it.day }.toSet()
        val off = (s.restFrom until today).filter { it !in told }
        val g = w.guest?.let { it.copy(until = maxOf(it.until, today + 2)) }
        return w.copy(settings = s.copy(restFrom = 0), rest = (w.rest + off).distinct().sorted(), guest = g)
    }
    fun resting(w: World) = w.settings.restFrom > 0

    fun editMark(w: World, m: Mark) = w.copy(marks = w.marks.map { if (it.id == m.id) m else it })
    fun deleteMark(w: World, id: Long) = w.copy(marks = w.marks.filter { it.id != id })

    private fun earn(w: World, n: Int) = if (n <= 0) w else w.copy(dew = w.dew + n, dewAll = w.dewAll + n)

    /** Adds trust to a pet; returns the new level if it went up, else -1. A friend builds its house. */
    fun trust(w: World, id: Long, plus: Int, today: Long): Pair<World, Int> {
        val p = w.pet(id) ?: return w to -1
        val was = level(p.trust)
        val t = p.trust + plus
        val now = level(t)
        val np = p.copy(trust = t, house = p.house || now >= 2)
        return w.copy(pets = w.pets.map { if (it.id == id) np else it }) to (if (now > was) now else -1)
    }

    // ——— guests ———

    /** What called a guest: the week's pattern its rule asked for, in words (shown after «Что позвало в гости:»). */
    fun why(sp: Species): String {
        val parts = sp.rule.clauses.mapNotNull { c ->
            when (c) {
                is Rule.Clause.Count -> when (c.what) {
                    "mood" -> when (Mood.valueOf(c.key)) {
                        Mood.JOY -> tr("радостные дни", "joyful days"); Mood.CALM -> tr("спокойные дни", "calm days")
                        Mood.LOVE -> tr("дни нежности", "tender days"); Mood.SPARK -> tr("дни вдохновения", "inspired days")
                        Mood.SAD -> tr("грустные дни", "sad days"); Mood.ANXIOUS -> tr("тревожные дни", "anxious days")
                        Mood.ANGRY -> tr("злые дни", "angry days"); Mood.APATHY -> tr("дни апатии", "days of apathy")
                    }
                    "shade" -> tr("${Shade.valueOf(c.key).ru} настроение", "a ${Shade.valueOf(c.key).en} mood")
                    "tag" -> when (Tag.valueOf(c.key)) {
                        Tag.SLEPT -> tr("дни, когда удалось выспаться", "days of good sleep")
                        Tag.PEOPLE -> tr("дни с людьми", "days with people")
                        Tag.WORK -> tr("рабочие дни", "work days")
                        Tag.MOVE -> tr("дни с движением", "days with movement")
                        Tag.OUTSIDE -> tr("дни на воздухе", "days outdoors")
                        Tag.CREATE -> tr("дни, когда что-то делалось руками", "days of making")
                        Tag.HOME -> tr("дни дома", "days at home")
                        Tag.UNWELL -> tr("дни, когда нездоровилось", "days of feeling unwell")
                    }
                    "energy" -> if (c.op.startsWith("<")) tr("мало сил", "little energy") else tr("много сил", "plenty of energy")
                    "notes" -> tr("строки в дневнике", "lines in the diary")
                    "photos" -> tr("фотографии дней", "photos of the days")
                    "moods", "shades" -> tr("очень разные дни", "very different days")
                    "same" -> tr("ровные, похожие дни", "even, similar days")
                    "days" -> tr("отметки каждый день", "a mark every day")
                    "twice" -> tr("по две отметки за день", "two marks a day")
                    else -> null
                }
                is Rule.Clause.Arc -> tr("${c.a.ru.lowercase()}, а потом ${c.b.ru.lowercase()}", "${c.a.en.lowercase()}, and then ${c.b.en.lowercase()}")
                Rule.Clause.Never -> null
            }
        }.distinct()
        if (parts.isEmpty()) return tr("просто хорошая погода", "just the good weather")
        return parts.joinToString(tr(" и ", " and "))
    }

    private fun rarityWeight(r: Int) = when (r) { 0 -> 10; 1 -> 6; 2 -> 4; else -> 3 }

    /** A guest comes when the week's pattern calls one; nobody comes to an empty garden. */
    fun arrive(w0: World, today: Long): World {
        var w = w0
        val g = w.guest
        if (g != null && g.until < today) w = if (w.settings.restFrom > 0) w.copy(guest = g.copy(until = today)) else w.copy(guest = null)
        if (w.guest != null || w.lastGuest >= today) return w
        if (w.marks.none { it.day >= today - 2 }) return w
        if (!Catalog.loaded) return w
        val week = Week.of(w.marks, today)
        val season = Season.of(today)
        val here = w.pets.map { it.species }.toSet()
        val recent = w.visits.keys // species that came already, met
        val fits = Catalog.species.filter { s ->
            s.key !in here && (s.seasonOf == null || s.seasonOf == season) && s.rule.ok(week) &&
                (w.met[s.key]?.let { today - it > 10 } ?: true)
        }
        var pool = fits.filter { it.key !in recent }.ifEmpty { fits }
        var why: String? = null
        if (pool.isEmpty()) {
            // nothing fits exactly: every third day someone whose gift the week's mood pulls drops in
            if (today - w.lastGuest < 1) return w
            val top = week.top ?: return w
            val gifts = PULL.getValue(top)
            pool = Catalog.species.filter { s -> s.key !in here && s.rarity == 0 && s.gift in gifts && (s.seasonOf == null || s.seasonOf == season) }
            pool = pool.filter { it.key !in recent }.ifEmpty { pool }
            if (pool.isEmpty()) return w
            why = tr("${top.ru.lowercase()} этой недели", "this week's ${top.en.lowercase()}")
        }
        val total = pool.sumOf { rarityWeight(it.rarity) }
        var r = (rnd(today, w.nextId, 17) % total).toInt()
        val pick = pool.first { s -> r -= rarityWeight(s.rarity); r < 0 }
        return w.copy(
            guest = Guest(pick.key, today, today + 2, why ?: why(pick)),
            met = if (pick.key in w.met) w.met else w.met + (pick.key to today),
            visits = w.visits + (pick.key to (w.visits[pick.key] ?: 0) + 1),
            lastGuest = today,
        )
    }

    fun canInvite(w: World) = w.pets.size < AREAS.size * PER_AREA

    /** The guest moves into the valley: the first part with room. */
    fun invite(w: World, today: Long): World {
        val g = w.guest ?: return w
        if (!canInvite(w)) return w
        val sp = Catalog.sp(g.species) ?: return w
        val pet0 = Pet(w.nextId, g.species, sp.title, today)
        val placed = place(w.pets, pet0)
        val pets = w.pets + placed
        return bump(w.copy(pets = pets, guest = null, nextId = w.nextId + 1, companion = if (w.pets.isEmpty()) pet0.id else w.companion), "invite", today)
    }

    private fun place(pets: List<Pet>, p: Pet): Pet {
        for (a in AREAS.indices) {
            if (pets.size < AREAS[a].opens && a > 0) break
            val taken = pets.filter { it.area == a }.map { it.spot }.toSet()
            val free = (0 until PER_AREA).firstOrNull { it !in taken } ?: continue
            return p.copy(area = a, spot = free)
        }
        return p.copy(area = 0, spot = pets.size % PER_AREA)
    }

    fun letGo(w: World) = w.copy(guest = null)

    /** The first companion, chosen at the start. */
    fun first(w: World, species: String, today: Long): World {
        val sp = Catalog.sp(species) ?: return w
        val p = Pet(w.nextId, species, sp.title, today, area = 0, spot = 0)
        return w.copy(pets = listOf(p), companion = p.id, nextId = w.nextId + 1, met = w.met + (species to today),
            visits = w.visits + (species to 1), settings = w.settings.copy(onboarded = true))
    }

    fun setCompanion(w: World, id: Long) = if (w.pet(id) == null) w else w.copy(companion = id)

    /** Sends a resident away from the valley (not the companion). It may come again as a guest. */
    fun release(w: World, id: Long) = if (id == w.companion) w else w.copy(pets = w.pets.filter { it.id != id })

    fun rename(w: World, id: Long, name: String) = w.copy(pets = w.pets.map { if (it.id == id) it.copy(name = name.trim().take(24).ifEmpty { it.name }) else it })

    // ——— treats, the shop ———

    fun buyTreat(w: World, t: Treat): World = if (w.dew < t.price) w else w.copy(dew = w.dew - t.price, treats = w.treats + (t.name to (w.treats[t.name] ?: 0) + 1))

    fun buy(w: World, key: String): World {
        val it = Shop.item(key) ?: return w
        if (key in w.owned || w.dew < it.price) return w
        return w.copy(dew = w.dew - it.price, owned = w.owned + key)
    }

    /** Feeds a treat (one a day per resident); the favourite counts double and more. Returns (world, favourite?, level up). */
    fun feed(w: World, id: Long, t: Treat, today: Long): Triple<World, Boolean, Int> {
        val p = w.pet(id) ?: return Triple(w, false, -1)
        if (p.fed == today || (w.treats[t.name] ?: 0) <= 0) return Triple(w, false, -1)
        val fav = Catalog.sp(p.species)?.treat == t.name
        var w2 = w.copy(treats = w.treats + (t.name to (w.treats[t.name] ?: 0) - 1),
            pets = w.pets.map { if (it.id == id) it.copy(fed = today, tried = (it.tried + t.name).distinct()) else it })
        val (w3, l) = trust(w2, id, if (fav) 5 else 1, today)
        w2 = bump(w3, "treat", today)
        return Triple(w2, fav, l)
    }

    /** A pat in the valley: a little trust, once a day. */
    fun pat(w: World, id: Long, today: Long): Pair<World, Int> {
        if (w.count("pat:$id") .toLong() == today) return w to -1
        val (w2, l) = trust(w, id, 1, today)
        return bump(w2.copy(counters = w2.counters + ("pat:$id" to today.toInt())), "talk", today) to l
    }

    fun wear(w: World, id: Long, hat: String) = w.copy(pets = w.pets.map { if (it.id == id) it.copy(hat = if (it.hat == hat) "" else hat) else it })

    /** Moves a garden thing to any place on the ground (picture coordinates, bottom centre). */
    fun moveDecor(w: World, item: String, x: Float, y: Float): World {
        val nx = x.coerceIn(0.10f, 0.90f); val ny = y.coerceIn(0.43f, 0.88f)
        return if (w.placed.none { it.item == item }) w.copy(placed = w.placed + Placed(item, -1, nx, ny))
        else w.copy(placed = w.placed.map { if (it.item == item) it.copy(x = nx, y = ny) else it })
    }

    /** Puts a garden thing on a spot (or takes it away). */
    fun placeDecor(w: World, item: String, spot: Int?): World {
        val rest = w.placed.filter { it.item != item && (spot == null || it.spot != spot) }
        return w.copy(placed = if (spot == null) rest else rest + Placed(item, spot))
    }

    // ——— letters, herbarium ———

    private fun goodForLetter(m: Mark) = (m.mood.good || m.shade in setOf(Shade.GRATEFUL, Shade.PROUD, Shade.INSPIRED, Shade.TENDER)) &&
        (m.note.isNotBlank() || m.photo.isNotBlank())

    fun letter(w: World, today: Long): World {
        val last = w.letters.maxOfOrNull { it.day } ?: Long.MIN_VALUE
        if (today - last < 3) return w
        val sent = w.letters.map { it.mark }.toSet()
        val fit = w.marks.filter { it.day <= today - 14 && goodForLetter(it) && it.day !in w.forgot }
        val pool = fit.filter { it.id !in sent }.ifEmpty { fit }
        if (pool.isEmpty()) return w
        val m = pool[(rnd(today, 3) % pool.size).toInt()]
        val from = w.buddy?.species.orEmpty()
        return w.copy(letters = w.letters + Letter(w.nextId, today, from, m.id, (rnd(today, 5) % 3).toInt()), nextId = w.nextId + 1)
    }

    fun readLetter(w: World, id: Long, today: Long): World {
        val l = w.letters.firstOrNull { it.id == id } ?: return w
        val m = w.marks.firstOrNull { it.id == l.mark }
        val pressed = if (m != null && m.day !in w.pressed) w.pressed + m.day else w.pressed
        return w.copy(letters = w.letters.map { if (it.id == id) it.copy(read = true) else it }, pressed = pressed)
    }

    fun press(w: World, day: Long, today: Long): World =
        if (day in w.pressed) w.copy(pressed = w.pressed - day) else bump(w.copy(pressed = w.pressed + day), "press", today)

    // ——— counters, errands ———

    /** Counts something for this week's errands (and for good). */
    fun bump(w: World, key: String, today: Long): World {
        val wk = "$key:${monday(today)}"
        return w.copy(counters = w.counters + (wk to w.count(wk) + 1) + (key to w.count(key) + 1))
    }

    data class ErrandKind(val key: String, val ru: String, val en: String, val need: Int, val reward: Int)

    val ERRANDS = listOf(
        ErrandKind("days3", "Отметить настроение в три разных дня", "Mark your mood on three different days", 3, 8),
        ErrandKind("days5", "Отметить настроение в пять дней", "Mark your mood on five days", 5, 14),
        ErrandKind("notes2", "Ответить на два вопроса дня", "Answer two questions of the day", 2, 10),
        ErrandKind("notes4", "Ответить на четыре вопроса дня", "Answer four questions of the day", 4, 15),
        ErrandKind("photo", "Сохранить фото дня", "Keep a photo of the day", 1, 8),
        ErrandKind("twice", "Отметиться утром и вечером одного дня", "Mark the morning and the evening of one day", 1, 8),
        ErrandKind("tags", "Три дня отметить, что в них было", "Note what three days had in them", 3, 8),
        ErrandKind("treat", "Угостить кого-нибудь лакомством", "Give someone a treat", 1, 8),
        ErrandKind("treat3", "Угостить лакомствами троих", "Give treats three times", 3, 12),
        ErrandKind("valley", "Заглянуть в долину", "Visit the valley", 1, 6),
        ErrandKind("talk", "Погладить двоих жильцов долины", "Pat two residents of the valley", 2, 8),
        ErrandKind("press", "Засушить цветок хорошего дня", "Press the flower of a good day", 1, 8),
        ErrandKind("book", "Полистать книгу гостей", "Look through the book of guests", 1, 6),
        ErrandKind("evening", "Два вечера подряд отметить настроение после шести", "Mark your mood after six on two evenings", 2, 10),
    )

    fun errandKind(key: String) = ERRANDS.firstOrNull { it.key == key }

    private fun errandGot(w: World, key: String, today: Long): Int {
        val mon = monday(today)
        val ms = w.marks.filter { it.day in mon..mon + 6 }
        val byDay = ms.groupBy { it.day }
        fun c(k: String) = w.count("$k:$mon")
        return when (key) {
            "days3", "days5" -> byDay.size
            "notes2", "notes4" -> (byDay.filter { (_, l) -> l.any { it.note.isNotBlank() } }.keys + w.answers.map { it.day }.filter { it in mon..mon + 6 }).size
            "photo" -> byDay.count { (_, l) -> l.any { it.photo.isNotBlank() } }
            "twice" -> byDay.count { (_, l) -> l.size >= 2 }
            "tags" -> byDay.count { (_, l) -> l.any { it.tags.isNotEmpty() } }
            "treat", "treat3" -> c("treat")
            "valley" -> c("valley")
            "talk" -> c("talk")
            "press" -> c("press")
            "book" -> c("book")
            "evening" -> byDay.count { (d, l) -> l.any { it.at >= at(d, 18 * 60) } }
            else -> 0
        }
    }

    /** The week's three errands: chosen once a week, progress counted from what happened. */
    fun errands(w0: World, today: Long): World {
        var w = w0
        val mon = monday(today)
        if (w.week != mon) {
            val keys = ERRANDS.map { it.key }.sortedBy { rnd(mon, it.hashCode().toLong()) }
            val picked = mutableListOf<String>()
            for (k in keys) {
                if (picked.size == 3) break
                // not two of one family (days3 and days5)
                if (picked.any { it.take(4) == k.take(4) }) continue
                picked += k
            }
            w = w.copy(week = mon, errands = picked.map { k -> errandKind(k)!!.let { Errand(k, it.need, reward = it.reward) } })
        }
        return w.copy(errands = w.errands.map { e -> e.copy(got = errandGot(w, e.key, today).coerceAtMost(e.need)) })
    }

    fun claim(w: World, key: String): World {
        val e = w.errands.firstOrNull { it.key == key && it.done && !it.claimed } ?: return w
        return earn(w.copy(errands = w.errands.map { if (it.key == key) it.copy(claimed = true) else it }), e.reward)
    }

    // ——— insights ———

    private fun phrase(t: Tag) = when (t) {
        Tag.SLEPT -> tr("Когда удаётся выспаться", "When you get enough sleep")
        Tag.PEOPLE -> tr("Когда рядом люди", "When people are around")
        Tag.WORK -> tr("В рабочие дни", "On work days")
        Tag.MOVE -> tr("Когда есть движение", "On days with movement")
        Tag.OUTSIDE -> tr("Когда удаётся побыть на воздухе", "When you get outdoors")
        Tag.CREATE -> tr("Когда что-то делаешь своими руками", "When you make something")
        Tag.HOME -> tr("Когда день проходит дома", "When the day is spent at home")
        Tag.UNWELL -> tr("Когда нездоровится", "When you feel unwell")
    }

    private fun weatherPhrase(wt: Weather) = when (wt) {
        Weather.SUN -> tr("В ясные дни", "On sunny days")
        Weather.CLOUDS -> tr("В облачные дни", "On cloudy days")
        Weather.RAIN -> tr("В дождливые дни", "On rainy days")
        Weather.SNOW -> tr("В снежные дни", "On snowy days")
        Weather.STORM -> tr("В грозу", "In a storm")
        Weather.FOG -> tr("В туман", "In fog")
    }

    /** A good day: its marks are brighter than not on average (#3), not just its last one. */
    fun goodDay(l: List<Mark>) = l.isNotEmpty() && l.map { it.mood.score }.average() > 0

    /** One gentle line from the last eight weeks: which part of the days goes with better moods. */
    fun insight(w: World, today: Long): String {
        val days = w.marks.filter { it.day > today - 56 }.groupBy { it.day }
        if (days.size < 10) return ""
        fun good(l: List<Mark>) = goodDay(l)
        var best: Triple<Double, String, String>? = null
        for (t in Tag.entries) {
            val with = days.filter { (_, l) -> l.any { t in it.tags } }
            val without = days.filter { (_, l) -> l.none { t in it.tags } }
            if (with.size < 3 || without.size < 3) continue
            val a = with.count { good(it.value) }; val b = without.count { good(it.value) }
            val pa = a.toDouble() / with.size; val pb = b.toDouble() / without.size
            val d = pa - pb
            if (abs(d) < 0.2) continue
            val text = if (d > 0) tr("${phrase(t)}, хороших дней больше: $a из ${with.size}. В остальные дни – $b из ${without.size}.",
                "${phrase(t)}, good days come more often: $a of ${with.size}. On other days – $b of ${without.size}.")
            else tr("${phrase(t)}, хороших дней меньше: $a из ${with.size}. В остальные дни – $b из ${without.size}. Можно заранее себя поберечь.",
                "${phrase(t)}, good days are fewer: $a of ${with.size}. On other days – $b of ${without.size}. You can be gentle with yourself ahead of time.")
            if (best == null || abs(d) > best.first) best = Triple(abs(d), text, t.name)
        }
        // the weather (#1): rainy or sunny days against the rest
        for (wt in Weather.entries) {
            val with = days.filter { (_, l) -> l.any { wt in it.sky } }
            val without = days.filter { (_, l) -> l.any { it.sky.isNotEmpty() } && l.none { wt in it.sky } }
            if (with.size < 3 || without.size < 3) continue
            val a = with.count { good(it.value) }; val b = without.count { good(it.value) }
            val d = a.toDouble() / with.size - b.toDouble() / without.size
            if (abs(d) < 0.2) continue
            val text = if (d > 0) tr("${weatherPhrase(wt)} хороших дней больше: $a из ${with.size}. В другую погоду – $b из ${without.size}.",
                "${weatherPhrase(wt)} good days come more often: $a of ${with.size}. In other weather – $b of ${without.size}.")
            else tr("${weatherPhrase(wt)} хороших дней меньше: $a из ${with.size}. В другую погоду – $b из ${without.size}. В такие дни можно заранее себя поберечь.",
                "${weatherPhrase(wt)} good days are fewer: $a of ${with.size}. In other weather – $b of ${without.size}. On such days you can be gentle with yourself ahead of time.")
            if (best == null || abs(d) > best!!.first) best = Triple(abs(d), text, wt.name)
        }
        if (w.settings.cycle) cycleInsight(w, today)?.let { (d, text) -> if (best == null || d > best!!.first) best = Triple(d, text, "cycle") }
        if (best != null) return best!!.second
        val low = days.values.flatten().filter { it.energy <= 2 }
        if (low.size >= 5) {
            val share = low.count { it.mood.good }
            return tr("Когда сил мало, хорошее настроение всё равно бывает: $share раз из ${low.size}. Сил и настроения – это про разное.",
                "Even with little energy a good mood happens: $share times of ${low.size}. Energy and mood are different things.")
        }
        return ""
    }

    /** The phases of the cycle from the period days; the hardest phase, if it stands out. */
    fun cycleInsight(w: World, today: Long): Pair<Double, String>? {
        val starts = w.marks.filter { it.period }.map { it.day }.distinct().sorted().fold(mutableListOf<Long>()) { acc, d -> if (acc.isEmpty() || d - acc.last() > 10) acc += d; acc }
        if (starts.size < 2) return null
        val days = w.marks.filter { it.day >= starts.first() && it.day > today - 180 }.groupBy { it.day }
        val phase = HashMap<Int, MutableList<Boolean>>()
        for ((d, l) in days) {
            val s = starts.lastOrNull { it <= d } ?: continue
            val k = (d - s).toInt()
            val p = when { k < 5 -> 0; k < 13 -> 1; k < 16 -> 2; else -> 3 }
            phase.getOrPut(p) { mutableListOf() } += goodDay(l)
        }
        val all = phase.values.flatten()
        if (all.size < 20) return null
        val avg = all.count { it }.toDouble() / all.size
        val (p, l) = phase.filter { it.value.size >= 4 }.minByOrNull { it.value.count { b -> b }.toDouble() / it.value.size } ?: return null
        val share = l.count { it }.toDouble() / l.size
        if (avg - share < 0.15) return null
        val name = listOf(tr("В первые дни цикла", "In the first days of the cycle"), tr("В первой половине цикла", "In the first half of the cycle"),
            tr("В середине цикла", "In the middle of the cycle"), tr("Во второй половине цикла", "In the second half of the cycle"))[p]
        return (avg - share) to tr("$name хороших дней меньше: ${l.count { it }} из ${l.size}. Это нормально – можно заранее себя поберечь.",
            "$name good days are fewer: ${l.count { it }} of ${l.size}. That's normal – you can be gentle with yourself ahead of time.")
    }

    // ——— the daily tick ———

    fun tick(w0: World, today: Long): World {
        var w = arrive(w0, today)
        w = errands(w, today)
        val mon = monday(today)
        if (w.insightWeek != mon) w = w.copy(insight = insight(w, today), insightWeek = mon)
        w = Badges.check(w, today)
        return w
    }
}
