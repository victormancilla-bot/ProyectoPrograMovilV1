package bo.edu.ucb.encuentra.core.domain.repository

/**
 * N02 · Firebase Cloud Messaging visto desde la app: token del teléfono y tópicos. Android usa FirebaseMessaging;
 * iOS necesita APNs (cuenta de Apple Developer), así que ahí no hace nada.
 */
interface PushMessaging {
    suspend fun token(): String?
    suspend fun subscribe(topic: String)
    suspend fun unsubscribe(topic: String)
    suspend fun deleteToken()
}

object NoPushMessaging : PushMessaging {
    override suspend fun token(): String? = null
    override suspend fun subscribe(topic: String) = Unit
    override suspend fun unsubscribe(topic: String) = Unit
    override suspend fun deleteToken() = Unit
}
