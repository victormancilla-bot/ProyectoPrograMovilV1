package bo.edu.ucb.encuentra.core.presentation

import edu.ucb.ds.theme.primaryDark
import edu.ucb.ds.components.header.headerGradient
import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.ucb_escudo
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppHeading
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.jetbrains.compose.resources.painterResource

/**
 * F11 · Splash mientras arranca la app (datos de prueba, sesión guardada, configuración remota). Mismo azul UCB
 * que el splash del sistema de Android 12+ (`Theme.UcbEncuentra`), así no hay un salto de color.
 */
@Composable
fun SplashScreen() {
    val colors = UcbEncuentraTheme.colors
    val loading = stringResource(Res.string.cargando_ucb_encuentra)
    Box(
        Modifier.fillMaxSize().headerGradient(colors.primaryDark, colors.primary).semantics { contentDescription = loading },

        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.medium)) {
            Image(painter = painterResource(Res.drawable.ucb_escudo), contentDescription = null, modifier = Modifier.size(120.dp))
            Spacer(Modifier.height(UcbEncuentraTheme.spacing.medium))
            AppHeading(stringResource(Res.string.ucb_encuentra), color = UcbEncuentraTheme.colors.onPrimary)
            AppBody(stringResource(Res.string.objetos_perdidos_y_encontrados), color = UcbEncuentraTheme.colors.onPrimary)
            Spacer(Modifier.height(UcbEncuentraTheme.spacing.large))
            CircularProgressIndicator(color = UcbEncuentraTheme.colors.onPrimary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        }
    }
}
