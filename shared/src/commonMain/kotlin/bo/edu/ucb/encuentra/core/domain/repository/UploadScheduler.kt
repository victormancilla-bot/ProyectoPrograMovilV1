package bo.edu.ucb.encuentra.core.domain.repository

/**
 * W01 · Programa la subida en segundo plano de lo que quedó pendiente (WorkManager en Android). Se pide cada vez que
 * algo entra a la cola; corre cuando hay red, aunque la app esté cerrada.
 */
interface UploadScheduler {
    fun enqueueUpload()
}

/** iOS y tests: sin trabajo en segundo plano. En iOS lo pendiente se sube al volver a abrir la app. */
object NoUploadScheduler : UploadScheduler {
    override fun enqueueUpload() = Unit
}
