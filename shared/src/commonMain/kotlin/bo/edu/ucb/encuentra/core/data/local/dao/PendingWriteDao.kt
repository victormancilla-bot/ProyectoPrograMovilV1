package bo.edu.ucb.encuentra.core.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import bo.edu.ucb.encuentra.core.data.local.entity.PendingWriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingWriteDao {
    @Query("SELECT * FROM pending_writes ORDER BY queued_at")
    suspend fun getAll(): List<PendingWriteEntity>

    @Query("SELECT COUNT(*) FROM pending_writes")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsert(write: PendingWriteEntity)

    @Query("DELETE FROM pending_writes WHERE collection = :collection AND doc_id = :docId")
    suspend fun delete(collection: String, docId: String)

    @Query("UPDATE pending_writes SET attempts = attempts + 1 WHERE collection = :collection AND doc_id = :docId")
    suspend fun incrementAttempts(collection: String, docId: String)
}
