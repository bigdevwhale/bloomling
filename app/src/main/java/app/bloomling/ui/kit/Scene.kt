package app.bloomling.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A full-screen picture cropped to fill the screen, with things placed on it in the picture's own
 * coordinates (0..1), so they stay on the nest or the meadow whatever the phone's shape.
 */
class SceneScope(private val sw: Dp, private val sh: Dp, private val iw: Dp, private val ih: Dp) {
    private val dx = (sw - iw) / 2
    private val dy = (sh - ih) / 2
    fun x(fx: Float): Dp = dx + iw * fx
    fun y(fy: Float): Dp = dy + ih * fy
    /** A size relative to the picture's width. */
    fun w(f: Float): Dp = iw * f
    /** The picture's height at which something stands on the screen at [d] from the top, but never below [fy] (0..1). */
    fun upTo(fy: Float, d: Dp?): Float = if (d == null) fy else minOf(fy, (d - dy) / ih)
    val screenW get() = sw
    val screenH get() = sh

    /** Places [content] of [size] so its bottom centre sits at (fx, fy) of the picture. */
    @Composable
    fun At(fx: Float, fy: Float, size: Dp, content: @Composable () -> Unit) {
        Box(Modifier.offset(x(fx) - size / 2, y(fy) - size)) { content() }
    }

    /** Places [content] centred at (fx, fy). */
    @Composable
    fun Centre(fx: Float, fy: Float, size: Dp, content: @Composable () -> Unit) {
        Box(Modifier.offset(x(fx) - size / 2, y(fy) - size / 2)) { content() }
    }
}

@Composable
fun Scene(picture: String, aspect: Float = 941f / 1672f, modifier: Modifier = Modifier, alpha: Float = 1f, content: @Composable SceneScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val sw = maxWidth; val sh = maxHeight
        // ContentScale.Crop: scale so the picture covers the screen
        val k = max(sw.value / aspect, sh.value)
        val ih = k.dp
        val iw = (k * aspect).dp
        Pic(picture, Modifier.fillMaxSize(), scale = ContentScale.Crop, alpha = alpha)
        SceneScope(sw, sh, iw, ih).content()
    }
}
