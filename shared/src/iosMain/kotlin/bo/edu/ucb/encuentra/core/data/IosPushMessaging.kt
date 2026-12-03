package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.domain.repository.NoPushMessaging
import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging

/**
 * N02 · iOS: FCM necesita APNs (certificado de una cuenta de Apple Developer, de pago) y una Mac para configurarlo.
 * Mientras tanto los avisos llegan por el Plan B de N03 (listener de Firestore + notificación local).
 */
fun iosPushMessaging(): PushMessaging = NoPushMessaging
