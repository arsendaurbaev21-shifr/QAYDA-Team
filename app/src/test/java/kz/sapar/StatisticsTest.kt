package kz.sapar

import org.junit.Assert.*
import org.junit.Test

class StatisticsTest {
    private val kz = Country("KZ", "Қазақстан", "", "", "", "", "Asia")
    private val italia = kz.copy(code = "IT", title = "Италия", region = "Europe")
    private val countries = listOf(kz, italia)

    // Бос тізім дайын сапар болып саналмайды.
    @Test fun emptyTrip() {
        val s = summarize(countries, listOf("KZ"), emptyList())
        assertEquals(0, s.ready)
        assertEquals(1, s.empty)
        assertEquals(0, percent(s.done, s.total))
    }

    // Сақтаудан алынған елдің тармақтары есепке кірмейді.
    @Test fun removedTrip() {
        val s = summarize(countries, listOf("IT"), listOf(Task("KZ","A"), Task("IT","B",true)))
        assertEquals(1, s.ready)
        assertEquals(0, s.remaining)
        assertEquals(mapOf("Europe" to 1), s.byRegion)
        assertEquals(100, percent(s.done, s.total))
    }

    // 1/1 және 1/3 қосылса, жалпы дайындық 2/4 болады.
    @Test fun weightedProgress() {
        val tasks = listOf(Task("KZ","A",true), Task("IT","B",true), Task("IT","C"), Task("IT","D"))
        val s = summarize(countries, listOf("IT","KZ"), tasks)
        assertEquals(50, percent(s.done, s.total))
        assertEquals(2, s.remaining)
        assertEquals("C", s.trips.last().next)
        assertEquals(2, s.byRegion.size)
    }

    @Test fun noSavedCountries() {
        val s = summarize(countries, emptyList(), listOf(Task("KZ","A",true)))
        assertTrue(s.trips.isEmpty())
        assertEquals(0, s.total)
    }

    @Test fun rounding() {
        assertEquals(33, percent(2,6))
        assertEquals(99, percent(999,1000))
    }
}
