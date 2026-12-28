package kz.sapar

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
// Ел коды қайталанбайды. Қазақстанның коды — KZ.
data class Country(
    @PrimaryKey val code: String,
    val title: String, val aliases: String, val capital: String,
    val currency: String, val languages: String, val region: String
)
@Entity
// Сақталған елдің кодын ғана жазамыз.
data class Trip(@PrimaryKey val code: String)

@Entity
// Тармақтың ел коды, атауы және дайындық белгісі бар.
data class Task(
    val code: String, val label: String, val done: Boolean = false,
    // Жаңа тармаққа Room өзі нөмір береді.
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

// DAO арқылы кестелерді оқимыз және өзгертеміз.
@Dao
// DAO — Kotlin функциялары арқылы Room кестелерін оқып, өзгертетін интерфейс.
interface TravelDao {
    // Бетбелгі алынғанда да жоспар мен шығынды сақтаймыз.
    @Query("SELECT * FROM Plan ORDER BY start")
    fun plans(): Flow<List<Plan>>

    @Query("SELECT * FROM Expense ORDER BY id DESC")
    fun expenses(): Flow<List<Expense>>

    // Upsert кілті бар жолды жаңартады, ал жаңа кілт болса, жол қосады.
    @Upsert suspend fun putPlan(plan: Plan)
    @Upsert suspend fun putExpense(expense: Expense)
    @Delete suspend fun removeExpense(expense: Expense)

    // Жоспар мен бетбелгі бір транзакцияда жазылады.
    @Transaction
    suspend fun schedule(plan: Plan) {
        save(Trip(plan.code))
        putPlan(plan)
    }

    // Транзакцияда сапар мен шығын бірге жазылады. Қате шықса, екеуі де сақталмайды.
    @Transaction
    suspend fun spend(expense: Expense) {
        save(Trip(expense.code))
        putExpense(expense)
    }

    // Flow кесте өзгерген сайын жаңа тізім береді.
    @Query("SELECT * FROM Country")
    fun countries(): Flow<List<Country>>

    // Жаңа елді қосады, бұрынғысын коды бойынша жаңартады.
    @Upsert suspend fun cache(rows: List<Country>)

    // Сақталған елдердің кодтарын оқимыз.
    @Query("SELECT code FROM Trip")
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

// Бес кестені бір базаға біріктіреміз.
@Database(entities = [Country::class, Trip::class, Task::class, Plan::class, Expense::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    // ViewModel осы әдіспен дерекқорға сұраныс жіберетін DAO алады.
    abstract fun dao(): TravelDao
}
