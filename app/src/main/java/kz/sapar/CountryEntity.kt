package kz.sapar

import androidx.room.Entity
import androidx.room.PrimaryKey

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
