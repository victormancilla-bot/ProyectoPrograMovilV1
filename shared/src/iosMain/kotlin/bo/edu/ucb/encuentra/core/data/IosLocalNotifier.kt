package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.domain.model.AppNotification
import bo.edu.ucb.encuentra.core.domain.repository.LocalNotifier
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/**
 * N01/Q07 · Notificación local de iOS (UNUserNotificationCenter). El permiso se pide en el onboarding (F11, ver
 * Permissions.ios.kt). El deep link viaja en `userInfo["link"]` (lo lee el AppDelegate de iosApp).
 * Escrito sin Mac: revisar al compilar (docs/IOS.md).
 */
class IosLocalNotifier : LocalNotifier {
    override fun show(notification: AppNotification) {
        val content = UNMutableNotificationContent().apply {
            setTitle(notification.title)
            setBody(notification.body)
            notification.deepLink?.let { setUserInfo(mapOf("link" to it)) }
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, repeats = false)
        val request = UNNotificationRequest.requestWithIdentifier(notification.id.value, content, trigger)
        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request, withCompletionHandler = null)
    }
}
