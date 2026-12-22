package app.bloomling.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Mood
import app.bloomling.domain.Reaction
import app.bloomling.domain.World
import app.bloomling.share.Post
import app.bloomling.share.PostcardPreview
import app.bloomling.ui.book.BookScreen
import app.bloomling.ui.book.DaySheet
import app.bloomling.ui.book.SpeciesSheet
import app.bloomling.ui.garden.AnswerSheet
import app.bloomling.ui.garden.GardenScreen
import app.bloomling.ui.garden.GuestSheet
import app.bloomling.ui.garden.LetterSheet
import app.bloomling.ui.garden.MarkSheet
import app.bloomling.ui.garden.Moments
import app.bloomling.ui.garden.RiddleSheet
import app.bloomling.ui.garden.TalkSheet
import app.bloomling.ui.garden.WeekSheet
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.HelpSheet
import app.bloomling.ui.kit.Still
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.card
import app.bloomling.ui.settings.SettingsScreen
import app.bloomling.ui.settings.WelcomeScreen
import app.bloomling.ui.shop.ShopScreen
import app.bloomling.ui.valley.PetSheet
import app.bloomling.ui.valley.ValleyScreen

sealed class Screen {
    data object Garden : Screen()
    data object Valley : Screen()
    data object Book : Screen()
    data object Shop : Screen()
    data object Settings : Screen()
    data object Welcome : Screen()
}

/** The moment-to-moment state of the interface. */
object Ui {
    var stack by mutableStateOf(listOf<Screen>(Screen.Garden))
    val screen get() = stack.last()

    /** The mark sheet: open, with a mood already chosen (from the widget), or editing a mark. */
    var marking by mutableStateOf(false)
    var preset by mutableStateOf<Mood?>(null)
    var editing by mutableStateOf<Long?>(null)
    /** The day whose question is being answered (#12). */
    var answering by mutableStateOf<Long?>(null)
    var reaction by mutableStateOf<Reaction?>(null)
    var guestOpen by mutableStateOf(false)
    var pet by mutableStateOf<Long?>(null)
    var species by mutableStateOf<String?>(null)
    var day by mutableStateOf<Long?>(null)
    var letter by mutableStateOf<Long?>(null)
    var weekOpen by mutableStateOf(false)
    var postcard by mutableStateOf<Post?>(null)
    var toast by mutableStateOf<String?>(null)
    /** The book's page: guests, calendar, herbarium, badges, chronicle. */
    var bookPage by mutableStateOf(0)
    var shopTab by mutableStateOf(0)
    /** The part of the valley shown. */
    var area by mutableStateOf(0)

    /** After a mark: the flower grows in the spotlight, then the companion speaks, then the cards of [flow] one by one. */
    var planting by mutableStateOf(false)
    var say by mutableStateOf<String?>(null)
    var flow by mutableStateOf(listOf<Step>())
    /** The companion waits for the end of the evening's moments before it leaves for its walk. */
    var staying by mutableStateOf(false)
    var evening by mutableStateOf(false)
    var riddle by mutableStateOf(false)
    /** A garden thing being placed: the garden shows where it can stand. */
    var placing by mutableStateOf<String?>(null)

    enum class Step { GUEST, CHAPTER, BOUQUET }

    fun startFlow(steps: List<Step>) {
        flow = steps
        if (steps.isEmpty()) finish() else if (steps.first() == Step.GUEST) guestOpen = true
    }
    fun next() {
        flow = flow.drop(1)
        when (flow.firstOrNull()) {
            null -> finish()
            Step.GUEST -> guestOpen = true
            else -> {}
        }
    }
    fun closeGuest() { guestOpen = false; if (flow.firstOrNull() == Step.GUEST) next() }
    private fun finish() { reaction = null; say = null; evening = true }

    fun go(s: Screen) { closeSheets(); stack = stack + s }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun home() { closeSheets(); stack = listOf(Screen.Garden) }

    fun closeSheets() {
        marking = false; preset = null; editing = null; answering = null; reaction = null; guestOpen = false; pet = null; species = null
        day = null; letter = null; weekOpen = false; postcard = null
        planting = false; say = null; flow = emptyList(); staying = false; evening = false; riddle = false
    }

    private val anySheet get() = marking || answering != null || reaction != null || guestOpen || pet != null || species != null || day != null ||
        letter != null || weekOpen || postcard != null || app.bloomling.ui.kit.Help.open ||
        planting || flow.isNotEmpty() || riddle || placing != null

    val canBack get() = stack.size > 1 && !anySheet
    val busy get() = anySheet || reaction != null
}

@Composable
fun Root(store: Store) {
    val w by store.world.collectAsState()
    if (!w.settings.onboarded && Ui.screen != Screen.Welcome) Ui.stack = listOf(Screen.Welcome)
    // the garden appeared meanwhile (a restored backup, the demo garden): leave the welcome
    if (w.settings.onboarded && Ui.screen == Screen.Welcome) Ui.stack = listOf(Screen.Garden)
    BackHandler(enabled = Ui.canBack) { Ui.back() }
    BackHandler(enabled = Ui.placing != null) { Ui.placing = null }
    LaunchedEffect(Ui.toast) {
        val t = Ui.toast ?: return@LaunchedEffect
        kotlinx.coroutines.delay(3500)
        if (Ui.toast == t) Ui.toast = null
    }
    Box(Modifier.fillMaxSize().background(C.paper)) {
        Crossfade(Ui.screen, animationSpec = tween(if (Still.on) 0 else 300), label = "screen") { s -> Screens(s, store, w) }
        MarkSheet(w, store)
        TalkSheet(w, store)
        AnswerSheet(w, store)
        GuestSheet(w, store)
        RiddleSheet(w)
        LetterSheet(w, store)
        WeekSheet(w, store)
        PetSheet(w, store)
        SpeciesSheet(w)
        DaySheet(w, store)
        HelpSheet()
        if (Ui.screen == Screen.Garden) Moments(w, store)
        PostcardPreview(w) // over the moments: the bouquet is shared right from its card (#11)
        Ui.toast?.let {
            Text(
                it, style = T.small.copy(color = C.ink), textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth().card().padding(14.dp),
            )
        }
    }
}

@Composable
private fun Screens(s: Screen, store: Store, w: World) {
    when (s) {
        Screen.Garden -> GardenScreen(store, w)
        Screen.Valley -> ValleyScreen(store, w)
        Screen.Book -> BookScreen(store, w)
        Screen.Shop -> ShopScreen(store, w)
        Screen.Settings -> SettingsScreen(store, w)
        Screen.Welcome -> WelcomeScreen(store)
    }
}
