package app.bloomling.ui.garden

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Pose
import app.bloomling.domain.Shop
import app.bloomling.domain.Treat
import app.bloomling.domain.Walk
import app.bloomling.domain.World
import app.bloomling.domain.date
import app.bloomling.domain.soft
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Critter
import app.bloomling.share.Post
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.paper

/** Screenshot builds show the walk's postcard only when asked for (demo target "walk"), so it doesn't cover the garden. */
object WalkCard { var asked by androidx.compose.runtime.mutableStateOf(false) }

/** The garden's moments as cards over the scene: a new chapter, the week's bouquet, the postcard from the walk. */
@Composable
fun BoxScope.Moments(w: World, store: Store) {
    val today = store.today()
    val step = Ui.flow.firstOrNull()
    val back = w.walk?.takeIf { it.day < today && w.buddy != null && !Engine.out(w, today, java.time.LocalTime.now().hour) }
    val idle = !Ui.marking && Ui.answering == null && Ui.reaction == null && !Ui.planting && Ui.pet == null && Ui.day == null && Ui.letter == null && !Ui.weekOpen && !Ui.guestOpen && !app.bloomling.ui.kit.Help.open
    when {
        step == Ui.Step.CHAPTER -> Veil { Chapter(w) }
        step == Ui.Step.BOUQUET -> Veil { Bouquet(w, today) }
        back != null && idle && (!app.bloomling.ui.kit.Still.on || WalkCard.asked) -> Veil { Postcard(w, back, today, store) }
    }
}

@Composable
private fun BoxScope.Veil(content: @Composable ColumnScope.() -> Unit) {
    BackHandler {}
    Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null) {})
    AnimatedVisibility(true, Modifier.align(Alignment.Center), enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 420.dp).fillMaxWidth().card(24.dp).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, content = content,
        )
    }
}

@Composable
private fun Kicker(text: String) = Text(text.uppercase(), style = T.tiny.copy(color = C.rose, letterSpacing = T.tiny.fontSize * 0.12f), textAlign = TextAlign.Center)

@Composable
private fun Chapter(w: World) {
    val p = w.buddy ?: run { Ui.next(); return }
    val l = Engine.level(p.trust)
    val sp = Catalog.sp(p.species)
    Kicker(tr("Глава ${l + 1} из 4", "Chapter ${l + 1} of 4"))
    Spacer(Modifier.height(6.dp))
    Critter(p.species, Pose.HAPPY, 150.dp, hat = p.hat)
    Text(soft(p.name) + tr(" – теперь ", " is now ") + Engine.levelName(l).lowercase(), style = T.title, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    val body = when (l) {
        3 -> sp?.story.orEmpty()
        else -> sp?.about.orEmpty()
    }
    if (body.isNotBlank()) Text(body, style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(when (l) {
        1 -> tr("Следующая глава – когда станете друзьями: тогда в долине появится домик.", "Next chapter: when you're friends – then a little house appears in the valley.")
        2 -> tr("Друг строит себе домик в долине. Последняя глава – история, которую он расскажет родной душе.", "A friend builds a little house in the valley. The last chapter is a story told to a kindred spirit.")
        else -> tr("Это вся история. Теперь она хранится в книге.", "That's the whole story. It's kept in the book now.")
    }, style = T.small, textAlign = TextAlign.Center)
    Spacer(Modifier.height(14.dp))
    Btn(tr("Дальше", "Next"), Modifier.fillMaxWidth()) { Ui.next() }
}

/** The front edge of each wrap's paper, left to right, as fractions of the picture: below it is the front panel. */
internal val WRAP_FRONT = listOf(
    listOf(0f to 0.15f, 0.10f to 0.26f, 0.27f to 0.25f, 0.42f to 0.35f, 0.50f to 0.37f, 0.75f to 0.24f, 0.98f to 0.16f, 1f to 0.16f),
    listOf(0f to 0.36f, 0.22f to 0.38f, 0.42f to 0.50f, 0.50f to 0.50f, 0.72f to 0.38f, 0.97f to 0.39f, 1f to 0.39f),
)

private fun front(edge: List<Pair<Float, Float>>) = androidx.compose.foundation.shape.GenericShape { size, _ ->
    moveTo(0f, size.height)
    for ((x, y) in edge) lineTo(x * size.width, y * size.height)
    lineTo(size.width, size.height)
    close()
}

@Composable
private fun Bouquet(w: World, today: Long) {
    val day = w.bouquets.lastOrNull() ?: today
    val ms = Engine.bouquetOf(w, day)
    Kicker(tr("Неделя собралась в букет", "The week made a bouquet"))
    Spacer(Modifier.height(6.dp))
    // the week's flowers in a paper wrap: the whole wrap behind, the flowers, then the wrap's front panel
    // again on top, cut along its fold, so the heads rise out of the mouth and the stems go inside
    val wrap = ((day % 2 + 2) % 2).toInt()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.4f), contentAlignment = Alignment.BottomCenter) {
        val wrapW = maxWidth * 0.50f
        val wrapH = wrapW * (300f / 284f)
        Pic("wrap_$wrap", Modifier.width(wrapW).height(wrapH))
        val n = ms.size
        for ((i, m) in ms.withIndex()) {
            val a = (i - (n - 1) / 2f) * 13f
            val lift = if (i % 2 == 0) 0.dp else 10.dp
            Pic(Flowers.pic(m.mood, m.shade), Modifier.width(maxWidth * if (m.note.isNotBlank()) 0.46f else 0.41f).aspectRatio(1f)
                .offset(y = -(wrapH * 0.42f) - lift)
                .graphicsLayer { rotationZ = a; transformOrigin = TransformOrigin(0.5f, 1.15f) }, align = Alignment.BottomCenter)
        }
        Pic("wrap_$wrap", Modifier.width(wrapW).height(wrapH).clip(front(WRAP_FRONT[wrap])))
    }
    Text(tr("Букет недели", "The week's bouquet"), style = T.title)
    val top = ms.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
    if (top != null) Text(tr("Семь вечеров, больше всего – ${top.ru.lowercase()}.", "Seven evenings, mostly ${top.en.lowercase()}."), style = T.small, textAlign = TextAlign.Center)
    ms.lastOrNull { it.note.isNotBlank() }?.let {
        Spacer(Modifier.height(8.dp))
        Text(tr("Строка недели: ", "Line of the week: ") + "«${it.note.trimEnd('.')}»", style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paper(14.dp).padding(12.dp))
    }
    Spacer(Modifier.height(14.dp))
    Btn(tr("Красиво!", "Lovely!"), Modifier.fillMaxWidth()) { Ui.next() }
    Link(tr("Поделиться букетом", "Share the bouquet")) { Ui.postcard = Post.Week(day) }
}

@Composable
private fun Postcard(w: World, wk: Walk, today: Long, store: Store) {
    val area = Engine.AREAS.getOrElse(wk.area) { Engine.AREAS[0] }
    val met = Catalog.sp(wk.met)
    Kicker(tr("Открытка с прогулки", "A postcard from the walk"))
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier.fillMaxWidth(0.94f).graphicsLayer { rotationZ = -2f }.clip(RoundedCornerShape(6.dp)).background(Color.White)
            .border(1.dp, C.edge, RoundedCornerShape(6.dp)).padding(6.dp),
    ) {
        Pic(area.pic, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(3.dp)), scale = ContentScale.Crop)
        if (met != null) Box(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 6.dp)) { Critter(met.key, Pose.HAPPY, 100.dp, breathe = false) }
        Text(area.title, style = T.tiny.copy(color = C.rose), modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(4.dp)).background(C.paper)
            .border(1.5.dp, C.rose, RoundedCornerShape(4.dp)).padding(horizontal = 7.dp, vertical = 3.dp))
    }
    Spacer(Modifier.height(10.dp))
    if (met != null) Text(tr("Кто встретился: ${met.title} – передаёт привет!", "Met on the way: ${met.title}, who says hello!"), style = T.small.copy(color = C.ink), textAlign = TextAlign.Center)
    // the find
    val f = wk.find
    val item = Shop.item(f)
    val treat = Treat.entries.firstOrNull { it.name == f }
    val pic = item?.key ?: treat?.pic
    if (pic != null) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().paper(14.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic(pic, Modifier.size(54.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item?.title ?: treat?.title.orEmpty(), style = T.name)
                    if (item != null) Text(tr("редкое", "rare"), style = T.tiny.copy(color = C.onAccent),
                        modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).background(C.rose).padding(horizontal = 6.dp, vertical = 1.dp))
                }
                Text(when {
                    item?.isHat == true -> tr("Нашлось далеко-далеко. Можно надеть кому-нибудь из жильцов.", "Found far away. Any resident can wear it.")
                    item != null -> tr("Нашлось далеко-далеко. Можно поставить в палисаднике.", "Found far away. It can stand in the garden.")
                    else -> tr("Угощение – можно угостить любого жильца.", "A treat for any resident.")
                }, style = T.tiny)
            }
        }
    }
    // picked once: asking to forget it must not bring up another day
    remember(today) { Engine.memory(w, today) }?.let { m ->
        val off = m.day in w.forgot
        Spacer(Modifier.height(10.dp))
        Text(if (off) tr("Хорошо, об этом дне больше не напомню.", "All right, I won't bring that day up again.")
            else tr("А ещё вспомнилось: ${date(m.day, today)} в дневнике было «${m.note.trimEnd('.')}». Помнишь тот день?",
            "And I remembered: on ${date(m.day, today)} the diary said «${m.note.trimEnd('.')}». Remember that day?"),
            style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().paper(14.dp).padding(12.dp))
        Link(if (off) tr("Вернуть", "Undo") else tr("Больше не вспоминать этот день", "Don't bring this day up again"), color = C.ink2) { store.forget(m.day, !off) }
    }
    Spacer(Modifier.height(10.dp))
    Btn(tr("Спасибо!", "Thank you!"), Modifier.fillMaxWidth()) { store.walkBack() }
}
