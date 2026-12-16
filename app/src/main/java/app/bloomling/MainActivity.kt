package app.bloomling

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import app.bloomling.data.Demo
import app.bloomling.domain.Catalog
import app.bloomling.domain.Flowers
import app.bloomling.domain.Lang
import app.bloomling.domain.Mood
import app.bloomling.domain.Pose
import app.bloomling.domain.Reaction
import app.bloomling.domain.Shade
import app.bloomling.share.Post
import app.bloomling.ui.Root
import app.bloomling.ui.Screen
import app.bloomling.ui.Ui
import app.bloomling.ui.garden.WalkCard
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.GardenTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import app.bloomling.ui.kit.Help
import app.bloomling.ui.kit.Still
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEMO && BuildConfig.DEMO_LANG.isNotEmpty() && AppCompatDelegate.getApplicationLocales().toLanguageTags() != BuildConfig.DEMO_LANG) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(BuildConfig.DEMO_LANG)); return
        }
        Lang.ru = resources.configuration.locales[0].language == "ru"
        Still.on = BuildConfig.SHOTS
        if (BuildConfig.DEMO && store.now().marks.isEmpty()) lifecycleScope.launch {
            val w = withContext(Dispatchers.Default) { Demo.world(store.today()) { sp -> resources.getIdentifier("sp_${sp}_0", "drawable", packageName) != 0 } }
            store.replace(w)
        }
        val t = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(t, t), navigationBarStyle = SystemBarStyle.light(t, t))
        setContent {
            // the theme (#5): as the phone, or chosen in the settings
            val theme = store.world.collectAsState().value.settings.theme
            val sys = isSystemInDarkTheme()
            val dark = when (theme) { 1 -> false; 2 -> true; else -> sys }
            if (C.dark != dark) C.dark = dark
            LaunchedEffect(dark) {
                val bar = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
            }
            GardenTheme { Root(store) }
        }
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        store.tick()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** The widget's mood buttons and the reminder open the mark; demo builds also open screens for screenshots. */
    private fun handle(intent: Intent?) {
        intent ?: return
        val open = intent.getStringExtra("open")
        intent.removeExtra("open")
        if (BuildConfig.DEMO && open != null) { lifecycleScope.launch { openDemo(open) }; return }
        if (!store.now().settings.onboarded) return
        when {
            open == "mark" -> { Ui.home(); Ui.marking = true }
            open?.startsWith("mood:") == true -> { Ui.home(); Ui.preset = Mood.entries.firstOrNull { it.name == open.removePrefix("mood:") }; Ui.marking = true }
        }
    }

    /** Demo builds only: `--es open garden|mark|reaction|guest|valley|pet|book[:n]|shop[:n]|week|letter|settings|welcome|help|postcard|walk`. */
    private suspend fun openDemo(what: String) {
        kotlinx.coroutines.delay(2500)
        val w = store.now()
        val arg = what.substringAfter(':', "")
        Ui.home(); Help.open = false
        when (what.substringBefore(':')) {
            "mark" -> { Ui.preset = Mood.CALM; Ui.marking = true }
            "reaction" -> {
                val gift = Catalog.sp(w.buddy?.species.orEmpty())?.gift?.let { Catalog.gift(it) }
                Ui.reaction = Reaction(gift?.react?.get(Mood.SAD)?.firstOrNull()?.text ?: "", Pose.CARE, gift?.help?.firstOrNull()?.text,
                    3, Flowers.name(Mood.SAD, Shade.TENDER), false, false, emptyList(), -1)
            }
            "guest" -> if (w.guest != null) Ui.guestOpen = true
            "bouquet" -> Ui.startFlow(listOf(Ui.Step.BOUQUET))
            "chapter" -> Ui.startFlow(listOf(Ui.Step.CHAPTER))
            "valley" -> Ui.go(Screen.Valley)
            "pet" -> Ui.pet = w.buddy?.id
            "book" -> { Ui.bookPage = arg.toIntOrNull() ?: 0; Ui.go(Screen.Book) }
            "shop" -> { Ui.shopTab = arg.toIntOrNull() ?: 0; Ui.go(Screen.Shop) }
            "week" -> Ui.weekOpen = true
            "letter" -> Ui.letter = w.letters.lastOrNull()?.id
            "settings" -> Ui.go(Screen.Settings)
            "welcome" -> Ui.stack = listOf(Screen.Welcome)
            "help" -> Help.open = true
            "walk" -> WalkCard.asked = true
            "postcard" -> Ui.postcard = w.buddy?.id?.let { Post.Pet(it) }
        }
    }
}

/** Switches the app language: "" follows the phone, "ru" or "en" pins it. */
fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
fun currentLanguage(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
