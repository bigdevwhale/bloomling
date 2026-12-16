package app.bloomling.ui.garden

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Feelings
import app.bloomling.domain.Flowers
import app.bloomling.domain.Mood
import app.bloomling.domain.OwnFeel
import app.bloomling.domain.OwnTag
import app.bloomling.domain.Tag
import app.bloomling.domain.World
import app.bloomling.domain.icon
import app.bloomling.domain.label
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.Field
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Wrap

/** Pictures for one's own things and for repainting the built-in ones (#5). */
val THING_PICS = listOf(
    "tag_slept", "tag_people", "tag_work", "tag_move", "tag_outside", "tag_create", "tag_home", "tag_unwell",
    "tag_broom", "tag_laundry", "tag_care", "tag_bath", "tag_pills", "tag_sport", "tag_food", "tag_study",
    "tag_pet", "tag_music", "tag_shop", "tag_coffee", "tag_garden", "tag_trip", "tag_games", "tag_love",
    "ic_book", "ic_letter", "ic_camera", "ic_heart", "ic_calendar", "treat_honey", "treat_cookie", "treat_apple", "decor_4", "decor_1", "hat_2",
)

/**
 * The finer feelings (#6), opening out of the mood like Plutchik's wheel: the chosen mood's nuances first, the other
 * moods folded below, each in its colour. Several can be picked, from any mood; one's own can be added (#5).
 */
@Composable
fun FeelPicker(w: World, store: Store, mood: Mood, picked: Set<String>, onPick: (Set<String>) -> Unit) {
    var others by remember(mood) { mutableStateOf(picked.any { k -> Feelings.find(k, w.settings.feels)?.mood != mood }) }
    var adding by remember { mutableStateOf(false) }
    val own = w.settings.feels
    @Composable
    fun group(m: Mood) {
        Wrap(gap = 6.dp) {
            for (f in Feelings.offered(m, own)) {
                val mine = f.key.startsWith(Feelings.OWN)
                Chip(f.title, f.key in picked, tint = C.mood(m), onLong = if (mine) ({
                    store.dropFeel(f.title); onPick(picked - f.key)
                    Ui.toast = tr("«${f.title}» убрано", "«${f.title}» removed")
                }) else null) { onPick(if (f.key in picked) picked - f.key else picked + f.key) }
            }
        }
    }
    group(mood)
    Spacer(Modifier.height(8.dp))
    if (others) for (m in Mood.entries - mood) {
        Row(Modifier.padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic(Flowers.pic(m, Flowers.FIT.getValue(m).first()), Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Text(m.title, style = T.small.copy(color = C.mood(m)))
        }
        group(m)
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!others) Link(tr("Другие чувства", "Other feelings")) { others = true }
        Link("+ " + tr("своё чувство", "a feeling of my own")) { adding = !adding }
    }
    if (adding) AddFeel(mood) { f -> store.addFeel(f); onPick(picked + Feelings.ownKey(f.name.trim())); adding = false; if (f.mood != mood) others = true }
}

/** A feeling or a state of one's own, filed under a mood (#5). */
@Composable
private fun AddFeel(mood: Mood, onAdd: (OwnFeel) -> Unit) {
    var name by remember { mutableStateOf("") }
    var m by remember { mutableStateOf(mood) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.paper2).padding(12.dp)) {
        Field(name, { name = it.take(24) }, tr("Например, «смятение» или «как выжатый лимон»", "Like «turmoil» or «squeezed dry»"), Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(tr("Ближе всего к…", "Closest to…"), style = T.tiny)
        Spacer(Modifier.height(4.dp))
        Wrap(gap = 6.dp) { for (x in Mood.entries) Chip(x.title, x == m, tint = C.mood(x)) { m = x } }
        Spacer(Modifier.height(10.dp))
        Btn(tr("Добавить", "Add"), Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { onAdd(OwnFeel(name.trim(), m)) }
        Text(tr("Своё чувство можно убрать долгим нажатием.", "Long-press your own feeling to remove it."), style = T.tiny, modifier = Modifier.padding(top = 6.dp))
    }
}

/** The pictures to choose from, with a paper label first. */
@Composable
fun PicGrid(pic: String, onPick: (String) -> Unit) {
    Wrap(gap = 6.dp) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (pic.isEmpty()) C.moss.copy(alpha = 0.2f) else C.white)
                .border(1.dp, if (pic.isEmpty()) C.moss else C.edge, RoundedCornerShape(12.dp)).clickable { onPick("") },
            contentAlignment = Alignment.Center,
        ) { Text(tr("бирка", "label"), style = T.tiny.copy(color = C.ink)) }
        for (p in THING_PICS) Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (pic == p) C.moss.copy(alpha = 0.2f) else C.white)
                .border(1.dp, if (pic == p) C.moss else C.edge, RoundedCornerShape(12.dp)).clickable { onPick(p) },
            contentAlignment = Alignment.Center,
        ) { Pic(p, Modifier.size(34.dp)) }
    }
}

/**
 * Renaming and repainting a thing of the day (#5): a built-in one can also be put back as it was or put away;
 * one's own can be removed. [onDone] closes the panel.
 */
@Composable
fun EditThing(w: World, store: Store, tag: Tag?, own: OwnTag?, onDone: () -> Unit) {
    val s = w.settings
    var name by remember(tag, own) { mutableStateOf(tag?.label(s) ?: own?.name.orEmpty()) }
    var pic by remember(tag, own) { mutableStateOf(tag?.icon(s) ?: own?.pic.orEmpty()) }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.paper2).padding(12.dp)) {
        Text(tr("Как назвать и нарисовать", "Its word and picture"), style = T.small)
        Spacer(Modifier.height(6.dp))
        Field(name, { name = it.take(24) }, tag?.title ?: "", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        PicGrid(pic) { pic = it }
        Spacer(Modifier.height(10.dp))
        Btn(tr("Сохранить", "Save"), Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
            if (tag != null) store.editTag(tag, OwnTag(name, pic.ifEmpty { tag.pic }))
            else if (own != null) store.editOwn(own.name, OwnTag(name, pic))
            onDone()
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (tag != null) {
                if (s.tagEdits.containsKey(tag.name)) Ghost(tr("Как было", "As it was"), Modifier.weight(1f)) { store.editTag(tag, null); onDone() }
                Ghost(tr("Спрятать", "Put away"), Modifier.weight(1f)) {
                    store.hideTag(tag, true); onDone()
                    Ui.toast = tr("Спрятано. Вернуть можно в настройках.", "Put away. It can come back in the settings.")
                }
            } else if (own != null) Ghost(tr("Убрать", "Remove"), Modifier.weight(1f)) {
                store.dropOwn(own.name); onDone()
                Ui.toast = tr("«${own.name}» убрано", "«${own.name}» removed")
            }
            Ghost(tr("Отмена", "Cancel"), Modifier.weight(1f), onClick = onDone)
        }
    }
}
