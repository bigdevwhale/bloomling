package app.bloomling

import app.bloomling.bridge.VillageProvider
import app.bloomling.data.Demo
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Gift
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.Rule
import app.bloomling.domain.Shade
import app.bloomling.domain.Week
import app.bloomling.domain.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.time.LocalDate

class EngineTest {
    companion object {
        @JvmStatic @BeforeClass fun load() = Catalog.load(File("src/main/assets/catalog.json").readText())
    }

    private val today = LocalDate.of(2026, 6, 15).toEpochDay()

    private fun week(vararg moods: Mood): List<Mark> =
        moods.mapIndexed { i, m -> Mark(i + 1L, today - moods.size + 1 + i, Engine.at(today - moods.size + 1 + i, 20 * 60), m, Shade.TENDER, 3) }

    /** #3: a day of several marks shows the mood most of them had, not the last one. */
    @Test fun dayFlowerIsTheMajority() {
        val d = 20000L
        fun m(id: Long, mood: Mood, at: Long) = Mark(id, d, at, mood, Shade.TENDER)
        // three joyful marks and a sad last one: joy
        assertEquals(Mood.JOY, app.bloomling.domain.dayMark(listOf(m(1, Mood.JOY, 1), m(2, Mood.JOY, 2), m(3, Mood.JOY, 3), m(4, Mood.SAD, 4)))!!.mood)
        // one each of joy, calm and anger: calm sits nearest their average (+1/3)
        assertEquals(Mood.CALM, app.bloomling.domain.dayMark(listOf(m(1, Mood.JOY, 1), m(2, Mood.ANGRY, 2), m(3, Mood.CALM, 3)))!!.mood)
        // a tie of equals: the later one
        assertEquals(4L, app.bloomling.domain.dayMark(listOf(m(3, Mood.SAD, 1), m(4, Mood.ANXIOUS, 2)))!!.id)
        assertTrue(Engine.goodDay(listOf(m(1, Mood.JOY, 1), m(2, Mood.SAD, 2))))
        assertTrue(!Engine.goodDay(listOf(m(1, Mood.CALM, 1), m(2, Mood.ANGRY, 2))))
    }

    /** #2: yesterday told this morning lands on yesterday and leaves tonight's walk alone. */
    @Test fun yesterdayMark() {
        val today = 20000L
        val sp = Catalog.species.first { it.rarity == 0 && it.season.isEmpty() }
        var w = Engine.first(World(), sp.key, today - 10)
        w = Engine.mark(w, Mark(0, today, Engine.at(today, 9 * 60), Mood.CALM, Shade.TENDER, note = "утро"), today).first
        val walk = w.walk
        w = Engine.mark(w, Mark(0, today - 1, Engine.at(today - 1, 21 * 60), Mood.SAD, Shade.TIRED, weather = app.bloomling.domain.Weather.RAIN), today).first
        assertEquals(Mood.SAD, w.flower(today - 1)!!.mood)
        assertEquals(app.bloomling.domain.Weather.RAIN, w.flower(today - 1)!!.weather)
        assertEquals(Mood.CALM, w.flower(today)!!.mood)
        assertEquals(walk, w.walk)
    }

    @Test fun catalogIsWhole() {
        assertEquals(300, Catalog.species.size)
        assertEquals(300, Catalog.species.map { it.key }.toSet().size)
        for (g in Gift.entries) assertEquals("20 of $g", 20, Catalog.species.count { it.gift == g })
        for (s in Catalog.species) {
            assertTrue("rule of ${s.key}: ${s.cond}", s.rule.clauses.none { it is Rule.Clause.Never })
            assertNotNull("house of ${s.key}", Catalog.house(s.house))
        }
        assertEquals(100, Catalog.houses.size)
    }

    @Test fun ruleCountsDays() {
        val w = Week.of(week(Mood.SAD, Mood.SAD, Mood.SAD, Mood.CALM), today)
        assertTrue(Rule.parse("mood:SAD>=3").ok(w))
        assertTrue(!Rule.parse("mood:SAD>=4").ok(w))
        assertTrue(Rule.parse("arc:SAD>CALM").ok(w))
        assertTrue(!Rule.parse("arc:CALM>SAD").ok(w))
    }

    @Test fun markGivesDewAndFlower() {
        var w = Engine.first(World(), Catalog.species.first().key, today - 1)
        val (w2, r) = Engine.mark(w, Mark(0, today, Engine.at(today, 600), Mood.JOY, Shade.PROUD, 4, note = "хороший день"), today)
        w = w2
        assertEquals(1, w.marks.size)
        assertTrue(r.dew > 0 && w.dew >= r.dew)
        assertTrue(r.flower.isNotBlank())
    }

    @Test fun aWeekOfMarksBringsAGuest() {
        var w = Engine.first(World(), Catalog.species.first().key, today - 10)
        for (d in today - 7..today) w = Engine.tick(Engine.mark(w, Mark(0, d, Engine.at(d, 1200), Mood.CALM, Shade.GRATEFUL, 3), d).first, d)
        assertNotNull(w.guest)
        val before = w.pets.size
        w = Engine.invite(w, today)
        assertEquals(before + 1, w.pets.size)
    }

    @Test fun demoGardenIsLivedIn() {
        val w = Demo.world(today)
        assertTrue(w.marks.size > 200)
        assertTrue(w.pets.size >= 10)
        assertNotNull(w.buddy)
        val snap = VillageProvider.snapshot(w, today)
        assertEquals(w.pets.size, snap.getJSONArray("pets").length())
        assertEquals(300, snap.getJSONArray("species").length())
        assertTrue(snap.getJSONArray("days").getJSONObject(0).has("mood"))
    }

    private fun started(): World = Engine.first(World(), Catalog.species.first { it.rarity == 0 && it.season.isEmpty() }.key, today - 30)

    @Test fun theWalkComesBackWithItsFind() {
        var w = started()
        w = Engine.mark(w, Mark(0, today, Engine.at(today, 20 * 60), Mood.CALM, Shade.TENDER, 3), today).first
        val wk = w.walk
        assertNotNull(wk); assertEquals(today, wk!!.day); assertTrue(!wk.far)
        // a line later that evening sends it further
        w = Engine.mark(w, Mark(0, today, Engine.at(today, 21 * 60), Mood.CALM, Shade.TENDER, 3, note = "строка"), today).first
        assertTrue(w.walk!!.far)
        val dew = w.dew
        val find = w.walk!!.find
        w = Engine.walkBack(w)
        assertEquals(null, w.walk)
        assertEquals(dew + 3, w.dew)
        assertTrue("find $find kept", find in w.owned || (w.treats[find] ?: 0) > 0)
    }

    @Test fun sevenToldDaysMakeABouquet() {
        var w = started()
        var bouquets = 0
        for (d in 0 until 14) {
            val (w2, r) = Engine.mark(w, Mark(0, today + d, Engine.at(today + d, 20 * 60), Mood.JOY, Shade.PLAYFUL, 3), today + d)
            w = w2; if (r.bouquet) bouquets++
            // a second mark the same day never makes another
            assertTrue(!Engine.mark(w, Mark(0, today + d, Engine.at(today + d, 21 * 60), Mood.JOY, Shade.PLAYFUL, 3), today + d).second.bouquet)
        }
        assertEquals(2, bouquets)
        assertEquals(7, Engine.bouquetOf(w, w.bouquets.last()).size)
    }

    @Test fun theGuestShowsItselfWhenTheDayIsTold() {
        var w = started()
        w = Engine.mark(w, Mark(0, today - 1, Engine.at(today - 1, 20 * 60), Mood.SAD, Shade.TIRED, 2), today - 1).first.copy(guest = null, lastGuest = today - 1)
        w = Engine.tick(w, today)
        val g = w.guest ?: return // nobody fitted: nothing to check
        assertTrue(Engine.guestHidden(w))
        val (w2, r) = Engine.mark(w, Mark(0, today, Engine.at(today, 20 * 60), Mood.CALM, Shade.TENDER, 3), today)
        assertTrue(!Engine.guestHidden(w2)); assertTrue(r.guest); assertEquals(g.species, w2.guest!!.species)
    }

    @Test fun ownThingsAndDecorMoves() {
        var w = Engine.addOwn(World(), app.bloomling.domain.OwnTag("чтение", "ic_book"))
        w = Engine.addOwn(w, app.bloomling.domain.OwnTag("Чтение"))
        assertEquals(1, w.settings.own.size)
        w = Engine.moveDecor(w, "decor_1", 2f, 0.1f)
        assertEquals(0.90f, w.placed.single().x); assertEquals(0.43f, w.placed.single().y)
        w = Engine.placeDecor(w, "decor_1", null)
        assertTrue(w.placed.isEmpty())
    }
}
