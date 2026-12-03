package bo.edu.ucb.encuentra.core.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** G01 · Buffer local de logs: se envían por lotes con WorkManager y se borran al confirmarse. */
@Entity(tableName = "app_logs")
data class AppLogEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "level") val level: String,
    @ColumnInfo(name = "tag") val tag: String,
    @ColumnInfo(name = "message") val message: String,
    @ColumnInfo(name = "stacktrace") val stacktrace: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "at") val at: Long
)
