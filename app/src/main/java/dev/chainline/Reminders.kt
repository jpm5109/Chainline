package dev.chainline

import android.app.*
import android.content.*
import java.time.ZonedDateTime

class Reminders : BroadcastReceiver() {
    companion object {
        private const val CHANNEL = "daily"
        private const val ID = 42

        fun schedule(context: Context) {
            val prefs = context.getSharedPreferences("goals", Context.MODE_PRIVATE)
            if (prefs.all.keys.none { it.startsWith("goal:") }) {
                val alarm = PendingIntent.getBroadcast(context, 0, Intent(context, Reminders::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
                if (alarm != null) context.getSystemService(AlarmManager::class.java).cancel(alarm)
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, "Daily check-ins", NotificationManager.IMPORTANCE_DEFAULT))
            val next = Schedule.next(ZonedDateTime.now())
            val intent = Intent(context, Reminders::class.java)
                .putExtra("slot", next.toLocalDate().toEpochDay() * 24 + next.hour)
            val alarm = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), alarm)
        }

        fun clear(context: Context) {
            context.getSystemService(NotificationManager::class.java).cancel(ID)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getLongExtra("slot", -1)
        schedule(context)
        if (slot < 0) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        val now = ZonedDateTime.now()
        val today = now.toLocalDate().toEpochDay()
        val prefs = context.getSharedPreferences("goals", Context.MODE_PRIVATE)
        val pending = prefs.all.keys.filter {
            it.startsWith("goal:") && today.toString() !in prefs.getStringSet(it, emptySet())!!
        }.sorted()
        if (!Schedule.due(now, slot, prefs.getLong("lastSlot", -1), pending.size)) return
        val goal = pending.first().drop(5)
        val title = when (slot % 24) {
            8L -> "A fresh day for your streak"
            14L -> "Time for a quick check-in?"
            else -> "Keep your streak alive tonight"
        }
        val body = if (pending.size == 1) "Finished $goal? Check in for today."
            else "${pending.size} goals left today. Start with $goal."
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("pendingGoal", goal)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(context.resources.getIdentifier("flame", "drawable", context.packageName))
            .setContentTitle(title).setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setTimeoutAfter(4 * 60 * 60 * 1000L)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .build()
        if (prefs.edit().putLong("lastSlot", slot).commit()) manager.notify(ID, notification)
    }
}
