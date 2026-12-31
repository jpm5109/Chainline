package dev.chainline

import android.app.*
import android.content.*
import android.app.job.JobScheduler
import java.time.ZonedDateTime

class Reminders : BroadcastReceiver() {
    companion object {
        private const val CHANNEL = "daily"
        private const val ID = 42

        fun times(prefs: Vault): List<Int> {
            val saved = prefs.text("reminderTimes").split(",").mapNotNull { it.toIntOrNull() }
            return saved.takeIf { Schedule.valid(it) } ?: Schedule.defaults
        }

        fun format(context: Context, minute: Int): String =
            android.text.format.DateFormat.getTimeFormat(context).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date(minute * 60000L))

        fun save(context: Context, times: List<Int>) {
            require(Schedule.valid(times))
            val prefs = Vault.get(context)
            if (times == Reminders.times(prefs)) return
            // Commit the next slot together with the settings so a cold start can recover it.
            val next = Schedule(times).upcoming(ZonedDateTime.now()).first()
            prefs.edit().putString("reminderTimes", times.joinToString(","))
                .putLong("planned", next.slot).apply()
            // Drop backup jobs for the previous clock times before queuing replacements.
            val jobs = context.getSystemService(JobScheduler::class.java)
            repeat(6) { jobs.cancel(it) }
            schedule(context)
        }

        private fun enabled(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            return manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        }

        fun schedule(context: Context, upgrading: Boolean = false) {
            val prefs = Vault.get(context)
            val alarms = context.getSystemService(AlarmManager::class.java)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, "Daily check-ins", NotificationManager.IMPORTANCE_HIGH))
            fun alarm(code: Int) = PendingIntent.getBroadcast(context, code,
                Intent(context, Reminders::class.java).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            if (prefs.keys.none { it.startsWith("goal:") }) {
                val jobs = context.getSystemService(JobScheduler::class.java)
                repeat(6) {
                    alarms.cancel(alarm(it))
                    jobs.cancel(it)
                }
                if (prefs.contains("planned")) prefs.edit().remove("planned").apply()
                return
            }
            val now = ZonedDateTime.now()
            val planned = prefs.getLong("planned", if (upgrading) 0L else -1L)
            val schedule = Schedule(times(prefs))
            val due = schedule.catchUp(now, planned)
            // Post first. A cold receiver must not wait for six scheduler calls.
            val retry = due != null && (!enabled(context) || !deliver(context, prefs, schedule, due))
            val upcoming = schedule.upcoming(now)
            val target = if (retry && due != null) due.slot else upcoming.first().slot
            if (target != planned) prefs.edit().putLong("planned", target).apply()
            for (next in upcoming) {
                val code = next.index * 2
                val time = next.time.toInstant().toEpochMilli()
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, alarm(code))
                // Alternate job IDs so today's callback never replaces itself.
                val parity = (next.time.toLocalDate().toEpochDay() and 1L).toInt()
                ReminderJob.queue(context, code + parity, time)
            }
        }

        fun clear(context: Context) {
            context.getSystemService(NotificationManager::class.java).cancel(ID)
        }

        private fun deliver(context: Context, prefs: Vault, schedule: Schedule, reminder: Schedule.Reminder): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            val today = reminder.time.toLocalDate().toEpochDay()
            val pending = prefs.keys.filter {
                it.startsWith("goal:") && today.toString() !in prefs.days(it)
            }.sorted()
            if (!schedule.due(reminder, prefs.getLong("lastSlot", -1), pending.size)) return true
            val goal = pending.first().drop(5)
            val title = when (reminder.time.hour) {
                in 5..11 -> "A fresh day for your streak"
                in 12..17 -> "Time for a quick check-in?"
                else -> "Keep your streak alive tonight"
            }
            val body = if (pending.size == 1) "Finished $goal? Check in for today."
                else "${pending.size} goals left today. Start with $goal."
            val open = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("pendingGoal", goal)
            val notification = Notification.Builder(context, CHANNEL)
                .setSmallIcon(context.resources.getIdentifier("flame", "drawable", context.packageName))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentTitle(title).setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setTimeoutAfter(4 * 60 * 60 * 1000L)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, 0, open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .build()
            return try {
                manager.notify(ID, notification)
                prefs.edit().putLong("lastSlot", reminder.slot).apply()
                true
            } catch (_: SecurityException) {
                // Notification access was revoked during delivery. Keep this slot eligible.
                false
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        schedule(context, intent.action == Intent.ACTION_MY_PACKAGE_REPLACED)
    }
}
