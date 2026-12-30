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
