package dev.chainline

data class Streak(val days: Set<Long> = emptySet()) {
    fun current(today: Long): Int {
        var end = if (today in days) today else today - 1
        val last = end
        while (end in days) end--
        return (last - end).toInt()
    }

    fun complete(today: Long) = Streak(days + today)
}

enum class Rank(val day: Int, val tint: Long) {
    Rookie(0, 0xffc6baff), Bronze(1, 0xffffb588), Silver(3, 0xffdae5fa),
    Gold(7, 0xffffd469), Platinum(14, 0xff80edda), Diamond(30, 0xff75d4ff),
    Master(60, 0xffda9aff), Champion(100, 0xffff91ae), Legend(365, 0xffffda80);

    val next get() = entries.getOrNull(ordinal + 1)
    companion object {
        fun at(days: Int) = entries.last { days >= it.day }
    }
}

class Schedule(val minutes: List<Int> = defaults) {
    companion object {
        val defaults = listOf(480, 840, 1200)
        fun valid(times: List<Int>) = times.size == 3 && times.all { it in 0..1439 } &&
            times.zipWithNext().all { (a, b) -> a < b }
    }

    init { require(valid(minutes)) }

    data class Reminder(val index: Int, val time: java.time.ZonedDateTime) {
        // Preserve v1.10 slot IDs across upgrades and edits, even if the clock time changes.
        val slot = time.toLocalDate().toEpochDay() * 24 + defaults[index] / 60
    }

    private fun at(day: java.time.LocalDate, zone: java.time.ZoneId, index: Int): Reminder {
        val local = day.atStartOfDay().plusMinutes(minutes[index].toLong())
        // Move times in a daylight-saving gap to the first valid instant.
        val transition = zone.rules.getTransition(local)
        val time = if (transition?.isGap == true) transition.dateTimeAfter else local
        return Reminder(index, time.atZone(zone))
    }

    // The deadline is a request. Android may still defer jobs under power restrictions.
    data class JobWindow(val target: Long, val now: Long) {
        val delay = (target - now).coerceAtLeast(1L)
        val deadline = delay + 5000L
    }

    fun upcoming(now: java.time.ZonedDateTime) = minutes.indices.map { index ->
        val date = now.toLocalDate()
        val today = at(date, now.zone, index)
        if (today.time.isAfter(now)) today else at(date.plusDays(1), now.zone, index)
    }.sortedBy { it.time }

    fun catchUp(now: java.time.ZonedDateTime, planned: Long): Reminder? {
        val current = minutes.indices.map { at(now.toLocalDate(), now.zone, it) }
            .lastOrNull { !it.time.isAfter(now) } ?: return null
        return current.takeIf { planned in 0..it.slot && now.isBefore(it.time.plusHours(4)) }
    }

    fun due(reminder: Reminder, last: Long, pending: Int) = pending > 0 && reminder.slot > last
}

fun selectionAfterRemoval(goals: List<String>, selected: String?, removed: String): String? {
    val remaining = goals - removed
    return selected?.takeIf { it in remaining } ?: remaining.firstOrNull()
}
