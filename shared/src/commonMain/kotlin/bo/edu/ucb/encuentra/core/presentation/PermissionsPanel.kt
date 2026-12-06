package bo.edu.ucb.encuentra.core.presentation

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.theme.UcbEncuentraTheme

/**
 * F11 · Onboarding de permisos dentro del Perfil: para qué sirve cada uno, si está activado y cómo activarlo
 * (con la justificación antes de pedirlo, o Ajustes si ya se negó para siempre). Se vuelve a leer al regresar
 * de Ajustes.
 */
@Composable
fun PermissionsPanel(permissions: List<AppPermission>) {
    // Sube cada vez que la pantalla vuelve a primer plano (p. ej. desde Ajustes) para releer los permisos.
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)) {
        permissions.forEach { PermissionRow(it, refresh) { refresh++ } }
    }
}

@Composable
private fun PermissionRow(permission: AppPermission, refresh: Int, onChanged: () -> Unit) {
    val colors = UcbEncuentraTheme.colors
    var showRationale by remember { mutableStateOf(false) }
    val requester = rememberPermissionRequester(permission) { onChanged() }
    // `refresh` hace que se vuelva a consultar el estado real del sistema.
    val granted = remember(refresh, requester) { requester.isGranted() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (granted) {
                    requester.openSettings()
                } else {
                    showRationale = true
                }
            },
        horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(permission.icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            AppTitle(stringResource(permission.title))
            AppLabel(stringResource(permission.why), color = colors.onSurfaceVariant)
        }
        Switch(
            checked = granted,
            onCheckedChange = { checked ->
                if (checked) {
                    showRationale = true
                } else {
                    requester.openSettings()
                }
            }
        )
    }

    if (showRationale) {
        val permanentlyDenied = requester.isPermanentlyDenied()
        PermissionRationaleDialog(
            permission = permission,
            permanentlyDenied = permanentlyDenied,
            onContinue = {
                showRationale = false
                if (permanentlyDenied) requester.openSettings() else requester.request()
            },
            onDismiss = { showRationale = false }
        )
    }
}
