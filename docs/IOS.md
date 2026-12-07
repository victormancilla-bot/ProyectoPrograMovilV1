# iOS (Q07): estado y cómo compilarlo

> iOS **no se puede compilar desde Windows**. Todo lo de esta guía se escribió sin Mac: la primera vez que se abra en
> una Mac puede requerir ajustes menores. El código común (casi toda la app) sí está compilado y probado en Android.

## Cómo correrlo (en una Mac)

1. Instalar Xcode 16+ y JDK 17. Clonar el repo y crear `local.properties` (ver `local.properties.example`).
2. `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` (compila el framework `Shared` de Kotlin).
3. Abrir `iosApp/iosApp.xcodeproj`, elegir un simulador (iPhone 15) y Run.
4. Firebase en iOS: agregar `GoogleService-Info.plist` (consola de Firebase → app iOS `bo.edu.ucb.encuentra`) y el
   SDK de Firebase con Swift Package Manager (FirebaseAuth, FirebaseFirestore, FirebaseMessaging, FirebaseRemoteConfig,
   FirebaseDatabase), como pide GitLive. Sin eso, la app funciona offline con Room (como sin internet).

## Checklist de la tarjeta

| Punto | Estado |
|---|---|
| Compilar iosApp y correr en simulador | ⏳ Requiere Mac (pasos arriba). |
| Actuals de notificaciones | ✅ `IosLocalNotifier` con UNUserNotificationCenter (deep link en `userInfo["link"]`). |
| Actuals de permisos | ✅ Notificaciones (UNUserNotificationCenter) y cámara (AVCaptureDevice) en `Permissions.ios.kt`; textos en `Info.plist`. Ubicación → lista de zonas. |
| Actuals de cámara / galería | ⚠️ Fallback: los botones se ocultan (`CameraCapture.ios.kt`, `PhotoPicker.ios.kt`). El staff registra desde Android. |
| Compartir CSV (D03) | ⚠️ Fallback (`FileShare.ios.kt`). |
| Mapa (H04) | ⚠️ Fallback a la lista de zonas. |
| IA de visión (H02) y blur (S06) | ⚠️ Fallback manual (sin ML Kit en iOS). |
| Push FCM (N02) | ⚠️ Necesita APNs (cuenta de Apple Developer). Los avisos llegan por el Plan B de N03. |
| Logs gRPC (G01) | ⚠️ Se guardan pero no se envían (el cliente gRPC de Wire usa OkHttp). |
| Una pantalla nativa SwiftUI embebida | ✅ "Cómo funciona": `HowItWorksView` (iosApp/iosApp/ContentView.swift) registrada en `iOSApp.swift` y embebida con `UIKitViewController` (`NativeScreens.ios.kt`). |
| Corregir diferencias de UI | ⏳ Requiere probar en el simulador. |
