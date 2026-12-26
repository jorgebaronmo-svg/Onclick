package com.onclick.app.ui.screens.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.BuildConfig
import com.onclick.app.data.model.UserRole
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickOutlinedButton
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.components.StatusBadge
import com.onclick.app.ui.theme.OnclickAccent
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickOnAccent
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onOpenAdminDashboard: () -> Unit = {},
    onOpenAdminSedes: () -> Unit = {},
    onOpenAdminCanchas: () -> Unit = {},
    onLoggedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loggedOut by viewModel.loggedOut.collectAsStateWithLifecycle()

    LaunchedEffect(loggedOut) {
        if (loggedOut) onLoggedOut()
    }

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
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(OnclickAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.user?.initials?.ifBlank { "ON" } ?: "ON",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnclickOnAccent
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.user?.fullName?.ifBlank { "Usuario Onclick" } ?: "Usuario Onclick",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusBadge(text = state.user?.userRole?.label ?: UserRole.USUARIO.label)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.user?.userRole == UserRole.ADMINISTRADOR) {
                OnclickCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Herramientas de Administrador",
                            style = MaterialTheme.typography.titleSmall,
                            color = OnclickPrimary
                        )
                        OnclickPrimaryButton(
                            text = "Dashboard estadístico",
                            onClick = onOpenAdminDashboard,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OnclickOutlinedButton(
                                text = "Sedes",
                                onClick = onOpenAdminSedes,
                                modifier = Modifier.weight(1f)
                            )
                            OnclickOutlinedButton(
                                text = "Canchas",
                                onClick = onOpenAdminCanchas,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OnclickCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Datos de la cuenta",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnclickPrimary
                    )
                    ProfileRow(
                        icon = Icons.Outlined.Email,
                        label = "Correo electrónico",
                        value = state.user?.email ?: "—"
                    )
                    HorizontalDivider(color = OnclickOutline.copy(alpha = 0.5f))
                    ProfileRow(
                        icon = Icons.Outlined.Phone,
                        label = "Teléfono",
                        value = state.user?.telefono?.ifBlank { "—" } ?: "—"
                    )
                    HorizontalDivider(color = OnclickOutline.copy(alpha = 0.5f))
                    ProfileRow(
                        icon = Icons.Outlined.Home,
                        label = "Dirección",
                        value = state.user?.direccion?.ifBlank { "—" } ?: "—"
                    )
                }
            }

            OnclickOutlinedButton(
                text = if (state.isLoggingOut) "Cerrando sesión..." else "Cerrar sesión",
                onClick = viewModel::openLogoutDialog,
                enabled = !state.isLoggingOut,
                borderColor = OnclickError,
                contentColor = OnclickError,
                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                modifier = Modifier.fillMaxWidth()
            )

            if (BuildConfig.DEBUG) {
                OnclickCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.BugReport,
                                contentDescription = null,
                                tint = OnclickPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Diagnóstico local (Debug)",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnclickPrimary
                            )
                        }
                        Text(
                            text = "URL base activa:\n${BuildConfig.API_BASE_URL}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnclickTextSecondary
                        )
                        OnclickPrimaryButton(
                            text = if (state.isCheckingHealth) "Probando conexión..." else "Probar conexión con API",
                            loading = state.isCheckingHealth,
                            onClick = viewModel::checkApiHealth,
                            modifier = Modifier.fillMaxWidth()
                        )
                        state.healthResult?.let { result ->
                            val httpText = result.httpCode?.let { "HTTP $it" } ?: "Sin respuesta HTTP"
                            InfoBanner(
                                message = "$httpText · ${result.latencyMs} ms\n${result.statusText}",
                                tone = if (result.isSuccess) BannerTone.SUCCESS else BannerTone.ERROR
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissLogoutDialog,
            containerColor = OnclickSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Cerrar sesión", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "¿Deseas cerrar tu sesión en este dispositivo? Tendrás que volver a ingresar con tu código 2FA la próxima vez.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmLogout) {
                    Text("Cerrar sesión", color = OnclickError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissLogoutDialog) {
                    Text("Cancelar", color = OnclickTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OnclickPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = OnclickTextSecondary)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, color = OnclickTextPrimary)
        }
    }
}
