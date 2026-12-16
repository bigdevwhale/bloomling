package app.bloomling

import app.bloomling.domain.Engine
import app.bloomling.domain.Feelings
import app.bloomling.domain.Guest
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.OwnFeel
import app.bloomling.domain.OwnTag
import app.bloomling.domain.Shade
import app.bloomling.domain.Tag
import app.bloomling.domain.Weather
import app.bloomling.domain.World
import app.bloomling.domain.label
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #5 and #6: a rest, own feelings, renamed things, several weathers. */
class RestTest {
    private val d = 20000L

    @Test fun restKeepsTheGuestAndMarksDaysOff() {
        var w = World(guest = Guest("x", d, d + 2), marks = listOf(Mark(1, d, 0, Mood.JOY, Shade.TENDER)))
        w = Engine.rest(w, true, d + 1)
        assertTrue(Engine.resting(w))
        // days go by: the guest waits instead of leaving
        w = Engine.arrive(w, d + 6)
        assertNotNull(w.guest)
        w = Engine.rest(w, false, d + 7)
        assertFalse(Engine.resting(w))
        assertEquals((d + 1..d + 6).toList(), w.rest)
        assertTrue(w.guest!!.until >= d + 9)
    }

    @Test fun ownFeelingsAndRenamedThings() {
        var w = World()
        w = Engine.addFeel(w, OwnFeel("смятение", Mood.ANXIOUS))
        w = Engine.addFeel(w, OwnFeel("восторг", Mood.JOY)) // a built-in word is not doubled
        assertEquals(listOf("смятение"), w.settings.feels.map { it.name })
        assertEquals(Mood.ANXIOUS, Feelings.find(Feelings.ownKey("смятение"), w.settings.feels)!!.mood)
        assertEquals("восторг", Feelings.find("joy.delight", emptyList())!!.ru)

        w = Engine.editTag(w, Tag.WORK, OwnTag("учёба", "tag_study"))
        assertEquals("учёба", Tag.WORK.label(w.settings))
        w = Engine.editTag(w, Tag.WORK, null)
        assertTrue(w.settings.tagEdits.isEmpty())

        w = Engine.addOwn(w, OwnTag("кофе"))
        w = w.copy(marks = listOf(Mark(1, d, 0, Mood.JOY, Shade.TENDER, own = listOf("кофе"))))
        w = Engine.editOwn(w, "кофе", OwnTag("кофе с собой", "tag_coffee"))
        assertEquals(listOf("кофе с собой"), w.marks.single().own)
        assertEquals("tag_coffee", w.settings.own.single().pic)
    }

    @Test fun severalWeathers() {
        val old = Mark(1, d, 0, Mood.JOY, Shade.TENDER, weather = Weather.RAIN)
        assertEquals(listOf(Weather.RAIN), old.sky)
        val now = old.copy(weathers = listOf(Weather.SUN, Weather.RAIN))
        assertEquals(listOf(Weather.SUN, Weather.RAIN), now.sky)
    }
}
