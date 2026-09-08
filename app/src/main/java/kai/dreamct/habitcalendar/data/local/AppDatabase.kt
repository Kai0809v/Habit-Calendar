package kai.dreamct.habitcalendar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kai.dreamct.habitcalendar.data.local.dao.HabitDao
import kai.dreamct.habitcalendar.data.local.dao.RecordDao
import kai.dreamct.habitcalendar.data.local.entity.HabitEntity
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity

@Database(entities = [RecordEntity::class, HabitEntity::class], version = 3, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recordDao(): RecordDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "habit_calendar_db"
                )
                    .addMigrations(
                        object : androidx.room.migration.Migration(1, 2) {
                            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                                database.execSQL("ALTER TABLE records ADD COLUMN durationMinutes INTEGER")
                            }
                        },
                        object : androidx.room.migration.Migration(2, 3) {
                            override fun migrate(database: androidx.sqlite.db.SupportSQLiteDatabase) {
                                database.execSQL("""
                                    CREATE TABLE IF NOT EXISTS habits (
                                        id TEXT NOT NULL PRIMARY KEY,
                                        name TEXT NOT NULL,
                                        colorArgb INTEGER NOT NULL,
                                        iconIndex INTEGER NOT NULL,
                                        typeName TEXT NOT NULL,
                                        dailyTargetCount INTEGER NOT NULL,
                                        defaultDurationMinutes INTEGER NOT NULL,
                                        dailyTargetMinutes INTEGER NOT NULL,
                                        allowManualDurationEdit INTEGER NOT NULL,
                                        sortOrder INTEGER NOT NULL DEFAULT 0
                                    )
                                """.trimIndent())
                            }
                        }
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
