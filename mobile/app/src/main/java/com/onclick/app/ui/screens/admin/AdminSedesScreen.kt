package com.onclick.app.ui.screens.admin

import androidx.compose.foundation.background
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
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.CentroRequest
import com.onclick.app.data.model.MunicipioDto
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
fun AdminSedesScreen(
    viewModel: AdminSedesViewModel,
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
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Nueva sede")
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
                            text = "Gestionar Sedes",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Crear, editar, activar o eliminar centros deportivos",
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
                    state.isLoading && state.sedes.isEmpty() -> LoadingState(message = "Cargando sedes...")
                    state.sedes.isEmpty() -> EmptyState(
                        title = "Sin sedes registradas",
                        subtitle = "Toca el botón + para registrar tu primera sede deportiva."
                    )
                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.sedes, key = { it.id }) { sede ->
                            AdminSedeCard(
                                sede = sede,
                                busy = state.isSaving,
                                onEdit = { viewModel.openEditDialog(sede) },
                                onToggle = { viewModel.toggleEstado(sede) },
                                onDelete = { viewModel.requestDelete(sede) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (state.showFormDialog) {
        SedeFormDialog(
            initial = state.editingCentro,
            municipios = state.municipios,
            isSaving = state.isSaving,
            errorMessage = state.formError,
            onDismiss = viewModel::dismissFormDialog,
            onSave = viewModel::saveCentro
        )
    }

    state.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteDialog,
            containerColor = OnclickSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Eliminar sede", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar la sede '${target.nombre}'? Si tiene canchas asociadas se desactivará para conservar el historial de reservas y pagos.",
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
private fun AdminSedeCard(
    sede: CentroDeportivoDto,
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
                    text = sede.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnclickTextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(text = if (sede.activo) "Activa" else "Inactiva")
            }
            Text(
                text = listOfNotNull(sede.ciudad, sede.departamento).joinToString(" · ").ifBlank { "Sin ubicación" },
                style = MaterialTheme.typography.bodySmall,
                color = OnclickPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Dirección: ${sede.direccion}\nTeléfono: ${sede.telefono ?: "—"}\nCanchas: ${sede.numeroCanchas} · Parqueadero: ${sede.parqueadero?.replaceFirstChar { it.uppercase() } ?: "No"}",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggle, enabled = !busy) {
                    Text(
                        text = if (sede.activo) "Desactivar" else "Activar",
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
private fun SedeFormDialog(
    initial: CentroDeportivoDto?,
    municipios: List<MunicipioDto>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CentroRequest) -> Unit
) {
    var nombre by remember { mutableStateOf(initial?.nombre.orEmpty()) }
    var direccion by remember { mutableStateOf(initial?.direccion.orEmpty()) }
    var telefono by remember { mutableStateOf(initial?.telefono.orEmpty()) }
    var numeroCanchas by remember { mutableStateOf((initial?.numeroCanchas ?: 1).toString()) }
    var descripcion by remember { mutableStateOf(initial?.descripcion.orEmpty()) }
    var parqueadero by remember { mutableStateOf(initial?.parqueadero ?: "si") }
    var activo by remember { mutableStateOf(initial?.activo ?: true) }
    var selectedMunicipioId by remember {
        mutableStateOf(initial?.municipioId ?: municipios.firstOrNull()?.id ?: 0)
    }
    var munExpanded by remember { mutableStateOf(false) }
    var munSearch by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val selectedMunicipioLabel = municipios.firstOrNull { it.id == selectedMunicipioId }?.displayLabel
        ?: initial?.ciudad
        ?: "Selecciona un municipio"

    val filteredMunicipios = remember(municipios, munSearch) {
        if (munSearch.isBlank()) municipios.take(40)
        else municipios.filter {
            it.nombre.contains(munSearch, ignoreCase = true) ||
                (it.departamento?.contains(munSearch, ignoreCase = true) == true)
        }.take(40)
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = OnclickSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initial == null) "Nueva sede" else "Editar sede",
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
                OnclickTextField(value = nombre, onValueChange = { nombre = it }, label = "Nombre *", enabled = !isSaving)
                OnclickTextField(value = direccion, onValueChange = { direccion = it }, label = "Dirección *", enabled = !isSaving)
                OnclickTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = "Teléfono *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    enabled = !isSaving
                )
                OnclickTextField(
                    value = numeroCanchas,
                    onValueChange = { numeroCanchas = it.filter(Char::isDigit) },
                    label = "Número de canchas *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !isSaving
                )
                ExposedDropdownMenuBox(
                    expanded = munExpanded,
                    onExpandedChange = { if (!isSaving) munExpanded = !munExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedMunicipioLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Municipio *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = munExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = munExpanded,
                        onDismissRequest = { munExpanded = false }
                    ) {
                        OutlinedTextField(
                            value = munSearch,
                            onValueChange = { munSearch = it },
                            placeholder = { Text("Buscar ciudad...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        filteredMunicipios.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.displayLabel) },
                                onClick = {
                                    selectedMunicipioId = m.id
                                    munExpanded = false
                                    munSearch = ""
                                }
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("¿Tiene parqueadero?", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = parqueadero == "si",
                        onCheckedChange = { parqueadero = if (it) "si" else "no" },
                        enabled = !isSaving
                    )
                }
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
                        Text("Sede activa", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = activo, onCheckedChange = { activo = it }, enabled = !isSaving)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val num = numeroCanchas.toIntOrNull() ?: 0
                    when {
                        nombre.trim().isEmpty() -> localError = "Ingresa el nombre de la sede."
                        direccion.trim().isEmpty() -> localError = "Ingresa la dirección."
                        telefono.trim().isEmpty() -> localError = "Ingresa el teléfono."
                        num < 1 -> localError = "Número de canchas debe ser al menos 1."
                        selectedMunicipioId <= 0 -> localError = "Selecciona un municipio."
                        else -> {
                            localError = null
                            onSave(
                                CentroRequest(
                                    nombre = nombre.trim(),
                                    direccion = direccion.trim(),
                                    telefono = telefono.trim(),
                                    numeroCanchas = num,
                                    municipioId = selectedMunicipioId,
                                    descripcion = descripcion.trim().takeIf { it.isNotEmpty() },
                                    parqueadero = parqueadero,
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
