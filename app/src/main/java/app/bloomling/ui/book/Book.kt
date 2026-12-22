package app.bloomling.ui.book

import app.bloomling.ui.kit.Tab
import app.bloomling.ui.kit.Tabs

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import app.bloomling.ui.kit.Bar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.card

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.soft
import app.bloomling.domain.Badges
import app.bloomling.domain.Catalog
import app.bloomling.domain.Chronicle
import app.bloomling.domain.Flowers
import app.bloomling.domain.Gift
import app.bloomling.domain.Mood
import app.bloomling.domain.Pose
import app.bloomling.domain.Treat
import app.bloomling.domain.WD_SHORT
import app.bloomling.domain.WD_SHORT_EN
import app.bloomling.domain.World
import app.bloomling.domain.date
import app.bloomling.domain.hm
import app.bloomling.domain.Lang
import app.bloomling.domain.monthName
import app.bloomling.domain.text
import app.bloomling.domain.tr
import app.bloomling.domain.icon
import app.bloomling.domain.label
import app.bloomling.domain.weekday
import app.bloomling.share.Post
import app.bloomling.ui.Ui
import app.bloomling.ui.garden.rarity
import app.bloomling.ui.kit.Backdrop
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.Critter
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Ic
import app.bloomling.ui.kit.Link
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.Pressed
import app.bloomling.ui.kit.Round
import app.bloomling.ui.kit.Section
import app.bloomling.ui.kit.Sheet
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.TopBar
import app.bloomling.ui.kit.Wrap
import app.bloomling.ui.kit.paper
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** The book's pages: guests, calendar, herbarium, badges, chronicle. */
private class Page(val ru: String, val en: String, val pic: String, val pressed: Boolean = false) { val title get() = tr(ru, en) }
private val PAGES = listOf(
    Page("Гости", "Guests", "ic_heart"), Page("Календарь", "Calendar", "ic_calendar"),
    Page("Гербарий", "Herbarium", "flower_calm_1", pressed = true), Page("Значки", "Badges", "ic_trust"), Page("Летопись", "Chronicle", "ic_pen"),
)

@Composable
fun BookScreen(store: Store, w: World) {
    val pager = rememberPagerState(initialPage = Ui.bookPage.coerceIn(0, PAGES.size - 1)) { PAGES.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager.currentPage) { Ui.bookPage = pager.currentPage }
    LaunchedEffect(Ui.bookPage) { if (Ui.bookPage != pager.currentPage) pager.animateScrollToPage(Ui.bookPage) }
    val sub = when (pager.currentPage) {
        0 -> tr("встречено ${w.met.size} из ${Catalog.species.size}", "met ${w.met.size} of ${Catalog.species.size}")
        1 -> tr("дней с цветами: ", "days with flowers: ") + w.marks.map { it.day }.distinct().size
        2 -> tr("сохранено дней: ", "days kept: ") + w.pressed.size
        3 -> tr("получено ${w.badges.size} из ${Badges.all.size}", "${w.badges.size} of ${Badges.all.size} earned")
        else -> tr("твои годы в цветах", "your years in flowers")
    }
    Box(Modifier.fillMaxSize()) {
        Backdrop("bg_book")
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { TopBar(PAGES[pager.currentPage].title, sub) { Ui.back() } }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { i ->
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    when (i) {
                        0 -> Guests(w)
                        1 -> Calendar(w, store.today())
                        2 -> Herbarium(w)
                        3 -> BadgesPage(w)
                        else -> ChroniclePage(w)
                    }
                }
            }
            Tabs(PAGES.map { Tab(it.title, it.pic, if (it.pressed) Pressed else null) }, pager.currentPage) { i -> scope.launch { pager.animateScrollToPage(i) } }
        }
    }
}

@Composable
private fun Guests(w: World) {
    var gift by remember { mutableStateOf<Gift?>(null) }
    Bar(w.met.size.toFloat() / Catalog.species.size.coerceAtLeast(1), Modifier.fillMaxWidth().padding(bottom = 6.dp))
    Tip("guests", tr("Гости приходят на свою неделю. У силуэта – загадка.", "Each guest comes for its own kind of week. A silhouette holds a riddle: when it comes."))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
        item { Chip(tr("Все", "All"), gift == null) { gift = null } }
        items(Gift.entries) { g ->
            val n = Catalog.species.count { it.gift == g && it.key in w.met }
            val all = Catalog.species.count { it.gift == g }
            Chip("${g.text.title} $n/$all", gift == g) { gift = g }
        }
    }
    gift?.let { Text(it.text.line, style = T.italic); Spacer(Modifier.height(6.dp)) }
    // the met first, the newest of them on top; then the silhouettes, commoner first
    val list = Catalog.species.filter { gift == null || it.gift == gift }
        .sortedWith(compareBy<app.bloomling.domain.Species>({ it.key !in w.met }, { -(w.met[it.key] ?: 0L) }, { it.rarity }))
    LazyVerticalGrid(GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 12.dp)) {
        items(list, key = { it.key }) { s ->
            val met = s.key in w.met
            Column(Modifier.paper(12.dp).clickable { Ui.species = s.key }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Critter(s.key, Pose.SIT, 64.dp, silhouette = !met, alpha = if (met) 1f else 0.5f, breathe = false)
                Text(if (met) soft(s.title) else "?", style = T.tiny.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
            }
        }
    }
}

@Composable
private fun Calendar(w: World, today: Long) {
    var ym by remember { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(today))) }
    Tip("calendar", tr("Каждый день – его цветок. Нажми, чтобы вспомнить.", "Each day is its flower. Tap to look back."))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Round(Ic.LEFT, size = 38.dp) { ym = ym.minusMonths(1) }
        Text("${monthName(ym.monthValue)} ${ym.year}", style = T.h3, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Round(Ic.RIGHT, size = 38.dp) { if (ym < YearMonth.from(LocalDate.ofEpochDay(today))) ym = ym.plusMonths(1) }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth()) {
        for (d in if (Lang.ru) WD_SHORT else WD_SHORT_EN) Text(d, style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
    val first = ym.atDay(1)
    val lead = first.dayOfWeek.value - 1
    val cells = lead + ym.lengthOfMonth()
    val rows = (cells + 6) / 7
    for (r in 0 until rows) {
        Row(Modifier.fillMaxWidth()) {
            for (c in 0 until 7) {
                val i = r * 7 + c - lead
                Box(Modifier.weight(1f).aspectRatio(0.85f), contentAlignment = Alignment.Center) {
                    if (i in 0 until ym.lengthOfMonth()) {
                        val day = first.plusDays(i.toLong()).toEpochDay()
                        val m = w.flower(day)
                        // a day off, taken with a rest (#5): not a gap
                        val rested = m == null && (day in w.rest || (w.settings.restFrom in 1..day && day <= today))
                        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                            .then(if (day == today) Modifier.border(1.5.dp, C.moss, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable(enabled = day <= today) {
                                when {
                                    m != null || w.answerOn(day) != null -> Ui.day = day
                                    day == today -> { Ui.home(); Ui.marking = true }
                                    rested -> Ui.toast = tr("День отдыха – сад просто ждал.", "A day off – the garden simply waited.")
                                    else -> Ui.toast = tr("В этот день цветок не вырос.", "No flower grew that day.")
                                }
                            },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${i + 1}", style = T.tiny.copy(color = if (day == today) C.moss else if (day > today) C.faint else C.ink2))
                            if (m != null) Pic(Flowers.pic(m.mood, m.shade), Modifier.weight(1f).fillMaxWidth())
                            else if (w.answerOn(day) != null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                // no flower, but the companion's question was answered (#12)
                                Critter(w.answerOn(day)!!.by, Pose.SIT, 30.dp, breathe = false)
                            }
                            else if (rested) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(tr("отдых", "off"), style = T.tiny.copy(color = C.faint, fontSize = T.tiny.fontSize * 0.85f), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
    // the month in moods
    val month = (0 until ym.lengthOfMonth()).mapNotNull { w.flower(first.plusDays(it.toLong()).toEpochDay()) }
    if (month.isEmpty()) Text(tr("В этом месяце цветов нет.", "No flowers this month."), style = T.italic, modifier = Modifier.padding(top = 10.dp))
    if (month.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text(tr("Месяц в настроениях", "The month in moods"), style = T.name)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
            for (m in Mood.entries) {
                val n = month.count { it.mood == m }
                if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxSize().background(C.mood(m)))
            }
        }
        Spacer(Modifier.height(4.dp))
        Wrap(gap = 10.dp) {
            for (m in Mood.entries) { val n = month.count { it.mood == m }; if (n > 0) Text("${m.title}: $n", style = T.tiny) }
        }
        Row {
            Link(tr("Открытка месяца", "Postcard of the month")) { Ui.postcard = Post.Month(ym.year, ym.monthValue) }
            // the month's last bouquet of a week (#11)
            w.bouquets.lastOrNull { YearMonth.from(LocalDate.ofEpochDay(it)) == ym }?.let { b ->
                Link(tr("Букет недели", "The week's bouquet")) { Ui.postcard = Post.Week(b) }
            }
        }
    }
}

@Composable
private fun Herbarium(w: World) {
    val days = w.pressed.sortedDescending()
    Tip("herbarium", tr("Дни на память. Нажми на цветок дня – «Засушить».", "Days to keep. Tap a day's flower – «Press it»."))
    if (days.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Pic("flower_calm_1", Modifier.size(110.dp).graphicsLayer { rotationZ = -14f }, filter = Pressed, alpha = 0.5f)
            Text(tr("Пока пусто", "Nothing yet"), style = T.h3)
            Spacer(Modifier.height(8.dp))
            Ghost(tr("Открыть календарь", "Open the calendar")) { Ui.bookPage = 1 }
        }
        return
    }
    LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { d ->
            val m = w.flower(d)
            Column(Modifier.paper(6.dp).background(C.white).clickable { Ui.day = d }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (m != null) Pic(Flowers.pic(m.mood, m.shade), Modifier.size(70.dp), filter = Pressed)
                Text(date(d), style = T.tiny, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun BadgesPage(w: World) {
    var sel by remember { mutableStateOf(Badges.all.firstOrNull { it.key !in w.badges } ?: Badges.all.first()) }
    val gotSel = sel.key in w.badges
    Tip("badges", tr("Значки – за привычки сада. Каждый – +10 росы.", "Badges for garden habits, +10 dew each."))
    // the chosen badge, told in full
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(16.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Pic("badge_${sel.pic}", Modifier.size(56.dp).alpha(if (gotSel) 1f else 0.35f))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(sel.title, style = T.name)
            Text(sel.about, style = T.small.copy(color = C.ink))
            Text(if (gotSel) tr("Получен ", "Earned ") + (w.badges[sel.key]?.let { date(it) } ?: "") else tr("Ещё впереди · +10 росы", "Still ahead · +10 dew"),
                style = T.tiny.copy(color = if (gotSel) C.moss else C.ink2))
        }
    }
    LazyVerticalGrid(GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 12.dp)) {
        items(Badges.all, key = { it.key }) { b ->
            val got = b.key in w.badges
            Column(Modifier.clip(RoundedCornerShape(10.dp)).background(if (b == sel) C.sage.copy(alpha = 0.4f) else Color.Transparent).clickable { sel = b }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Pic("badge_${b.pic}", Modifier.size(58.dp).alpha(if (got) 1f else 0.25f))
                Text(b.title, style = T.tiny.copy(color = if (got) C.ink else C.faint), textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
            }
        }
    }
}

@Composable
private fun ChroniclePage(w: World) {
    val years = Chronicle.years(w)
    if (years.isEmpty()) { Text(tr("Летопись начнётся с первой отметки.", "The chronicle starts with the first mark."), style = T.italic); return }
    var year by remember { mutableStateOf(years.first()) }
    Tip("chronicle", tr("Твой год в цифрах и цветах.", "Your year in numbers and flowers."))
    val y = remember(year, w.marks.size, w.met.size) { Chronicle.of(w, year) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        if (years.size > 1) Wrap(gap = 6.dp) { for (yy in years) Chip("$yy", yy == year) { year = yy } }
        Text(tr("Год $year", "The year $year"), style = T.big, modifier = Modifier.padding(top = 6.dp))
        Text(tr("Дней с цветами: ${y.days}", "Days with flowers: ${y.days}"), style = T.body)
        Spacer(Modifier.height(8.dp))
        val total = y.moods.values.sum().coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))) {
            for (m in Mood.entries) { val n = y.moods[m] ?: 0; if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxSize().background(C.mood(m))) }
        }
        Wrap(gap = 10.dp, modifier = Modifier.padding(top = 4.dp)) { for (m in Mood.entries) (y.moods[m] ?: 0).takeIf { it > 0 }?.let { Text("${m.title}: ${it * 100 / total}%", style = T.tiny) } }
        y.flower?.let { (m, s) ->
            Section(tr("Цветок года", "The flower of the year"))
            Row(verticalAlignment = Alignment.CenterVertically) { Pic(Flowers.pic(m, s), Modifier.size(64.dp)); Spacer(Modifier.width(8.dp)); Text(Flowers.name(m, s), style = T.h3) }
        }
        y.bestMonth?.let { Section(tr("Самый светлый месяц", "The brightest month")); Text(monthName(it), style = T.h3) }
        Section(tr("Дневник", "Diary"))
        Text(tr("Записей: ${y.notes} · фотографий: ${y.photos}", "Lines: ${y.notes} · photos: ${y.photos}"), style = T.body)
        Section(tr("Гости", "Guests"))
        Text(tr("Новых знакомых: ${y.met} · друзей в долине: ${y.friends}", "New guests met: ${y.met} · friends in the valley: ${y.friends}"), style = T.body)
        y.firstGuest?.let { k -> Catalog.sp(k)?.let { Text(tr("Первый гость года: ${it.title}.", "The first guest of the year: ${it.title}."), style = T.small) } }
        y.brightest?.let { m ->
            Section(tr("Строка года", "The line of the year"))
            Text("«${m.note}»", style = T.h3.copy(color = C.ink))
            Text(date(m.day), style = T.tiny)
        }
        Spacer(Modifier.height(10.dp))
        Ghost(tr("Поделиться годом", "Share the year"), Modifier.fillMaxWidth()) { Ui.postcard = Post.Year(year) }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun BoxScope.SpeciesSheet(w: World) {
    val s = Ui.species?.let { Catalog.sp(it) }
    Sheet(s != null, { Ui.species = null }, scroll = true) {
        if (s == null) return@Sheet
        val met = s.key in w.met
        Row(verticalAlignment = Alignment.Bottom) {
            Critter(s.key, if (met) Pose.HAPPY else Pose.SIT, 120.dp, silhouette = !met, alpha = if (met) 1f else 0.6f)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(bottom = 6.dp)) {
                Text(if (met) soft(s.title) else tr("Ещё не встречали", "Not met yet"), style = T.title)
                Text(rarity(s.rarity) + " · " + s.gift.text.title.lowercase() + (s.seasonOf?.let { " · " + tr(it.ru, it.en).lowercase() } ?: ""), style = T.small)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(s.riddle, style = T.italic.copy(color = C.ink), modifier = Modifier.fillMaxWidth().paper(14.dp).padding(12.dp))
        if (met) {
            Spacer(Modifier.height(8.dp))
            Text(s.about, style = T.body)
            Text(tr("Впервые: ", "First met: ") + date(w.met.getValue(s.key)) + tr(" · визитов: ", " · visits: ") + (w.visits[s.key] ?: 0), style = T.tiny, modifier = Modifier.padding(top = 6.dp))
            val knows = w.pets.any { it.species == s.key && s.treat in it.tried }
            if (knows) Treat.entries.firstOrNull { it.name == s.treat }?.let { t ->
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Pic(t.pic, Modifier.size(28.dp)); Text(tr("Любит: ", "Loves: ") + t.title.lowercase(), style = T.small) }
            }
        }
    }
}

@Composable
fun BoxScope.DaySheet(w: World, store: Store) {
    val day = Ui.day
    Sheet(day != null, { Ui.day = null }, scroll = true) {
        if (day == null) return@Sheet
        val main = w.flower(day)
        if (main == null) {
            Text(weekday(day) + ", " + date(day), style = T.title)
            AnswerCard(w, day)
            return@Sheet
        }
        val tint = C.mood(main.mood)
        // the flower of the day, big, in its mood's light
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.size(200.dp).align(Alignment.Center).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(tint.copy(alpha = 0.35f), Color.Transparent))))
            Pic(Flowers.pic(main.mood, main.shade), Modifier.size(170.dp), align = Alignment.BottomCenter)
        }
        Text(Flowers.name(main.mood, main.shade), style = T.title, modifier = Modifier.align(Alignment.CenterHorizontally))
        // the mood in plain ink with its colour as a dot: a pale yellow word was hard to read
        Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tint))
            Spacer(Modifier.width(6.dp))
            Text(main.mood.title + ", " + main.shade.title + tr(" настроение", " mood"), style = T.uiM)
        }
        Text(weekday(day) + ", " + date(day) + " · " + timeOf(main.at), style = T.small, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp))
        // the weathers of the day (#1, several since #5), from all its marks
        val sky = w.marksOn(day).flatMap { it.sky }.distinct()
        // a day of several marks: its flower is the mood most of them had (#3)
        val n = w.marksOn(day).size
        if (n > 1) Text(tr("Цветок дня – общее настроение $n ${app.bloomling.domain.plural(n.toLong(), "отметки", "отметок", "отметок")}", "The day's flower sums up its $n marks"), style = T.tiny.copy(color = C.ink2),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp))
        Spacer(Modifier.height(12.dp))
        DayDetails(w, store, main, sky)
        AnswerCard(w, day)
        // more marks of the same day, smaller
        val more = w.marksOn(day).filter { it.id != main.id }.reversed()
        if (more.isNotEmpty()) {
            Section(tr("Ещё в этот день", "Also that day"))
            for (m in more) Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).paper(14.dp).clickable { Ui.day = null; Ui.editing = m.id; Ui.marking = true }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Pic(Flowers.pic(m.mood, m.shade), Modifier.size(44.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(Flowers.name(m.mood, m.shade) + " · " + timeOf(m.at), style = T.uiM)
                    if (m.note.isNotBlank()) Text(m.note, style = T.small, maxLines = 2)
                }
            }
        }
        // keeping the day: its flower is pressed between the pages of the book
        Spacer(Modifier.height(10.dp))
        val kept = day in w.pressed
        Row(Modifier.fillMaxWidth().paper(16.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic(Flowers.pic(main.mood, main.shade), Modifier.size(48.dp).graphicsLayer { rotationZ = -12f }, filter = Pressed, alpha = if (kept) 1f else 0.6f)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (kept) tr("Сохранён на память", "Kept to remember") else tr("Сохранить на память?", "Keep it to remember?"), style = T.name)
                Text(if (kept) tr("Цветок засушен и лежит в книге, на странице «Гербарий». Спутник иногда будет напоминать о таких днях.",
                        "The flower is pressed in the book, on the «Herbarium» page. Your companion will bring such days back now and then.")
                    else tr("Цветок засушится и ляжет в книгу, на страницу «Гербарий» – туда, где собраны дни, к которым хочется вернуться.",
                        "The flower is pressed into the book, on the «Herbarium» page, with the days worth coming back to."), style = T.tiny)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ghost(tr("Изменить", "Edit"), Modifier.weight(1f)) { Ui.day = null; Ui.editing = main.id; Ui.marking = true }
            Btn(if (kept) tr("Достать из книги", "Take it out") else tr("Засушить", "Press it"), Modifier.weight(1f), color = if (kept) C.ink2 else C.moss) {
                store.press(day)
                if (!kept) Ui.toast = tr("Засушено. Лежит в книге, в «Гербарии».", "Pressed. It's in the book, under «Herbarium».")
            }
        }
    }
}

/** The question of that day and its answer, under whoever asked (#12). */
@Composable
private fun AnswerCard(w: World, day: Long) {
    val a = w.answerOn(day) ?: return
    Section(tr("Вопрос дня", "Question of the day"))
    Row(Modifier.fillMaxWidth().paper(14.dp).clickable { Ui.day = null; Ui.answering = day }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (a.by.isNotEmpty()) { Critter(a.by, Pose.SIT, 48.dp, breathe = false); Spacer(Modifier.width(10.dp)) }
        Column(Modifier.weight(1f)) {
            Text(a.question, style = T.small)
            Text(a.text, style = T.body.copy(color = C.ink), modifier = Modifier.padding(top = 2.dp))
        }
    }
}

private fun timeOf(at: Long) = hm(java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute })

/** One fact of the day: a quiet label on the left, the thing itself on the right. */
@Composable
private fun Fact(label: String, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = T.small, modifier = Modifier.width(76.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

/** What the day had: its things as pictures, the strength, the line from the diary and the photo. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.DayDetails(w: World, store: Store, m: app.bloomling.domain.Mark, sky: List<app.bloomling.domain.Weather> = m.sky) {
    // the facts of the day, one labelled line each, so they read at a glance
    val st = w.settings
    val feels = m.feels.mapNotNull { app.bloomling.domain.Feelings.find(it, st.feels) }
    val things = m.tags.map { it.icon(st) to it.label(st) } + m.own.map { o -> (st.own.firstOrNull { it.name == o }?.pic.orEmpty()) to o }
    Column(Modifier.fillMaxWidth().paper(16.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
        if (sky.isNotEmpty()) Fact(tr("Погода", "Weather")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (wt in sky) { Pic(wt.pic, Modifier.size(28.dp)); Spacer(Modifier.width(4.dp)) }
                Spacer(Modifier.width(4.dp))
                Text(sky.joinToString(", ") { it.title }, style = T.ui)
            }
        }
        // the finer feelings (#6), each on its mood's colour
        if (feels.isNotEmpty()) Fact(tr("Чувства", "Feelings")) {
            Wrap(gap = 6.dp) {
                for (f in feels) Text(f.title, style = T.ui, modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    .background(C.mood(f.mood).copy(alpha = 0.3f)).padding(horizontal = 10.dp, vertical = 3.dp))
            }
        }
        if (things.isNotEmpty()) Fact(tr("В дне", "The day had")) {
            Wrap(gap = 8.dp) {
                for ((pic, title) in things) Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pic.isNotEmpty()) { Pic(pic, Modifier.size(34.dp)); Spacer(Modifier.width(4.dp)) }
                    Text(title, style = T.ui, maxLines = 1)
                }
            }
        }
        Fact(tr("Силы", "Energy")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 1..5) Pic("ic_dew", Modifier.size(22.dp), alpha = if (i <= m.energy) 1f else 0.2f)
                Spacer(Modifier.width(8.dp))
                Text(when (m.energy) { 1 -> tr("совсем мало", "very little"); 2 -> tr("маловато", "low"); 3 -> tr("как обычно", "as usual"); 4 -> tr("бодро", "lively"); else -> tr("через край", "brimming") }, style = T.ui)
            }
        }
    }
    val by = Catalog.sp(m.by)
    if (m.note.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().graphicsLayer { rotationZ = -0.8f }.card(6.dp, C.white).padding(16.dp)) {
            if (m.question.isNotBlank()) Text(m.question, style = T.tiny.copy(color = C.faint))
            Text("«" + m.note.trimEnd('.') + "»", style = T.h3.copy(color = C.ink))
        }
    }
    if (m.photo.isNotBlank()) {
        val bmp = remember(m.photo) { runCatching { BitmapFactory.decodeFile(File(store.photos, m.photo).path)?.asImageBitmap() }.getOrNull() }
        if (bmp != null) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally).graphicsLayer { rotationZ = 1.5f }.card(4.dp, C.white).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 26.dp)) {
                Image(bmp, null, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Crop)
            }
        }
    }
    if (by != null) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Critter(by.key, Pose.SIT, 40.dp, breathe = false)
            Spacer(Modifier.width(6.dp))
            Text(tr("С тобой в тот день: ", "With you that day: ") + by.title, style = T.tiny)
        }
    }
}
