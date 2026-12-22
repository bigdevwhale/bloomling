package app.bloomling.ui.kit

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.bloomling.domain.tr

/** How the garden works, in plain words, behind the «?». */
object Help {
    var open by mutableStateOf(false)

    val parts get() = listOf(
        Triple(Ic.PEN, tr("Цветок дня", "The flower of the day"),
            tr("Расскажи вечером о дне – у дорожки вырастет цветок.", "Tell about your day – a flower grows by the path.")),
        Triple(Ic.HELP, tr("Вопрос дня", "Question of the day"),
            tr("Спутник каждый день о чём-нибудь спрашивает. Ответ хранится в книге, доверие растёт.", "Your companion asks something every day. The answer is kept in the book, and trust grows.")),
        Triple(Ic.LETTER, tr("Открытка", "The postcard"),
            tr("Ночью спутник гуляет, утром приносит открытку и находку.", "At night the companion walks; in the morning it brings a postcard and a find.")),
        Triple(Ic.HOME, tr("Гости", "Guests"),
            tr("Приходят на то, какой была неделя. Можно позвать жить в долину.", "They come for the kind of week you had. Invite them to the valley.")),
        Triple(Ic.TRUST, tr("Доверие", "Trust"),
            tr("Растёт от вечеров и лакомств, открывает главы истории.", "Grows with evenings and treats, opens chapters of a story.")),
        Triple(Ic.DEW, tr("Роса", "Dew"),
            tr("За рассказы. Тратится в лавке. Пропуски ничем не грозят.", "For telling. Spent in the shop. Missed days cost nothing.")),
    )
}

@Composable
fun BoxScope.HelpSheet() {
    Sheet(Help.open, { Help.open = false }, scroll = true) {
        Text(tr("Как устроен палисадник", "How the garden works"), style = T.title)
        Spacer(Modifier.height(8.dp))
        for ((ic, title, text) in Help.parts) {
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ic, C.ink, 22.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = T.h3)
                    Text(text, style = T.small.copy(color = C.ink))
                }
            }
        }
    }
}
