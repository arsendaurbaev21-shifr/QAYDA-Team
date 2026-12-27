package kz.sapar

import kotlinx.coroutines.flow.Flow

// Экранға DAO-ның бір ғана әдісі қажет. Тестте оның орнына жадтағы тізімді береміз.
class CountryRepository(private val readTasks: (String) -> Flow<List<Task>>) {
    fun tasks(code: String) = readTasks(code.trim().uppercase())

    fun visible(rows: List<Task>, onlyPending: Boolean): List<Task> =
        if (onlyPending) rows.filterNot { it.done } else rows
}
