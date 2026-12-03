package bo.edu.ucb.encuentra.core.push

import android.util.Log
import bo.edu.ucb.encuentra.core.data.push.FcmPushTokenRegistry
import bo.edu.ucb.encuentra.core.data.push.PushMessageMapper
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.domain.usecase.NotificationCenter
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock

/**
 * N02 · Recibe los push de FCM. Con la app abierta (o mensajes solo de datos) el aviso pasa por el
 * [NotificationCenter] de N01: queda en la Bandeja y se muestra con su deep link (`link`). Con la app en segundo
 * plano, un mensaje con "notification" lo muestra el sistema y al tocarlo MainActivity lee el `link` de los extras.
 */
class UcbMessagingService : FirebaseMessagingService(), KoinComponent {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val session: SessionRepository by inject()
    private val notifications: NotificationCenter by inject()
    private val registry: FcmPushTokenRegistry by inject()

    override fun onMessageReceived(message: RemoteMessage) {
        scope.launch {
            session.restore()
            val user = session.getCurrentUser() ?: return@launch
            val notification = PushMessageMapper.toNotification(
                userId = user.id,
                messageId = message.messageId,
                title = message.notification?.title,
                body = message.notification?.body,
                data = message.data,
                now = Clock.System.now()
            ) ?: return@launch
            notifications.publish(notification)
        }
    }

    override fun onNewToken(token: String) {
        Log.d(TAG, "Token FCM nuevo")
        scope.launch {
            session.restore()
            session.getCurrentUser()?.let { registry.register(it) }
        }
    }

    private companion object {
        const val TAG = "UcbPush"
    }
}
