package com.onclick.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.UserRole
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.EmptyState
import com.onclick.app.ui.components.ErrorState
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.LoadingState
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.theme.OnclickAccent
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickOnAccent
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickPrimaryContainer
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSelectCancha: (CanchaDto) -> Unit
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
                        text = if (state.user != null) "Hola, ${state.user!!.name}" else "Onclick",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Elige tu sede y reserva tu próxima cancha",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = { viewModel.loadCatalog(isRefresh = true) }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Recargar sedes y canchas",
                        tint = Color.White
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadCatalog(isRefresh = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.isLoading -> LoadingState(message = "Cargando sedes y canchas...")
                state.errorMessage != null && state.centros.isEmpty() && state.canchas.isEmpty() -> {
                    ErrorState(
                        message = state.errorMessage.orEmpty(),
                        isNetwork = state.isNetworkError,
                        onRetry = { viewModel.loadCatalog(isRefresh = false) }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (state.user?.userRole == UserRole.ADMINISTRADOR) {
                            item {
                                InfoBanner(
                                    message = "Sesión de Administrador activa. Las consultas y gestión /api/admin/* aún no están habilitadas en esta app móvil.",
                                    tone = BannerTone.INFO
                                )
                            }
                        }

                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                InfoBanner(message = state.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                            }
                        }

                        if (state.ciudadesDisponibles.isNotEmpty()) {
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item {
                                        CityChip(
                                            label = "Todas",
                                            selected = state.selectedCiudad == null,
                                            onClick = { viewModel.selectCiudad(null) }
                                        )
                                    }
                                    items(state.ciudadesDisponibles) { ciudad ->
                                        CityChip(
                                            label = ciudad,
                                            selected = state.selectedCiudad == ciudad,
                                            onClick = { viewModel.selectCiudad(ciudad) }
                                        )
                                    }
                                }
                            }
                        }

                        if (state.centrosVisibles.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Sedes disponibles",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnclickTextPrimary
                                    )
                                    if (state.selectedSedeId != null) {
                                        TextButton(onClick = { viewModel.selectSede(null) }) {
                                            Text("Ver todas", color = OnclickPrimary)
                                        }
                                    }
                                }
                            }
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.centrosVisibles, key = { it.id }) { centro ->
                                        SedeCard(
                                            centro = centro,
                                            selected = state.selectedSedeId == centro.id,
                                            onClick = { viewModel.selectSede(centro.id) }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Canchas sintéticas (${state.canchasVisibles.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnclickTextPrimary
                            )
                        }

                        if (state.canchasVisibles.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "No hay canchas para este filtro",
                                    subtitle = "Prueba con otra ciudad o muestra todas las sedes.",
                                    icon = Icons.Outlined.SportsSoccer,
                                    actionText = "Mostrar todas",
                                    onAction = {
                                        viewModel.selectCiudad(null)
                                        viewModel.selectSede(null)
                                    }
                                )
                            }
                        } else {
                            items(state.canchasVisibles, key = { it.id }) { cancha ->
                                CanchaCard(
                                    cancha = cancha,
                                    onClick = { onSelectCancha(cancha) }
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = OnclickPrimary,
            selectedLabelColor = Color.White,
            containerColor = OnclickSurface,
            labelColor = OnclickTextPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = OnclickOutline,
            selectedBorderColor = OnclickPrimary
        )
    )
}

@Composable
private fun SedeCard(
    centro: CentroDeportivoDto,
    selected: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) {
        BorderStroke(2.dp, OnclickPrimary)
    } else {
        BorderStroke(1.dp, OnclickOutline.copy(alpha = 0.7f))
    }
    OnclickCard(
        onClick = onClick,
        border = border,
        modifier = Modifier.width(248.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) OnclickPrimary else OnclickPrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stadium,
                        contentDescription = null,
                        tint = if (selected) Color.White else OnclickPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = centro.nombre,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = OnclickTextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = centro.ciudad ?: "Colombia",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = centro.direccion,
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = OnclickPrimaryContainer) {
                    Text(
                        text = "${centro.numeroCanchas} canchas",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnclickPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (centro.parqueadero.equals("si", ignoreCase = true)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalParking,
                            contentDescription = null,
                            tint = OnclickPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Parqueadero",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnclickTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanchaCard(
    cancha: CanchaDto,
    onClick: () -> Unit
) {
    OnclickCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OnclickPrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsSoccer,
                    contentDescription = null,
                    tint = OnclickPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cancha.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(cancha.sede, cancha.ciudad).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnclickTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!cancha.descripcion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = cancha.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnclickTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(50), color = OnclickAccent) {
                    Text(
                        text = "${Formatters.formatCop(cancha.precio)} / hora",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnclickOnAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Ver disponibilidad",
                tint = OnclickPrimary
            )
        }
    }
}
