package bo.edu.ucb.encuentra.feature.login.presentation.screen

import edu.ucb.ds.components.header.HeaderContent
import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginEffect
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginEvent
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginState
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginStep
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginViewModel
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.ucb_escudo
import edu.ucb.ds.components.buttons.PrimaryButton
import bo.edu.ucb.encuentra.core.presentation.rememberGoogleSignIn
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.buttons.SecondaryButton
import androidx.compose.material.icons.outlined.AccountCircle
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.header.CurvedHeaderContainer
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppHeading
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.components.textfields.AppTextField
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import bo.edu.ucb.encuentra.core.presentation.tr

/** Login institucional (Figma "Login Estudiante"): correo → Continuar → contraseña → Continuar. */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel = koinViewModel(),
    onNavigateToHome: () -> Unit,
    onOpenSupport: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    // S02: selector de cuentas de Google (Credential Manager).
    val googleSignIn = rememberGoogleSignIn { viewModel.handleEvent(LoginEvent.OnGoogleResult(it)) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is LoginEffect.NavigateToHome -> onNavigateToHome()
                is LoginEffect.OpenSupport -> onOpenSupport(effect.uri)
            }
        }
    }

    AppSurface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InstitutionalHeader()
            LoginCard(
                state = state,
                onEvent = viewModel::handleEvent,
                onGoogle = {
                    viewModel.handleEvent(LoginEvent.OnGoogleStarted)
                    googleSignIn()
                },
                modifier = Modifier
                    .offset(y = (-32).dp)
                    .padding(horizontal = UcbEncuentraTheme.spacing.screenPadding)
                    .widthIn(max = 448.dp)
            )
            SupportFooter(onContactSupport = { viewModel.handleEvent(LoginEvent.OnContactSupport) })
        }
    }
}

/** Header alto con la onda, el escudo y "UCB Encuentra". */
@Composable
private fun InstitutionalHeader() {
    CurvedHeaderContainer(minHeight = 280.dp, roundedBottom = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, bottom = UcbEncuentraTheme.spacing.screenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.large)
        ) {
            Image(
                painter = painterResource(Res.drawable.ucb_escudo),
                contentDescription = stringResource(Res.string.escudo_de_la_universidad_catolica_boliviana),
                modifier = Modifier.size(width = 82.dp, height = 110.dp)
            )
            AppHeading(
                text = stringResource(Res.string.ucb_encuentra),
                color = HeaderContent,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoginCard(
    state: LoginState,
    onEvent: (LoginEvent) -> Unit,
    onGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = UcbEncuentraTheme.spacing
    val busy = state.loading || state.googleLoading
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            AppHeading(stringResource(Res.string.iniciar_sesion), textAlign = TextAlign.Center)
            AppBody(stringResource(Res.string.ingresa_con_tu_correo_institucional_n), textAlign = TextAlign.Center)
        }

        // S02: la cuenta Google de la UCB es el ingreso principal.
        if (state.step == LoginStep.EMAIL) {
            PrimaryButton(
                text = if (state.googleLoading) stringResource(Res.string.conectando_con_google) else stringResource(Res.string.continuar_con_google),
                onClick = onGoogle,
                enabled = !busy,
                leadingIcon = Icons.Outlined.AccountCircle,
                modifier = Modifier.fillMaxWidth()
            )
            state.googleError?.let { AppLabel(it, color = UcbEncuentraTheme.colors.error, textAlign = TextAlign.Center) }
            AppLabel(
                stringResource(Res.string.o_con_una_cuenta_de_prueba),
                color = UcbEncuentraTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = spacing.small)
            )
        }

        when (state.step) {
            LoginStep.EMAIL -> AppTextField(
                value = state.email,
                onValueChange = { onEvent(LoginEvent.OnEmailChanged(it)) },
                placeholder = "correo@ucb.edu.bo",
                leadingIcon = Icons.Outlined.MailOutline,
                errorMessage = state.emailError,
                containerColor = UcbEncuentraTheme.colors.surface,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            LoginStep.PASSWORD -> PasswordStep(state = state, onEvent = onEvent)
        }

        SecondaryButton(
            text = if (state.loading) stringResource(Res.string.ingresando) else stringResource(Res.string.continuar),
            onClick = { onEvent(LoginEvent.OnContinue) },
            enabled = !busy,
            trailingIcon = if (state.loading) null else DsIcons.ArrowForward,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Paso 2: el correo elegido (con "Cambiar") y el campo de contraseña. S02 lo reemplaza por Google UCB. */
@Composable
private fun PasswordStep(state: LoginState, onEvent: (LoginEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppBody(
                text = state.email,
                color = UcbEncuentraTheme.colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onEvent(LoginEvent.OnChangeEmail) }, enabled = !state.loading) {
                Text(stringResource(Res.string.cambiar), style = UcbEncuentraTheme.typography.label, color = UcbEncuentraTheme.colors.tertiary)
            }
        }
        AppTextField(
            value = state.password,
            onValueChange = { onEvent(LoginEvent.OnPasswordChanged(it)) },
            placeholder = stringResource(Res.string.contrasena),
            leadingIcon = Icons.Outlined.Lock,
            errorMessage = state.passwordError,
            enabled = !state.loading,
            containerColor = UcbEncuentraTheme.colors.surface,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            visualTransformation = PasswordVisualTransformation()
        )
    }
}

@Composable
private fun SupportFooter(onContactSupport: () -> Unit) {
    Column(
        modifier = Modifier.padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(UcbEncuentraTheme.spacing.large))
        AppBody(stringResource(Res.string.problemas_para_ingresar), textAlign = TextAlign.Center)
        Text(
            text = stringResource(Res.string.contacta_a_sistemas_ucb),
            style = UcbEncuentraTheme.typography.body.copy(fontWeight = UcbEncuentraTheme.typography.label.fontWeight),
            color = UcbEncuentraTheme.colors.tertiary,
            modifier = Modifier
                .clickable(onClick = onContactSupport)
                .padding(UcbEncuentraTheme.spacing.small)
        )
    }
}
