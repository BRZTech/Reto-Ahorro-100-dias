package com.reto100.ahorroclp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Calendar
import kotlin.random.Random

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("enabled", true)

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (enabled) {
                scheduleNextRandom(context, forTomorrow = false)
            }
            return
        }

        if (enabled) {
            showNotification(
                context,
                "💰 Reto 100 Casillas · Hora de ahorrar",
                "Abre tu app y marca hoy una casilla disponible."
            )
            scheduleNextRandom(context, forTomorrow = true)
        }
    }

    companion object {
        const val PREFS_NAME = "reto100_native_prefs"
        const val CHANNEL_ID = "reto100_daily_channel"
        private const val REQUEST_CODE = 1001

        fun showNotification(context: Context, title: String, body: String) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorio Diario de Ahorro",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Aviso diario a hora aleatoria para tu reto de ahorro"
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .build()

            manager.notify(2026, notification)
        }

        fun scheduleExactForTodayOrTomorrow(
            context: Context,
            enabled: Boolean,
            startHHMM: String,
            endHHMM: String,
            todayHHMM: String
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean("enabled", enabled)
                .putString("start", startHHMM)
                .putString("end", endHHMM)
                .putString("todayTime", todayHHMM)
                .apply()

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = buildAlarmPendingIntent(context)

            if (!enabled) {
                alarmManager.cancel(pending)
                return
            }

            val parts = todayHHMM.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 14
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (cal.timeInMillis <= System.currentTimeMillis()) {
                scheduleNextRandom(context, forTomorrow = true)
            } else {
                setAlarmCompat(alarmManager, cal.timeInMillis, pending)
            }
        }

        fun scheduleNextRandom(context: Context, forTomorrow: Boolean) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val startStr = prefs.getString("start", "08:00") ?: "08:00"
            val endStr = prefs.getString("end", "21:00") ?: "21:00"

            val startMin = toMinutes(startStr)
            var endMin = toMinutes(endStr)
            if (endMin <= startMin) endMin = startMin + 60

            val randomMin = Random.nextInt(startMin, endMin + 1)
            val cal = Calendar.getInstance().apply {
                if (forTomorrow) add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, randomMin / 60)
                set(Calendar.MINUTE, randomMin % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            setAlarmCompat(alarmManager, cal.timeInMillis, buildAlarmPendingIntent(context))
        }

        private fun setAlarmCompat(alarmManager: AlarmManager, triggerAtMillis: Long, pending: PendingIntent) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }

        private fun buildAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, ReminderReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun toMinutes(hhmm: String): Int {
            val p = hhmm.split(":")
            val h = p.getOrNull(0)?.toIntOrNull() ?: 8
            val m = p.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }
    }
}
