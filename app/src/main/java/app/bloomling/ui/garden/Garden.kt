package app.bloomling.ui.garden

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Mark
import app.bloomling.domain.Pose
import app.bloomling.domain.Season
import app.bloomling.domain.World
import app.bloomling.domain.count
import app.bloomling.domain.date
import app.bloomling.domain.soft
import app.bloomling.domain.tr
import app.bloomling.domain.weekday
import app.bloomling.ui.Screen
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Art
import app.bloomling.ui.kit.Bar
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.DewCount
import app.bloomling.ui.kit.Help
import app.bloomling.ui.kit.Ic
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Round
import app.bloomling.ui.kit.Scene
import app.bloomling.ui.kit.SceneScope
import app.bloomling.ui.kit.Still
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.Tool
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.paper
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * The garden picture is 941 × 1672. Only the last nine days stand in the beds (older ones live in the book):
 * a loose cluster on each side of the path, kept inside the part of the picture every phone shows.
 * Today stands right by the path, yesterday across from it, and so on.
 */
private val BED = listOf(0.660f to 0.545f, 0.785f to 0.525f, 0.730f to 0.615f, 0.825f to 0.635f, 0.695f to 0.700f)
val SLOTS: List<Pair<Float, Float>> = (0 until 9).map { i -> val (x, y) = BED[i / 2]; if (i % 2 == 0) x to y else 1f - x to y }

/** Nearer flowers are bigger: the beds go back toward the house. */
private fun depth(y: Float) = 0.15f + (y - 0.52f) * 0.36f

/** Where garden things stand, on the ground: the snowy strip by the house and the front corners of the beds. */
val DECOR_SPOTS = listOf(0.17f to 0.437f, 0.36f to 0.443f, 0.64f to 0.443f, 0.83f to 0.437f, 0.21f to 0.728f, 0.79f to 0.728f)

/** The companion and the guest stand on the path, by the gate. */
private const val BX = 0.5f
private const val BY = 0.885f
private const val BW = 0.30f
private const val GX = 0.80f
private const val GY = 0.885f
private const val GW = 0.17f

fun night() = LocalTime.now().hour.let { it >= 22 || it < 6 }
fun eveningNow() = LocalTime.now().hour >= 17 || LocalTime.now().hour < 6

@Composable
fun GardenScreen(store: Store, w: World) {
    val today = store.today()
    val season = Season.of(today)
    val buddy = w.buddy
    val told = w.marksOn(today).isNotEmpty()
    val swipe = Modifier.pointerInput(Unit) {
        var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (dx < -120 && Ui.placing == null) { store.bump("valley"); Ui.go(Screen.Valley) } }) { _, d -> dx += d }
    }
    // the evening after a mark: the flower grows, the companion answers, then the cards
    var stage by remember { mutableIntStateOf(2) }
    val r = Ui.reaction
    LaunchedEffect(r) {
        r ?: return@LaunchedEffect
        if (Ui.planting) {
            stage = 0; delay(80); stage = 1; delay(1500); stage = 2; delay(2200)
            Ui.planting = false
        }
        Ui.say = r.line
        if (r.badges.isNotEmpty()) Ui.toast = tr("Новый значок! Загляни в книгу.", "A new badge! Look in the book.")
        delay(if (r.help != null) 5200 else 3000)
        Ui.startFlow(buildList {
            if (r.guest && store.now().guest != null) add(Ui.Step.GUEST)
            if (r.level >= 1) add(Ui.Step.CHAPTER)
            if (r.bouquet) add(Ui.Step.BOUQUET)
        })
    }
    LaunchedEffect(Ui.evening) {
        if (!Ui.evening) return@LaunchedEffect
        val wk = store.now().walk
        Ui.say = when {
            wk == null -> null
            !eveningNow() -> tr("Вечером схожу погулять. К утру вернусь – с чем-нибудь для тебя.", "I'll go for a walk tonight. Back by morning, with something for you.")
            wk.far -> tr("Сегодня столько всего – пойду гулять далеко. К утру вернусь!", "So much today – I'll walk far tonight. Back by morning!")
            else -> tr("Пойду прогуляюсь недалеко. К утру вернусь – с чем-нибудь для тебя.", "A short walk tonight. Back by morning, with something for you.")
        }
        delay(3600)
        Ui.say = null; Ui.staying = false; Ui.evening = false
    }
    val away = buddy != null && Engine.out(w, today, LocalTime.now().hour) && !Ui.staying && r == null
    // it has walked off: the note about it stands right above the buttons, never under them (#8)
    var gone by remember { mutableStateOf(false) }
    LaunchedEffect(away) { if (away && !Still.on) delay(2600); gone = away }
    // the question of the day waits for its answer, whatever else was told (#12)
    val asked = buddy != null && w.answerOn(today) == null
    // where the buttons begin: the companion and the guest stand above them on any screen (#20)
    var bar by remember { mutableStateOf<Dp?>(null) }
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().then(swipe)) {
        Scene("garden_${season.key}") {
            Bed(w, store, today)
            w.guest?.let { g -> Guest(g.species, Engine.guestHidden(w), bar) }
            if (buddy != null) Companion(w, buddy.species, buddy.hat, today, away, bar)
            if (Ui.planting) w.flower(today)?.let { Planting(it, stage, r?.dew ?: 0) }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column {
                    Column(Modifier.card(14.dp).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(weekday(today), style = T.name)
                        Text(date(today, today), style = T.tiny)
                    }
                    if (buddy != null) Trust(w, Modifier.padding(top = 6.dp))
                    // a day off (#5): the garden waits; a tap brings everything back
                    if (w.settings.restFrom > 0) Column(Modifier.padding(top = 6.dp).card(14.dp).clickable {
                        store.rest(false)
                        Ui.toast = tr("С возвращением! Всё на месте.", "Welcome back! Everything's in its place.")
                    }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(tr("Выходной", "Day off"), style = T.name)
                        Text(tr("нажми, чтобы вернуться", "tap to come back"), style = T.tiny)
                    }
                }
                Spacer(Modifier.weight(1f))
                DewCount(w.dew, Modifier.clickable { Ui.go(Screen.Shop) })
                Spacer(Modifier.width(8.dp))
                Round(Ic.HELP, size = 40.dp) { Help.open = true }
                Spacer(Modifier.width(8.dp))
                Round(Ic.GEAR, size = 40.dp) { Ui.go(Screen.Settings) }
            }
            Tip("garden3", tr("Расскажи о дне – вырастет цветок. Смахни влево – долина.",
                "Tell about the day – a flower grows. Swipe left for the valley."),
                Modifier.padding(top = 6.dp))
            Spacer(Modifier.weight(1f))
            if (gone && away && Ui.placing == null && Ui.say == null) Column(
                Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp).card(14.dp, C.bubble).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(tr("Гуляет.\nВернётся к утру.", "Out walking.\nBack by morning."), style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center)
                if (asked) Reply(tr("Ответить на вопрос дня", "Answer today's question")) { Ui.answering = today }
            }
            if (Ui.placing != null) Placing(w, store)
            else if (r == null && !Ui.planting) Row(Modifier.fillMaxWidth().onGloballyPositioned { bar = with(density) { it.positionInRoot().y.toDp() } }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Tool(Ic.BOOK, tr("Книга", "Book")) { store.bump("book"); Ui.go(Screen.Book) }
                Tool(Ic.SHOP, tr("Лавка", "Shop")) { Ui.go(Screen.Shop) }
                Btn(if (told) tr("Ещё о дне", "More") else tr("Рассказать\nо дне", "Tell about\nthe day"), Modifier.widthIn(min = 118.dp).padding(bottom = 16.dp)) { Ui.marking = true }
                Tool(Ic.VALLEY, tr("Долина", "Valley")) { store.bump("valley"); Ui.go(Screen.Valley) }
                Tool(Ic.ERRAND, tr("Неделя", "Week"), badge = w.errands.any { it.done && !it.claimed }) { Ui.weekOpen = true }
            }
        }
    }
}

/** The little green button that opens the answer to the question of the day (#12). */
@Composable
private fun Reply(text: String, onClick: () -> Unit) {
    Text(text, style = T.small.copy(color = C.onAccent), textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.moss).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp))
}

/** Where a garden thing stands: wherever it was moved to, or its first spot. */
fun spotOf(p: app.bloomling.domain.Placed): Pair<Float, Float> =
    if (p.x >= 0f) p.x to p.y else DECOR_SPOTS.getOrElse(p.spot) { 0.5f to 0.80f }

/** Things further back, by the house, are smaller. */
private fun decorDepth(y: Float) = 0.12f + (y - 0.43f).coerceAtLeast(0f) * 0.14f

/**
 * Garden things and flowers drawn together, back to front, so whatever is nearer stands in front.
 * A tap on a thing picks it up; while picked it follows the finger and is put down where it is let go.
 */
@Composable
private fun SceneScope.Bed(w: World, store: Store, today: Long) {
    val placing = Ui.placing
    val ctx = LocalContext.current
    data class One(val y: Float, val draw: @Composable () -> Unit)
    val all = mutableListOf<One>()
    for (i in SLOTS.indices) {
        if (i == 0 && Ui.planting) continue
        val m = w.flower(today - i) ?: continue
        val (x, y) = SLOTS[i]
        // a day with a line in the diary grows a lusher flower
        val s = depth(y) * if (m.note.isNotBlank()) 1.12f else 1f
        val size = w(s)
        // the root goes to the spot, not the middle of the picture: a bent flower has its root aside (#7)
        val foot = Art.foot(ctx, Flowers.look(m, today))
        all += One(y) { At(x + (0.5f - foot) * s, y, size) { Sway(i, foot) { Pic(Flowers.look(m, today), Modifier.size(size).clickable(enabled = placing == null) { Ui.day = m.day }, align = Alignment.BottomCenter) } } }
    }
    for (p in w.placed) {
        val (x0, y0) = spotOf(p)
        all += One(y0) {
            androidx.compose.runtime.key(p.item) {
                var drag by remember(p.item, x0, y0) { androidx.compose.runtime.mutableStateOf(x0 to y0) }
                val (x, y) = drag
                val s = w(decorDepth(y))
                val picked = placing == p.item
                val unit = w(1f).value
                At(x, y, s) {
                    Box(
                        Modifier.size(s).then(
                            if (picked) Modifier.pointerInput(p.item) {
                                detectDragGestures(onDragEnd = { store.moveDecor(p.item, drag.first, drag.second) }) { c, d ->
                                    c.consume()
                                    drag = (drag.first + d.x / density / unit).coerceIn(0.10f, 0.90f) to (drag.second + d.y / density / (unit * 1672f / 941f)).coerceIn(0.43f, 0.88f)
                                }
                            } else Modifier.clickable(enabled = placing == null || placing != p.item) { Ui.placing = p.item },
                        ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(Modifier.size(s * 0.8f, s * 0.14f).offset(y = s * 0.04f).clip(RoundedCornerShape(50))
                            .background(if (picked) C.rose.copy(alpha = 0.45f) else Color(0x33302010)))
                        Pic(p.item, Modifier.size(s).graphicsLayer { if (picked) { scaleX = 1.08f; scaleY = 1.08f; transformOrigin = TransformOrigin(0.5f, 1f) } },
                            align = Alignment.BottomCenter, alpha = if (placing != null && !picked) 0.6f else 1f)
                    }
                }
            }
        }
    }
    for (one in all.sortedBy { it.y }) one.draw()
}

/** The hint while a garden thing is picked up: drag it anywhere, then done. */
@Composable
private fun Placing(w: World, store: Store) {
    val key = Ui.placing ?: return
    val item = app.bloomling.domain.Shop.item(key)
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(18.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Pic(key, Modifier.size(44.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(item?.title ?: "", style = T.name)
            Text(tr("Перетащи пальцем куда хочется. Другую вещь можно взять, нажав на неё.", "Drag it anywhere with your finger. Tap another thing to take it instead."), style = T.tiny)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(tr("Готово", "Done"), style = T.small.copy(color = C.moss), modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { Ui.placing = null }.padding(6.dp))
            Text(tr("Убрать", "Remove"), style = T.small.copy(color = C.rose),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { store.place(key, null); Ui.placing = null; Ui.toast = tr("Убрано в лавку – можно поставить снова.", "Put away – you can place it again from the shop.") }.padding(6.dp))
        }
    }
}

/** The companion's trust as a little pill: its level and how many evenings until the next chapter of its story. */
@Composable
private fun Trust(w: World, modifier: Modifier = Modifier) {
    val p = w.buddy ?: return
    val l = Engine.level(p.trust)
    val next = Engine.toNext(p)
    Column(modifier.widthIn(max = 190.dp).card(14.dp).clickable { Ui.pet = p.id }.padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(soft(p.name) + " · " + Engine.levelName(l).lowercase(), style = T.tiny.copy(color = C.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (next != null) {
            Bar(next.first, Modifier.padding(vertical = 3.dp).width(150.dp), color = C.rose)
            Text(tr("до новой главы: ", "next chapter: ") + count(next.second, "вечер", "вечера", "вечеров", "evening", "evenings"), style = T.tiny)
        }
    }
}

/** Flowers sway a little in the wind, each in its own time. */
@Composable
private fun Sway(i: Int, foot: Float, content: @Composable () -> Unit) {
    if (Still.on) { content(); return }
    val t = rememberInfiniteTransition(label = "sway")
    val a by t.animateFloat(-1.1f, 1.1f, infiniteRepeatable(tween(3200 + i * 230, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse), label = "a")
    Box(Modifier.graphicsLayer { rotationZ = a; transformOrigin = TransformOrigin(foot, 1f) }) { content() }
}

/**
 * Today's flower grows out of the bed in a soft warm light: it rises from the soil, opens, and settles.
 * Stage 0 is the bare soil, 1 the growing, 2 the flower in bloom with its name.
 */
@Composable
private fun SceneScope.Planting(m: Mark, stage: Int, dew: Int) {
    val (x, y) = SLOTS[0]
    val cx = x(x); val cy = y(y)
    val s = depth(y) * if (m.note.isNotBlank()) 1.12f else 1f
    val size = w(s)
    val foot = Art.foot(LocalContext.current, Flowers.pic(m.mood, m.shade))
    val dim by animateFloatAsState(if (stage >= 1) 1f else 0f, tween(700), label = "dim")
    Box(Modifier.fillMaxSize().drawBehind {
        val c = Offset(cx.toPx(), (cy - size * 0.5f).toPx())
        drawRect(Color(0x55201810).copy(alpha = 0.33f * dim))
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFF1C8), Color.Transparent), c, size.toPx() * 1.3f), size.toPx() * 1.3f, c, alpha = dim)
    })
    val grow by animateFloatAsState(if (stage >= 1) 1f else 0f, tween(1400, easing = androidx.compose.animation.core.LinearOutSlowInEasing), label = "grow")
    val open by animateFloatAsState(if (stage >= 1) 1f else 0f, tween(1400, delayMillis = 300, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "open")
    val pop by animateFloatAsState(if (stage == 2) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 300f), label = "pop")
    At(x + (0.5f - foot) * s, y, size) {
        // it rises from the soil: taller first, then wider, with a little bounce at the end
        Pic(Flowers.pic(m.mood, m.shade), Modifier.size(size).graphicsLayer {
            scaleY = grow * (1f + 0.06f * pop * (1f - pop) * 4f)
            scaleX = 0.55f + 0.45f * open
            alpha = (grow * 3f).coerceAtMost(1f)
            transformOrigin = TransformOrigin(foot, 1f)
        }, align = Alignment.BottomCenter)
    }
    // a few motes of light rise around it
    if (stage >= 1 && !Still.on) {
        val t = rememberInfiniteTransition(label = "motes")
        val f by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800)), label = "f")
        Box(Modifier.fillMaxSize().drawBehind {
            for (k in 0 until 6) {
                val p = (f + k / 6f) % 1f
                val dx = (k - 2.5f) * size.toPx() * 0.16f
                drawCircle(Color(0xFFFFF4C9), 2.5.dp.toPx() * (1f - p), Offset(cx.toPx() + dx, (cy - size * (0.2f + 0.9f * p)).toPx()), alpha = (1f - p) * dim)
            }
        })
    }
    if (stage == 2) {
        Box(Modifier.fillMaxWidth().offset(x = (cx - screenW / 2).coerceIn((-70).dp, 70.dp), y = cy + 14.dp).graphicsLayer { alpha = pop.coerceIn(0f, 1f) }, contentAlignment = Alignment.TopCenter) {
            Column(Modifier.padding(horizontal = 30.dp).card(14.dp).padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Flowers.name(m.mood, m.shade), style = T.name)
                Text(m.mood.title.lowercase() + " · " + m.shade.title + if (m.note.isNotBlank()) tr(" · с записью", " · with a line") else "", style = T.tiny)
                if (dew > 0) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pic("ic_dew", Modifier.size(18.dp)); Text(" +$dew", style = T.uiM.copy(color = C.dew))
                }
            }
        }
    }
}

@Composable
private fun SceneScope.Guest(species: String, hidden: Boolean, bar: Dp?) {
    val s = w(GW)
    val t = if (Still.on) null else rememberInfiniteTransition(label = "guest")
    val bob = t?.animateFloat(0f, -6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
    At(GX, upTo(GY, bar), s) {
        Box(Modifier.size(s).clickable { if (hidden) Ui.riddle = true else Ui.guestOpen = true }) {
            Critter(species, Pose.SIT, s, flip = true, silhouette = hidden, alpha = if (hidden) 0.85f else 1f)
            Box(Modifier.align(Alignment.TopEnd).offset(y = (bob?.value ?: 0f).dp).size(26.dp).card(13.dp), contentAlignment = Alignment.Center) {
                Text(if (hidden) "?" else "!", style = T.uiM.copy(color = C.rose))
            }
        }
    }
}

@Composable
private fun SceneScope.Companion(w: World, species: String, hat: String, today: Long, away: Boolean, bar: Dp?) {
    val s = w(BW)
    val by = upTo(BY, bar)
    val r = Ui.reaction
    val pose = when { r != null && !Ui.planting -> r.pose; Ui.planting -> Pose.HAPPY; night() -> Pose.ASLEEP; else -> Pose.SIT }
    // leaving for the walk: it walks off to the right
    val gone by animateDpAsState(if (away) screenW else 0.dp, tween(if (Still.on) 0 else 2600), label = "walk")
    if (gone < screenW) At(BX, by, s) {
        Box(Modifier.offset(x = gone).size(s).clickable(remember { MutableInteractionSource() }, null) { Ui.pet = w.companion.takeIf { w.pet(it) != null } ?: w.buddy?.id }) {
            Critter(species, pose, s, hat = hat)
        }
    }
    if (away) return
    // what the companion says: its answer after a mark, a letter, or the question of the day until it is told
    val letter = w.letters.lastOrNull { !it.read }
    // by day, before anything is told, it simply greets (#16); its question of the day comes after that, or in the evening
    val greeting = w.marksOn(today).isEmpty() && w.answerOn(today) == null && LocalTime.now().hour in 6..16
    val bubble: String? = when {
        Ui.planting -> null
        Ui.say != null -> Ui.say
        r != null -> null
        letter != null -> tr("У меня для тебя весточка.", "I have a letter for you.")
        greeting -> Engine.greet(LocalTime.now().hour)
        w.answerOn(today) != null -> null
        pose == Pose.ASLEEP -> tr("Вопрос дня ждёт ответа.", "The question of the day is waiting.")
        else -> Engine.question(w, today)
    }
    val asking = bubble != null && Ui.say == null && letter == null
    if (bubble != null) {
        Column(Modifier.fillMaxWidth().offset(y = y(by) - s - 8.dp).graphicsLayer { translationY = -size.height }, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.padding(horizontal = 36.dp).widthIn(max = 320.dp).clip(RoundedCornerShape(18.dp)).card(18.dp, C.bubble)
                    .clickable { if (Ui.say != null) return@clickable; if (letter != null) Ui.letter = letter.id else if (greeting) Ui.marking = true else Ui.answering = today }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (letter != null && Ui.say == null) { Pic("ic_letter", Modifier.size(28.dp)); Spacer(Modifier.width(8.dp)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(bubble, style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    // a greeting has no button of its own: telling about the day is the big one right below
                    if (asking && !greeting) Reply(tr("Ответить", "Answer")) { Ui.answering = today }
                }
            }
            val help = r?.help
            if (help != null && Ui.say != null) {
                Spacer(Modifier.height(6.dp))
                Column(Modifier.padding(horizontal = 36.dp).widthIn(max = 320.dp).paper(14.dp).background(C.paper2).padding(12.dp)) {
                    Text(tr("Маленькое дело", "One small thing"), style = T.name.copy(color = C.moss))
                    Text(help, style = T.small.copy(color = C.ink))
                }
            }
        }
    }
}
