package bo.edu.ucb.encuentra.core.push

import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging
import com.google.android.gms.tasks.Task
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** N02 · FCM en Android. Sin google-services.json Firebase no está iniciado: todo falla y la app sigue sin push. */
class AndroidPushMessaging : PushMessaging {

    private val fcm get() = FirebaseMessaging.getInstance()

    override suspend fun token(): String? = runCatching { fcm.token.await() }.getOrNull()

    override suspend fun subscribe(topic: String) {
        fcm.subscribeToTopic(topic).await()
    }

    override suspend fun unsubscribe(topic: String) {
        fcm.unsubscribeFromTopic(topic).await()
    }

    override suspend fun deleteToken() {
        fcm.deleteToken().await()
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
