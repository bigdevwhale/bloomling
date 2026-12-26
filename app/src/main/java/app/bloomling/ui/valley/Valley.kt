package app.bloomling.ui.valley

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import app.bloomling.ui.kit.Ic
import app.bloomling.ui.kit.Icon
import kotlin.math.abs
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.soft
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Pet
import app.bloomling.domain.Pose
import app.bloomling.domain.Treat
import app.bloomling.domain.World
import app.bloomling.domain.count
import app.bloomling.domain.text
import app.bloomling.domain.tr
import app.bloomling.share.Post
import app.bloomling.ui.Ui
import app.bloomling.ui.garden.night
import app.bloomling.ui.kit.Bar
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Field
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Scene
import app.bloomling.ui.kit.SceneScope
import app.bloomling.ui.kit.Section
import app.bloomling.ui.kit.Sheet
import app.bloomling.ui.kit.Still
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.TopBar
import app.bloomling.ui.kit.TrustKeys
import app.bloomling.ui.kit.Wrap
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.paper
import kotlin.math.sin

/**
 * Spots in an area picture (941 × 1672): where each resident stands, and where its house does, just behind or beside it.
 * Laid out so that no neighbour stands before somebody else's house (#17).
 */
val SPOTS = listOf(0.344f to 0.533f, 0.560f to 0.520f, 0.798f to 0.627f, 0.253f to 0.667f, 0.646f to 0.749f, 0.204f to 0.872f, 0.422f to 0.866f, 0.787f to 0.875f)
val HOUSES = listOf(0.185f to 0.510f, 0.726f to 0.502f, 0.630f to 0.613f, 0.419f to 0.648f, 0.815f to 0.739f, 0.206f to 0.769f, 0.422f to 0.763f, 0.620f to 0.860f)

@Composable
fun ValleyScreen(store: Store, w: World) {
    val open = Engine.openAreas(w)
    val pages = (open + 1).coerceAtMost(Engine.AREAS.size)
    val pager = rememberPagerState(initialPage = Ui.area.coerceIn(0, pages - 1)) { pages }
    LaunchedEffect(pager.currentPage) { Ui.area = pager.currentPage }
    // leafing through the residents' cards, the valley behind follows to where each one lives (#21)
    LaunchedEffect(Ui.pet) { Ui.pet?.let { w.pet(it) }?.let { if (it.area < open && it.area != pager.currentPage) pager.animateScrollToPage(it.area) } }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
            val area = Engine.AREAS[i]
            val locked = i >= open
            Scene(area.pic, alpha = if (locked) 0.55f else 1f) {
                if (!locked) {
                    val here = w.pets.filter { it.area == i }
                    for (p in here) House(p)   // houses first: none ever covers a resident
                    for (p in here) Resident(w, p)
                }
            }
            if (locked) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.padding(32.dp).card(18.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(area.title, style = T.title)
                    Text(tr("Откроется, когда в долине будет ", "Opens when the valley has ") + count(area.opens, "жилец", "жильца", "жильцов", "resident", "residents") + ".", style = T.small)
                }
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            val area = Engine.AREAS[pager.currentPage]
            val here = w.pets.count { it.area == pager.currentPage }
            TopBar(area.title, if (pager.currentPage < open) count(here, "жилец", "жильца", "жильцов", "resident", "residents") + " · " +
                tr("всего ", "in all ") + "${w.pets.size}" else "", plate = true) { Ui.back() }
            Tip("valley2", tr("Здесь живут гости, которые остались. Нажми на жильца.",
                "The guests who stayed live here. Tap one."))
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                for (i in 0 until pages) Box(Modifier.padding(4.dp).size(if (i == pager.currentPage) 10.dp else 7.dp).clip(CircleShape)
                    .background(if (i < open) C.white else C.faint))
            }
        }
    }
}

/** A friend's little house on its own spot by its owner. */
@Composable
private fun SceneScope.House(p: Pet) {
    if (!p.house) return
    val h = Catalog.sp(p.species)?.house ?: return
    val (x, y) = HOUSES[p.spot % HOUSES.size]
    val hs = w(0.15f)
    At(x, y, hs) { Pic("house_$h", Modifier.size(hs), align = Alignment.BottomCenter) }
}

@Composable
private fun SceneScope.Resident(w: World, p: Pet) {
    val (x, y) = SPOTS[p.spot % SPOTS.size]
    val s = w(0.22f)
    // residents mostly sit; now and then one gets up and hops a few steps over, slowly, then sits again
    val pos = androidx.compose.runtime.remember(p.id) { androidx.compose.animation.core.Animatable(0f) }
    var moving by androidx.compose.runtime.remember(p.id) { androidx.compose.runtime.mutableStateOf(false) }
    var left by androidx.compose.runtime.remember(p.id) { androidx.compose.runtime.mutableStateOf(false) }
    val asleep = night()
    LaunchedEffect(p.id, asleep) {
        if (Still.on || asleep) return@LaunchedEffect
        val rnd = kotlin.random.Random(p.id)
        kotlinx.coroutines.delay(rnd.nextLong(2_000, 12_000))
        while (true) {
            val to = (rnd.nextFloat() * 2f - 1f) * 16f
            left = to < pos.value
            moving = true
            pos.animateTo(to, tween((kotlin.math.abs(to - pos.value) * 110f).toInt().coerceAtLeast(900), easing = LinearEasing))
            moving = false
            kotlinx.coroutines.delay(rnd.nextLong(8_000, 20_000))
        }
    }
    val hop = if (moving) rememberInfiniteTransition(label = "hop").animateFloat(0f, 1f, infiniteRepeatable(tween(280), RepeatMode.Reverse), label = "h").value else 0f
    val pose = when { asleep -> Pose.ASLEEP; moving -> Pose.HAPPY; else -> Pose.SIT }
    At(x, y, s) {
        Box(Modifier.offset(x = pos.value.dp, y = (-5f * hop).dp).size(s).clickable { Ui.pet = p.id }) {
            Critter(p.species, pose, s, hat = p.hat, flip = left && pose != Pose.ASLEEP)
            if (p.id == w.companion) Pic("ic_heart", Modifier.align(Alignment.TopCenter).size(22.dp))
        }
    }
}

@Composable
fun BoxScope.PetSheet(w: World, store: Store) {
    val p = Ui.pet?.let { w.pet(it) }
    val sp = p?.let { Catalog.sp(it.species) }
    // the neighbours in the order they stand in the valley, to leaf through with a swipe (#21)
    val row = remember(w.pets) { w.pets.filter { Catalog.sp(it.species) != null }.sortedWith(compareBy({ it.area }, { it.spot }, { it.id })).map { it.id } }
    fun leaf(by: Int) { val i = row.indexOf(Ui.pet ?: return); if (i >= 0 && row.size > 1) Ui.pet = row[(i + by + row.size) % row.size] }
    var forth by remember { mutableStateOf(true) }
    Sheet(p != null && sp != null, { Ui.pet = null }, scroll = true, page = p?.id) {
        if (p == null || sp == null) return@Sheet
        Column(Modifier.fillMaxWidth().pointerInput(row) {
            var dx = 0f
            detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                if (abs(dx) > 48.dp.toPx()) { forth = dx < 0; leaf(if (dx < 0) 1 else -1) }
            }) { c, d -> c.consume(); dx += d }
        }) {
            if (row.size > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = tr("Предыдущий жилец", "Previous resident")) { forth = false; leaf(-1) }, contentAlignment = Alignment.Center) { Icon(Ic.LEFT, C.ink2, 20.dp) }
                Text("${row.indexOf(p.id) + 1} / ${row.size}", style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = tr("Следующий жилец", "Next resident")) { forth = true; leaf(1) }, contentAlignment = Alignment.Center) { Icon(Ic.RIGHT, C.ink2, 20.dp) }
            }
            AnimatedContent(p.id, transitionSpec = {
                val k = if (forth) 1 else -1
                (slideInHorizontally { it * k } + fadeIn()) togetherWith (slideOutHorizontally { -it * k } + fadeOut())
            }, label = "resident") { id ->
                Column(Modifier.fillMaxWidth()) { PetPage(w, store, w.pet(id) ?: return@Column) }
            }
        }
    }
}

/** One resident's card. */
@Composable
private fun ColumnScope.PetPage(w: World, store: Store, p: Pet) {
    val sp = Catalog.sp(p.species) ?: return
    var renaming by remember(p.id) { mutableStateOf(false) }
    var name by remember(p.id) { mutableStateOf(p.name) }
    var sure by remember(p.id) { mutableStateOf(false) }
    val today = store.today()
    val lvl = Engine.level(p.trust)
    Tip("pet", tr("Угощай и разговаривай – доверие растёт, открываются главы.", "Treats and talks grow trust and open chapters."))
    Row(verticalAlignment = Alignment.Bottom) {
        Critter(sp.key, if (lvl >= 2) Pose.HAPPY else Pose.SIT, 130.dp, hat = p.hat)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(bottom = 6.dp)) {
            if (renaming) {
                Field(name, { name = it }, tr("Имя", "Name"), Modifier.fillMaxWidth(), onDone = { store.rename(p.id, name); renaming = false })
            } else Text(soft(p.name), style = T.title, modifier = Modifier.clickable { renaming = true })
            if (p.name != sp.title) Text(soft(sp.title), style = T.small)
            Text(sp.gift.text.title, style = T.small.copy(color = C.moss))
            Spacer(Modifier.height(4.dp))
            TrustKeys(lvl)
            Text(Engine.levelName(lvl), style = T.tiny)
        }
    }
    val next = Engine.LEVELS.getOrNull(lvl + 1)
    if (next != null) {
        val from = Engine.LEVELS[lvl]
        Bar((p.trust - from).toFloat() / (next - from), Modifier.fillMaxWidth().padding(top = 6.dp))
    }
    Spacer(Modifier.height(8.dp))
    Text(sp.about, style = T.body)
    Text(sp.gift.text.line, style = T.small, modifier = Modifier.padding(top = 4.dp))
    if (lvl >= 3 && sp.story.isNotBlank()) {
        Section(tr("История", "Its story"))
        Text(sp.story, style = T.italic.copy(color = C.ink), modifier = Modifier.fillMaxWidth().paper(14.dp).padding(12.dp))
    }
    if (p.house) Catalog.house(sp.house)?.let { h ->
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic("house_${h.key}", Modifier.size(48.dp)); Spacer(Modifier.width(8.dp)); Text(tr("Домик: ", "Home: ") + h.title, style = T.small)
        }
    }
    Spacer(Modifier.height(10.dp))
    if (p.id != w.companion) Btn(tr("Сделать спутником", "Make it the companion"), Modifier.fillMaxWidth()) {
        store.companion(p.id); Ui.toast = tr("${p.name} теперь рядом с тобой в палисаднике.", "${p.name} now stays by your side in the garden.")
    } else Text(tr("Спутник: живёт рядом с тобой в палисаднике.", "The companion: stays by your side in the garden."), style = T.small.copy(color = C.moss))
    Spacer(Modifier.height(6.dp))
    val patted = w.count("pat:${p.id}").toLong() == today
    Ghost(if (patted) tr("Сегодня уже гладили", "Already patted today") else tr("Погладить", "Pat"), Modifier.fillMaxWidth(), enabled = !patted) {
        val l = store.pat(p.id); if (l >= 1) Ui.toast = tr("Доверие выросло: ", "Trust grew: ") + Engine.levelName(l).lowercase()
    }
    Section(tr("Лакомства", "Treats"))
    val have = Treat.entries.filter { (w.treats[it.name] ?: 0) > 0 }
    if (p.fed == today) Text(tr("Сегодня уже угощали. Завтра можно снова.", "Already had a treat today. Again tomorrow."), style = T.small)
    else if (have.isEmpty()) Text(tr("Лакомства есть в лавке.", "Treats are in the shop."), style = T.small)
    else Wrap(gap = 6.dp) {
        for (t in have) Row(
            Modifier.paper(14.dp).clickable {
                val (fav, l) = store.feed(p.id, t)
                Ui.toast = when {
                    fav -> tr("Это любимое! ", "That's the favourite! ") + (if (l >= 1) tr("Доверие выросло.", "Trust grew.") else "")
                    else -> tr("Съедено с удовольствием.", "Eaten with pleasure.")
                }
            }.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { Pic(t.pic, Modifier.size(30.dp)); Text("×${w.treats[t.name]}", style = T.tiny) }
    }
    if (p.tried.isNotEmpty()) Text(tr("Уже пробовали: ", "Tried: ") +
        p.tried.mapNotNull { k -> Treat.entries.firstOrNull { it.name == k } }.joinToString { (if (it.name == sp.treat) "♥ " else "") + it.title.lowercase() }, style = T.tiny, modifier = Modifier.padding(top = 4.dp))
    val hats = w.owned.filter { it.startsWith("hat_") }
    if (hats.isNotEmpty()) {
        Section(tr("Шляпки", "Hats"))
        Wrap(gap = 6.dp) {
            for (h in hats) Box(Modifier.size(52.dp).paper(12.dp).clickable { store.wear(p.id, h) }
                .then(if (p.hat == h) Modifier.background(C.sage) else Modifier), contentAlignment = Alignment.Center) { Pic(h, Modifier.size(40.dp)) }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Link(tr("Открытка", "Postcard")) { Ui.postcard = Post.Pet(p.id) }
        Spacer(Modifier.weight(1f))
        if (p.id != w.companion) Link(if (sure) tr("Точно отпустить?", "Let go for sure?") else tr("Отпустить", "Let go"), color = C.rose) {
            if (sure) { store.release(p.id); Ui.pet = null } else sure = true
        }
    }
    Spacer(Modifier.heightIn(min = 4.dp))
}
