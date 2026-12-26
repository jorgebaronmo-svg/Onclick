package com.onclick.app.ui.screens.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CanchaRequest
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.EmptyState
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.LoadingState
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickTextField
import com.onclick.app.ui.components.StatusBadge
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

@Composable
fun AdminCanchasScreen(
    viewModel: AdminCanchasViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = OnclickBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openCreateDialog,
                containerColor = OnclickPrimary,
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Nueva cancha")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Surface(
                color = OnclickPrimary,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "Gestionar Canchas",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Crear, editar, mantenimiento o eliminar canchas",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.sedes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedSedeFilterId == null,
                            onClick = { viewModel.loadAll(null) },
                            label = { Text("Todas") }
                        )
                        state.sedes.forEach { sede ->
                            FilterChip(
                                selected = state.selectedSedeFilterId == sede.id,
                                onClick = { viewModel.loadAll(sede.id) },
                                label = { Text(sede.nombre) }
                            )
                        }
                    }
                }

                if (!state.feedbackMessage.isNullOrBlank()) {
                    InfoBanner(
                        message = state.feedbackMessage.orEmpty(),
                        tone = when {
                            state.isFeedbackError -> BannerTone.ERROR
                            state.isFeedbackWarning -> BannerTone.WARNING
                            else -> BannerTone.SUCCESS
                        }
                    )
                }

                when {
                    state.isLoading && state.canchas.isEmpty() -> LoadingState(message = "Cargando canchas...")
                    state.canchas.isEmpty() -> EmptyState(
                        title = "Sin canchas registradas",
                        subtitle = "Toca el botón + para agregar una cancha."
                    )
                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.canchas, key = { it.id }) { cancha ->
                            AdminCanchaCard(
                                cancha = cancha,
                                busy = state.isSaving,
                                onEdit = { viewModel.openEditDialog(cancha) },
                                onToggle = { viewModel.toggleEstado(cancha) },
                                onDelete = { viewModel.requestDelete(cancha) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (state.showFormDialog) {
        CanchaFormDialog(
            initial = state.editingCancha,
            sedes = state.sedes,
            isSaving = state.isSaving,
            errorMessage = state.formError,
            onDismiss = viewModel::dismissFormDialog,
            onSave = viewModel::saveCancha
        )
    }

    state.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteDialog,
            containerColor = OnclickSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Eliminar cancha", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar la cancha '${target.nombre}'? Si tiene reservas asociadas se desactivará para conservar el historial y los pagos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnclickTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete, enabled = !state.isSaving) {
                    Text("Eliminar", color = OnclickError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteDialog) {
                    Text("Cancelar", color = OnclickTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminCanchaCard(
    cancha: CanchaDto,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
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
                    text = cancha.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnclickTextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(text = if (cancha.activo) "Activa" else "Mantenimiento")
            }
            Text(
                text = "${cancha.sede ?: "Sin sede"} · ${Formatters.formatCop(cancha.precio)} / hora",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickPrimary,
                fontWeight = FontWeight.SemiBold
            )
            if (!cancha.descripcion.isNullOrBlank()) {
                Text(
                    text = cancha.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnclickTextSecondary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggle, enabled = !busy) {
                    Text(
                        text = if (cancha.activo) "Mantenimiento" else "Activar",
                        color = OnclickPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onEdit, enabled = !busy) {
                    Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Editar", tint = OnclickPrimary)
                }
                IconButton(onClick = onDelete, enabled = !busy) {
                    Icon(imageVector = Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = OnclickError)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CanchaFormDialog(
    initial: CanchaDto?,
    sedes: List<CentroDeportivoDto>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CanchaRequest) -> Unit
) {
    var selectedSedeId by remember {
        mutableStateOf(initial?.centroDeportivoId ?: sedes.firstOrNull()?.id ?: 0)
    }
    var nombre by remember { mutableStateOf(initial?.nombre.orEmpty()) }
    var precio by remember { mutableStateOf((initial?.precio ?: 80000).toString()) }
    var descripcion by remember { mutableStateOf(initial?.descripcion.orEmpty()) }
    var activo by remember { mutableStateOf(initial?.activo ?: true) }
    var sedeExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val selectedSedeName = sedes.firstOrNull { it.id == selectedSedeId }?.nombre
        ?: initial?.sede
        ?: "Selecciona una sede"

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = OnclickSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initial == null) "Nueva cancha" else "Editar cancha",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!localError.isNullOrBlank() || !errorMessage.isNullOrBlank()) {
                    InfoBanner(message = localError ?: errorMessage.orEmpty(), tone = BannerTone.ERROR)
                }
                ExposedDropdownMenuBox(
                    expanded = sedeExpanded,
                    onExpandedChange = { if (!isSaving) sedeExpanded = !sedeExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedSedeName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sede deportiva *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sedeExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = sedeExpanded,
                        onDismissRequest = { sedeExpanded = false }
                    ) {
                        sedes.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.nombre) },
                                onClick = {
                                    selectedSedeId = s.id
                                    sedeExpanded = false
                                }
                            )
                        }
                    }
                }
                OnclickTextField(value = nombre, onValueChange = { nombre = it }, label = "Nombre de la cancha *", enabled = !isSaving)
                OnclickTextField(
                    value = precio,
                    onValueChange = { precio = it.filter(Char::isDigit) },
                    label = "Precio por hora (COP) *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !isSaving
                )
                OnclickTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = "Descripción (opcional)",
                    singleLine = false,
                    maxLines = 3,
                    enabled = !isSaving
                )
                if (initial != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancha activa", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = activo, onCheckedChange = { activo = it }, enabled = !isSaving)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val priceVal = precio.toIntOrNull() ?: 0
                    when {
                        selectedSedeId <= 0 -> localError = "Selecciona una sede deportiva."
                        nombre.trim().isEmpty() -> localError = "Ingresa el nombre de la cancha."
                        priceVal < 1000 -> localError = "El precio mínimo es \$1.000 COP."
                        else -> {
                            localError = null
                            onSave(
                                CanchaRequest(
                                    centroDeportivoId = selectedSedeId,
                                    nombre = nombre.trim(),
                                    precio = priceVal,
                                    descripcion = descripcion.trim().takeIf { it.isNotEmpty() },
                                    activo = activo
                                )
                            )
                        }
                    }
                }
            ) {
                Text(if (isSaving) "Guardando..." else "Guardar", color = OnclickPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar", color = OnclickTextSecondary)
            }
        }
    )
}
