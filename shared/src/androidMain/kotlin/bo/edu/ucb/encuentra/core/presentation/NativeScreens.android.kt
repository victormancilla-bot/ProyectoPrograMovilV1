package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PlatformHowItWorks(modifier: Modifier, fallback: @Composable () -> Unit) {
    Box(modifier) { fallback() }
}
