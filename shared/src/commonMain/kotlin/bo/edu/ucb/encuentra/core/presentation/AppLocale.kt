package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue

/**
 * F09 · Idioma de la app elegido en el Perfil (S07), distinto del idioma del teléfono. Los textos salen de
 * `composeResources/values` (español, base) y `values-en`; al cambiar el idioma se recomponen al instante.
 * Receta de la documentación de Compose Multiplatform ("Localizing resources").
 */
expect object LocalAppLocale {
    val current: String @Composable get

    @Composable
    infix fun provides(value: String?): ProvidedValue<*>
}
