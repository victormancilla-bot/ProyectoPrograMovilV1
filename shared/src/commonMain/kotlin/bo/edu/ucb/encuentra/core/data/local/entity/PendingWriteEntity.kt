package bo.edu.ucb.encuentra.core.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * W01 · Cola de escrituras pendientes: un documento de Firestore que se cambió en el teléfono y todavía no tiene
 * confirmación del servidor. Guarda solo la referencia (colección + id): al subir se lee la fila actual de Room, así
 * siempre viaja la última versión.
 */
@Entity(tableName = "pending_writes", primaryKeys = ["collection", "doc_id"])
data class PendingWriteEntity(
    @ColumnInfo(name = "collection") val collection: String,
    @ColumnInfo(name = "doc_id") val docId: String,
    @ColumnInfo(name = "queued_at") val queuedAt: Long,
    @ColumnInfo(name = "attempts", defaultValue = "0") val attempts: Int = 0
)
