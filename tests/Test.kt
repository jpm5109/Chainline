import dev.chainline.selectionAfterRemoval
import dev.chainline.*
import java.time.ZonedDateTime
fun main() {
    val fresh = Streak()
    check(fresh.current(8) == 0)
    val first = fresh.complete(8)
    check(first.current(8) == 1)
    check(first.complete(8) == first)
    check(first.current(9) == 1)
    val next = first.complete(9)
    check(next.current(9) == 2)
    check(next.current(11) == 0)
    check(next.complete(11).current(11) == 1)
    println("7 streak checks passed")
    val thresholds = listOf(0, 1, 3, 7, 14, 30, 60, 100, 365)
    for ((index, day) in thresholds.withIndex()) {
        check(Rank.at(day).ordinal == index)
        if (day > 0) check(Rank.at(day - 1).next == Rank.at(day))
    }
    check(Rank.at(500).next == null)
    check(Rank.at(next.current(11)) == Rank.Rookie)
    println("Rank boundaries and reset passed")
    val start = ZonedDateTime.parse("2026-03-07T00:00:00-05:00[America/New_York]")
    val base = start.toLocalDate().toEpochDay() * 24
    var last = -1L
    val sent = mutableListOf<Int>()
    for (hour in 0..23) repeat(3) {
        val now = start.plusHours(hour.toLong())
        val slot = base + hour
        if (Schedule.due(now, slot, last, 5)) {
            sent.add(hour)
            last = slot
        }
    }
    check(sent == listOf(8, 14, 20))
    check(!Schedule.due(start.plusHours(8), base + 8, -1, 0))
    check(!Schedule.due(start.plusHours(15), base + 8, -1, 1))
    check(Schedule.due(start.plusHours(15), base + 14, -1, 1))
    val times = generateSequence(start, Schedule::next).drop(1).take(4).toList()
    check(times.map { it.hour } == listOf(8, 14, 20, 8))
    check(times.last().dayOfMonth == 8 && times.last().offset.totalSeconds == -14400)
    println("Reminder cap, completion, delay and daylight saving checks passed")
    val goals = listOf("Read", "Run", "Swim")
    check(selectionAfterRemoval(goals, "Run", "Read") == "Run")
    check(selectionAfterRemoval(goals, "Run", "Run") == "Read")
    check(selectionAfterRemoval(goals, null, "Read") == "Run")
    check(selectionAfterRemoval(listOf("Run"), "Run", "Run") == null)
    println("Goal removal selection checks passed")
    val password = "test only password".toCharArray()
    val original = """{"goal:Read":["19999"],"name":"Test"}""".toByteArray()
    val file = Backup.export(password, original)
    check(file.size > original.size && !String(file).contains("goal:Read"))
    check(Backup.restore(password, file).contentEquals(original))
    check(runCatching { Backup.restore("different phrase".toCharArray(), file) }.isFailure)
    file[file.lastIndex] = (file.last() + 1).toByte()
    check(runCatching { Backup.restore(password, file) }.isFailure)
    println("Backup recovery, wrong password and tamper rejection passed")
}
