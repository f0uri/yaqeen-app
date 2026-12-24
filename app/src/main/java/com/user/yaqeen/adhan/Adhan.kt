package com.user.yaqeen.adhan

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.user.yaqeen.MainActivity
import com.user.yaqeen.R
import com.user.yaqeen.data.Prefs
import com.user.yaqeen.prayer.PrayerCalc
import java.time.LocalDateTime
import java.time.ZoneId

/** Adhan foundation (phase 1): exact alarm for the next prayer + notification.
 *  Phase 2 adds full adhan audio playback via a foreground service. */
object AdhanScheduler {
    private const val REQUEST_CODE = 7001
    const val CHANNEL_ID = "adhan"

    fun scheduleNext(context: Context) {
        if (!Prefs.adhanEnabled(context)) { cancel(context); return }
        val zone = ZoneId.of("Africa/Casablanca")
        val (name, at) = PrayerCalc.next(
            LocalDateTime.now(), Prefs.latitude(context), Prefs.longitude(context),
            zone, Prefs.method(context), Prefs.hanafiAsr(context)
        )
        val triggerMs = at.atZone(zone).toInstant().toEpochMilli()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, name)
        val canExact = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
        if (canExact) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
        }
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context, ""))
    }

    private fun pendingIntent(context: Context, prayerName: String): PendingIntent {
        val intent = Intent(context, AdhanReceiver::class.java)
            .putExtra("prayer", prayerName)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "الأذان", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "تنبيهات مواقيت الصلاة" }
            )
        }
    }
}

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer") ?: "الصلاة"
        AdhanScheduler.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, AdhanScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("حان وقت صلاة $prayer")
            .setContentText("يقين")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(7002, notification)
        AdhanScheduler.scheduleNext(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AdhanScheduler.scheduleNext(context)
    }
}
