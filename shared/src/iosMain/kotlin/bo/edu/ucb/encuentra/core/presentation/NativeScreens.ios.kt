package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import platform.UIKit.UIViewController

/**
 * Q07 · Vistas nativas que registra la app iOS al arrancar (ver iosApp/iosApp/iOSApp.swift):
 * `NativeViews.shared.howItWorks = { UIHostingController(rootView: HowItWorksView()) }`.
 */
object NativeViews {
    var howItWorks: (() -> UIViewController)? = null
}

@Composable
actual fun PlatformHowItWorks(modifier: Modifier, fallback: @Composable () -> Unit) {
    val factory = NativeViews.howItWorks
    Box(modifier) {
        if (factory == null) fallback() else UIKitViewController(factory = factory, modifier = Modifier.fillMaxSize())
    }
}
