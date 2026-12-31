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
    val defaults = Schedule()
    val base = start.toLocalDate().toEpochDay() * 24
    val queued = defaults.upcoming(start)
    check(queued.map { it.time.hour } == listOf(8, 14, 20))
    check(queued.map { it.slot } == listOf(base + 8, base + 14, base + 20))
    check(defaults.catchUp(start.plusHours(14), base + 8) == queued[1])
    check(defaults.catchUp(start.plusHours(18), base + 14) == null)
    check(defaults.catchUp(start.plusHours(14), -1) == null)
    check(!defaults.due(queued[0], -1, 0))
    check(!defaults.due(queued[1], base + 14, 3))
    check(defaults.upcoming(start.plusHours(21)).first().time.offset.totalSeconds == -14400)
    check(!Schedule.valid(listOf(0, 0, 600)))
    check(!Schedule.valid(listOf(60, 120, 1440)))
    check(!Schedule.valid(listOf(60, 5, 180)))
    check(!Schedule.valid(listOf(-1, 2, 3)))
    check(!Schedule.valid(listOf(5, 10)))
    val custom = Schedule(listOf(0, 14*60+17, 1439))
    val local = ZonedDateTime.parse("2026-05-09T00:00:00+05:30[Asia/Kolkata]")
    val afternoon = local.plusMinutes(857)
    val plan = custom.upcoming(local.minusSeconds(1))
    check(plan[1].time == afternoon)
    check(custom.catchUp(afternoon.minusSeconds(1), plan[1].slot) == null)
    check(custom.catchUp(afternoon.plusMinutes(18), plan[1].slot) == plan[1])
    check(custom.upcoming(local.plusMinutes(1439)).first().time == local.plusDays(1))
    val changed = Schedule(listOf(541, 929, 1300))
    check(!changed.due(changed.upcoming(start)[0], queued[0].slot, 1))
    val spring = Schedule(listOf(150, 230, 900))
    check(spring.upcoming(start.plusDays(1)).first().time.toLocalTime().toString() == "03:00")
    val fall = ZonedDateTime.parse("2026-11-01T01:30:00-04:00[America/New_York]")
    val overlap = Schedule(listOf(90, 480, 1200))
    check(overlap.upcoming(fall).first().index == 1)
    for (schedule in listOf(defaults, custom, changed)) {
        var planned = schedule.upcoming(local.minusSeconds(1)).first().slot
        var last = -1L
        val sent = mutableListOf<Int>()
        for (minute in 0..1439) repeat(2) {
            val now = local.plusMinutes(minute.toLong())
            val due = schedule.catchUp(now, planned)
            if (due != null && schedule.due(due, last, 3)) {
                last = due.slot
                sent.add(minute)
            }
            planned = schedule.upcoming(now).first().slot
        }
        check(sent == schedule.minutes)
    }
    println("Custom schedules, daily cap, skipped alarms, edits, completion, DST and midnight passed")
    // Simulate a fresh process with only the persisted schedule and slot IDs.
    val saved = "0,857,1439"
    val persistedSlot = Schedule(saved.split(",").map(String::toInt))
        .upcoming(afternoon.minusMinutes(2)).first().slot
    val cold = Schedule(saved.split(",").map(String::toInt))
    val alarm = cold.catchUp(afternoon.plusSeconds(3), persistedSlot)!!
    check(alarm.time == afternoon && cold.due(alarm, -1L, 2))
    val job = cold.catchUp(afternoon.plusSeconds(5), persistedSlot)!!
    check(!cold.due(job, alarm.slot, 2))
    val window = Schedule.JobWindow(120000, 60000)
    check(window.delay == 60000L && window.deadline == 65000L)
    check(Schedule.JobWindow(1000, 1001).delay == 1L)
    println("Cold schedule reload, backup timing and duplicate suppression passed")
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
