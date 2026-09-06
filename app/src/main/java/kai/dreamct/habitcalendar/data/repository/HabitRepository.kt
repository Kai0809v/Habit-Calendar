package kai.dreamct.habitcalendar.data.repository

import kai.dreamct.habitcalendar.data.local.dao.RecordDao
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class HabitRepository(private val recordDao: RecordDao) {

    val allRecords: Flow<List<RecordEntity>> = recordDao.getAllRecords()

    suspend fun insert(record: RecordEntity): Long {
        return recordDao.insertRecord(record)
    }

    suspend fun updateDuration(recordId: Long, durationMinutes: Int) {
        recordDao.updateDuration(recordId, durationMinutes)
    }

    suspend fun deleteRecord(recordId: Long) {
        recordDao.deleteRecord(recordId)
    }

    suspend fun getRecordsByHabitAndDateRange(
        habitId: String,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): List<RecordEntity> {
        return recordDao.getRecordsByHabitAndDateRange(habitId, startDate, endDate)
    }
}
