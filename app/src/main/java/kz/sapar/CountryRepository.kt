package kz.sapar

import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class RefreshResult { UPDATED, EMPTY_RESPONSE, TIMEOUT, NETWORK_ERROR }

open class ChecklistRepository(private val readTasks: (String) -> Flow<List<Task>>) {
    fun tasks(code: String): Flow<List<Task>> = readTasks(code.trim().uppercase())

    fun visible(rows: List<Task>, onlyPending: Boolean): List<Task> =
        if (onlyPending) rows.filterNot { it.done } else rows

}

class CountryRepository(private val dao: TravelDao) : ChecklistRepository(dao::tasks) {
    private val lock = Mutex()

    // Экран желіні күтпей Room деректерін бақылайды.
    val countries = dao.countries()
    val saved = dao.saved()

    // Алғашқы іске қосуда APK каталогын тек бос базаға жазамыз.
    suspend fun seedIfEmpty(loadLocal: suspend () -> List<Country>) = lock.withLock {
        if (countries.first().isEmpty()) {
            val rows = loadLocal()
            if (rows.isNotEmpty()) dao.cache(rows)
        }
    }

    // Желілік модуль DTO-ларды Country тізіміне түрлендіріп береді.
    suspend fun refresh(fetch: suspend () -> List<Country>): RefreshResult = lock.withLock {
        val rows = try {
            fetch()
        } catch (e: SocketTimeoutException) {
            return@withLock RefreshResult.TIMEOUT
        } catch (e: IOException) {
            return@withLock RefreshResult.NETWORK_ERROR
        }

        // Қате немесе бос жауап бұрынғы кэшті өзгертпейді.
        if (rows.isEmpty()) return@withLock RefreshResult.EMPTY_RESPONSE
        dao.cache(rows)
        RefreshResult.UPDATED
    }
}
