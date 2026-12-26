package com.onclick.app.ui.screens.reservas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.ReservaDto
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.ConfirmCancelReservaDialog
import com.onclick.app.ui.components.EmptyState
import com.onclick.app.ui.components.ErrorState
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.LoadingState
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickOutlinedButton
import com.onclick.app.ui.components.StatusBadge
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

private val RESERVA_FILTER_OPTIONS = listOf(
    null to "Todas",
    "confirmada" to "Confirmadas",
    "pendiente" to "Pendientes",
    "cancelada" to "Canceladas",
    "finalizada" to "Finalizadas"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservasScreen(
    viewModel: ReservasViewModel,
    onExploreCanchas: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnclickBackground)
    ) {
        Surface(
            color = OnclickPrimary,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mis reservas",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Consulta comprobantes y gestiona cancelaciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = { viewModel.loadReservas(isRefresh = true) }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Actualizar reservas",
                        tint = Color.White
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadReservas(isRefresh = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RESERVA_FILTER_OPTIONS) { (value, label) ->
                            val selected = state.selectedEstado == value
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectEstado(value) },
                                label = { Text(label) },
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

                if (!state.feedbackMessage.isNullOrBlank()) {
                    item {
                        InfoBanner(message = state.feedbackMessage.orEmpty(), tone = BannerTone.SUCCESS)
                    }
                }

                when {
                    state.isLoading -> item { LoadingState(message = "Cargando tus reservas...") }
                    state.errorMessage != null && state.reservas.isEmpty() -> item {
                        ErrorState(
                            message = state.errorMessage.orEmpty(),
                            isNetwork = state.isNetworkError,
                            onRetry = { viewModel.loadReservas(isRefresh = false) }
                        )
                    }
                    state.reservas.isEmpty() -> item {
                        EmptyState(
                            title = "Aún no tienes reservas",
                            subtitle = "Explora las canchas disponibles y agenda tu próximo partido.",
                            icon = Icons.Outlined.CalendarMonth,
                            actionText = "Ver canchas",
                            onAction = onExploreCanchas
                        )
                    }
                    else -> {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                InfoBanner(message = state.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                            }
                        }
                        items(state.reservas, key = { it.id }) { reserva ->
                            ReservaCard(
                                reserva = reserva,
                                onCancel = { viewModel.openCancelDialog(reserva) }
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    state.cancelTarget?.let { target ->
        ConfirmCancelReservaDialog(
            codigoComprobante = target.codigoComprobante,
            loading = state.cancelLoading,
            errorMessage = state.cancelError,
            onDismiss = viewModel::dismissCancelDialog,
            onConfirm = viewModel::confirmCancel
        )
    }
}

@Composable
private fun ReservaCard(
    reserva: ReservaDto,
    onCancel: () -> Unit
) {
    val isCancelled = reserva.estado.equals("cancelada", ignoreCase = true)
    val isFinished = reserva.estado.equals("finalizada", ignoreCase = true)

    OnclickCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reserva.codigoComprobante ?: "Reserva #${reserva.id}",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnclickPrimary,
                    fontWeight = FontWeight.Bold
                )
                StatusBadge(text = reserva.estado)
            }

            Text(
                text = reserva.canchaNombre ?: "Cancha #${reserva.canchaId}",
                style = MaterialTheme.typography.titleMedium,
                color = OnclickTextPrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = OnclickTextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = listOfNotNull(reserva.sede, reserva.ciudad).joinToString(" · ").ifBlank { "Sede Onclick" },
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = OnclickTextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${Formatters.formatIsoDateTime(reserva.fechaReserva)} · ${reserva.duracion} h",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider(color = OnclickOutline.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnclickTextSecondary
                    )
                    Text(
                        text = Formatters.formatCop(reserva.totalPrecio),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnclickTextPrimary
                    )
                }
                reserva.pago?.let { pago ->
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                tint = OnclickTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = pago.metodoPago,
                                style = MaterialTheme.typography.labelMedium,
                                color = OnclickTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        StatusBadge(text = pago.estadoPago)
                    }
                }
            }

            if (!reserva.pago?.codigoTransaccion.isNullOrBlank()) {
                Text(
                    text = "Transacción: ${reserva.pago?.codigoTransaccion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnclickTextSecondary
                )
            }

            if (isCancelled && !reserva.motivoCancelacion.isNullOrBlank()) {
                InfoBanner(
                    message = "Motivo: ${reserva.motivoCancelacion}",
                    tone = BannerTone.ERROR
                )
            }

            if (!isCancelled && !isFinished) {
                OnclickOutlinedButton(
                    text = "Cancelar reserva",
                    onClick = onCancel,
                    borderColor = OnclickError,
                    contentColor = OnclickError,
                    leadingIcon = Icons.Outlined.Cancel,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
