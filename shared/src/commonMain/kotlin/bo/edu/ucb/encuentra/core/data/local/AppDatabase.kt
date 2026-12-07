package bo.edu.ucb.encuentra.core.data.local

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import bo.edu.ucb.encuentra.core.data.local.dao.AppNotificationDao
import bo.edu.ucb.encuentra.core.data.local.dao.AuditLogDao
import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.CustodyEventDao
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.local.dao.MatchDao
import bo.edu.ucb.encuentra.core.data.local.dao.UserDao
import bo.edu.ucb.encuentra.core.data.local.entity.AppNotificationEntity
import bo.edu.ucb.encuentra.core.data.local.entity.AuditLogEntity
import bo.edu.ucb.encuentra.core.data.local.entity.ClaimEntity
import bo.edu.ucb.encuentra.core.data.local.entity.CustodyEventEntity
import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.entity.MatchEntity
import bo.edu.ucb.encuentra.core.data.local.entity.PendingWriteEntity
import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity
import bo.edu.ucb.encuentra.core.data.local.dao.AppLogDao
import bo.edu.ucb.encuentra.core.data.local.dao.PendingWriteDao
import bo.edu.ucb.encuentra.core.data.local.entity.UserEntity

/**
 * ⚠️ Dueño único: Integrante A. Agregar una tabla o cambiar una columna exige subir [version] y
 * escribir la migración: ver "Base de datos" en el README.
 */
@Database(
    entities = [
        UserEntity::class,
        LostReportEntity::class,
        FoundItemEntity::class,
        CustodyEventEntity::class,
        MatchEntity::class,
        ClaimEntity::class,
        AuditLogEntity::class,
        AppNotificationEntity::class,
        PendingWriteEntity::class,
        AppLogEntity::class
    ],
    version = 7,
    exportSchema = true,
    autoMigrations = [
        // v2 (V01): found_items.expected_answers y claims.failed_attempts, columnas nuevas con valor por defecto.
        AutoMigration(from = 1, to = 2),
        // v3 (W01): tabla nueva pending_writes (cola de escrituras pendientes de subir).
        AutoMigration(from = 2, to = 3),
        // v4 (G01): tabla nueva app_logs (buffer de logs para enviar por gRPC).
        AutoMigration(from = 3, to = 4),
        // v5 (H02): found_items.ai_suggested, ai_confidence y ai_corrected (columnas nuevas con valor por defecto).
        AutoMigration(from = 4, to = 5),
        // v6 (H04): latitude/longitude en lost_reports y found_items.
        AutoMigration(from = 5, to = 6),
        // v7 (Etapa 3): actor_role, campus, previous_state, new_state en audit_logs.
        AutoMigration(from = 6, to = 7)
    ]
)
@ColumnTypeConverters(ListConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun lostReportDao(): LostReportDao
    abstract fun foundItemDao(): FoundItemDao
    abstract fun custodyEventDao(): CustodyEventDao
    abstract fun matchDao(): MatchDao
    abstract fun claimDao(): ClaimDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun appNotificationDao(): AppNotificationDao
    abstract fun pendingWriteDao(): PendingWriteDao
    abstract fun appLogDao(): AppLogDao



    companion object {
        const val NAME = "ucb_encuentra.db"
    }
}

// El compilador de Room genera las implementaciones `actual`.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun getRoomDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        // S05: la tabla de auditoría no acepta UPDATE ni DELETE.
        .addCallback(AuditAppendOnly)
        .build()
