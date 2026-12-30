import dev.chainline.Streak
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
}
