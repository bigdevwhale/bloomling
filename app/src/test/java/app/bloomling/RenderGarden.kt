package app.bloomling

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import app.bloomling.data.Demo
import app.bloomling.domain.Engine
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.Shade
import app.bloomling.ui.Ui
import app.bloomling.ui.book.DaySheet
import app.bloomling.ui.garden.GardenScreen
import app.bloomling.ui.kit.GardenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The garden over the demo world, and today's flower growing, drawn to PNGs (`-Prender`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class RenderGarden {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File(System.getProperty("render.out") ?: "build/art", "garden").apply { mkdirs() }

    private fun save(name: String) = rule.runOnUiThread {
        val v = rule.activity.window.decorView
        val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(b))
        File(out, "$name.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun welcome() {
        val store = ApplicationProvider.getApplicationContext<App>().store
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { app.bloomling.ui.settings.WelcomeScreen(store) } }
        rule.mainClock.advanceTimeBy(1500); save("w-welcome")
    }

    @Test fun day() {
        val app = ApplicationProvider.getApplicationContext<App>()
        val store = app.store
        val today = store.today()
        store.replace(Demo.world(today).copy(walk = null))
        val d = store.world.value.marks.last { it.note.isNotBlank() && it.tags.isNotEmpty() }.day
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { val w by store.world.collectAsState(); Box(Modifier.fillMaxSize()) { DaySheet(w, store) } } }
        Ui.day = d
        rule.mainClock.advanceTimeBy(1500); save("d-day")
    }

    @Test fun garden() {
        val app = ApplicationProvider.getApplicationContext<App>()
        val store = app.store
        val today = store.today()
        store.replace(Demo.world(today) { sp -> app.resources.getIdentifier("sp_${sp}_0", "drawable", app.packageName) != 0 }.copy(walk = null))
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { Box(Modifier.fillMaxSize()) { val w by store.world.collectAsState(); GardenScreen(store, w) } } }
        rule.mainClock.advanceTimeBy(1500); save("0-garden")
        Ui.placing = "decor_7"; rule.mainClock.advanceTimeBy(500); save("0-placing"); Ui.placing = null
        val r = store.mark(Mark(0, today, Engine.now(), Mood.CALM, Shade.TENDER, 3, note = "Гуляли по парку"))
        Ui.staying = true; Ui.planting = true; Ui.reaction = r
        for ((i, t) in listOf(200L, 400L, 500L, 700L, 1000L, 900L, 2500L).withIndex()) { rule.mainClock.advanceTimeBy(t); save("${i + 1}-plant") }
    }
}
