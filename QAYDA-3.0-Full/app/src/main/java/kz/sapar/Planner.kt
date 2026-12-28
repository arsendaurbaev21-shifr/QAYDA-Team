package kz.sapar

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.text.NumberFormat
import java.util.Locale

// Бір елге бір жоспар. Күндер ISO форматында сақталады.
@Entity
data class Plan(
    @PrimaryKey val code: String,
    val start: String = "", val end: String = "",
    val budget: Long = 0, val note: String = ""
)

// Ақша бүтін теңгемен сақталады.
@Entity
data class Expense(
    val code: String, val category: String, val amount: Long,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

// 1.1 нұсқасының үш кестесін өзгертпей екі жаңа кесте қосамыз.
val ADD_PLANNER = object : Migration(1, 2) {
    // Базаның ескі нұсқасын жаңартқанда жоспар мен шығын кестелерін қосамыз.
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS Plan (
            code TEXT NOT NULL PRIMARY KEY, start TEXT NOT NULL, end TEXT NOT NULL,
            budget INTEGER NOT NULL, note TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS Expense (
            code TEXT NOT NULL, category TEXT NOT NULL, amount INTEGER NOT NULL,
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)""")
    }
}

val categories = listOf("Ұшақ", "Қонақүй", "Тамақ", "Көлік", "Демалыс", "Басқа")

fun money(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.FRANCE).format(value) + " ₸"

// Екі күнді де таңдау керек. Күнсіз жоспарға да рұқсат бар.
fun validDates(start: String, end: String): Boolean {
    if (start.isBlank() && end.isBlank()) return true
    return runCatching { !LocalDate.parse(end).isBefore(LocalDate.parse(start)) }.getOrDefault(false)
}

fun timing(plan: Plan, today: LocalDate = LocalDate.now()): String {
    if (plan.start.isBlank()) return "Күні белгіленбеген"
    val start = LocalDate.parse(plan.start)
    val end = LocalDate.parse(plan.end)
    return when {
        today < start -> "Сапарға ${ChronoUnit.DAYS.between(today, start)} күн қалды"
        today > end -> "Сапар мерзімі өтті"
        else -> "Сапардың ${ChronoUnit.DAYS.between(start, today) + 1}-күні"
    }
}

// Бюджеті жоқ сапардың шығынын өзге елдің лимитінен шегермейміз.
fun balance(limit: Long, spent: Long) = when {
    limit == 0L -> "Бюджет белгіленбеген"
    spent > limit -> "Артық шығын · " + money(spent - limit)
    else -> "Қалды · " + money(limit - spent)
}

fun budgetShare(spent: Long, limit: Long): Float =
    // Бюджет белгіленбесе, жолақ бос болады. Қалған жағдайда жұмсалған үлесті есептейміз.
    if (limit <= 0) 0f else (spent.toFloat() / limit).coerceIn(0f, 1f)

