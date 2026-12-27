package kz.sapar

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class PlannerTest {
    private val plan = Plan("KZ", "2027-05-02", "2027-05-04")
    @Test fun dates() {
        assertTrue(validDates("", ""))
        assertFalse(validDates("2027-01-01", ""))
        assertFalse(validDates(plan.end, plan.start))
        assertTrue(validDates(plan.start, plan.start))
    }
    @Test fun countdown() {
        assertEquals("Сапарға 1 күн қалды", timing(plan, LocalDate.parse("2027-05-01")))
        assertEquals("Сапардың 3-күні", timing(plan, LocalDate.parse(plan.end)))
        assertEquals("Сапар мерзімі өтті", timing(plan, LocalDate.parse("2027-05-05")))
    }
    @Test fun share() {
        assertEquals(0f, budgetShare(100,0),0f)
        assertEquals(.25f, budgetShare(25,100),0f)
        assertEquals(1f, budgetShare(500,100),0f)
    }
    @Test fun overdraft() {
        assertEquals("Артық шығын · 20 ₸", balance(100,120))
        assertEquals("Қалды · 80 ₸", balance(100,20))
        assertEquals("Бюджет белгіленбеген",balance(0,20))
    }
}
