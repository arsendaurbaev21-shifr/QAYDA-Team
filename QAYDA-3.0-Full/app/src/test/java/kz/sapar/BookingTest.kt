package kz.sapar

import org.junit.Assert.*
import org.junit.Test

class BookingTest {
    private val order = Booking(Offer("Қонақүй", "Aspan Stay", "3 түн", "55 500 ₸"), "demo", 900000L, false)

    @Test fun timer() {
        assertEquals("15:00", countdown(order.remaining(0)))
        assertEquals("00:01", countdown(order.remaining(899999)))
        assertEquals("00:00", countdown(order.remaining(900001)))
    }

    @Test fun deadline() {
        assertNotNull(order.pay(899999))
        assertNull(order.pay(900000))
        assertNull(order.pay(900001))
    }

    @Test fun singlePayment() {
        val paid = order.pay(1000)!!
        assertTrue(paid.paid)
        assertEquals(order.offer, paid.offer)
        assertNull(paid.pay(2000))
    }

    @Test fun savedDeadline() {
        val gson = com.google.gson.Gson()
        val restored = gson.fromJson(gson.toJson(order), Booking::class.java)
        assertEquals(order, restored)
        assertEquals("05:00", countdown(restored.remaining(600000)))
    }
}
