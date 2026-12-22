package app.bloomling.ui.garden

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.bloomling.data.Store
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.OwnTag
import app.bloomling.domain.Pose
import app.bloomling.domain.Shade
import app.bloomling.domain.Tag
import app.bloomling.domain.Weather
import app.bloomling.domain.icon
import app.bloomling.domain.label
import app.bloomling.domain.World
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Field
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Section
import app.bloomling.ui.kit.Sheet
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.Wrap
import app.bloomling.ui.kit.card
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Pictures an own thing of the day can wear; without one it is a paper label. */

/** The flower that stands for a mood in the picker. */
private fun moodFlower(m: Mood) = Flowers.pic(m, Flowers.FIT.getValue(m).first())

/** The camera and the gallery for the photo of the day; each hands back the kept file's name. */
@Composable
internal fun rememberPhoto(store: Store, onPhoto: (String) -> Unit): Pair<() -> Unit, () -> Unit> {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var shot by remember { mutableStateOf<File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = shot ?: return@rememberLauncherForActivityResult
        if (ok && f.length() > 0) scope.launch {
            val name = "p${System.currentTimeMillis()}.jpg"
            val kept = withContext(Dispatchers.IO) { keepPhoto(store, { f.inputStream() }, name).also { f.delete() } }
            if (kept != null) onPhoto(kept)
        } else f.delete()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val name = "p${System.currentTimeMillis()}.jpg"
            val kept = withContext(Dispatchers.IO) { keepPhoto(store, { ctx.contentResolver.openInputStream(uri) }, name) }
            if (kept != null) onPhoto(kept)
        }
    }
    val shoot = {
        val f = File(ctx.cacheDir, "shot.jpg").apply { delete() }
        shot = f
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        runCatching { camera.launch(uri) }.onFailure { Ui.toast = tr("Камера не открылась", "The camera didn't open") }
        Unit
    }
    val pick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    return shoot to pick
}

/**
 * Telling the companion about the day, one small step at a time: the mood, its shade, the things the day had,
 * and a line for the diary. At the end the flower is planted.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BoxScope.TalkSheet(w: World, store: Store) {
    val open = Ui.marking && Ui.editing == null
    val today = store.today()
    val buddy = w.buddy
    var step by remember(open) { mutableIntStateOf(if (Ui.preset != null) 1 else 0) }
    var mood by remember(open) { mutableStateOf(Ui.preset) }
    var shade by remember(open) { mutableStateOf<Shade?>(null) }
    var energy by remember(open) { mutableIntStateOf(3) }
    var tags by remember(open) { mutableStateOf(setOf<Tag>()) }
    var own by remember(open) { mutableStateOf(setOf<String>()) }
    var period by remember(open) { mutableStateOf(false) }
    var note by remember(open) { mutableStateOf("") }
    var photo by remember(open) { mutableStateOf("") }
    var weathers by remember(open) { mutableStateOf(listOf<Weather>()) }
    var feels by remember(open) { mutableStateOf(setOf<String>()) }
    // a thing of the day being renamed or repainted (#5)
    var editing by remember(open) { mutableStateOf<Any?>(null) }
    // the day told about: today, or yesterday if the evening slipped by (#2); past midnight it starts with yesterday (#10)
    var day by remember(open) { mutableStateOf(Engine.dayToTell(w, today, java.time.LocalTime.now().hour)) }
    var said by remember(open) { mutableStateOf<String?>(null) }
    var allShades by remember(open) { mutableStateOf(false) }
    var adding by remember(open) { mutableStateOf(false) }
    val (shoot, pick) = rememberPhoto(store) { photo = it }
    fun close() { Ui.marking = false; Ui.preset = null }

    Sheet(open, ::close, scroll = true) {
        if (step == 0) Tip("talk", tr("Цветок растёт по настроению. Остальное – по желанию.", "The flower grows from the mood. The rest is up to you."))
        // the companion, talking from the top of the sheet
        val line = when (step) {
            0 -> if (day < today) tr("А как было вчера?", "And how was yesterday?") else tr("Как ты сегодня?", "How are you today?")
            1 -> tr("А какая она – ", "And what kind of ") + (mood?.title?.lowercase() ?: "") + tr("?", "?")
            2 -> said ?: if (day < today) tr("Что было во вчерашнем дне? Можно ничего не выбирать.", "What did yesterday have? Picking nothing is fine.")
                else tr("Что было в дне? Можно ничего не выбирать.", "What did the day have? Picking nothing is fine.")
            else -> if (day < today) tr("Что записать о вчерашнем дне?", "What shall we write about yesterday?") else tr("Что записать об этом дне?", "What shall we write about today?")
        }
        Row(verticalAlignment = Alignment.Bottom) {
            if (buddy != null) Critter(buddy.species, if (step == 2 && said != null) Pose.HAPPY else Pose.SIT, 68.dp, hat = buddy.hat, breathe = false)
            Spacer(Modifier.width(8.dp))
            Text(line, style = T.italic.copy(color = C.ink), modifier = Modifier.weight(1f).padding(bottom = 10.dp).card(16.dp, C.bubble).padding(horizontal = 12.dp, vertical = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "step") { st ->
            Column {
                when (st) {
                    0 -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (m in Mood.entries) Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { mood = m; shade = null; step = 1 }.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Pic(moodFlower(m), Modifier.size(60.dp))
                                Text(m.title, style = T.tiny.copy(color = C.ink, fontSize = T.tiny.fontSize * m.fit), textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
                            }
                        }
                        // forgot last evening? the flower goes to yesterday's bed (#2)
                        Spacer(Modifier.height(10.dp))
                        DayChoice(w, today, day) { day = it }
                    }
                    1 -> {
                        // one screen, two clear parts: the shade picks the flower; the feelings are whatever else was mixed in (#6)
                        val m = mood ?: Mood.CALM
                        val fit = Flowers.FIT.getValue(m)
                        // from the widget the talk starts here: past midnight the day must still be seen (#10)
                        if (Ui.preset != null && day < today) { DayChoice(w, today, day) { day = it }; Spacer(Modifier.height(10.dp)) }
                        Section(tr("Какой цветок вырастет", "Which flower grows"), Modifier.padding(bottom = 6.dp))
                        for (row in fit.chunked(2)) {
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (s in row) ShadeCard(m, s, shade == s, Modifier.weight(1f)) { shade = s }
                            }
                        }
                        if (allShades || (shade != null && shade !in fit)) Wrap(gap = 6.dp) {
                            for (s in Shade.entries - fit.toSet()) Chip(s.title, shade == s, tint = C.mood(m)) { shade = s }
                        } else Link(tr("Другой оттенок", "Another shade")) { allShades = true }
                        Section(tr("Что ещё было внутри – по желанию", "What else was inside – if you like"), Modifier.padding(top = 10.dp, bottom = 6.dp))
                        Text(tr("Можно несколько чувств, и из других настроений тоже.", "Several feelings are fine, from other moods too."), style = T.tiny, modifier = Modifier.padding(bottom = 6.dp))
                        FeelPicker(w, store, m, feels) { feels = it }
                        Spacer(Modifier.height(14.dp))
                        Btn(if (shade == null) tr("Выбери цветок", "Pick a flower") else tr("Дальше", "Next"), Modifier.fillMaxWidth(), enabled = shade != null) { step = 2 }
                    }
                    2 -> {
                        val st = w.settings
                        val items = buildList {
                            for (t in Tag.entries) if (t.name !in st.hidden) add(Triple(t.icon(st), t.label(st), t as Any))
                            for (o in st.own) add(Triple(o.pic, o.name, o as Any))
                        }
                        val tint = mood?.let { C.mood(it) } ?: C.moss
                        for (row in (items + null).chunked(4)) {
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (it in row) {
                                    val mod = Modifier.weight(1f)
                                    when (val k = it?.third) {
                                        is Tag -> Token(k.icon(st), k.label(st), k in tags, tint, mod, onLong = { editing = k; adding = false }) {
                                            tags = if (k in tags) tags - k else tags + k
                                            said = if (k in tags) k.say else null
                                        }
                                        is OwnTag -> Token(k.pic, k.name, k.name in own, tint, mod, onLong = { editing = k; adding = false }) {
                                            own = if (k.name in own) own - k.name else own + k.name
                                            said = if (k.name in own) tr("«${k.name}» – запомню.", "«${k.name}» – I'll remember.") else null
                                        }
                                        else -> Token("", "+ " + tr("своё", "own"), adding, C.moss, mod, plus = true) { adding = !adding; editing = null }
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        when (val e = editing) {
                            is Tag -> EditThing(w, store, e, null) { editing = null }
                            is OwnTag -> EditThing(w, store, null, e) { editing = null; own = own.filter { n -> st.own.any { it.name == n } }.toSet() }
                        }
                        Text(tr("Долгое нажатие – переименовать, сменить картинку или спрятать.", "Long-press to rename, repaint or put away."), style = T.tiny, modifier = Modifier.padding(bottom = 4.dp))
                        // the weather that day (#1); several if it changed (#5)
                        Section(tr("Погода – можно несколько", "Weather – several if it changed"))
                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (wt in Weather.entries) Token(wt.pic, wt.title, wt in weathers, tint, Modifier.weight(1f), small = true) {
                                weathers = if (wt in weathers) weathers - wt else weathers + wt
                            }
                        }
                        if (adding) AddOwn { t -> store.addOwn(t); own = own + t.name; adding = false; said = tr("Новое! «${t.name}» – буду знать.", "New! «${t.name}» – noted.") }
                        Section(tr("Сил", "Energy"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            for (i in 1..5) Box(
                                Modifier.size(34.dp).clip(CircleShape).background(if (i <= energy) C.dew else C.paper2).border(1.dp, C.edge, CircleShape).clickable { energy = i },
                                contentAlignment = Alignment.Center,
                            ) { Text("$i", style = T.small.copy(color = if (i <= energy) C.onAccent else C.ink2)) }
                            Spacer(Modifier.width(2.dp))
                            Text(when (energy) { 1 -> tr("совсем мало", "very little"); 2 -> tr("маловато", "low"); 3 -> tr("как обычно", "as usual"); 4 -> tr("бодро", "lively"); else -> tr("через край", "brimming") }, style = T.small)
                        }
                        if (w.settings.cycle) { Spacer(Modifier.height(8.dp)); Chip(tr("месячные", "period"), period, tint = C.rose) { period = !period } }
                        Spacer(Modifier.height(14.dp))
                        val n = tags.size + own.size + weathers.size
                        Btn(if (n == 0) tr("Ничего особенного", "Nothing special") else tr("Дальше", "Next"), Modifier.fillMaxWidth()) { step = 3 }
                    }
                    else -> {
                        Field(note, { note = it }, tr("Строка о дне – или пропусти", "A line about the day, or skip"), Modifier.fillMaxWidth(), single = false, lines = 5)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (photo.isNotEmpty()) {
                                val bmp = remember(photo) { runCatching { BitmapFactory.decodeFile(File(store.photos, photo).path)?.asImageBitmap() }.getOrNull() }
                                if (bmp != null) Image(bmp, null, Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                Spacer(Modifier.width(8.dp))
                                Link(tr("Убрать фото", "Remove photo")) { photo = "" }
                            } else {
                                Ghost(tr("Фото дня", "Photo of the day"), onClick = shoot)
                                Spacer(Modifier.width(4.dp))
                                Link(tr("Из галереи", "From gallery"), onClick = pick)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Со строкой цветок пышнее, а прогулка дальше – туда, где находки реже.",
                            "With a line the flower grows lusher, and the walk goes further, where finds are rarer."), style = T.tiny)
                        Spacer(Modifier.height(12.dp))
                        Btn(tr("Посадить цветок", "Plant the flower"), Modifier.fillMaxWidth()) {
                            val m = mood ?: return@Btn; val s = shade ?: return@Btn
                            // yesterday's mark is set in its evening, after any it already has
                            val at = if (day == today) System.currentTimeMillis()
                                else maxOf(Engine.at(day, 21 * 60), (w.marksOn(day).maxOfOrNull { it.at } ?: 0L) + 60_000L).coerceAtMost(Engine.at(day, 24 * 60) - 1)
                            val r = store.mark(Mark(0, day, at, m, s, energy, tags.toList(), note.trim(),
                                "", photo, period, own = own.toList(), weather = weathers.firstOrNull(), weathers = weathers,
                                feels = feels.toList()))
                            close()
                            Ui.staying = true
                            Ui.planting = r.first && day == today
                            if (day < today) Ui.toast = tr("Цветок посажен во вчерашний день", "The flower is planted in yesterday")
                            Ui.reaction = r
                        }
                    }
                }
            }
        }
        if (step > 0) Link("← " + tr("Назад", "Back"), Modifier.align(Alignment.CenterHorizontally)) { step -= 1; if (step == 0) allShades = false }
    }
}

/** Today or yesterday. */
@Composable
private fun DayChoice(w: World, today: Long, day: Long, onPick: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Chip(tr("Сегодня", "Today"), day == today) { onPick(today) }
        Chip(tr("Вчера", "Yesterday") + if (w.marksOn(today - 1).isEmpty()) tr(" – не рассказано", " – not told") else "", day < today) { onPick(today - 1) }
    }
}

@Composable
private fun ShadeCard(m: Mood, s: Shade, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (on) C.mood(m).copy(alpha = 0.22f) else C.paper2)
            .border(if (on) 1.5.dp else 1.dp, if (on) C.mood(m) else C.edge, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pic(Flowers.pic(m, s), Modifier.size(52.dp))
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, style = T.ui.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Flowers.name(m, s), style = T.tiny, maxLines = 2)
        }
    }
}

/** One thing of the day: its picture (or a paper label) and its word; it bounces when picked. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Token(pic: String, label: String, on: Boolean, tint: Color, modifier: Modifier, plus: Boolean = false, small: Boolean = false, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val k by animateFloatAsState(if (on) 1.06f else 1f, spring(dampingRatio = 0.4f), label = "k")
    Column(
        modifier.graphicsLayer { scaleX = k; scaleY = k }.clip(RoundedCornerShape(16.dp))
            .background(if (on) tint.copy(alpha = 0.2f) else C.paper2)
            .border(if (on) 1.5.dp else 1.dp, if (on) tint else C.edge, RoundedCornerShape(16.dp))
            .combinedClickable(onLongClick = onLong, onClick = onClick).padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val side = if (small) 36.dp else 48.dp
        Box(Modifier.size(side), contentAlignment = Alignment.Center) {
            when {
                plus -> Text("+", style = T.title.copy(color = C.moss))
                pic.isNotEmpty() -> Pic(pic, Modifier.size(side))
                else -> Text(label.take(9), style = T.tiny.copy(color = C.ink), maxLines = 1,
                    modifier = Modifier.graphicsLayer { rotationZ = -6f }.card(6.dp, C.white).padding(horizontal = 5.dp, vertical = 3.dp))
            }
        }
        Text(label, style = T.tiny.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = if (small) 1 else 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = if (small) 0.dp else 30.dp))
    }
}

/** A new thing of one's own: a word and, if wanted, a picture. */
@Composable
private fun AddOwn(onAdd: (OwnTag) -> Unit) {
    var name by remember { mutableStateOf("") }
    var pic by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).card(16.dp, C.paper2).padding(12.dp)) {
        Field(name, { name = it.take(24) }, tr("Например, «чтение» или «кофе с собой»", "Like «reading» or «coffee to go»"), Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Wrap(gap = 6.dp) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (pic.isEmpty()) C.moss.copy(alpha = 0.2f) else C.white)
                    .border(1.dp, if (pic.isEmpty()) C.moss else C.edge, RoundedCornerShape(12.dp)).clickable { pic = "" },
                contentAlignment = Alignment.Center,
            ) { Text(tr("бирка", "label"), style = T.tiny.copy(color = C.ink)) }
            for (p in THING_PICS) Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (pic == p) C.moss.copy(alpha = 0.2f) else C.white)
                    .border(1.dp, if (pic == p) C.moss else C.edge, RoundedCornerShape(12.dp)).clickable { pic = p },
                contentAlignment = Alignment.Center,
            ) { Pic(p, Modifier.size(34.dp)) }
        }
        Spacer(Modifier.height(10.dp))
        Btn(tr("Добавить", "Add"), Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { onAdd(OwnTag(name.trim(), pic)) }
        Text(tr("Своё можно переименовать или убрать долгим нажатием.", "Long-press your own thing to rename or remove it."), style = T.tiny, modifier = Modifier.padding(top = 6.dp))
    }
}
