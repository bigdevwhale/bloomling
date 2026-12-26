package app.bloomling.work

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.bloomling.MainActivity
import app.bloomling.R
import app.bloomling.domain.Engine
import app.bloomling.domain.World
import app.bloomling.domain.tr
import app.bloomling.store
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One quiet note a day at the chosen time, unless the day already has a mark. Inexact on purpose. */
class Remind : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val w = ctx.store.now()
        val today = LocalDate.now().toEpochDay()
        if (w.settings.remind && w.settings.onboarded && w.settings.restFrom == 0L && w.marksOn(today).isEmpty()) post(ctx, w)
        schedule(ctx, w)
    }

    companion object {
        private const val CHANNEL = "daily"
        private const val ID = 7

        fun schedule(ctx: Context, w: World) {
            val am = ctx.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, Remind::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.cancel(pi)
            if (!w.settings.remind) return
            var at = LocalDate.now().atStartOfDay().plusMinutes(w.settings.remindAt.toLong())
            if (!at.isAfter(LocalDateTime.now().plusMinutes(1))) at = at.plusDays(1)
            am.setWindow(AlarmManager.RTC_WAKEUP, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), 10 * 60_000L, pi)
        }

        private fun post(ctx: Context, w: World) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Цветок дня", "Flower of the day"), NotificationManager.IMPORTANCE_DEFAULT))
            val who = w.buddy?.name
            val ask = Engine.greet(LocalDateTime.now().hour)
            val text = if (who != null) tr("$who ждёт у калитки. ", "$who is waiting at the gate. ") + ask else ask
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).putExtra("open", "mark").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(ID, NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_mono)
                .setContentTitle(tr("Палисадник", "Bloomling"))
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build())
        }
    }
}

/** Alarms don't survive a reboot or an update; set the note again. */
class Boot : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Remind.schedule(ctx, ctx.store.now())
}
