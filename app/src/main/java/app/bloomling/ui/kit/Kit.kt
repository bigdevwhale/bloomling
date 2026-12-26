package app.bloomling.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ——— surfaces ———

/** Cream paper with a soft shadow: a label laid over the garden picture. */
fun Modifier.card(corner: Dp = 16.dp, fill: Color = C.paper) = this
    .shadow(3.dp, RoundedCornerShape(corner), ambientColor = Color(0x55302818), spotColor = Color(0x55302818))
    .clip(RoundedCornerShape(corner))
    .background(fill)
    .border(1.dp, C.edge, RoundedCornerShape(corner))

fun Modifier.paper(corner: Dp = 12.dp) = this
    .clip(RoundedCornerShape(corner))
    .background(C.paper2)
    .border(1.dp, C.edge, RoundedCornerShape(corner))

// ——— buttons ———

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.moss, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(4.dp, RoundedCornerShape(26.dp), ambientColor = color, spotColor = color)
            .clip(RoundedCornerShape(26.dp))
            .background(color)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(26.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = C.onAccent), textAlign = TextAlign.Center) }
}

@Composable
fun Ghost(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.ink, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(24.dp))
            .background(C.paper2)
            .border(1.dp, C.edge, RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = color), textAlign = TextAlign.Center) }
}

/** A round icon button on a paper disc, for over pictures. */
@Composable
fun Round(ic: Ic, modifier: Modifier = Modifier, size: Dp = 46.dp, badge: Boolean = false, onClick: () -> Unit) {
    Box(modifier.size(size)) {
        Box(Modifier.size(size).card(size / 2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(ic, C.ink, size * (if (ic.painted != null) 0.46f else 0.48f))
        }
        if (badge) Dot(Modifier.align(Alignment.TopEnd))
    }
}

@Composable
fun Dot(modifier: Modifier = Modifier) {
    Box(modifier.size(12.dp).clip(CircleShape).background(C.rose).border(1.5.dp, C.white, CircleShape))
}

/** An icon over a word, for the garden's bottom row. */
@Composable
fun Tool(ic: Ic, text: String, modifier: Modifier = Modifier, badge: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(Modifier.size(50.dp).card(25.dp), contentAlignment = Alignment.Center) { Icon(ic, C.ink, 24.dp) }
            if (badge) Dot(Modifier.align(Alignment.TopEnd))
        }
        Spacer(Modifier.height(3.dp))
        Text(text, style = T.tiny.copy(color = C.ink), textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(C.paper.copy(alpha = 0.8f)).padding(horizontal = 5.dp, vertical = 1.dp))
    }
}

@Composable
fun Link(text: String, modifier: Modifier = Modifier, color: Color = C.moss, onClick: () -> Unit) {
    Text(text, style = T.small.copy(color = color), modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp))
}

/** A word to pick, lit when chosen. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, tint: Color = C.moss, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) tint.copy(alpha = 0.22f) else C.paper2)
            .border(if (on) 1.5.dp else 1.dp, if (on) tint else C.edge, RoundedCornerShape(18.dp))
            .combinedClickable(onLongClick = onLong, onClick = onClick).padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.small.copy(color = C.ink), maxLines = 1) }
}

@Composable
fun TopBar(title: String = "", sub: String = "", right: @Composable () -> Unit = {}, plate: Boolean = false, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Round(Ic.BACK, size = 42.dp, onClick = onBack)
        Spacer(Modifier.width(12.dp))
        // over a painted scene the title sits on a paper plate, so it reads on any picture
        val box = if (plate) Modifier.clip(RoundedCornerShape(16.dp)).background(C.paper.copy(alpha = 0.92f)).border(1.dp, C.edge, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 6.dp) else Modifier
        Column(if (plate) Modifier.weight(1f, fill = false).then(box) else Modifier.weight(1f)) {
            if (title.isNotEmpty()) Text(title, style = T.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        right()
    }
}

/** A page from below over a dim scrim. Back or a tap on the scrim closes it. Another [page] in it starts from its top. */
@Composable
fun BoxScope.Sheet(open: Boolean, onClose: () -> Unit, scroll: Boolean = false, page: Any? = null, content: @Composable ColumnScope.() -> Unit) {
    if (open) BackHandler(onBack = onClose)
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    AnimatedVisibility(open, modifier = Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
        Column(
            Modifier
                .statusBarsPadding() // a tall sheet stops below the status bar
                .padding(top = 12.dp)
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(C.paper)
                .border(1.dp, C.edge, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding()
                .then(if (scroll) Modifier.verticalScroll(remember(page) { androidx.compose.foundation.ScrollState(0) }) else Modifier)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(4.dp).clip(CircleShape).background(C.edge))
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun Field(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, style: TextStyle = T.body,
    single: Boolean = true, lines: Int = 6, done: ImeAction = ImeAction.Done, onDone: () -> Unit = {},
) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(C.white).border(1.dp, C.edge, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) Text(hint, style = style.copy(color = C.faint))
        var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
        if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))
        BasicTextField(
            tfv, { tfv = it; if (it.text != value) onChange(it.text) },
            Modifier.fillMaxWidth(), textStyle = style, singleLine = single, maxLines = if (single) 1 else lines,
            cursorBrush = SolidColor(C.moss),
            keyboardOptions = KeyboardOptions(imeAction = done), keyboardActions = KeyboardActions(onAny = { onDone() }),
        )
    }
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = C.ink2) {
    Text(text, style = T.italic.copy(color = color), modifier = modifier.widthIn(max = 420.dp), textAlign = TextAlign.Center)
}

@Composable
fun Section(title: String, modifier: Modifier = Modifier, color: Color = C.ink2) {
    Text(title.uppercase(), style = T.tiny.copy(letterSpacing = T.tiny.fontSize * 0.14f, color = color), modifier = modifier.padding(top = 14.dp, bottom = 6.dp))
}

@Composable
fun Wrap(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
}

/** Four keys of trust, filled as it grows. */
@Composable
fun TrustKeys(level: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..3) Pic("ic_trust", Modifier.size(22.dp), alpha = if (i <= level) 1f else 0.22f)
    }
}

/** A thin bar of progress. */
@Composable
fun Bar(f: Float, modifier: Modifier = Modifier, color: Color = C.moss) {
    Box(modifier.height(6.dp).clip(CircleShape).background(C.paper3)) {
        Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(color))
    }
}

/** Dew: the drop and its count. */
@Composable
fun DewCount(n: Int, modifier: Modifier = Modifier) {
    Row(modifier.card(18.dp).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Pic("ic_dew", Modifier.size(22.dp))
        Spacer(Modifier.width(4.dp))
        Text("$n", style = T.uiM)
    }
}

fun lerp(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

// ——— icons ———

enum class Ic(val painted: String? = null) {
    BACK, LEFT, RIGHT, CLOSE, CHECK, PLUS, MINUS,
    HELP("help"), BOOK("book"), VALLEY("valley"), SHOP("shop"), DEW("dew"), LETTER("letter"), ERRAND("errand"), GEAR("gear"),
    CAMERA("camera"), PEN("pen"), SHARE("share"), CALENDAR("calendar"), HEART("heart"), TRUST("trust"), TREAT("treat"), HOME("home"),
}

@Composable
fun Icon(ic: Ic, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val img = ic.painted?.let { remember(it) { Art.get(ctx, "ic_$it") } }
    if (img != null) {
        androidx.compose.foundation.Image(img, null, modifier.size(size * 1.45f), contentScale = ContentScale.Fit)
        return
    }
    Canvas(modifier.size(size)) { drawIcon(ic, color) }
}

private fun DrawScope.drawIcon(ic: Ic, color: Color) {
    val u = size.minDimension / 24f
    val st = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(vararg pts: Float) {
        val p = Path().apply { moveTo(pts[0] * u, pts[1] * u); var i = 2; while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 } }
        drawPath(p, color, style = st)
    }
    when (ic) {
        Ic.BACK -> line(15f, 5f, 8f, 12f, 15f, 19f)
        Ic.LEFT -> line(14f, 6f, 8f, 12f, 14f, 18f)
        Ic.RIGHT -> line(10f, 6f, 16f, 12f, 10f, 18f)
        Ic.PLUS -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
        Ic.MINUS -> line(5f, 12f, 19f, 12f)
        Ic.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Ic.CHECK -> line(5f, 12.5f, 10f, 17f, 19f, 7f)
        else -> drawCircle(color, 8f * u, Offset(12f * u, 12f * u), style = st)
    }
}

/** Which screen tips were closed. Per phone, a convenience only. */
private object Tips {
    private var seen: MutableSet<String>? = null
    fun seen(ctx: android.content.Context): MutableSet<String> = seen ?: ctx.getSharedPreferences("tips", 0).getStringSet("seen", emptySet())!!.toMutableSet().also { seen = it }
    fun close(ctx: android.content.Context, key: String) {
        val s = seen(ctx); s += key
        ctx.getSharedPreferences("tips", 0).edit().putStringSet("seen", s.toSet()).apply()
    }
}

/** A small tip at the top of a screen: one or two lines, closed with a cross and never shown again. */
@Composable
fun Tip(key: String, text: String, modifier: Modifier = Modifier, pic: String? = null) {
    if (Still.on) return
    val ctx = LocalContext.current
    var open by remember(key) { mutableStateOf(key !in Tips.seen(ctx)) }
    if (!open) return
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp).card(12.dp, C.bubble)
            .padding(start = 12.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pic != null) { Pic(pic, Modifier.size(34.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = T.tiny.copy(color = C.ink2), modifier = Modifier.weight(1f))
        Text("✕", style = T.small, modifier = Modifier.clip(RoundedCornerShape(12.dp))
            .clickable { Tips.close(ctx, key); open = false }.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** A tab of a paged screen: its word and its picture. */
class Tab(val title: String, val pic: String, val filter: androidx.compose.ui.graphics.ColorFilter? = null)

/** Tabs at the bottom of a paged screen (the book, the shop), within the thumb's reach. */
@Composable
fun Tabs(tabs: List<Tab>, selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).card(22.dp).padding(4.dp)) {
        for ((i, t) in tabs.withIndex()) {
            val on = selected == i
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) C.sage.copy(alpha = 0.55f) else Color.Transparent)
                    .clickable { onPick(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Pic(t.pic, Modifier.size(28.dp), filter = t.filter, alpha = if (on) 1f else 0.7f)
                Text(t.title, style = T.tiny.copy(color = if (on) C.ink else C.ink2), maxLines = 1)
            }
        }
    }
}
