package bo.edu.ucb.encuentra.core.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity

@Dao
interface AppLogDao {
    @Insert
    suspend fun insert(log: AppLogEntity)

    @Query("SELECT * FROM app_logs ORDER BY id LIMIT :limit")
    suspend fun oldest(limit: Int): List<AppLogEntity>

    @Query("DELETE FROM app_logs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    /** Sin servidor los logs no se acumulan para siempre: se quedan los [keep] más nuevos. */
    @Query("DELETE FROM app_logs WHERE id NOT IN (SELECT id FROM app_logs ORDER BY id DESC LIMIT :keep)")
    suspend fun trimTo(keep: Int)

    @Query("SELECT COUNT(*) FROM app_logs")
    suspend fun count(): Int
}
