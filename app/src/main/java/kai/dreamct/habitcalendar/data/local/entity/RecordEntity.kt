package kai.dreamct.habitcalendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: String,
    val checkInTime: LocalDateTime,
    val durationMinutes: Int? = null
)
