package app.bloomling.ui.settings

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.BuildConfig
import app.bloomling.currentLanguage
import app.bloomling.data.Store
import app.bloomling.domain.soft
import app.bloomling.domain.Catalog
import app.bloomling.domain.Gift
import app.bloomling.domain.Pose
import app.bloomling.domain.World
import app.bloomling.domain.hm
import app.bloomling.domain.Tag
import app.bloomling.domain.date
import app.bloomling.domain.label
import androidx.compose.foundation.layout.height
import app.bloomling.domain.text
import app.bloomling.domain.tr
import app.bloomling.setLanguage
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.Backdrop
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Ic
import app.bloomling.ui.kit.Icon
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Section
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.TopBar
import app.bloomling.ui.kit.Wrap
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.paper
import app.bloomling.work.Remind

/** The StillCraft bot: deep links file a bug or an idea for this app, or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "bloomling"
    const val BUG = "${BOT}bug_$SLUG"
    const val IDEA = "${BOT}wish_$SLUG"
    const val FOLLOW = "${BOT}f_$SLUG"
    const val CHAT = "https://t.me/+Q4gFEDk8O842OGVi"
    const val SUPPORT = "https://bigdevwhale.github.io/stillcraft/support/"
    const val LINGVALE = "https://bigdevwhale.github.io/stillcraft/apps/lingvale/"
}

@Composable
fun SettingsScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    val s = w.settings
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.export().toByteArray()) } }
            .onSuccess { Ui.toast = tr("Копия палисадника сохранена", "A copy of the garden is saved") }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull().orEmpty()
        Ui.toast = if (store.import(text)) tr("Палисадник восстановлен", "The garden is restored") else tr("Это не копия палисадника", "That isn't a copy of the garden")
    }
    val notes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Box(Modifier.fillMaxSize()) {
        Backdrop("bg_book")
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            TopBar(tr("Настройки", "Settings")) { Ui.back() }
            Tip("settings", tr("Всё хранится только на телефоне. Меняешь телефон – сохрани копию палисадника внизу.", "Everything stays on this phone. Changing phones? Save a copy of the garden below."))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Section(tr("Напоминание", "Reminder"))
                Toggle(tr("Напоминать рассказать о дне", "Remind me to tell about the day"), tr("Раз в день, тихо. Если день уже рассказан – не придёт.", "Once a day, quietly. Skipped if the day is told already."), s.remind) { on ->
                    store.settings { it.copy(remind = on) }; Remind.schedule(ctx, store.now())
                    if (on && android.os.Build.VERSION.SDK_INT >= 33) notes.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
                if (s.remind) Ghost(tr("Время: ", "Time: ") + hm(s.remindAt), Modifier.fillMaxWidth()) {
                    TimePickerDialog(ctx, { _, h, m -> store.settings { it.copy(remindAt = h * 60 + m) }; Remind.schedule(ctx, store.now()) },
                        s.remindAt / 60, s.remindAt % 60, true).show()
                }

                // a rest (#5): the garden waits, nothing is lost
                Section(tr("Выходной", "A day off"))
                val resting = s.restFrom > 0
                Toggle(tr("Взять выходной", "Take a break"),
                    if (resting) tr("Отдыхаешь с ${date(s.restFrom)}. Напоминаний нет, гость ждёт у калитки. Выключи, когда захочешь вернуться.",
                        "Resting since ${date(s.restFrom)}. No reminders, the guest waits at the gate. Switch off when you want to come back.")
                    else tr("Пауза на сколько угодно: без напоминаний, гость подождёт, а пропущенные дни в календаре станут днями отдыха.",
                        "A pause for as long as you like: no reminders, the guest waits, and the missed days become days off in the calendar."), resting) { on ->
                    store.rest(on)
                    Ui.toast = if (on) tr("Сад подождёт. Отдыхай.", "The garden will wait. Rest well.") else tr("С возвращением! Всё на месте.", "Welcome back! Everything's in its place.")
                }

                Section(tr("Оформление", "Look"))
                Wrap(gap = 6.dp) {
                    Chip(tr("Как в телефоне", "As the phone"), s.theme == 0) { store.settings { it.copy(theme = 0) } }
                    Chip(tr("Светлое", "Light"), s.theme == 1) { store.settings { it.copy(theme = 1) } }
                    Chip(tr("Тёмное", "Dark"), s.theme == 2) { store.settings { it.copy(theme = 2) } }
                }

                // what was put away or added in the talk (#5)
                if (s.hidden.isNotEmpty() || s.tagEdits.isNotEmpty() || s.feels.isNotEmpty()) {
                    Section(tr("Дела дня и чувства", "Things of the day and feelings"))
                    if (s.hidden.isNotEmpty()) {
                        Text(tr("Спрятанные – нажми, чтобы вернуть:", "Put away – tap to bring back:"), style = T.tiny)
                        Spacer(Modifier.height(4.dp))
                        Wrap(gap = 6.dp) {
                            for (n in s.hidden) { val t = runCatching { Tag.valueOf(n) }.getOrNull() ?: continue
                                Chip("↩ " + t.label(s), false) { store.hideTag(t, false) } }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (s.tagEdits.isNotEmpty()) {
                        Text(tr("Переименованные – нажми, чтобы вернуть как было:", "Renamed – tap to put back as it was:"), style = T.tiny)
                        Spacer(Modifier.height(4.dp))
                        Wrap(gap = 6.dp) {
                            for (n in s.tagEdits.keys) { val t = runCatching { Tag.valueOf(n) }.getOrNull() ?: continue
                                Chip(t.label(s) + " → " + t.title, false) { store.editTag(t, null) } }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (s.feels.isNotEmpty()) {
                        Text(tr("Свои чувства – долгое нажатие убирает:", "Feelings of your own – long-press removes:"), style = T.tiny)
                        Spacer(Modifier.height(4.dp))
                        Wrap(gap = 6.dp) {
                            for (f in s.feels) Chip(f.name, true, tint = C.mood(f.mood), onLong = { store.dropFeel(f.name) }) {
                                Ui.toast = tr("«${f.name}» – рядом с настроением «${f.mood.title.lowercase()}»", "«${f.name}» – next to ${f.mood.title.lowercase()}")
                            }
                        }
                    }
                }

                Section(tr("Цикл", "Cycle"))
                Toggle(tr("Отмечать месячные", "Mark period days"), tr("В отметке появится «месячные», а наблюдения недели учтут фазы цикла.", "The mark gets a «period» chip, and the week's thoughts take the cycle phases into account."), s.cycle) { on ->
                    store.settings { it.copy(cycle = on) }
                }

                Section(tr("Язык", "Language"))
                Wrap(gap = 6.dp) {
                    val cur = currentLanguage()
                    Chip(tr("Как в телефоне", "As the phone"), cur.isEmpty()) { setLanguage("") }
                    Chip("Русский", cur == "ru") { setLanguage("ru") }
                    Chip("English", cur == "en") { setLanguage("en") }
                }

                Section("Lingvale")
                Text(tr("Палисадник – часть семьи Lingvale. Если поставить Lingvale, твои жильцы поселятся в общей деревне, а настроение покажет, что тебе помогает в других приложениях.",
                    "The garden is part of the Lingvale family. Install Lingvale and your residents move into the shared village, and your mood shows what helps you in the other apps."), style = T.small)
                Line(Ic.VALLEY, tr("О Lingvale", "About Lingvale")) { open(Community.LINGVALE) }

                Section(tr("Копия палисадника", "A copy of the garden"))
                Line(Ic.LETTER, tr("Сохранить в файл", "Save to a file"), tr("Все отметки, записи и жильцы (без фото)", "All marks, notes and residents (no photos)")) { exporter.launch("bloomling.json") }
                Line(Ic.BOOK, tr("Восстановить из файла", "Restore from a file"), tr("Заменит нынешний палисадник", "Replaces the current garden")) { importer.launch(arrayOf("application/json", "*/*")) }

                Section("StillCraft")
                Line(Ic.ERRAND, tr("Сообщить об ошибке", "Report a bug")) { open(Community.BUG) }
                Line(Ic.PEN, tr("Предложить идею", "Suggest an idea")) { open(Community.IDEA) }
                Line(Ic.LETTER, tr("Следить за обновлениями", "Follow updates")) { open(Community.FOLLOW) }
                Line(Ic.SHARE, tr("Чат StillCraft в Telegram", "StillCraft chat on Telegram")) { open(Community.CHAT) }
                Line(Ic.HEART, tr("Поддержать «Палисадник»", "Support Bloomling")) { open(Community.SUPPORT) }
                Text(tr("Палисадник ", "Bloomling ") + BuildConfig.VERSION_NAME + tr(" · всё хранится только на телефоне", " · everything stays on your phone"),
                    style = T.tiny, modifier = Modifier.padding(vertical = 18.dp).fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Toggle(title: String, text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = T.uiM); Text(text, style = T.tiny) }
        Spacer(Modifier.width(10.dp))
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = C.moss, checkedThumbColor = C.onAccent, uncheckedTrackColor = C.paper2, uncheckedThumbColor = C.faint))
    }
}

@Composable
private fun Line(ic: Ic, title: String, sub: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, C.ink, 22.dp)
        Spacer(Modifier.width(14.dp))
        Column { Text(title, style = T.ui); if (sub.isNotEmpty()) Text(sub, style = T.tiny) }
    }
}

/** Three first companions to choose from: kind to yourself, thankful, quiet. */
/** Three first companions, one each of kindness, thanks and quiet; ones already drawn come first. */
fun starters(drawn: (String) -> Boolean = { true }): List<String> = listOf(Gift.KIND, Gift.THANKS, Gift.QUIET).mapNotNull { g ->
    val fit = Catalog.species.filter { it.gift == g && it.rarity == 0 && it.season.isEmpty() }
    (fit.firstOrNull { drawn(it.key) } ?: fit.firstOrNull())?.key
}

@Composable
fun WelcomeScreen(store: Store) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val list = remember { starters { k -> ctx.resources.getIdentifier("sp_${k}_0", "drawable", ctx.packageName) != 0 } }
    var pick by remember { mutableStateOf(list.firstOrNull()) }
    Box(Modifier.fillMaxSize()) {
        Pic("garden_spring", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
            Column(Modifier.fillMaxWidth().card(20.dp).padding(18.dp)) {
                Text(tr("Палисадник", "Bloomling"), style = T.big)
                Spacer(Modifier.height(4.dp))
                Text(tr("Вечером расскажи о дне – и у дома вырастет его цветок. Выбери, кто будет рядом.",
                    "Tell about your day in the evening and its flower grows by the house. Choose who stays by your side."), style = T.small.copy(color = C.ink))
            }
            Spacer(Modifier.weight(1f))
            // three cards of one size, whatever the names
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in list) {
                    val sp = Catalog.sp(k) ?: continue
                    Column(
                        Modifier.weight(1f).fillMaxHeight().card(16.dp, if (pick == k) C.sage else C.paper).clickable { pick = k }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Critter(k, if (pick == k) Pose.HAPPY else Pose.SIT, 86.dp)
                        Text(soft(sp.title), style = T.name, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Spacer(Modifier.weight(1f))
                        Text(sp.gift.text.title, style = T.tiny.copy(color = C.moss), textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                    }
                }
            }
            pick?.let { k -> Catalog.sp(k)?.let { Text(it.gift.text.line, style = T.italic.copy(color = C.ink), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).card(14.dp).padding(10.dp)) } }
            Spacer(Modifier.height(12.dp))
            Btn(tr("Начать", "Begin"), Modifier.fillMaxWidth(), enabled = pick != null) {
                pick?.let { store.first(it) }
                Ui.home()
                Ui.marking = true
            }
        }
    }
}
