package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * F11/Q07 · Permisos en iOS: notificaciones (UNUserNotificationCenter) y cámara (AVCaptureDevice). La ubicación
 * sigue con la lista de zonas (no hay mapa en iOS, H04). iOS no vuelve a preguntar si se negó: se abre Ajustes.
 * Escrito sin Mac: revisar al compilar (docs/IOS.md). Los textos de permiso están en iosApp/iosApp/Info.plist.
 */
@Composable
actual fun rememberPermissionRequester(permission: AppPermission, onResult: (granted: Boolean) -> Unit): PermissionRequester {
    val currentOnResult by rememberUpdatedState(onResult)
    var granted by remember(permission) { mutableStateOf(false) }
    var asked by remember(permission) { mutableStateOf(false) }
    val deliver: (Boolean) -> Unit = { ok ->
        dispatch_async(dispatch_get_main_queue()) {
            granted = ok
            asked = true
            currentOnResult(ok)
        }
    }
    return remember(permission) {
        PermissionRequester(
            isGranted = {
                when (permission) {
                    AppPermission.CAMERA -> AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized
                    AppPermission.NOTIFICATIONS -> granted
                    AppPermission.LOCATION -> false
                }
            },
            isPermanentlyDenied = {
                when (permission) {
                    AppPermission.CAMERA -> AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusDenied
                    else -> asked && !granted
                }
            },
            request = {
                when (permission) {
                    AppPermission.CAMERA -> AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { ok -> deliver(ok) }
                    AppPermission.NOTIFICATIONS -> UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
                        UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
                    ) { ok, _ -> deliver(ok) }
                    AppPermission.LOCATION -> deliver(false)
                }
            },
            openSettings = {
                NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                    UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
                }
            }
        )
    }
}
