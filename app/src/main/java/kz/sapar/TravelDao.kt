package kz.sapar

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelDao {
    // Flow кесте өзгерген сайын жаңа тізім береді.
    @Query("SELECT * FROM Country ORDER BY title")
    fun countries(): Flow<List<Country>>

    // Жаңа елді қосады, бұрынғысын коды бойынша жаңартады.
    @Upsert suspend fun cache(rows: List<Country>)

    // Сақталған елдердің кодтарын оқимыз.
    @Query("SELECT code FROM Trip ORDER BY code")
    fun saved(): Flow<List<String>>

    // Бір елді екі рет сақтауға жол бермейміз.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun save(trip: Trip)

    // Чек-лист сақталады. Елді қайта қосқанда белгілер жоғалмайды.
    @Delete suspend fun remove(trip: Trip)

    // Бір елдің тармақтарын қосылған ретімен оқимыз.
    @Query("SELECT * FROM Task WHERE code = :code ORDER BY id")
    fun tasks(code: String): Flow<List<Task>>

    // Талдау үшін барлық елдің тармақтарын бір сұраумен аламыз.
    @Query("SELECT * FROM Task ORDER BY id")
    fun allTasks(): Flow<List<Task>>

    // Бір немесе бірнеше тармақ қосамыз.
    @Insert suspend fun add(tasks: List<Task>)
    // ID арқылы атау мен белгіні жаңартамыз.
    @Update suspend fun update(task: Task)
    // Тек таңдалған тармақты жоямыз.
    @Delete suspend fun delete(task: Task)
}
