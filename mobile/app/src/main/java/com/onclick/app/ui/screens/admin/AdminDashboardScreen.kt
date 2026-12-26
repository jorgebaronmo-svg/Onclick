package com.onclick.app.ui.screens.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.MonthlyRevenueDto
import com.onclick.app.data.model.TopCanchaDto
import com.onclick.app.data.model.WeekdayDemandDto
import com.onclick.app.ui.components.ErrorState
import com.onclick.app.ui.components.LoadingState
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickOutlinedButton
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.theme.OnclickAccent
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickPrimaryContainer
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onOpenSedes: () -> Unit,
    onOpenCanchas: () -> Unit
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
                        text = "Panel Admin",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Estadísticas y gestión en tiempo real",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                IconButton(onClick = viewModel::loadStats, enabled = !state.isLoading) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Actualizar estadísticas",
                        tint = Color.White
                    )
                }
            }
        }

        when {
            state.isLoading && state.stats == null -> {
                LoadingState(message = "Cargando estadísticas del dashboard...")
            }
            state.errorMessage != null && state.stats == null -> {
                ErrorState(
                    message = state.errorMessage.orEmpty(),
                    onRetry = viewModel::loadStats,
                    isNetwork = state.isNetworkError
                )
            }
            else -> {
                val stats = state.stats ?: return@Column
                val kpis = stats.kpis

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Accesos rápidos CRUD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OnclickPrimaryButton(
                            text = "Sedes (${kpis.sedesTotal})",
                            leadingIcon = Icons.Outlined.Apartment,
                            onClick = onOpenSedes,
                            modifier = Modifier.weight(1f)
                        )
                        OnclickOutlinedButton(
                            text = "Canchas (${kpis.canchasTotal})",
                            leadingIcon = Icons.Outlined.SportsSoccer,
                            onClick = onOpenCanchas,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Tarjetas KPI (2x2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            title = "Ingresos del mes",
                            value = Formatters.formatCop(kpis.ingresosMesActual),
                            subtitle = "Acum.: ${Formatters.formatCop(kpis.ingresosTotalAcumulado)}",
                            valueColor = OnclickPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Reservas del mes",
                            value = kpis.reservasMesActual.toString(),
                            subtitle = "${kpis.reservasMesDesglose.confirmadas} conf. · ${kpis.reservasMesDesglose.pendientes} pend. · ${kpis.reservasMesDesglose.canceladas} canc.",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            title = "Sedes / Canchas activas",
                            value = "${kpis.sedesActivas} / ${kpis.canchasActivas}",
                            subtitle = "Total: ${kpis.sedesTotal} sedes · ${kpis.canchasTotal} canchas",
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Usuarios registrados",
                            value = kpis.usuariosTotal.toString(),
                            subtitle = "${kpis.pagosPendientes} pago(s) pend. · ${kpis.reservasHoy} hoy",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Gráfico 1: Tendencia de pagos confirmados (6 meses)
                    MonthlyRevenueChartCard(items = stats.ingresosPorMes)

                    // Gráfico 2: Canchas más solicitadas
                    TopCanchasChartCard(items = stats.canchasMasSolicitadas)

                    // Gráfico 3: Días de la semana con mayor demanda
                    WeekdayDemandChartCard(items = stats.demandaPorDia)

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color = OnclickTextPrimary,
    modifier: Modifier = Modifier
) {
    OnclickCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = OnclickTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthlyRevenueChartCard(items: List<MonthlyRevenueDto>) {
    val maxVal = items.maxOfOrNull { it.total } ?: 0.0
    OnclickCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pagos confirmados (últimos 6 meses)",
                style = MaterialTheme.typography.titleSmall,
                color = OnclickPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Solo pagos con estado Pagado",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary
            )

            if (items.isEmpty() || maxVal <= 0.0) {
                EmptyChartBox(message = "Aún no hay pagos confirmados en los últimos 6 meses.")
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(top = 6.dp)
                ) {
                    val slotWidth = size.width / items.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.56f).coerceAtMost(56f)
                    val chartBottom = size.height - 4f
                    val chartHeight = chartBottom - 8f

                    drawLine(
                        color = OnclickOutline,
                        start = Offset(0f, chartBottom),
                        end = Offset(size.width, chartBottom),
                        strokeWidth = 2f
                    )

                    items.forEachIndexed { index, item ->
                        val ratio = (item.total / maxVal).toFloat().coerceIn(0f, 1f)
                        val barH = if (item.total > 0) (ratio * chartHeight).coerceAtLeast(6f) else 0f
                        val x = index * slotWidth + (slotWidth - barWidth) / 2f
                        val y = chartBottom - barH
                        drawRoundRect(
                            color = if (index == items.lastIndex) OnclickPrimary else OnclickPrimary.copy(alpha = 0.65f),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    items.forEach { item ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnclickTextPrimary
                            )
                            Text(
                                text = if (item.total > 0) formatCompactCop(item.total) else "0",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnclickTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCanchasChartCard(items: List<TopCanchaDto>) {
    val maxCount = items.maxOfOrNull { it.reservasCount } ?: 0
    OnclickCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Canchas más solicitadas (Top 8)",
                style = MaterialTheme.typography.titleSmall,
                color = OnclickPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Reservas válidas (excluye canceladas)",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary
            )

            if (items.isEmpty() || maxCount <= 0) {
                EmptyChartBox(message = "Aún no hay reservas válidas para mostrar el ranking de canchas.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { cancha ->
                        val ratio = (cancha.reservasCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cancha.nombre,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OnclickTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cancha.sede,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnclickTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${cancha.reservasCount} res.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnclickPrimary
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                            ) {
                                drawRoundRect(
                                    color = OnclickPrimaryContainer,
                                    topLeft = Offset.Zero,
                                    size = size,
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                drawRoundRect(
                                    color = OnclickPrimary,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width * ratio, size.height),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayDemandChartCard(items: List<WeekdayDemandDto>) {
    val maxCount = items.maxOfOrNull { it.reservasCount } ?: 0
    OnclickCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Demanda por día de la semana",
                style = MaterialTheme.typography.titleSmall,
                color = OnclickPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Lunes a domingo según fecha de reserva",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary
            )

            if (items.isEmpty() || maxCount <= 0) {
                EmptyChartBox(message = "Aún no hay reservas válidas para analizar por día.")
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .padding(top = 6.dp)
                ) {
                    val slotWidth = size.width / items.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.54f).coerceAtMost(52f)
                    val chartBottom = size.height - 4f
                    val chartHeight = chartBottom - 8f

                    drawLine(
                        color = OnclickOutline,
                        start = Offset(0f, chartBottom),
                        end = Offset(size.width, chartBottom),
                        strokeWidth = 2f
                    )

                    items.forEachIndexed { index, item ->
                        val ratio = (item.reservasCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                        val barH = if (item.reservasCount > 0) (ratio * chartHeight).coerceAtLeast(6f) else 0f
                        val x = index * slotWidth + (slotWidth - barWidth) / 2f
                        val y = chartBottom - barH
                        drawRoundRect(
                            color = if (item.dayIso >= 5) OnclickAccent else OnclickPrimary,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    items.forEach { item ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnclickTextPrimary
                            )
                            Text(
                                text = item.reservasCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = OnclickTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChartBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .background(OnclickBackground, RoundedCornerShape(12.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = OnclickTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatCompactCop(amount: Double): String {
    return when {
        amount >= 1_000_000 -> String.format("%.1fM", amount / 1_000_000)
        amount >= 1_000 -> "${(amount / 1_000).toInt()}k"
        else -> amount.toInt().toString()
    }
}
