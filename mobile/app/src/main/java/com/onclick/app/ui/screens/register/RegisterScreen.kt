package com.onclick.app.ui.screens.register

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.data.model.MunicipioCatalog
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.components.OnclickTextField
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    onBack: () -> Unit,
    onRegisterSuccess: (email: String, message: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val successEvent by viewModel.successEvent.collectAsStateWithLifecycle()
    var municipioExpanded by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }

    LaunchedEffect(successEvent) {
        successEvent?.let {
            viewModel.consumeSuccessEvent()
            onRegisterSuccess(it.email, it.message)
        }
    }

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
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, enabled = !state.isLoading) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = "Crear cuenta",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Registro público con rol Usuario",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.generalError.isNullOrBlank()) {
                InfoBanner(message = state.generalError.orEmpty(), tone = BannerTone.ERROR)
            }

            OnclickCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Datos personales",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnclickPrimary
                    )

                    OnclickTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Primer nombre *",
                        leadingIcon = Icons.Outlined.Person,
                        errorText = state.fieldErrors["name"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OnclickTextField(
                        value = state.senombre,
                        onValueChange = viewModel::onSenombreChange,
                        label = "Segundo nombre (opcional)",
                        errorText = state.fieldErrors["senombre"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OnclickTextField(
                        value = state.apellido,
                        onValueChange = viewModel::onApellidoChange,
                        label = "Primer apellido *",
                        errorText = state.fieldErrors["apellido"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OnclickTextField(
                        value = state.seapellido,
                        onValueChange = viewModel::onSeapellidoChange,
                        label = "Segundo apellido (opcional)",
                        errorText = state.fieldErrors["seapellido"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OnclickTextField(
                        value = state.telefono,
                        onValueChange = viewModel::onTelefonoChange,
                        label = "Teléfono *",
                        placeholder = "3001234567",
                        leadingIcon = Icons.Outlined.Phone,
                        errorText = state.fieldErrors["telefono"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        )
                    )

                    OnclickTextField(
                        value = state.direccion,
                        onValueChange = viewModel::onDireccionChange,
                        label = "Dirección *",
                        placeholder = "Calle 5 # 34-00",
                        leadingIcon = Icons.Outlined.Home,
                        errorText = state.fieldErrors["direccion"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    // Selector temporal de municipios (IDs reales del seeder Colombia)
                    ExposedDropdownMenuBox(
                        expanded = municipioExpanded,
                        onExpandedChange = { if (!state.isLoading) municipioExpanded = !municipioExpanded }
                    ) {
                        OutlinedTextField(
                            value = state.selectedMunicipio.displayLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Municipio *") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationCity,
                                    contentDescription = null,
                                    tint = OnclickPrimary
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = municipioExpanded) },
                            isError = state.fieldErrors.containsKey("municipio_id"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OnclickPrimary,
                                unfocusedBorderColor = OnclickOutline,
                                focusedContainerColor = OnclickSurface,
                                unfocusedContainerColor = OnclickSurface,
                                errorBorderColor = OnclickError
                            ),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = municipioExpanded,
                            onDismissRequest = { municipioExpanded = false }
                        ) {
                            MunicipioCatalog.items.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayLabel) },
                                    onClick = {
                                        viewModel.onMunicipioSelected(option)
                                        municipioExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (state.fieldErrors.containsKey("municipio_id")) {
                        Text(
                            text = state.fieldErrors["municipio_id"].orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnclickError,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    } else {
                        Text(
                            text = "Lista temporal con ciudades principales (IDs de los seeders).",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnclickTextSecondary,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }

            OnclickCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Acceso seguro",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnclickPrimary
                    )

                    OnclickTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        label = "Correo electrónico *",
                        placeholder = "carlos@ejemplo.com",
                        leadingIcon = Icons.Outlined.Email,
                        errorText = state.fieldErrors["email"],
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )

                    OnclickTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Contraseña *",
                        leadingIcon = Icons.Outlined.Lock,
                        errorText = state.fieldErrors["password"],
                        enabled = !state.isLoading,
                        supportingHint = "Mínimo 8 caracteres, mayúscula, minúscula y número.",
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Ocultar" else "Mostrar",
                                    tint = OnclickTextSecondary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        )
                    )

                    OnclickTextField(
                        value = state.passwordConfirmation,
                        onValueChange = viewModel::onPasswordConfirmationChange,
                        label = "Confirmar contraseña *",
                        leadingIcon = Icons.Outlined.Lock,
                        errorText = state.fieldErrors["password_confirmation"],
                        enabled = !state.isLoading,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )
                }
            }

            OnclickPrimaryButton(
                text = if (state.isLoading) "Creando cuenta..." else "Registrarme",
                loading = state.isLoading,
                onClick = viewModel::submitRegister,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
