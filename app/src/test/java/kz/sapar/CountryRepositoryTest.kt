package kz.sapar

import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

// Room ашпай, DAO-ның ел бойынша сұрауын жадта қайталаймыз.
private class FakeTravelDao {
    val rows = MutableStateFlow<List<Task>>(emptyList())
    fun tasks(code: String) = rows.map { all -> all.filter { it.code == code } }
}

class CountryRepositoryTest {
    private val dao = FakeTravelDao()
    private val repo = ChecklistRepository(dao::tasks)
    private val passport = Task("KZ", "Паспорт", true, 1)
    private val ticket = Task("KZ", "Билет", false, 2)

    @Test fun emptyList() = runBlocking {
        assertTrue(repo.tasks("KZ").first().isEmpty())
    }

    @Test fun normalizesCountryCode() = runBlocking {
        dao.rows.value = listOf(ticket)
        assertEquals(listOf(ticket), repo.tasks(" kz ").first())
    }

    @Test fun countriesAreSeparate() = runBlocking {
        dao.rows.value = listOf(passport, ticket.copy(code = "TR"))
        assertEquals(listOf(passport), repo.tasks("KZ").first())
    }

    @Test fun pendingFilterHidesCompleted() {
        assertEquals(listOf(ticket), repo.visible(listOf(passport, ticket), true))
    }

    @Test fun disablingFilterPreservesOrder() {
        val rows = listOf(passport, ticket)
        assertEquals(rows, repo.visible(rows, false))
    }

    @Test fun completionUpdatesProgress() = runBlocking {
        val flow = repo.tasks("KZ")
        dao.rows.value = listOf(passport, ticket)
        assertEquals(0.5f, progress(flow.first()), 0.001f)
        dao.rows.value = listOf(passport, ticket.copy(done = true))
        assertEquals(1f, progress(flow.first()), 0.001f)
    }
}
