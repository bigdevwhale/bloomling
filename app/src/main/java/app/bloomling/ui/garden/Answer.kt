package app.bloomling.ui.garden

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Engine
import app.bloomling.domain.Pose
import app.bloomling.domain.World
import app.bloomling.domain.date
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Field
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Sheet
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.card

/** Answering the companion's question of the day (#12): no flower, no mood – just the two of you talking. */
@Composable
fun BoxScope.AnswerSheet(w: World, store: Store) {
    val day = Ui.answering
    val old = day?.let { w.answerOn(it) }
    var text by remember(day) { mutableStateOf(old?.text.orEmpty()) }
    var sure by remember(day) { mutableStateOf(false) }
    Sheet(day != null, { Ui.answering = null }, scroll = true) {
        if (day == null) return@Sheet
        val today = store.today()
        val who = old?.by?.ifEmpty { null } ?: w.buddy?.species
        if (day != today) Text(date(day, today), style = T.small, modifier = Modifier.padding(bottom = 6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            if (who != null) Critter(who, Pose.SIT, 68.dp, hat = w.buddy?.takeIf { it.species == who }?.hat.orEmpty(), breathe = false)
            Spacer(Modifier.width(8.dp))
            Text(old?.question ?: Engine.question(w, day), style = T.italic.copy(color = C.ink),
                modifier = Modifier.weight(1f).padding(bottom = 10.dp).card(16.dp, C.bubble).padding(horizontal = 12.dp, vertical = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Field(text, { text = it }, tr("Твой ответ", "Your answer"), Modifier.fillMaxWidth(), single = false, lines = 6)
        Spacer(Modifier.height(6.dp))
        Text(tr("Ответ сохранится в книге, на странице этого дня. Цветок сажать не обязательно.",
            "The answer is kept in the book, on this day's page. No need to plant a flower."), style = T.tiny)
        Spacer(Modifier.height(12.dp))
        Btn(if (old == null) tr("Ответить", "Answer") else tr("Сохранить", "Save"), Modifier.fillMaxWidth(), enabled = text.isNotBlank()) {
            val r = store.answer(text, day)
            Ui.answering = null
            if (r != null) { Ui.staying = true; Ui.reaction = r }
        }
        if (old != null) Link(if (sure) tr("Точно удалить?", "Delete for sure?") else tr("Удалить ответ", "Delete the answer"),
            Modifier.align(Alignment.CenterHorizontally), color = C.rose) {
            if (sure) { store.deleteAnswer(day); Ui.answering = null } else sure = true
        }
    }
}
