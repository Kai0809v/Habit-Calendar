package kai.dreamct.habitcalendar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kai.dreamct.habitcalendar.data.local.dao.RecordDao
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity

@Database(entities = [RecordEntity::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recordDao(): RecordDao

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
                        }
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
