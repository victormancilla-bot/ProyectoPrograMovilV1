package bo.edu.ucb.encuentra.core.presentation

import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.theme.UcbEncuentraTheme

/**
 * F11 · Permisos que usa la app, con su justificación (clase "Permisos en Android": pedir solo lo necesario,
 * explicar para qué y ofrecer una alternativa si se niega).
 */
enum class AppPermission(val title: StringResource, val why: StringResource, val fallback: StringResource) {
    NOTIFICATIONS(
        Res.string.avisos,
        Res.string.te_avisamos_cuando_aparece_un_objeto,
        Res.string.sin_este_permiso_los_avisos_igual
    ),
    CAMERA(
        Res.string.camara,
        Res.string.se_usa_solo_para_fotografiar_los,
        Res.string.sin_este_permiso_puedes_subir_las
    ),
    LOCATION(
        Res.string.ubicacion,
        Res.string.sirve_para_marcar_en_el_mapa,
        Res.string.sin_este_permiso_eliges_la_zona
    );

    val icon: ImageVector
        get() = when (this) {
            NOTIFICATIONS -> Icons.Outlined.NotificationsActive
            CAMERA -> Icons.Outlined.CameraAlt
            LOCATION -> Icons.Outlined.LocationOn
        }
}

/**
 * Estado y acciones de un permiso. [isGranted] se lee al momento (puede cambiar en Ajustes);
 * [isPermanentlyDenied] = ya lo negó y el sistema no vuelve a preguntar: solo queda abrir Ajustes.
 */
class PermissionRequester(
    val isGranted: () -> Boolean,
    val isPermanentlyDenied: () -> Boolean,
    val request: () -> Unit,
    val openSettings: () -> Unit
)

/** Expect/actual: Android usa los permisos de ejecución; iOS queda pendiente (no se compila desde Windows). */
@Composable
expect fun rememberPermissionRequester(permission: AppPermission, onResult: (granted: Boolean) -> Unit = {}): PermissionRequester

/**
 * Justificación antes de pedir un permiso (o antes de mandar a Ajustes si ya se negó para siempre). Es el mismo
 * diálogo para cámara, ubicación y notificaciones.
 */
@Composable
fun PermissionRationaleDialog(
    permission: AppPermission,
    permanentlyDenied: Boolean,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = UcbEncuentraTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(permission.icon, contentDescription = null, tint = colors.primary) },
        title = { AppTitle(if (permanentlyDenied) stringResource(Res.string.permiso_desactivado, stringResource(permission.title)) else stringResource(Res.string.permiso_de, stringResource(permission.title).lowercase())) },
        text = {
            AppBody(
                listOfNotNull(
                    stringResource(permission.why),
                    if (permanentlyDenied) stringResource(Res.string.activalo_en_ajustes_permisos_de_ucb) else null,
                    stringResource(permission.fallback)
                ).joinToString("\n\n")
            )
        },
        confirmButton = {
            TextButton(onClick = onContinue) {
                AppLabel(if (permanentlyDenied) stringResource(Res.string.abrir_ajustes) else stringResource(Res.string.permitir), color = colors.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { AppLabel(stringResource(Res.string.ahora_no), color = colors.primary) } }
    )
}
