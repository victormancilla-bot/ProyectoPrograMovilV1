package bo.edu.ucb.encuentra.core.presentation

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.textfields.AppTextField
import edu.ucb.ds.theme.UcbEncuentraTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Campo de solo lectura que abre un selector al tocarlo (fecha, hora). Mismo estilo que [AppTextField]. */
@Composable
fun ClickableField(
    value: String,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    errorMessage: String? = null
) {
    Box(modifier) {
        AppTextField(value = value, onValueChange = {}, label = label, leadingIcon = icon, errorMessage = errorMessage)
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

/** Calendario de Material 3 que solo deja elegir hasta hoy (hallazgos y pérdidas no pueden ser futuros). */
@Composable
fun PastDatePickerDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) =
    RestrictedDatePickerDialog(initial, onPick, onDismiss) { millis, todayMillis -> millis <= todayMillis }

/** Calendario que solo deja elegir desde hoy (entregas programadas, V04). */
@Composable
fun FutureDatePickerDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) =
    RestrictedDatePickerDialog(initial, onPick, onDismiss) { millis, todayMillis -> millis >= todayMillis }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestrictedDatePickerDialog(
    initial: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    isSelectable: (millis: Long, todayMillis: Long) -> Boolean
) {
    // El DatePicker trabaja en milisegundos UTC a medianoche.
    val todayMillis = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.toUtcMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = isSelectable(utcTimeMillis, todayMillis)
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    onPick(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                }
                onDismiss()
            }) { DialogAction(stringResource(Res.string.aceptar)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { DialogAction(stringResource(Res.string.cancelar)) } }
    ) {
        DatePicker(state = state)
    }
}

/** Reloj de Material 3 en formato 24 h. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(initial: LocalTime?, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial?.hour ?: 0, initialMinute = initial?.minute ?: 0, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onPick(LocalTime(state.hour, state.minute))
                onDismiss()
            }) { DialogAction(stringResource(Res.string.aceptar)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { DialogAction(stringResource(Res.string.cancelar)) } },
        text = { TimePicker(state = state) }
    )
}

@Composable
private fun DialogAction(text: String) = AppLabel(text, color = UcbEncuentraTheme.colors.primary)

private fun Int.pad() = toString().padStart(2, '0')

/** dd/mm/aaaa (la tarjeta L03 corrige el mm/dd/yyyy del mockup). */
fun LocalDate.formatDmy() = "${day.pad()}/${month.number.pad()}/$year"

fun LocalTime.formatHm() = "${hour.pad()}:${minute.pad()}"

private val MONTHS = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

/** "12 oct 2026" (tarjetas de listas, como "Encontrado: 12 Oct 2023" del mockup). */
fun LocalDate.formatShort() = "$day ${MONTHS[month.number - 1].take(3).tr()} $year"

/** Fecha local de un instante, en la zona del dispositivo. */
fun Instant.toLocalDate(): LocalDate = toLocalDateTime(TimeZone.currentSystemDefault()).date

/** "2 de noviembre de 2026" (resúmenes y detalle). */
@Composable
fun LocalDate.formatLong() = stringResource(Res.string.de_de, day, MONTHS[month.number - 1].tr(), year)

/** Rango legible: "2 de noviembre de 2026" si es un día, "30 de octubre al 2 de noviembre de 2026" si son varios. */
@Composable
fun formatDateRange(from: LocalDate, to: LocalDate): String = when {
    from == to -> from.formatLong()
    from.year == to.year -> stringResource(Res.string.de_al, from.day, MONTHS[from.month.number - 1].tr(), to.formatLong())
    else -> "${from.formatLong()} al ${to.formatLong()}"
}

/** "Hace un momento", "Hace 5 min", "Hace 2 horas", "Hace 3 días" o la fecha corta si pasó más de una semana. */
// i18n: devuelve el texto en español (lo prueban los tests); la pantalla lo traduce con tr().
fun formatRelative(then: Instant, now: Instant): String {
    val elapsed = (now - then).coerceAtLeast(kotlin.time.Duration.ZERO)
    val minutes = elapsed.inWholeMinutes
    val hours = elapsed.inWholeHours
    val days = elapsed.inWholeDays
    return when {
        minutes < 1 -> "Hace un momento"  // i18n: tr
        minutes < 60 -> "Hace $minutes min"  // i18n: tr
        hours < 24 -> if (hours == 1L) "Hace 1 hora" else "Hace $hours horas"  // i18n: tr
        days < 7 -> if (days == 1L) "Hace 1 día" else "Hace $days días"  // i18n: tr
        else -> then.toLocalDate().formatShort()
    }
}

/** Rango compacto para columnas angostas: "12 oct 2026", "10–11 oct 2026", "30 oct – 2 nov 2026". */
fun formatShortRange(from: LocalDate, to: LocalDate): String {
    val fromMonth = MONTHS[from.month.number - 1].take(3).tr()
    return when {
        from == to -> to.formatShort()
        from.year == to.year && from.month == to.month -> "${from.day}–${to.formatShort()}"
        from.year == to.year -> "${from.day} $fromMonth – ${to.formatShort()}"
        else -> "${from.formatShort()} – ${to.formatShort()}"
    }
}

private fun LocalDate.toUtcMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
