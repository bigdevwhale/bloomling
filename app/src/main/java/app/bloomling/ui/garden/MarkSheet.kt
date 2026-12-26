package app.bloomling.ui.garden

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.bloomling.data.Store
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Mark
import app.bloomling.domain.Mood
import app.bloomling.domain.Pose
import app.bloomling.domain.Shade
import app.bloomling.domain.Tag
import app.bloomling.domain.Weather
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
import app.bloomling.ui.kit.Wrap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The eight moods in two rows of four, the bright ones above (#19). Names keep whole on narrow screens and big type. */
@Composable
internal fun MoodPicker(picked: Mood?, onPick: (Mood) -> Unit) {
    val big = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in Mood.entries.chunked(4)) Row(Modifier.fillMaxWidth()) {
            for (m in row) {
                val on = picked == m
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onPick(m) }
                        .background(if (on) C.mood(m).copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent)
                        .border(if (on) 1.5.dp else 0.dp, if (on) C.mood(m) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(16.dp))
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Pic(Flowers.pic(m, Flowers.FIT.getValue(m).first()), Modifier.size(58.dp))
                    val k = (if (m.title.length > 9) 0.92f else 1f) / if (big > 1.1f) big / 1.1f else 1f
                    Text(m.title, style = T.tiny.copy(color = C.ink, fontSize = T.tiny.fontSize * k), textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Visible)
                }
            }
        }
    }
}

/** Saves a photo into filesDir/photos, at most 1600 px on the long side. */
internal fun keepPhoto(store: Store, src: () -> java.io.InputStream?, name: String): String? = runCatching {
    val bmp = src()?.use { BitmapFactory.decodeStream(it) } ?: return null
    val k = 1600f / maxOf(bmp.width, bmp.height)
    val out = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true) else bmp
    File(store.photos, name).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 86, it) }
    name
}.getOrNull()

@Composable
fun BoxScope.MarkSheet(w: World, store: Store) {
    // new marks are told in the talk; this sheet edits a mark from the book
    val open = Ui.marking && Ui.editing != null
    val editing = Ui.editing?.let { id -> w.marks.firstOrNull { it.id == id } }
    val today = store.today()
    // the form, kept while the sheet is open
    var mood by remember(open, editing?.id) { mutableStateOf(editing?.mood ?: Ui.preset) }
    var shade by remember(open, editing?.id) { mutableStateOf(editing?.shade) }
    var energy by remember(open, editing?.id) { mutableIntStateOf(editing?.energy ?: 3) }
    var tags by remember(open, editing?.id) { mutableStateOf(editing?.tags.orEmpty().toSet()) }
    var note by remember(open, editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var photo by remember(open, editing?.id) { mutableStateOf(editing?.photo.orEmpty()) }
    var period by remember(open, editing?.id) { mutableStateOf(editing?.period ?: false) }
    var weathers by remember(open, editing?.id) { mutableStateOf(editing?.sky.orEmpty()) }
    var feels by remember(open, editing?.id) { mutableStateOf(editing?.feels.orEmpty().toSet()) }
    var own by remember(open, editing?.id) { mutableStateOf(editing?.own.orEmpty().toSet()) }
    val question = editing?.question?.ifEmpty { null } .orEmpty()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var shot by remember { mutableStateOf<File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = shot ?: return@rememberLauncherForActivityResult
        if (ok && f.length() > 0) scope.launch {
            val name = "p${System.currentTimeMillis()}.jpg"
            val kept = withContext(Dispatchers.IO) { keepPhoto(store, { f.inputStream() }, name).also { f.delete() } }
            if (kept != null) photo = kept
        } else f.delete()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val name = "p${System.currentTimeMillis()}.jpg"
            val kept = withContext(Dispatchers.IO) { keepPhoto(store, { ctx.contentResolver.openInputStream(uri) }, name) }
            if (kept != null) photo = kept
        }
    }
    fun close() { Ui.marking = false; Ui.preset = null; Ui.editing = null }

    Sheet(open, ::close, scroll = true) {
        Text(if (editing != null) tr("Отметка", "The mark") else tr("Как ты сейчас?", "How are you now?"), style = T.title)
        Spacer(Modifier.height(10.dp))
        MoodPicker(mood) { mood = it }
        Section(tr("Оттенок", "Shade"))
        Wrap(gap = 6.dp) {
            for (s in Shade.entries) Chip(s.title, shade == s, tint = mood?.let { C.mood(it) } ?: C.moss) { shade = s }
        }
        if (mood != null && shade != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic(Flowers.pic(mood!!, shade!!), Modifier.size(44.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Прорастёт: ", "Will sprout: ") + Flowers.name(mood!!, shade!!), style = T.small)
            }
        }
        mood?.let { m ->
            Section(tr("Чувства – можно несколько", "Feelings – several are fine"))
            FeelPicker(w, store, m, feels) { feels = it }
        }
        Section(tr("Сил", "Energy"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 1..5) {
                Text(
                    "$i", style = T.uiM.copy(color = if (i <= energy) C.onAccent else C.ink2), textAlign = TextAlign.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(if (i <= energy) C.dew else C.paper2)
                        .border(1.dp, C.edge, CircleShape).clickable { energy = i }.padding(top = 9.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(when (energy) { 1 -> tr("совсем мало", "very little"); 2 -> tr("маловато", "low"); 3 -> tr("как обычно", "as usual"); 4 -> tr("бодро", "lively"); else -> tr("через край", "brimming") }, style = T.small)
        }
        Section(tr("Что было в дне", "What the day had"))
        Wrap(gap = 6.dp) {
            val st = w.settings
            for (t in Tag.entries) if (t.name !in st.hidden || t in tags) Chip(t.label(st), t in tags) { tags = if (t in tags) tags - t else tags + t }
            for (o in (st.own.map { it.name } + own).distinct()) Chip(o, o in own) { own = if (o in own) own - o else own + o }
            if (w.settings.cycle) Chip(tr("месячные", "period"), period, tint = C.rose) { period = !period }
        }
        Section(tr("Погода – можно несколько", "Weather – several if it changed"))
        Wrap(gap = 6.dp) {
            for (wt in Weather.entries) Chip(wt.title, wt in weathers) { weathers = if (wt in weathers) weathers - wt else weathers + wt }
        }
        Section(if (question.isEmpty()) tr("Строка о дне", "A line about the day") else tr("Вопрос дня", "Question of the day"))
        if (question.isNotEmpty()) Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            w.buddy?.let { Critter(it.species, Pose.SIT, 44.dp, breathe = false) }
            Spacer(Modifier.width(8.dp))
            Text(question, style = T.italic.copy(color = C.ink), modifier = Modifier.weight(1f))
        }
        Field(note, { note = it }, tr("Строка о дне – или пропусти", "A line about the day, or skip"), Modifier.fillMaxWidth(), single = false, lines = 5)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (photo.isNotEmpty()) {
                val bmp = remember(photo) { runCatching { BitmapFactory.decodeFile(File(store.photos, photo).path)?.asImageBitmap() }.getOrNull() }
                if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                Spacer(Modifier.width(8.dp))
                Link(tr("Убрать фото", "Remove photo")) { photo = "" }
            } else {
                Ghost(tr("Фото дня", "Photo of the day")) {
                    val f = File(ctx.cacheDir, "shot.jpg").apply { delete() }
                    shot = f
                    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                    runCatching { camera.launch(uri) }.onFailure { Ui.toast = tr("Камера не открылась", "The camera didn't open") }
                }
                Spacer(Modifier.width(8.dp))
                Link(tr("Из галереи", "From gallery")) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Btn(if (editing != null) tr("Сохранить", "Save") else tr("Посадить цветок", "Plant the flower"), Modifier.fillMaxWidth(), enabled = mood != null && shade != null) {
            val m = mood ?: return@Btn; val s = shade ?: return@Btn
            if (editing != null) {
                store.editMark(editing.copy(mood = m, shade = s, energy = energy, tags = tags.toList(), note = note.trim(), photo = photo, period = period,
                    weather = weathers.firstOrNull(), weathers = weathers, feels = feels.toList(), own = own.toList(),
                    question = if (note.isNotBlank()) question else ""))
                close()
            } else {
                val r = store.mark(Mark(0, today, System.currentTimeMillis(), m, s, energy, tags.toList(), note.trim(),
                    if (note.isNotBlank()) question else "", photo, period, own = own.toList(), weather = weathers.firstOrNull(), weathers = weathers, feels = feels.toList()))
                close()
                Ui.reaction = r
            }
        }
        if (editing != null) {
            var sure by remember { mutableStateOf(false) }
            Link(if (sure) tr("Точно удалить?", "Delete for sure?") else tr("Удалить отметку", "Delete the mark"), Modifier.align(Alignment.CenterHorizontally), color = C.rose) {
                if (sure) { store.deleteMark(editing.id); close() } else sure = true
            }
        }
        LaunchedEffect(open) { if (!open) shot = null }
    }
}
