package kai.dreamct.habitcalendar.data.repository

import kai.dreamct.habitcalendar.data.local.dao.HabitDao
import kai.dreamct.habitcalendar.data.local.dao.RecordDao
import kai.dreamct.habitcalendar.data.local.entity.HabitEntity
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class HabitRepository(
    private val recordDao: RecordDao,
    private val habitDao: HabitDao
) {
    val allRecords: Flow<List<RecordEntity>> = recordDao.getAllRecords()

    val allHabits: Flow<List<HabitEntity>> = habitDao.getAllHabits()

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

    // ---- 习惯配置 CRUD ----

    suspend fun getAllHabitsOnce(): List<HabitEntity> {
        return habitDao.getAllHabitsOnce()
    }

    suspend fun upsertHabit(habit: HabitEntity) {
        habitDao.upsertHabit(habit)
    }

    suspend fun deleteHabit(habitId: String) {
        habitDao.deleteHabit(habitId)
    }
}
