package kai.dreamct.habitcalendar.data.local.dao


import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    // 插入记录 (悬挂函数，用于协程)
    @Insert
    suspend fun insertRecord(record: RecordEntity)

    // 实时观察所有记录 (返回 Flow，数据变化时自动通知 UI)
    @Query("SELECT * FROM records")
    fun getAllRecords(): Flow<List<RecordEntity>>

    // 扩展：如果你想查询特定月份的数据，可以加这个
    // @Query("SELECT * FROM records WHERE checkInTime LIKE :month || '%'")
    // fun getRecordsByMonth(month: String): Flow<List<RecordEntity>>
}