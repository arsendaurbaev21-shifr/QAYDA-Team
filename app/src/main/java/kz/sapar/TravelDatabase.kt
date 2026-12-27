package kz.sapar

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Country::class, Trip::class, Task::class, Plan::class, Expense::class],
    version = 2,
    exportSchema = false
)
abstract class TravelDatabase : RoomDatabase() {
    abstract fun dao(): TravelDao

    companion object {
        @Volatile private var instance: TravelDatabase? = null

        // Activity жабылса да, база қолданба жұмыс істегенше ашық қалады.
        fun getInstance(context: Context): TravelDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TravelDatabase::class.java,
                    if (context.getDatabasePath("qayda-travel.db").exists()) "qayda-travel.db" else "sapar.db"
                ).addMigrations(ADD_PLANNER).build().also { instance = it }
            }
    }
}
