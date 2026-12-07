package bo.edu.ucb.encuentra.core.domain.repository

import bo.edu.ucb.encuentra.core.domain.model.AppNotification

/**
 * N03 · Plan B del push de servidor: los avisos para OTRA persona (el staff aprueba el reclamo de Ana) se envían a
 * Firestore; el teléfono de Ana los recibe con su listener y los muestra como notificación local.
 */
interface NotificationOutbox {
    suspend fun send(notifications: List<AppNotification>)
}

object NoNotificationOutbox : NotificationOutbox {
    override suspend fun send(notifications: List<AppNotification>) = Unit
}
