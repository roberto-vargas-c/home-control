package app.homecontrol.automation

import app.homecontrol.data.Automation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class SchedulerTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, berlin)
    private fun rule(h: Int, m: Int, days: Set<Int>) = Automation(name = "t", hour = h, minute = m, days = days, deviceIds = listOf("x"))

    @Test fun laterTodayRunsToday() {
        // Monday 2026-12-28 06:00 -> 07:00 the same day
        assertEquals(at(2026, 12, 28, 7, 0), Scheduler.nextRun(rule(7, 0, setOf(1, 2, 3, 4, 5)), at(2026, 12, 28, 6, 0)))
    }

    @Test fun exactlyNowMovesToNextDay() {
        assertEquals(at(2026, 12, 29, 7, 0), Scheduler.nextRun(rule(7, 0, emptySet()), at(2026, 12, 28, 7, 0)))
    }

    @Test fun weekdaysSkipTheWeekend() {
        // Friday 2027-01-01 08:00 -> Monday 2027-01-04 07:00
        assertEquals(at(2027, 1, 4, 7, 0), Scheduler.nextRun(rule(7, 0, setOf(1, 2, 3, 4, 5)), at(2027, 1, 1, 8, 0)))
    }

    @Test fun sameWeekdayOnlyComesBackInAWeek() {
        // Monday 08:00, rule on Mondays at 07:00 -> next Monday
        assertEquals(at(2027, 1, 4, 7, 0), Scheduler.nextRun(rule(7, 0, setOf(1)), at(2026, 12, 28, 8, 0)))
    }

    @Test fun springForwardGapStillRuns() {
        // 2027-03-28 02:30 doesn't exist in Berlin; it runs at 03:30 instead of being skipped.
        val next = Scheduler.nextRun(rule(2, 30, emptySet()), at(2027, 3, 28, 1, 0))!!
        assertEquals(28, next.dayOfMonth)
        assertEquals(3, next.hour)
    }
}
