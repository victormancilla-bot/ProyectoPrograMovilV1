package bo.edu.ucb.encuentra

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import bo.edu.ucb.encuentra.core.presentation.LocalAppLocale

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import bo.edu.ucb.encuentra.core.data.local.seed.DatabaseSeeder
import bo.edu.ucb.encuentra.core.domain.model.AppLanguage
import bo.edu.ucb.encuentra.core.domain.model.DevicePreferences
import bo.edu.ucb.encuentra.core.domain.model.ThemeMode
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveDevicePreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.RefreshAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase
import bo.edu.ucb.encuentra.core.presentation.MaintenanceScreen
import bo.edu.ucb.encuentra.core.data.photos.RemotePhotoLoader
import bo.edu.ucb.encuentra.core.data.photos.remotePhotosImageLoader
import coil3.compose.setSingletonImageLoaderFactory

import bo.edu.ucb.encuentra.core.presentation.SplashScreen
import bo.edu.ucb.encuentra.navigation.AppNavHost
import edu.ucb.ds.components.states.LoadingState
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.theme.UcbEncuentraTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import bo.edu.ucb.encuentra.core.presentation.LoadTranslations

@Composable
fun App(
    seeder: DatabaseSeeder = koinInject(),
    restoreSession: RestoreSessionUseCase = koinInject(),
    refreshConfig: RefreshAppConfigUseCase = koinInject(),
    observeConfig: ObserveAppConfigUseCase = koinInject(),
    observeDevicePrefs: ObserveDevicePreferencesUseCase = koinInject()
) {
    var ready by remember { mutableStateOf(false) }
    var retrying by remember { mutableStateOf(false) }
    val config by observeConfig().collectAsState()
    // S07: tema elegido en Perfil (Sistema / Claro / Oscuro), en vivo.
    val devicePrefs by remember { observeDevicePrefs() }.collectAsState(initial = DevicePreferences())
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (devicePrefs.theme) {
        ThemeMode.SISTEMA -> systemDark
        ThemeMode.CLARO -> false
        ThemeMode.OSCURO -> true
    }
    val scope = rememberCoroutineScope()
    // H06: Coil sabe cargar las fotos guardadas en Firestore (fsphoto://).
    val photoLoader: RemotePhotoLoader = koinInject()
    setSingletonImageLoaderFactory { context -> remotePhotosImageLoader(context, photoLoader) }

    LaunchedEffect(Unit) {
        // F08: la configuración remota se pide al abrir la app, en paralelo. Sin internet o sin Firebase se sigue
        // con los valores por defecto (el error ya viene como Result, no rompe el arranque).
        launch { refreshConfig() }
        // 1) Primera ejecución: datos de prueba 2026 (F06). 2) Sesión guardada (S01), que necesita los usuarios.
        seeder.seedIfEmpty()
        restoreSession()
        ready = true
    }

    val systemLanguage = LocalAppLocale.current
    val effectiveLanguage = if (devicePrefs.isLanguageManual) {
        devicePrefs.language
    } else {
        if (systemLanguage.startsWith("en", ignoreCase = true)) AppLanguage.EN else AppLanguage.ES
    }

    // F09: idioma elegido en el Perfil (S07) o del sistema; key() recompone todo al cambiarlo.
    CompositionLocalProvider(LocalAppLocale provides effectiveLanguage.tag) {
        key(effectiveLanguage, systemLanguage) {
            LoadTranslations()
            AppContent(darkTheme, config.maintenanceMode, config.supportContact, retrying, ready) {
                scope.launch {
                    retrying = true
                    refreshConfig(force = true)
                    retrying = false
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    darkTheme: Boolean,
    maintenance: Boolean,
    supportContact: String,
    retrying: Boolean,
    ready: Boolean,
    onRetry: () -> Unit
) {
    UcbEncuentraTheme(darkTheme = darkTheme) {
        when {
            // La oficina puede apagar la app desde la consola (maintenance_mode) sin publicar una versión.
            maintenance -> MaintenanceScreen(
                supportContact = supportContact,
                retrying = retrying,
                onRetry = onRetry
            )
            // La navegación arranca recién con la sesión restaurada: así el guard decide Login u home del rol.
            ready -> AppNavHost()
            // F11: splash mientras se cargan los datos y la sesión.
            else -> SplashScreen()
        }
    }
}
