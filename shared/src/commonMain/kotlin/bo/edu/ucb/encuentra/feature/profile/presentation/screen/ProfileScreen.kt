package bo.edu.ucb.encuentra.feature.profile.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.AppLanguage
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.ThemeMode
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.presentation.PermissionsPanel
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.label
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileEffect
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileEvent
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileState
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileViewModel
import edu.ucb.ds.components.badges.StatusChip
import edu.ucb.ds.components.badges.StatusTone
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.components.selection.CheckRow
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.components.textfields.AppTextField
import edu.ucb.ds.theme.UcbEncuentraTheme
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import bo.edu.ucb.encuentra.core.presentation.tr

/**
 * S07 · Perfil y Ajustes (pestaña Perfil; no está en el PDF, se arma con el DS como el UserState de ucbp1):
 * datos del usuario, WhatsApp de contacto, tema, idioma, avisos y cerrar sesión.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = koinViewModel(),
    onNavigateToLogin: () -> Unit,
    onOpenDevMenu: () -> Unit,
    onOpenUserRoles: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ProfileEffect.NavigateToLogin -> onNavigateToLogin()
            }
        }
    }

    ProfileContent(state, viewModel::handleEvent, onOpenDevMenu, onOpenUserRoles)
}

@Composable
private fun ProfileContent(
    state: ProfileState,
    onEvent: (ProfileEvent) -> Unit,
    onOpenDevMenu: () -> Unit,
    onOpenUserRoles: () -> Unit
) {
    val spacing = UcbEncuentraTheme.spacing
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(title = stringResource(Res.string.perfil), subtitle = stringResource(Res.string.datos_y_ajustes))
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.large)
            ) {
                state.user?.let { UserCard(it) }
                ContactSection(state, onEvent)
                AppearanceSection(state, onEvent)
                NotificationsSection(state, onEvent)
                Section(stringResource(Res.string.permisos)) { PermissionsPanel(state.permissions) }
                if (state.canManageRoles) {
                    Section(stringResource(Res.string.administracion)) {
                        PrimaryButton(
                            text = stringResource(Res.string.roles_y_permisos),
                            onClick = onOpenUserRoles,
                            leadingIcon = Icons.Outlined.AdminPanelSettings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                SecondaryButton(
                    text = stringResource(Res.string.cerrar_sesion),
                    onClick = { onEvent(ProfileEvent.OnRequestLogout) },
                    enabled = !state.loggingOut,
                    color = UcbEncuentraTheme.colors.error,
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                    modifier = Modifier.fillMaxWidth()
                )
                // F07: hub de desarrollo solo en el flavor dev (en prod no existe).
                if (AppEnvironment.current.debugHub) {
                    TextButton(onClick = onOpenDevMenu, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        AppLabel(stringResource(Res.string.menu_de_desarrollo), color = UcbEncuentraTheme.colors.onSurfaceVariant)
                    }
                }

            }
        }
    }
    if (state.confirmLogout) {
        AlertDialog(
            onDismissRequest = { onEvent(ProfileEvent.OnDismissLogout) },
            title = { AppTitle(stringResource(Res.string.cerrar_sesion_2)) },
            text = { AppBody(stringResource(Res.string.dejaras_de_recibir_los_avisos_de)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ProfileEvent.OnLogout) }) {
                    AppLabel(stringResource(Res.string.cerrar_sesion), color = UcbEncuentraTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ProfileEvent.OnDismissLogout) }) {
                    AppLabel(stringResource(Res.string.cancelar), color = UcbEncuentraTheme.colors.primary)
                }
            }
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        AppOverline(title)
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.itemGap), content = content)
        }
    }
}

@Composable
private fun UserCard(user: UserModel) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    val initials = user.fullName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(spacing.large),
            horizontalArrangement = Arrangement.spacedBy(spacing.large),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(64.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                AppTitle(initials, color = colors.onPrimary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                AppTitle(user.fullName)
                AppLabel(user.email.value, color = colors.onSurfaceVariant)
                AppLabel(listOfNotNull(user.faculty, user.campus.label.tr()).joinToString(" • "), color = colors.onSurfaceVariant)
                StatusChip(
                    text = user.role.label.tr(),
                    tone = when (user.role) {
                        Role.ESTUDIANTE -> StatusTone.Neutral
                        Role.STAFF -> StatusTone.Info
                        Role.ADMIN -> StatusTone.Primary
                    }
                )
            }
        }
    }
}

@Composable
private fun ContactSection(state: ProfileState, onEvent: (ProfileEvent) -> Unit) {
    Section(stringResource(Res.string.contacto)) {
        AppBody(stringResource(Res.string.tu_whatsapp_se_prellena_en_tus))
        AppTextField(
            value = state.phone,
            onValueChange = { onEvent(ProfileEvent.OnPhoneChanged(it)) },
            placeholder = stringResource(Res.string.whatsapp_p_ej_71234567),
            leadingIcon = Icons.Outlined.Phone,
            errorMessage = state.phoneError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        PrimaryButton(
            text = stringResource(Res.string.guardar_whatsapp),
            onClick = { onEvent(ProfileEvent.OnSavePhone) },
            enabled = state.phoneChanged,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AppearanceSection(state: ProfileState, onEvent: (ProfileEvent) -> Unit) {
    Section(stringResource(Res.string.apariencia_e_idioma)) {
        AppLabel(stringResource(Res.string.tema))
        AppChipGroup(
            options = ThemeMode.entries.map { it.label.tr() },
            selected = state.device.theme.label.tr(),
            onSelect = { label -> ThemeMode.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ProfileEvent.OnThemeSelected(it)) } }
        )
        AppLabel(stringResource(Res.string.idioma))
        AppChipGroup(
            options = AppLanguage.entries.map { it.label.tr() },
            selected = state.device.language.label.tr(),
            onSelect = { label -> AppLanguage.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ProfileEvent.OnLanguageSelected(it)) } }
        )
        if (state.device.language != AppLanguage.ES) {
            AppLabel(stringResource(Res.string.la_traduccion_al_ingles_esta_en), color = UcbEncuentraTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun NotificationsSection(state: ProfileState, onEvent: (ProfileEvent) -> Unit) {
    Section(stringResource(Res.string.notificaciones)) {
        AppBody(stringResource(Res.string.elige_que_avisos_ver_en_la))
        state.notificationTypes.forEach { type ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = UcbEncuentraTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AppBody(
                    text = type.description(),
                    modifier = Modifier.weight(1f).padding(end = UcbEncuentraTheme.spacing.medium)
                )
                androidx.compose.material3.Switch(
                    checked = state.prefs.notifies(type),
                    onCheckedChange = { onEvent(ProfileEvent.OnNotificationToggled(type, it)) }
                )
            }
        }
    }
}

@Composable
private fun NotificationType.description(): String = when (this) {
    NotificationType.NEW_MATCH -> stringResource(Res.string.coincidencias_aparecio_algo_parecido_a_lo)
    NotificationType.CLAIM_UPDATE -> stringResource(Res.string.reclamos_aprobado_rechazado_o_fecha_de)
    NotificationType.RETENTION -> stringResource(Res.string.retencion_objetos_vencidos_o_por_vencer)
    NotificationType.GENERAL -> stringResource(Res.string.avisos_generales)
}
