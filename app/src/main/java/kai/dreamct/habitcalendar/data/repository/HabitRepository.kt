package kai.dreamct.habitcalendar.data.repository

import kai.dreamct.habitcalendar.data.local.dao.RecordDao
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow

class HabitRepository(private val recordDao: RecordDao) {

    // 获取所有记录的数据流
    val allRecords: Flow<List<RecordEntity>> = recordDao.getAllRecords()

    // 插入数据
    suspend fun insert(record: RecordEntity) {
        recordDao.insertRecord(record)
    }
}