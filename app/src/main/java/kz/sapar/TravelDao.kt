package kz.sapar

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelDao {
    // Бетбелгі алынғанда да жоспар мен шығынды сақтаймыз.
    @Query("SELECT * FROM Plan ORDER BY start")
    fun plans(): Flow<List<Plan>>

    @Query("SELECT * FROM Expense ORDER BY id DESC")
    fun expenses(): Flow<List<Expense>>

    @Upsert suspend fun putPlan(plan: Plan)
    @Upsert suspend fun putExpense(expense: Expense)
    @Delete suspend fun removeExpense(expense: Expense)

    // Жоспар мен бетбелгі бір транзакцияда жазылады.
    @Transaction
    suspend fun schedule(plan: Plan) {
        save(Trip(plan.code))
        putPlan(plan)
    }

    @Transaction
    suspend fun spend(expense: Expense) {
        save(Trip(expense.code))
        putExpense(expense)
    }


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
