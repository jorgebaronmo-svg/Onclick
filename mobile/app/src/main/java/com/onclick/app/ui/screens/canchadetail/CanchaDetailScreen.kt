package com.onclick.app.ui.screens.canchadetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.BloqueHorarioDto
import com.onclick.app.data.model.PaymentMethods
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.ErrorState
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.LoadingState
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.components.OnclickTextField
import com.onclick.app.ui.theme.OnclickAccent
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickOnAccent
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary
import com.onclick.app.ui.theme.StatusMaintenanceBg
import com.onclick.app.ui.theme.StatusMaintenanceBorder
import com.onclick.app.ui.theme.StatusMaintenanceText
import com.onclick.app.ui.theme.StatusNeutralBg
import com.onclick.app.ui.theme.StatusNeutralText
import com.onclick.app.ui.theme.StatusSuccessText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CanchaDetailScreen(
    viewModel: CanchaDetailViewModel,
    onBack: () -> Unit,
    onGoToReservas: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnclickBackground)
            .imePadding()
    ) {
        Surface(
            color = OnclickPrimary,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, enabled = !state.isSubmitting) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.canchaNombre,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${state.sede} · ${Formatters.formatCop(state.precioHora)}/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = viewModel::loadDisponibilidad,
                    enabled = !state.isLoadingSlots && !state.isSubmitting
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Actualizar disponibilidad",
                        tint = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selector de fecha y duración
            OnclickCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. Fecha y duración",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnclickPrimary
                    )
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = OnclickBackground,
                        border = BorderStroke(1.dp, OnclickOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = OnclickPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Formatters.formatIsoDateReadable(state.selectedFecha),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Toca para cambiar la fecha",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Text(
                        text = "Duración de la reserva",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnclickTextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..6).forEach { hours ->
                            val selected = state.selectedDuracion == hours
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onDuracionSelected(hours) },
                                label = { Text("${hours} h") },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OnclickPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = OnclickSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = OnclickOutline,
                                    selectedBorderColor = OnclickPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Horarios disponibles
            OnclickCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. Horario (06:00 – 22:00)",
                            style = MaterialTheme.typography.titleSmall,
                            color = OnclickPrimary
                        )
                        Text(
                            text = "${state.availableSlots.size} libres",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccessText
                        )
                    }

                    when {
                        state.isLoadingSlots -> LoadingState(message = "Consultando horarios reales...")
                        state.slotsError != null -> ErrorState(
                            message = state.slotsError.orEmpty(),
                            onRetry = viewModel::loadDisponibilidad
                        )
                        else -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                state.bloques.forEach { bloque ->
                                    SlotChip(
                                        bloque = bloque,
                                        selected = state.selectedHoraInicio == bloque.horaInicio,
                                        onClick = { viewModel.onSlotSelected(bloque.horaInicio) }
                                    )
                                }
                            }
                            if (state.availableSlots.isEmpty()) {
                                InfoBanner(
                                    message = "No quedan bloques libres para ${state.selectedDuracion} h en esta fecha. Prueba otra duración o día.",
                                    tone = BannerTone.WARNING
                                )
                            }
                        }
                    }
                }
            }

            // Método de pago
            OnclickCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "3. Método de pago",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnclickPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethods.all.forEach { metodo ->
                            val selected = state.selectedMetodoPago == metodo
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onMetodoPagoSelected(metodo) },
                                label = { Text(metodo) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OnclickAccent,
                                    selectedLabelColor = OnclickOnAccent,
                                    containerColor = OnclickSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = OnclickOutline,
                                    selectedBorderColor = OnclickAccent
                                )
                            )
                        }
                    }
                    if (state.isDigitalPayment) {
                        InfoBanner(
                            message = "El backend registra los métodos digitales como pago simulado aprobado al crear la reserva.",
                            tone = BannerTone.INFO
                        )
                        OnclickTextField(
                            value = state.referenciaPago,
                            onValueChange = viewModel::onReferenciaChange,
                            label = "Referencia de pago (opcional)",
                            placeholder = "Ej: COMP-123456",
                            enabled = !state.isSubmitting
                        )
                    } else {
                        Text(
                            text = "Pago en sede: la reserva quedará confirmada con pago en estado Pendiente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnclickTextSecondary
                        )
                    }
                }
            }

            if (!state.submitError.isNullOrBlank()) {
                InfoBanner(message = state.submitError.orEmpty(), tone = BannerTone.ERROR)
                if (state.conflictSuggestions.isNotEmpty()) {
                    Text(
                        text = "Horarios alternativos disponibles:",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnclickTextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.conflictSuggestions.forEach { slot ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.onSlotSelected(slot.horaInicio) },
                                label = { Text("${slot.horaInicio} - ${slot.horaFin}") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Barra inferior fija con total y CTA
        Surface(
            color = OnclickSurface,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total estimado (${state.selectedDuracion} h)",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnclickTextSecondary
                        )
                        Text(
                            text = Formatters.formatCop(state.totalEstimado),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = OnclickPrimary
                        )
                    }
                    if (state.selectedHoraInicio != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = OnclickPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.selectedHoraInicio} – ${Formatters.addHoursToSlot(state.selectedHoraInicio!!, state.selectedDuracion)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnclickTextPrimary
                            )
                        }
                    }
                }
                OnclickPrimaryButton(
                    text = if (state.isSubmitting) "Reservando..." else "Confirmar reserva",
                    loading = state.isSubmitting,
                    enabled = state.selectedHoraInicio != null && !state.isLoadingSlots,
                    onClick = viewModel::submitReserva,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showDatePicker) {
        val todayUtc = remember { Formatters.todayStartUtcMillis() }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtc,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.onFechaSelected(Formatters.millisToIsoDate(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = OnclickPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = OnclickTextSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    state.createdReserva?.let { reserva ->
        AlertDialog(
            onDismissRequest = {
                viewModel.dismissSuccessDialog()
                onGoToReservas()
            },
            containerColor = OnclickSurface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccessText,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text("¡Reserva confirmada!", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = state.createdMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Comprobante: ${reserva.codigoComprobante ?: "—"}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = OnclickPrimary
                    )
                    Text(
                        text = "Fecha: ${Formatters.formatIsoDateTime(reserva.fechaReserva)} (${reserva.duracion} h)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Total: ${Formatters.formatCop(reserva.totalPrecio)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    reserva.pago?.let { pago ->
                        Text(
                            text = "Pago: ${pago.metodoPago} · ${pago.estadoPago}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissSuccessDialog()
                        onGoToReservas()
                    }
                ) {
                    Text("Ver mis reservas", color = OnclickPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SlotChip(
    bloque: BloqueHorarioDto,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isAvailable = bloque.estado.equals("disponible", ignoreCase = true)
    val isMaintenance = bloque.estado.equals("mantenimiento", ignoreCase = true)

    val (bg, border, textColor, decoration) = when {
        selected -> Quad(OnclickPrimary, OnclickPrimary, Color.White, TextDecoration.None)
        isAvailable -> Quad(OnclickSurface, OnclickOutline, OnclickTextPrimary, TextDecoration.None)
        isMaintenance -> Quad(StatusMaintenanceBg, StatusMaintenanceBorder, StatusMaintenanceText, TextDecoration.None)
        else -> Quad(StatusNeutralBg, StatusNeutralBg, StatusNeutralText, TextDecoration.LineThrough)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .width(104.dp)
            .clickable(enabled = isAvailable, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = bloque.horaInicio,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                textDecoration = decoration
            )
            Text(
                text = when {
                    selected -> "Elegido"
                    isAvailable -> "Libre"
                    else -> bloque.motivoBloqueo ?: bloque.estado.replaceFirstChar { it.uppercase() }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White.copy(alpha = 0.88f) else textColor.copy(alpha = 0.85f)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
