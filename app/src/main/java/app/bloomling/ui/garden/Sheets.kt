package app.bloomling.ui.garden

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.soft
import app.bloomling.domain.Badges
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Pose
import app.bloomling.domain.World
import app.bloomling.domain.date
import app.bloomling.domain.inDays
import app.bloomling.domain.text
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Bar
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Pressed
import app.bloomling.ui.kit.Section
import app.bloomling.ui.kit.Sheet
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.paper
import java.io.File

/** Rarity in words, for cards. */
fun rarity(r: Int) = when (r) { 0 -> tr("обычный гость", "a common guest"); 1 -> tr("нечастый гость", "an uncommon guest"); 2 -> tr("редкий гость", "a rare guest"); else -> tr("легендарный гость", "a legendary guest") }

@Composable
fun BoxScope.GuestSheet(w: World, store: Store) {
    val g = w.guest
    val sp = g?.let { Catalog.sp(it.species) }
    Sheet(Ui.guestOpen && g != null, { Ui.closeGuest() }, scroll = true) {
        if (g == null || sp == null) return@Sheet
        val today = store.today()
        Row(verticalAlignment = Alignment.Bottom) {
            Critter(sp.key, Pose.HAPPY, 130.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                Text(soft(sp.title), style = T.title)
                Text(rarity(sp.rarity) + " · " + sp.gift.text.title.lowercase(), style = T.small)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(sp.about, style = T.body)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().paper(14.dp).padding(12.dp)) {
            Text(tr("Что позвало в гости", "What called it"), style = T.name.copy(color = C.moss))
            Text(g.why.replaceFirstChar { it.uppercase() } + ".", style = T.small.copy(color = C.ink))
            Spacer(Modifier.height(4.dp))
            Text(tr("Дар: ", "Gift: ") + sp.gift.text.line, style = T.small.copy(color = C.ink))
        }
        Spacer(Modifier.height(6.dp))
        Text(tr("Уйдёт ", "Leaves ") + inDays((g.until - today).toInt() + 1).let { if (g.until - today < 0) tr("сегодня", "today") else it }, style = T.tiny)
        Spacer(Modifier.height(12.dp))
        if (Engine.canInvite(w)) {
            Btn(tr("Позвать жить в долину", "Invite to the valley"), Modifier.fillMaxWidth()) {
                store.invite(); Ui.closeGuest()
                Ui.toast = tr("${sp.title} теперь живёт в долине.", "${sp.title} lives in the valley now.")
            }
        } else Text(tr("В долине нет места. Можно отпустить кого-то из жильцов.", "The valley is full. You can let a resident go."), style = T.small)
        Spacer(Modifier.height(8.dp))
        Ghost(tr("Пусть гостит", "Let it stay a while"), Modifier.fillMaxWidth()) { Ui.closeGuest() }
    }
}

@Composable
fun BoxScope.LetterSheet(w: World, store: Store) {
    val l = Ui.letter?.let { id -> w.letters.firstOrNull { it.id == id } }
    val m = l?.let { x -> w.marks.firstOrNull { it.id == x.mark } }
    Sheet(l != null, { l?.let { if (!it.read) store.readLetter(it.id) }; Ui.letter = null }, scroll = true) {
        if (l == null || m == null) return@Sheet
        val sp = Catalog.sp(l.from)
        val intros = sp?.gift?.text?.letter.orEmpty()
        val intro = intros.getOrNull(l.intro)?.text ?: tr("Вот что было {date}.", "This was {date}.")
        Row(verticalAlignment = Alignment.Bottom) {
            if (sp != null) Critter(sp.key, Pose.CARE, 96.dp)
            Spacer(Modifier.width(10.dp))
            Text(intro.replace("{date}", date(m.day)), style = T.body, modifier = Modifier.weight(1f).padding(bottom = 8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().card(6.dp, C.white).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Pic(Flowers.pic(m.mood, m.shade), Modifier.size(90.dp), filter = Pressed)
            Text(Flowers.name(m.mood, m.shade) + " · " + date(m.day), style = T.tiny)
            if (m.photo.isNotBlank()) {
                val bmp = remember(m.photo) { runCatching { BitmapFactory.decodeFile(File(store.photos, m.photo).path)?.asImageBitmap() }.getOrNull() }
                if (bmp != null) { Spacer(Modifier.height(8.dp)); Image(bmp, null, Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }
            }
            if (m.question.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(m.question, style = T.tiny, textAlign = TextAlign.Center) }
            if (m.note.isNotBlank()) Text(m.note, style = T.h3.copy(color = C.ink), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(tr("Цветок этого дня засушен в гербарий.", "This day's flower is pressed into the herbarium."), style = T.tiny)
        Spacer(Modifier.height(10.dp))
        Btn(tr("Сохраню", "I'll keep it"), Modifier.fillMaxWidth()) { store.readLetter(l.id); Ui.letter = null }
    }
}

@Composable
fun BoxScope.WeekSheet(w: World, store: Store) {
    Sheet(Ui.weekOpen, { Ui.weekOpen = false }, scroll = true) {
        Text(tr("Эта неделя", "This week"), style = T.title)
        Text(tr("Поручения меняются по понедельникам. Не успеть – не страшно.", "Errands change on Mondays. Missing them is fine."), style = T.small)
        Spacer(Modifier.height(8.dp))
        for (e in w.errands) {
            val k = Engine.errandKind(e.key) ?: continue
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).paper(14.dp).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(k.ru, k.en), style = T.ui, modifier = Modifier.weight(1f))
                    Pic("ic_dew", Modifier.size(20.dp)); Text("${e.reward}", style = T.uiM.copy(color = C.dew))
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bar(e.got.toFloat() / e.need, Modifier.weight(1f))
                    Text("${e.got} / ${e.need}", style = T.tiny)
                    when {
                        e.claimed -> Text(tr("получено", "claimed"), style = T.tiny.copy(color = C.moss))
                        e.done -> Btn(tr("Забрать", "Claim"), Modifier.heightIn(max = 44.dp)) { store.claim(e.key) }
                    }
                }
            }
        }
        val buddy = w.buddy
        if (w.insight.isNotBlank() && buddy != null) {
            Section(tr("Наблюдение", "A thought"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Critter(buddy.species, Pose.SIT, 64.dp, hat = buddy.hat, breathe = false)
                Spacer(Modifier.width(10.dp))
                Text(w.insight, style = T.italic.copy(color = C.ink), modifier = Modifier.weight(1f).card(14.dp, C.bubble).padding(12.dp))
            }
        }
    }
}

/** A guest still in silhouette: who it might be, and how to see it. */
@Composable
fun BoxScope.RiddleSheet(w: World) {
    val g = w.guest
    val sp = g?.let { Catalog.sp(it.species) }
    Sheet(Ui.riddle && sp != null, { Ui.riddle = false }) {
        if (sp == null) return@Sheet
        Row(verticalAlignment = Alignment.Bottom) {
            Critter(sp.key, Pose.SIT, 110.dp, silhouette = true, flip = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                Text(tr("Кто-то ждёт у калитки", "Someone waits at the gate"), style = T.title)
                Text(sp.gift.text.title, style = T.small)
            }
        }
        if (sp.riddle.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("«" + sp.riddle.trimEnd('.') + "»", style = T.italic.copy(color = C.ink), modifier = Modifier.fillMaxWidth().paper(14.dp).padding(14.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(tr("Расскажи, как прошёл день, – и гость покажется.", "Tell how the day went, and the guest will show itself."), style = T.small)
        Spacer(Modifier.height(12.dp))
        Btn(tr("Рассказать о дне", "Tell about the day"), Modifier.fillMaxWidth()) { Ui.riddle = false; Ui.marking = true }
    }
}
