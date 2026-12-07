package bo.edu.ucb.encuentra.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.presentation.LoadTranslations
import bo.edu.ucb.encuentra.core.presentation.LocalAppLocale
import edu.ucb.ds.theme.UcbEncuentraTheme
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/** Dibuja una pantalla como en la app: tema del Design System, idioma elegido y catálogo de traducciones. */
fun ComposeContentTestRule.setScreen(language: String = "es", content: @Composable () -> Unit) = setContent {
    CompositionLocalProvider(LocalAppLocale provides language) {
        UcbEncuentraTheme(darkTheme = false) {
            LoadTranslations()
            content()
        }
    }
}

/** Sesión en memoria con un usuario ya ingresado. */
class TestSession(private var user: UserModel?) : SessionRepository {
    override fun getCurrentUser() = user
    override suspend fun setCurrentUser(user: UserModel) { this.user = user }
    override suspend fun clearSession() { user = null }
    override suspend fun restore() = Unit
}

/** 6 de diciembre de 2026, 10:00 en Bolivia. */
object UiClock : Clock {
    override fun now(): Instant = Instant.parse("2026-12-06T14:00:00Z")
}

val UiTimeZone: TimeZone = TimeZone.of("America/La_Paz")
