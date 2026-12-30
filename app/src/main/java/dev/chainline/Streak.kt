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

object Schedule {
    val hours = listOf(8, 14, 20)

    fun next(now: java.time.ZonedDateTime): java.time.ZonedDateTime {
        val date = now.toLocalDate()
        return hours.map { date.atTime(it, 0).atZone(now.zone) }.firstOrNull { it > now }
            ?: date.plusDays(1).atTime(hours.first(), 0).atZone(now.zone)
    }

    fun due(now: java.time.ZonedDateTime, slot: Long, last: Long, pending: Int): Boolean {
        val hour = hours.lastOrNull { it <= now.hour } ?: return false
        val current = now.toLocalDate().toEpochDay() * 24 + hour
        return pending > 0 && current == slot && slot > last && now.hour < hour + 4
    }
}

fun selectionAfterRemoval(goals: List<String>, selected: String?, removed: String): String? {
    val remaining = goals - removed
    return selected?.takeIf { it in remaining } ?: remaining.firstOrNull()
}
