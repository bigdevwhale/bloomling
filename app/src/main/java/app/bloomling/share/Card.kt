package app.bloomling.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import app.bloomling.R
import app.bloomling.domain.Catalog
import app.bloomling.domain.Chronicle
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Mood
import app.bloomling.domain.World
import app.bloomling.domain.date
import app.bloomling.domain.monthName
import app.bloomling.domain.text
import app.bloomling.domain.tr
import app.bloomling.ui.Ui
import app.bloomling.ui.garden.WRAP_FRONT
import app.bloomling.ui.kit.Art
import app.bloomling.ui.kit.Btn
import app.bloomling.ui.kit.Ghost
import app.bloomling.ui.kit.Sheet
import java.io.File
import java.time.YearMonth

/** What a postcard shows. */
sealed class Post {
    data class Pet(val id: Long) : Post()
    data class Month(val year: Int, val month: Int) : Post()
    data class Year(val year: Int) : Post()
    /** The bouquet gathered on [day] (#11). */
    data class Week(val day: Long) : Post()
}

/** Postcards drawn to a bitmap, 1080 × 1350, cream paper with a thin rule. */
object Card {
    private const val W = 1080
    private const val H = 1350

    private fun font(ctx: Context, id: Int): Typeface = runCatching { ResourcesCompat.getFont(ctx, id) }.getOrNull() ?: Typeface.DEFAULT

    private fun base(ctx: Context): Pair<Bitmap, Canvas> {
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(0xFFF7F1E3.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = 0xFFD3C5A6.toInt() }
        c.drawRoundRect(RectF(36f, 36f, W - 36f, H - 36f), 28f, 28f, p)
        return b to c
    }

    private fun text(ctx: Context, c: Canvas, s: String, y: Float, size: Float, color: Int = 0xFF3B3328.toInt(), display: Boolean = true) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = font(ctx, if (display) R.font.kurale else R.font.sans_regular); textAlign = Paint.Align.CENTER }
        // wrap to the card's width
        val words = s.split(' ')
        var line = ""; var yy = y
        for (wd in words) {
            val t = if (line.isEmpty()) wd else "$line $wd"
            if (p.measureText(t) > W - 160) { c.drawText(line, W / 2f, yy, p); yy += size * 1.3f; line = wd } else line = t
        }
        if (line.isNotEmpty()) c.drawText(line, W / 2f, yy, p)
    }

    private fun pic(ctx: Context, c: Canvas, name: String, box: RectF) {
        val id = Art.id(ctx, name); if (id == 0) return
        val b = BitmapFactory.decodeResource(ctx.resources, id) ?: return
        val k = minOf(box.width() / b.width, box.height() / b.height)
        val w = b.width * k; val h = b.height * k
        c.drawBitmap(b, null, RectF(box.centerX() - w / 2, box.bottom - h, box.centerX() + w / 2, box.bottom), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    /** The bouquet as on its card: the wrap, the flowers fanned out of it, and the wrap's front panel over the stems. */
    private fun bouquet(ctx: Context, c: Canvas, w: World, day: Long, left: Float, top: Float, bw: Float) {
        val ms = Engine.bouquetOf(w, day)
        val n = ((day % 2 + 2) % 2).toInt()
        val bottom = top + bw / 1.4f
        val ww = bw * 0.5f; val wh = ww * 300f / 284f
        val wrap = RectF(left + (bw - ww) / 2, bottom - wh, left + (bw + ww) / 2, bottom)
        pic(ctx, c, "wrap_$n", wrap)
        for ((i, m) in ms.withIndex()) {
            val s = bw * if (m.note.isNotBlank()) 0.46f else 0.41f
            val y = bottom - wh * 0.42f - if (i % 2 == 0) 0f else bw * 0.03f
            val x = left + bw / 2
            c.save()
            c.rotate((i - (ms.size - 1) / 2f) * 13f, x, y + s * 0.15f)
            pic(ctx, c, Flowers.pic(m.mood, m.shade), RectF(x - s / 2, y - s, x + s / 2, y))
            c.restore()
        }
        val front = android.graphics.Path().apply {
            moveTo(wrap.left, wrap.bottom)
            for ((x, y) in WRAP_FRONT[n]) lineTo(wrap.left + x * wrap.width(), wrap.top + y * wrap.height())
            lineTo(wrap.right, wrap.bottom); close()
        }
        c.save(); c.clipPath(front); pic(ctx, c, "wrap_$n", wrap); c.restore()
    }

    private fun footer(ctx: Context, c: Canvas) = text(ctx, c, tr("Палисадник · StillCraft", "Bloomling · StillCraft"), H - 80f, 30f, 0xFFA0947D.toInt(), false)

    fun draw(ctx: Context, w: World, post: Post): Bitmap? {
        val (b, c) = base(ctx)
        when (post) {
            is Post.Pet -> {
                val p = w.pet(post.id) ?: return null
                val sp = Catalog.sp(p.species) ?: return null
                pic(ctx, c, Art.pet(p.species, 1), RectF(140f, 140f, W - 140f, 880f))
                text(ctx, c, p.name, 990f, 76f)
                text(ctx, c, sp.gift.text.title + " · " + Engine.levelName(Engine.level(p.trust)).lowercase(), 1060f, 36f, 0xFF5E7A4C.toInt(), false)
                text(ctx, c, sp.about, 1130f, 34f, 0xFF6B604E.toInt(), false)
            }
            is Post.Month -> {
                val ym = YearMonth.of(post.year, post.month)
                text(ctx, c, "${monthName(post.month)} ${post.year}", 150f, 72f)
                val first = ym.atDay(1); val lead = first.dayOfWeek.value - 1
                val cw = (W - 160f) / 7; val ch = cw * 1.05f
                for (i in 0 until ym.lengthOfMonth()) {
                    val cell = lead + i
                    val x = 80f + (cell % 7) * cw; val y = 210f + (cell / 7) * ch
                    val m = w.flower(first.plusDays(i.toLong()).toEpochDay())
                    if (m != null) pic(ctx, c, Flowers.pic(m.mood, m.shade), RectF(x + 6, y + 6, x + cw - 6, y + ch - 6))
                    else c.drawCircle(x + cw / 2, y + ch / 2, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD3C5A6.toInt() })
                }
                val days = (0 until ym.lengthOfMonth()).mapNotNull { w.flower(first.plusDays(it.toLong()).toEpochDay()) }
                val top = days.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
                if (top != null) text(ctx, c, tr("Больше всего: ", "Most of all: ") + top.title.lowercase(), 1160f, 40f, 0xFF6B604E.toInt(), false)
            }
            is Post.Week -> {
                val ms = Engine.bouquetOf(w, post.day)
                if (ms.isEmpty()) return null
                text(ctx, c, tr("Букет недели", "The week's bouquet"), 170f, 76f)
                val a = ms.first().day; val z = ms.last().day
                text(ctx, c, if (a == z) date(z) else date(a) + " – " + date(z), 240f, 38f, 0xFF6B604E.toInt(), false)
                bouquet(ctx, c, w, post.day, 90f, 330f, W - 180f)
                val top = ms.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
                if (top != null) text(ctx, c, tr("Больше всего: ", "Most of all: ") + top.title.lowercase(), 1120f, 40f, 0xFF6B604E.toInt(), false)
            }
            is Post.Year -> {
                val y = Chronicle.of(w, post.year)
                text(ctx, c, tr("Мой ${post.year}", "My ${post.year}"), 170f, 84f)
                text(ctx, c, tr("Дней с цветами: ${y.days}", "Days with flowers: ${y.days}"), 250f, 40f, 0xFF6B604E.toInt(), false)
                val total = y.moods.values.sum().coerceAtLeast(1)
                var x = 100f
                for (m in Mood.entries) {
                    val n = y.moods[m] ?: 0; if (n == 0) continue
                    val wd = (W - 200f) * n / total
                    c.drawRect(RectF(x, 300f, x + wd, 340f), Paint().apply { color = m.color.toInt() }); x += wd
                }
                y.flower?.let { (m, s) -> pic(ctx, c, Flowers.pic(m, s), RectF(340f, 380f, W - 340f, 800f)); text(ctx, c, tr("Цветок года: ", "Flower of the year: ") + Flowers.name(m, s), 870f, 44f) }
                text(ctx, c, tr("Новых гостей: ${y.met} · друзей: ${y.friends}", "New guests: ${y.met} · friends: ${y.friends}"), 960f, 38f, 0xFF6B604E.toInt(), false)
                y.bestMonth?.let { text(ctx, c, tr("Самый светлый месяц – ", "The brightest month – ") + monthName(it).lowercase(), 1030f, 38f, 0xFF6B604E.toInt(), false) }
            }
        }
        footer(ctx, c)
        return b
    }

    /** Puts the picture into the gallery, Pictures/Bloomling (Android 10 and later need no permission). */
    @androidx.annotation.RequiresApi(29)
    fun save(ctx: Context, b: Bitmap): Boolean = runCatching {
        val v = android.content.ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "bloomling_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Bloomling")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return false
        val ok = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.getOrDefault(false)
        if (ok) ctx.contentResolver.update(uri, android.content.ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        else ctx.contentResolver.delete(uri, null, null)
        ok
    }.getOrDefault(false)

    fun share(ctx: Context, b: Bitmap) {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "postcard.png")
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, tr("Отправить открытку", "Send the postcard")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun BoxScope.PostcardPreview(w: World) {
    val post = Ui.postcard
    val ctx = LocalContext.current
    Sheet(post != null, { Ui.postcard = null }) {
        if (post == null) return@Sheet
        val bmp = remember(post) { Card.draw(ctx, w, post) }
        if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 480.dp), contentScale = ContentScale.Fit)
        Spacer(Modifier.height(12.dp))
        Btn(tr("Поделиться", "Share"), Modifier.fillMaxWidth(), enabled = bmp != null) { bmp?.let { Card.share(ctx, it) }; Ui.postcard = null }
        if (bmp != null && android.os.Build.VERSION.SDK_INT >= 29) {
            Spacer(Modifier.height(8.dp))
            Ghost(tr("Сохранить в галерею", "Save to the gallery"), Modifier.fillMaxWidth()) {
                Ui.toast = if (Card.save(ctx, bmp)) tr("Открытка в галерее.", "The postcard is in the gallery.") else tr("Не получилось сохранить.", "Couldn't save it.")
                Ui.postcard = null
            }
        }
    }
}
