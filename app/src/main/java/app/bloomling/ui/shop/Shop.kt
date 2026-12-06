package app.bloomling.ui.shop

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import app.bloomling.ui.kit.Tab
import app.bloomling.ui.kit.Tabs
import app.bloomling.ui.kit.card
import app.bloomling.ui.kit.Critter
import app.bloomling.domain.Pose
import app.bloomling.domain.Catalog
import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bloomling.data.Store
import app.bloomling.domain.Item
import app.bloomling.domain.Shop
import app.bloomling.domain.Treat
import app.bloomling.domain.World
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.kit.C
import app.bloomling.ui.kit.Chip
import app.bloomling.ui.kit.DewCount
import app.bloomling.ui.kit.Pic
import app.bloomling.ui.kit.T
import app.bloomling.ui.kit.Tip
import app.bloomling.ui.kit.TopBar
import app.bloomling.ui.kit.Wrap
import app.bloomling.ui.kit.paper

@Composable
fun ShopScreen(store: Store, w: World) {
    val tabs = listOf(Tab(tr("Лакомства", "Treats"), "treat_honey"), Tab(tr("Шляпки", "Hats"), "hat_0"), Tab(tr("Для сада", "Garden"), "decor_1"))
    val pager = rememberPagerState(initialPage = Ui.shopTab.coerceIn(0, tabs.size - 1)) { tabs.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager.currentPage) { Ui.shopTab = pager.currentPage }
    LaunchedEffect(Ui.shopTab) { if (Ui.shopTab != pager.currentPage) pager.animateScrollToPage(Ui.shopTab) }
    Box(Modifier.fillMaxSize()) {
        Pic("bg_book", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                TopBar(tr("Лавка", "The shop"), tr("роса – за вечера, строки и поручения", "dew comes from evenings, lines and errands"), right = { DewCount(w.dew) }) { Ui.back() }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { i ->
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    when (i) {
                        0 -> Treats(store, w)
                        1 -> {
                            Tip("shop_hats", tr("Нажми на свою шляпку – наденет спутник. Другим жильцам – в долине.", "Tap a hat you own – your companion wears it. Others: in the valley."), pic = "hat_2")
                            Things(store, w, Shop.hats)
                        }
                        else -> {
                            Tip("shop_decor", tr("Нажми на свою вещь – она встанет в саду, двигай пальцем.", "Tap a thing you own – it stands in the garden; drag it."), pic = "decor_4")
                            Things(store, w, Shop.decor)
                        }
                    }
                }
            }
            Tabs(tabs, pager.currentPage) { i -> scope.launch { pager.animateScrollToPage(i) } }
        }
    }
}

@Composable
private fun Price(n: Int, can: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pic("ic_dew", Modifier.size(18.dp))
        Text("$n", style = T.uiM.copy(color = if (can) C.dew else C.faint))
    }
}

@Composable
private fun Treats(store: Store, w: World) {
    Tip("shop_treats", tr("Угощай жильцов в долине: +1 доверия, любимое – +5.", "Treat residents in the valley: +1 trust, a favourite +5."), pic = "treat_cookie")
    LazyVerticalGrid(GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 12.dp)) {
        items(Treat.entries) { t ->
            val can = w.dew >= t.price
            val have = w.treats[t.name] ?: 0
            // the residents whose favourite this is: the known ones by face, the rest as question marks
            val lovers = w.pets.filter { Catalog.sp(it.species)?.treat == t.name }
            val known = lovers.filter { t.name in it.tried }
            Column(
                Modifier.paper(14.dp).clickable {
                    if (can) { store.buyTreat(t); Ui.toast = tr("${t.title} – в запасе. Угостить можно в долине.", "${t.title} is in store. Give it in the valley.") }
                    else Ui.toast = tr("Пока не хватает росы.", "Not enough dew yet.")
                }.padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pic(t.pic, Modifier.size(52.dp).alpha(if (can || have > 0) 1f else 0.6f))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = T.name, maxLines = 2)
                        Price(t.price, can)
                    }
                }
                Text(if (have > 0) tr("в запасе: $have", "in store: $have") else tr("в запасе нет", "none in store"), style = T.tiny.copy(color = if (have > 0) C.moss else C.faint))
                Spacer(Modifier.height(4.dp))
                Text(tr("Любимое у жильцов:", "Favourite of:"), style = T.tiny)
                Row(Modifier.height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        lovers.isEmpty() -> Text(tr("пока ни у кого", "nobody yet"), style = T.tiny.copy(color = C.faint))
                        else -> {
                            for (p in known.take(4)) Critter(p.species, Pose.SIT, 30.dp, breathe = false)
                            val unknown = lovers.size - known.size
                            if (unknown > 0) Text(" + " + tr("ещё $unknown – угадай", "$unknown more – guess"), style = T.tiny.copy(color = C.ink2), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Things(store: Store, w: World, items: List<Item>) {
    LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 12.dp)) {
        items(items, key = { it.key }) { it ->
            val owned = it.key in w.owned
            val can = w.dew >= it.price
            Column(
                Modifier.paper(14.dp).clickable {
                    when {
                        !owned && can -> store.buy(it.key)
                        owned && it.isHat -> w.buddy?.let { b -> store.wear(b.id, it.key); Ui.toast = if (b.hat == it.key) tr("Шляпка снята.", "Hat off.") else tr("${b.name} в обновке.", "${b.name} is wearing it.") }
                        owned -> {
                            if (w.placed.none { p -> p.item == it.key }) store.moveDecor(it.key, 0.5f, 0.80f)
                            Ui.home(); Ui.placing = it.key
                        }
                        else -> Ui.toast = tr("Пока не хватает росы.", "Not enough dew yet.")
                    }
                }.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Pic(it.key, Modifier.size(64.dp).alpha(if (owned || can) 1f else 0.6f))
                Text(it.title, style = T.tiny.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                when {
                    !owned -> Price(it.price, can)
                    it.isHat -> Text(if (w.buddy?.hat == it.key) tr("надета", "worn") else tr("надеть", "put on"), style = T.tiny.copy(color = C.moss))
                    else -> Text(if (w.placed.any { p -> p.item == it.key }) tr("в саду", "in the garden") else tr("поставить", "place"), style = T.tiny.copy(color = C.moss))
                }
            }
        }
    }
}
