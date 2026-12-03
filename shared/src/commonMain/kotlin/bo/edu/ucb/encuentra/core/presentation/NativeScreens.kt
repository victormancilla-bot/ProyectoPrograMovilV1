package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Q07 · Contenido de "Cómo funciona": en Android es Compose ([fallback]); en iOS, si la app registró la vista
 * SwiftUI (`NativeViews.shared.howItWorks` en iOSApp.swift), se embebe la nativa.
 */
@Composable
expect fun PlatformHowItWorks(modifier: Modifier, fallback: @Composable () -> Unit)
