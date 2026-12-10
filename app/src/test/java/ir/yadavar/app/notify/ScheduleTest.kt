package ir.yadavar.app.notify

import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val day = Cal.j2d(1399, 1, 31)
    private fun at(d: Int) = Cal.toLocalDate(d).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun next(repeat: Int, now: Long) = AlarmScheduler.nextOccurrence(Plan(jdn = day, title = "test", timeMinutes = 540, repeat = repeat), now)
    @Test fun once() { assertNull(next(0, at(day))); assertEquals(at(day), next(0, at(day)-1)) }
    @Test fun oldDaily() { assertEquals(at(day+2001), next(1, at(day+2000))) }
    @Test fun weekly() { assertEquals(at(day+14), next(2, at(day+8))) }
    @Test fun monthlyRestoresOriginalDay() { assertEquals(at(Cal.j2d(1400,1,31)), next(3, at(Cal.j2d(1399,12,30)))) }
}
