package kai.dreamct.habitcalendar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: RecordEntity): Long

    @Query("SELECT * FROM records ORDER BY checkInTime DESC")
    fun getAllRecords(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE habitId = :habitId ORDER BY checkInTime DESC")
    fun getRecordsByHabit(habitId: String): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE checkInTime >= :startDate ORDER BY checkInTime DESC")
    fun getRecordsSince(startDate: java.time.LocalDateTime): Flow<List<RecordEntity>>

    @Query("UPDATE records SET durationMinutes = :duration WHERE id = :recordId")
    suspend fun updateDuration(recordId: Long, duration: Int)

    @Query("SELECT * FROM records WHERE habitId = :habitId AND checkInTime >= :startDate AND checkInTime < :endDate ORDER BY checkInTime DESC")
    suspend fun getRecordsByHabitAndDateRange(
        habitId: String,
        startDate: java.time.LocalDateTime,
        endDate: java.time.LocalDateTime
    ): List<RecordEntity>

    @Query("DELETE FROM records WHERE id = :recordId")
    suspend fun deleteRecord(recordId: Long)
}
