package kz.sapar

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class TravelToolsTest {
    private val day = LocalDate.of(2027,3,12)
    @Test fun rates() { assertEquals(5000.0, convert(10.0,0.002,1.0),0.001) }
    @Test(expected = IllegalArgumentException::class)
    fun brokenRate() { convert(100.0,0.0,1.0) }
    @Test fun noEmptyHotelStay() { assertFalse(searchDates("2027-03-12","2027-03-12",day,false,false)) }
    @Test fun singleFlight() { assertTrue(searchDates("2027-03-13","",day,true,true)) }
    @Test fun noPastFlight() { assertFalse(searchDates("2027-03-11","",day,true,true)) }
    @Test fun previousDay() { assertEquals(day.atTime(9,0),alarmTime("2027-03-13",day.atTime(8,0))) }
    @Test fun sameDay() { assertEquals(day.plusDays(1).atTime(9,0),alarmTime("2027-03-13",day.atTime(12,0))) }
    @Test fun noLateAlarm() { assertNull(alarmTime("2027-03-12",day.atTime(14,0))) }
}
