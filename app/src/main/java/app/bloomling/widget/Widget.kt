package app.bloomling.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import app.bloomling.MainActivity
import app.bloomling.R
import app.bloomling.domain.Engine
import app.bloomling.domain.Mood
import app.bloomling.domain.Pose
import app.bloomling.domain.tr
import app.bloomling.store
import app.bloomling.ui.kit.Art
import java.time.LocalDate
import java.time.LocalTime

/** The companion on the home screen and eight flowers: a tap on one opens the mark with that mood. */
class Widget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) mgr.updateAppWidget(id, views(ctx))
    }

    companion object {
        private val BUTTONS = listOf(R.id.w_joy to Mood.JOY, R.id.w_calm to Mood.CALM, R.id.w_love to Mood.LOVE, R.id.w_spark to Mood.SPARK,
            R.id.w_sad to Mood.SAD, R.id.w_anxious to Mood.ANXIOUS, R.id.w_angry to Mood.ANGRY, R.id.w_apathy to Mood.APATHY)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = runCatching { mgr.getAppWidgetIds(ComponentName(ctx, Widget::class.java)) }.getOrNull() ?: return
            if (ids.isEmpty()) return
            val v = views(ctx)
            for (id in ids) mgr.updateAppWidget(id, v)
        }

        private fun open(ctx: Context, code: Int, what: String) = PendingIntent.getActivity(ctx, code,
            Intent(ctx, MainActivity::class.java).putExtra("open", what).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun views(ctx: Context): RemoteViews {
            val w = ctx.store.now()
            val today = LocalDate.now().toEpochDay()
            val v = RemoteViews(ctx.packageName, R.layout.widget)
            val buddy = w.buddy
            if (buddy != null) {
                val pose = if (w.marksOn(today).isNotEmpty()) Pose.HAPPY else Pose.SIT
                val id = Art.id(ctx, Art.pet(buddy.species, pose))
                if (id != 0) v.setImageViewBitmap(R.id.w_pet, BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inSampleSize = 2 }))
            }
            val marked = w.flower(today)
            v.setTextViewText(R.id.w_text, when {
                marked != null -> tr("Сегодня: ", "Today: ") + marked.mood.title.lowercase()
                // over the flowers of the moods the companion asks about the mood, by the hour (#16)
                else -> Engine.greet(LocalTime.now().hour)
            })
            v.setOnClickPendingIntent(R.id.w_pet, open(ctx, 10, "mark"))
            for ((i, p) in BUTTONS.withIndex()) v.setOnClickPendingIntent(p.first, open(ctx, 11 + i, "mood:${p.second.name}"))
            return v
        }
    }
}
