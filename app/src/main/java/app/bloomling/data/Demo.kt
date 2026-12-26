package app.bloomling.data

import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.OwnTag
import app.bloomling.domain.Shade
import app.bloomling.domain.Tag
import app.bloomling.domain.Treat
import app.bloomling.domain.Weather
import app.bloomling.domain.World
import kotlin.random.Random

/** A lived-in garden for screenshots: ten months of marks played day by day through the real rules. */
object Demo {
    private val NOTES_RU = listOf(
        "Долго гуляли у реки, вода уже тёплая.", "Выпила кофе на балконе и никуда не спешила.", "Позвонила бабушке, проговорили час.",
        "Дочитала книгу, которую начала ещё зимой.", "Испекли пирог с вишней.", "Сегодня просто ничего не делала – и это было хорошо.",
        "На работе получилось то, над чем бились неделю.", "Встретила старую подругу в трамвае.", "Пахло сиренью на всю улицу.",
        "Сходила в бассейн впервые за год.", "Вечером смотрели старый фильм под пледом.", "Посадила базилик на подоконнике.",
    )
    private val NOTES_EN = listOf(
        "A long walk by the river, the water is warm already.", "Coffee on the balcony, no hurry at all.", "Called grandma, we talked for an hour.",
        "Finished the book I started back in winter.", "Baked a cherry pie.", "Did nothing at all today – and it was good.",
        "At work the thing we fought with all week finally worked.", "Met an old friend on the tram.", "The whole street smelled of lilac.",
        "Went swimming for the first time in a year.", "An old film under a blanket in the evening.", "Planted basil on the windowsill.",
    )

    /** [drawn] says whether a resident's pictures exist yet, so the companion shown is one that is drawn. */
    fun world(today: Long, drawn: (String) -> Boolean = { true }): World {
        val rnd = Random(7)
        val ru = app.bloomling.domain.Lang.ru
        val notes = if (ru) NOTES_RU else NOTES_EN
        val start = today - 300
        var w = World()
        val first = Catalog.species.firstOrNull { it.gift == app.bloomling.domain.Gift.KIND && it.rarity == 0 && it.season.isEmpty() } ?: return w
        w = Engine.first(w, first.key, start)
        // moods drift slowly: a few weeks heavier, a few lighter
        for (d in start..today) {
            if (rnd.nextFloat() < 0.12f) { w = Engine.tick(w, d); continue }
            val wave = kotlin.math.sin((d - start) / 23.0)
            // the weather of the season (#1), and grey days a little heavier
            val winter = java.time.LocalDate.ofEpochDay(d).monthValue in listOf(12, 1, 2)
            val sky = when (rnd.nextFloat()) {
                in 0f..0.3f -> Weather.SUN; in 0.3f..0.55f -> Weather.CLOUDS
                in 0.55f..0.75f -> if (winter) Weather.SNOW else Weather.RAIN
                in 0.75f..0.8f -> if (winter) Weather.FOG else Weather.STORM
                in 0.8f..0.86f -> Weather.FOG; else -> null
            }
            val pull = when (sky) { Weather.SUN -> 0.12f; Weather.RAIN, Weather.FOG -> -0.14f; else -> 0f }
            val mood = when (val r = rnd.nextFloat() + wave.toFloat() * 0.18f + pull) {
                in Float.NEGATIVE_INFINITY..0.18f -> Mood.SAD
                in 0.18f..0.30f -> Mood.ANXIOUS
                in 0.30f..0.34f -> Mood.ANGRY
                in 0.34f..0.39f -> Mood.APATHY
                in 0.36f..0.58f -> Mood.CALM
                in 0.58f..0.68f -> Mood.LOVE
                in 0.80f..0.92f -> Mood.SPARK
                else -> Mood.JOY
            }
            val shade = Shade.entries[rnd.nextInt(Shade.entries.size)]
            val tags = Tag.entries.filter { rnd.nextFloat() < when (it) { Tag.WORK -> 0.55f; Tag.PEOPLE -> 0.4f; Tag.UNWELL -> 0.06f; else -> 0.25f } }
            val note = if (rnd.nextFloat() < 0.45f) notes[rnd.nextInt(notes.size)] else ""
            val q = if (note.isNotEmpty()) Engine.question(w, d) else ""
            val at = Engine.at(d, 19 * 60 + rnd.nextInt(180))
            w = Engine.mark(w, Mark(0, d, at, mood, shade, (1..5).random(rnd), tags, note, q, weather = sky), d).first
            if (rnd.nextFloat() < 0.15f) w = Engine.mark(w, Mark(0, d, Engine.at(d, 9 * 60), Mood.CALM, Shade.THOUGHTFUL, 3), d).first
            if (w.guest != null && w.guest!!.came == d && rnd.nextFloat() < 0.55f && w.pets.size < 30) w = Engine.invite(w, d)
            // treats now and then
            if (d % 4 == 0L) {
                val t = Treat.entries[rnd.nextInt(Treat.entries.size)]
                w = w.copy(treats = w.treats + (t.name to (w.treats[t.name] ?: 0) + 1))
                w.pets.randomOrNull(rnd)?.let { p -> w = Engine.feed(w, p.id, t, d).first }
            }
            if (d % 9 == 0L) w.pets.randomOrNull(rnd)?.let { p -> w = Engine.pat(w, p.id, d).first }
            if (rnd.nextFloat() < 0.04f && mood.good) w = w.copy(pressed = w.pressed + d)
            for (e in w.errands) if (e.done && !e.claimed) w = Engine.claim(w, e.key)
        }
        // a few things bought and placed, a hat on the companion
        w = w.copy(owned = listOf("hat_2", "hat_0", "decor_1", "decor_2", "decor_4"), dew = 86)
        w = Engine.placeDecor(w, "decor_1", 0)
        w = Engine.placeDecor(w, "decor_2", 1)
        w = Engine.placeDecor(w, "decor_4", 5)
        // the closest friend is the companion, in a daisy crown
        (w.pets.filter { drawn(it.species) }.ifEmpty { w.pets }).maxByOrNull { it.trust }?.let { w = Engine.setCompanion(w, it.id) }
        w.buddy?.let { b -> w = Engine.wear(w, b.id, "hat_2") }
        // own things of the day, and last night's walk with its postcard waiting
        val own = if (ru) listOf(OwnTag("чтение", "ic_book"), OwnTag("кофе с собой")) else listOf(OwnTag("reading", "ic_book"), OwnTag("coffee to go"))
        w = w.copy(settings = w.settings.copy(own = own), marks = w.marks.filter { it.day < today })
        w.buddy?.let { b -> w = w.copy(walk = Engine.walk(w, today - 1, true, b).copy(find = "hat_10")) }
        return Engine.tick(w, today)
    }
}
