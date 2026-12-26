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
        rule.mainClock.advanceTimeBy(100); Ui.day = d; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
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

    /** The evening after a mark: the companion is out, its question waits; then the answer and the bouquet (#8, #11, #12). */
    @Test fun evening() {
        // it is eight in the evening somewhere: the garden goes by the phone's zone
        val h = java.time.LocalTime.now(java.time.ZoneOffset.UTC).hour
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("GMT" + (((20 - h + 36) % 24) - 12).let { if (it < 0) "$it" else "+$it" }))
        val ctx = ApplicationProvider.getApplicationContext<App>()
        val store = ctx.store
        val today = store.today()
        val demo = Demo.world(today) { sp -> ctx.resources.getIdentifier("sp_${sp}_0", "drawable", ctx.packageName) != 0 }.copy(walk = null, letters = emptyList())
        store.replace(Engine.mark(demo, Mark(0, today, Engine.now(), Mood.CALM, Shade.TENDER, 3, note = "Гуляли"), today).first.copy(guest = null))
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { app.bloomling.ui.Root(store) } }
        rule.mainClock.advanceTimeBy(6000); save("e0-away")
        Ui.answering = today; rule.mainClock.advanceTimeBy(1500); save("e1-answer"); Ui.answering = null
        val r = store.answer("«Yesterday», ещё со школы", today)
        Ui.staying = true; Ui.reaction = r; rule.mainClock.advanceTimeBy(1500); save("e2-reply")
        Ui.home(); Ui.day = today; rule.mainClock.advanceTimeBy(1500); save("e3-day"); Ui.day = null
        Ui.startFlow(listOf(Ui.Step.BOUQUET)); rule.mainClock.advanceTimeBy(1500); save("e4-bouquet")
        Ui.postcard = app.bloomling.share.Post.Week(store.now().bouquets.last()); rule.mainClock.advanceTimeBy(1500); save("e5-share")
        Ui.home(); Ui.flow = emptyList(); Ui.go(app.bloomling.ui.Screen.Valley)
        store.replace(store.now().let { w -> w.copy(pets = w.pets.map { it.copy(hat = if (it.id % 2 == 0L) "hat_10" else "hat_14") }) })
        rule.mainClock.advanceTimeBy(1500); save("e6-valley")
    }

    /** The flowers that lean furthest from their roots, one in every bed: all the roots are in the soil (#7). */
    @Test fun roots() {
        val ctx = ApplicationProvider.getApplicationContext<App>()
        val store = ctx.store
        val today = store.today()
        val leaning = Mood.entries.flatMap { m -> Shade.entries.map { m to it } }
            .distinctBy { (m, s) -> app.bloomling.domain.Flowers.pic(m, s) }
            .sortedByDescending { (m, s) -> kotlin.math.abs(app.bloomling.ui.kit.Art.foot(ctx, app.bloomling.domain.Flowers.pic(m, s)) - 0.5f) }.take(9)
        store.replace(Demo.world(today).copy(walk = null, guest = null, placed = emptyList(),
            marks = leaning.mapIndexed { i, (m, s) -> Mark(i + 1L, today - i, Engine.at(today - i, 600), m, s) }))
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { Box(Modifier.fillMaxSize()) { val w by store.world.collectAsState(); GardenScreen(store, w) } } }
        rule.mainClock.advanceTimeBy(1500); save("f-roots")
    }

    /** Eight moods, the full valley with every house, leafing through its cards, and the kind postcard (#17–#21). */
    @Test fun second() {
        val ctx = ApplicationProvider.getApplicationContext<App>()
        val store = ctx.store
        val today = store.today()
        val demo = Demo.world(today) { sp -> ctx.resources.getIdentifier("sp_${sp}_0", "drawable", ctx.packageName) != 0 }
        val full = demo.copy(walk = null, letters = emptyList(), pets = demo.pets.map { it.copy(house = true) })
        store.replace(full)
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { app.bloomling.ui.Root(store) } }
        rule.mainClock.advanceTimeBy(1500); save("g0-garden")
        Ui.marking = true; rule.mainClock.advanceTimeBy(1500); save("g1-moods")
        Ui.home(); Ui.preset = Mood.SPARK; Ui.marking = true; rule.mainClock.advanceTimeBy(1500); save("g2-spark")
        Ui.home(); Ui.editing = store.now().marks.last().id; Ui.marking = true; rule.mainClock.advanceTimeBy(1500); save("g3-edit")
        Ui.home(); Ui.go(app.bloomling.ui.Screen.Valley); rule.mainClock.advanceTimeBy(1500); save("g4-valley")
        Ui.pet = store.now().pets.first { it.area == 0 }.id; rule.mainClock.advanceTimeBy(1500); save("g5-card")
        Ui.home(); store.replace(demo.copy(letters = emptyList())); rule.mainClock.advanceTimeBy(2500); save("g6-walk")
    }

    /** A small screen: the companion stands above the buttons (#20); the widget at its smallest and at a usual size (#19). */
    @Test @Config(sdk = [34], qualifiers = "w360dp-h600dp-xhdpi") fun small() {
        val ctx = ApplicationProvider.getApplicationContext<App>()
        val store = ctx.store
        val today = store.today()
        store.replace(Demo.world(today) { sp -> ctx.resources.getIdentifier("sp_${sp}_0", "drawable", ctx.packageName) != 0 }.copy(walk = null, letters = emptyList()))
        rule.mainClock.autoAdvance = false
        rule.setContent { GardenTheme { app.bloomling.ui.Root(store) } }
        rule.mainClock.advanceTimeBy(1500); save("h0-small")
        Ui.marking = true; rule.mainClock.advanceTimeBy(1500); save("h1-moods"); Ui.home()
        rule.runOnUiThread {
            for ((n, w, h) in listOf(Triple("h2-widget", 250, 110), Triple("h3-widget", 340, 160))) {
                val v = app.bloomling.widget.Widget.views(ctx).apply(ctx, android.widget.FrameLayout(ctx))
                val d = ctx.resources.displayMetrics.density
                fun px(x: Int) = android.view.View.MeasureSpec.makeMeasureSpec((x * d).toInt(), android.view.View.MeasureSpec.EXACTLY)
                v.measure(px(w), px(h)); v.layout(0, 0, v.measuredWidth, v.measuredHeight)
                val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
                v.draw(android.graphics.Canvas(b))
                File(out, "$n.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
