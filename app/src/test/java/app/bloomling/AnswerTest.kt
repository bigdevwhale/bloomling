package app.bloomling

import app.bloomling.data.Store
import app.bloomling.domain.Engine
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.Pet
import app.bloomling.domain.Shade
import app.bloomling.domain.Walk
import app.bloomling.domain.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #12: the answer to the question of the day; #10: evenings that last past midnight. */
class AnswerTest {
    private val d = 20000L
    private val pet = Pet(1, "rowan_thankful", "Рябинка", d - 9)
    private val w0 = World(pets = listOf(pet), companion = 1, nextId = 2)
    private fun mark(day: Long) = Mark(0, day, 0, Mood.CALM, Shade.TENDER)

    @Test fun answerPlantsNothingAndGrowsTrustOnceADay() {
        val (w, r) = Engine.answer(w0, "  «Yesterday»  ", d, d, 5)
        assertNotNull(r)
        assertTrue(w.marks.isEmpty())
        assertEquals("«Yesterday»", w.answerOn(d)!!.text)
        assertEquals("rowan_thankful", w.answerOn(d)!!.by)
        assertEquals(2, w.pet(1)!!.trust)
        val dew = w.dew // two for the answer, ten for the first-answer badge
        assertEquals(12, dew)
        // rewritten, or deleted and written again: no second reward
        val (w2, r2) = Engine.answer(w, "другая", d, d, 6)
        assertNull(r2); assertEquals("другая", w2.answerOn(d)!!.text); assertEquals(1, w2.answers.size)
        val (w3, _) = Engine.answer(Engine.deleteAnswer(w2, d), "снова", d, d, 7)
        assertEquals(2, w3.pet(1)!!.trust); assertEquals(dew, w3.dew)
        // the next day it counts again
        assertEquals(4, Engine.answer(w3, "ещё", d + 1, d + 1, 8).first.pet(1)!!.trust)
    }

    @Test fun emptyOrPastAnswersAreNotKept() {
        assertEquals(w0, Engine.answer(w0, "   ", d, d).first)
        assertEquals(w0, Engine.answer(w0, "поздно", d - 1, d).first)
    }

    @Test fun answersSurviveSavingAndOldGardensOpen() {
        val w = Engine.answer(w0, "море", d, d, 5).first
        val text = Store.JSON.encodeToString(World.serializer(), w)
        assertEquals(w, Store.JSON.decodeFromString(World.serializer(), text))
        assertTrue(Store.JSON.decodeFromString(World.serializer(), """{"nextId":3}""").answers.isEmpty())
    }

    @Test fun pastMidnightTheTalkStartsWithYesterday() {
        val w = w0.copy(marks = listOf(mark(d - 3)))
        assertEquals(d - 1, Engine.dayToTell(w, d, 0))
        assertEquals(d, Engine.dayToTell(w, d, 5))
        assertEquals(d, Engine.dayToTell(w, d, 21))
        assertEquals("a brand new garden", d, Engine.dayToTell(w0, d, 0))
        assertEquals("yesterday is told", d, Engine.dayToTell(w.copy(marks = w.marks + mark(d - 1)), d, 0))
        assertEquals("today is begun", d, Engine.dayToTell(w.copy(marks = w.marks + mark(d)), d, 1))
    }

    @Test fun aLateTellingStillSendsTheWalk() {
        assertNull("yesterday told in the morning sends no walk", Engine.mark(w0, mark(d - 1), d).first.walk)
        val w = Engine.mark(w0, mark(d - 1), d, late = true).first
        assertEquals(d - 1, w.walk!!.day)
        assertTrue(Engine.out(w, d, 1))
        assertFalse(Engine.out(w, d, 8))
        // tonight's walk is never replaced by yesterday's
        val today = w0.copy(walk = Walk(d, false, 0, "", ""))
        assertEquals(d, Engine.mark(today, mark(d - 1), d, late = true).first.walk!!.day)
    }
}
