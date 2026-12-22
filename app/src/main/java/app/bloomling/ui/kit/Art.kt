package app.bloomling.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Screens are drawn still (no breathing) for renders and screenshots. */
object Still { @Volatile var on = false }

/** Pictures from res/drawable-nodpi by name, decoded once. */
object Art {
    private val cache = HashMap<String, ImageBitmap?>()
    private val raw = HashMap<String, Bitmap?>()
    private val tops = HashMap<String, Pair<Float, Float>>()

    @SuppressLint("DiscouragedApi")
    fun id(ctx: Context, name: String) = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)

    @Synchronized fun bitmap(ctx: Context, name: String): Bitmap? = raw.getOrPut(name) {
        val id = id(ctx, name)
        if (id == 0) null else BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })
    }

    @Synchronized fun get(ctx: Context, name: String): ImageBitmap? = cache.getOrPut(name) { bitmap(ctx, name)?.asImageBitmap() }

    private var hats: Map<String, List<Float>>? = null

    /**
     * Where a hat sits on a resident picture, made by tools/hats.py: its centre (fractions of the picture's width
     * and height) and its width (fraction of the picture's width) – just above the eyes. Null if not measured.
     */
    @Synchronized fun hat(ctx: Context, name: String): List<Float>? {
        val m = hats ?: runCatching {
            val o = org.json.JSONObject(ctx.assets.open("hats.json").bufferedReader().use { it.readText() })
            o.keys().asSequence().associateWith { k -> o.getJSONArray(k).let { a -> List(a.length()) { a.getDouble(it).toFloat() } } }
        }.getOrDefault(emptyMap()).also { hats = it }
        return m[name]
    }

    /**
     * Where a hat sits: the top of the head, found from the picture itself – the centre of the highest opaque row,
     * as fractions of the picture (x, y). Pictures are fitted into a square, so the caller maps them.
     */
    @Synchronized fun top(ctx: Context, name: String): Pair<Float, Float> = tops.getOrPut(name) {
        val b = bitmap(ctx, name) ?: return@getOrPut 0.5f to 0.1f
        val w = b.width; val h = b.height
        val row = IntArray(w)
        for (y in 0 until h) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            val xs = row.indices.filter { (row[it] ushr 24) > 120 }
            if (xs.size >= w / 20) return@getOrPut ((xs.first() + xs.last()) / 2f / w) to (y.toFloat() / h)
        }
        0.5f to 0.1f
    }

    private val feet = HashMap<String, Float>()

    /**
     * Where a flower stands in its [Pic] square (fitted, bottom-centred): the middle of its lowest rows, 0..1.
     * A drooping flower leans over its root, so the root is not in the middle of the picture (#7).
     */
    @Synchronized fun foot(ctx: Context, name: String): Float = feet.getOrPut(name) {
        val b = bitmap(ctx, name) ?: return@getOrPut 0.5f
        val w = b.width; val h = b.height
        val row = IntArray(w)
        var sum = 0L; var n = 0; var last = -1
        for (y in h - 1 downTo 0) {
            if (last >= 0 && y < last - h / 25) break
            b.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) if ((row[x] ushr 24) > 120) { sum += x; n++; if (last < 0) last = y }
        }
        if (n == 0) 0.5f else 0.5f + (sum.toFloat() / n / w - 0.5f) * minOf(1f, w.toFloat() / h)
    }

    /** Wreaths painted face-on as an upright ring: on a head they lie flat (#7). */
    val WREATHS = setOf("hat_10", "hat_14")

    fun pet(species: String, pose: Int) = "sp_${species}_$pose"
}

@Composable
fun Pic(name: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit, alpha: Float = 1f, filter: ColorFilter? = null, align: Alignment = Alignment.Center) {
    val ctx = LocalContext.current
    val img = remember(name) { Art.get(ctx, name) } ?: return
    Image(img, null, modifier, contentScale = scale, alpha = alpha, colorFilter = filter, alignment = align)
}

/** A painted page behind a screen; at night (#5) it is dimmed under the dark paper so the pale ink reads. */
@Composable
fun Backdrop(name: String) {
    Pic(name, Modifier.fillMaxSize(), scale = ContentScale.Crop)
    if (C.dark) Box(Modifier.fillMaxSize().background(C.paper.copy(alpha = 0.9f)))
}

val Shadow = ColorFilter.tint(Color(0xFF5B5243), BlendMode.SrcIn)

/** Old paper: a pressed flower, faded and warm. */
val Pressed: ColorFilter = run {
    val m = ColorMatrix().apply { setToSaturation(0.45f) }
    val v = m.values.copyOf()
    v[0] *= 1.05f; v[6] *= 0.98f; v[12] *= 0.82f
    v[4] += 12f; v[9] += 6f
    ColorFilter.colorMatrix(ColorMatrix(v))
}

/**
 * A resident from its sheet, with its hat on; it breathes slowly unless the screen is still.
 * The picture is fitted into a [size] square, standing on the bottom edge.
 */
@Composable
fun Critter(
    species: String, pose: Int, size: Dp, modifier: Modifier = Modifier, hat: String = "",
    silhouette: Boolean = false, alpha: Float = 1f, breathe: Boolean = true, flip: Boolean = false,
) {
    val k = if (breathe && !Still.on) {
        val t = rememberInfiniteTransition(label = "breath")
        val v by t.animateFloat(1f, if (pose == 3) 1.035f else 1.02f, infiniteRepeatable(tween(if (pose == 3) 2800 else 1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "k")
        v
    } else 1f
    val ctx = LocalContext.current
    val name = Art.pet(species, pose)
    val bmp = remember(name) { Art.bitmap(ctx, name) }
    Box(modifier.size(size), contentAlignment = Alignment.BottomCenter) {
        Pic(
            name,
            Modifier.size(size).alpha(alpha).graphicsLayer { scaleY = k; scaleX = if (flip) -1f else 1f; transformOrigin = TransformOrigin(0.5f, 1f) },
            filter = if (silhouette) Shadow else null, align = Alignment.BottomCenter,
        )
        if (hat.isNotEmpty() && !silhouette && bmp != null) {
            // where the picture lands in the square (fit, bottom-centred), then the top of its head
            val r = bmp.width.toFloat() / bmp.height
            val pw = if (r >= 1f) size else size * r
            val ph = if (r >= 1f) size / r else size
            // measured: the hat's centre just above the eyes; otherwise on the top of the head
            val a = remember(name) { Art.hat(ctx, name) }
            val (fx, fy) = if (a != null) a[0] to a[1] else remember(name) { Art.top(ctx, name) }
            val hs = if (a != null) (pw * a[2]).coerceIn(size * 0.16f, size * 0.5f) else size * 0.36f
            val hx = (size - pw) / 2 + pw * (if (flip) 1 - fx else fx)
            val hy = size - ph + ph * fy
            // the hat is fitted into a square, so its centre is the square's centre
            val flat = hat in Art.WREATHS
            val hh = if (flat) hs * 0.5f else hs
            val cy = if (a != null) hy - hh / 2 else hy - hh * 0.72f
            Pic(hat, Modifier.align(Alignment.TopStart).offset(hx - hs / 2, cy - (size * (k - 1f))).size(hs, hh),
                scale = if (flat) ContentScale.FillBounds else ContentScale.Fit)
        }
    }
}
