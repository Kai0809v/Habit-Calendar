package kai.dreamct.habitcalendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, // 自增主键
    val habitId: String,       // 对应 HabitType 的 ID (例如 "1", "2")
    val checkInTime: LocalDateTime // 打卡时间
)