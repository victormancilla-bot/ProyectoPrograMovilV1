package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

actual object LocalAppLocale {

    actual val current: String
        @Composable get() {
            val config = LocalConfiguration.current
            val sysLocale = config.locales[0]
            return sysLocale?.language ?: Locale.getDefault().language
        }

    @Suppress("DEPRECATION")
    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val configuration = LocalConfiguration.current
        val sysLocale = configuration.locales[0]
        val targetLocale = value?.let { Locale.forLanguageTag(it) } ?: sysLocale ?: Locale.getDefault()
        Locale.setDefault(targetLocale)
        configuration.setLocale(targetLocale)
        val context = LocalContext.current
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
        return LocalConfiguration.provides(configuration)
    }
}
