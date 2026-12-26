package com.onclick.app.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.OnclickBrandBadge
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.components.OnclickTextField
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextSecondary

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    prefilledEmail: String? = null,
    infoMessage: String? = null,
    onNavigateRegister: () -> Unit,
    onNavigateOtp: (PendingOtpNavigation) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingOtp by viewModel.navigateToOtp.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(prefilledEmail, infoMessage) {
        if (!prefilledEmail.isNullOrBlank() || !infoMessage.isNullOrBlank()) {
            viewModel.applyPrefilledEmail(prefilledEmail, infoMessage)
        }
    }

    LaunchedEffect(pendingOtp) {
        pendingOtp?.let {
            viewModel.consumeOtpNavigation()
            onNavigateOtp(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnclickBackground)
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        // Cabecera verde Onclick
        Surface(
            color = OnclickPrimary,
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                OnclickBrandBadge()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Bienvenido de nuevo",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Inicia sesión para reservar tu cancha sintética en segundos. Te enviaremos un código de verificación por correo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                InfoBanner(
                    message = state.bannerMessage.orEmpty(),
                    tone = if (state.bannerIsError) BannerTone.ERROR else BannerTone.SUCCESS
                )
            }

            OnclickCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OnclickTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        label = "Correo electrónico",
                        placeholder = "jugador@ejemplo.com",
                        leadingIcon = Icons.Outlined.Email,
                        errorText = state.emailError,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )

                    OnclickTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Contraseña",
                        placeholder = "Tu contraseña",
                        leadingIcon = Icons.Outlined.Lock,
                        errorText = state.passwordError,
                        enabled = !state.isLoading,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                    tint = OnclickTextSecondary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.submitLogin()
                            }
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = viewModel::openForgotPassword,
                            enabled = !state.isLoading
                        ) {
                            Text(
                                text = "¿Olvidaste tu contraseña?",
                                color = OnclickPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OnclickPrimaryButton(
                        text = if (state.isLoading) "Enviando código..." else "Iniciar sesión",
                        loading = state.isLoading,
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.submitLogin()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "¿Aún no tienes cuenta?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnclickTextSecondary
                )
                TextButton(onClick = onNavigateRegister, enabled = !state.isLoading) {
                    Text(
                        text = "Crear cuenta",
                        color = OnclickPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Nota: si es el primer acceso en unos minutos, el servidor puede tardar hasta 45 segundos en responder mientras despierta.",
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.showForgotDialog) {
        ForgotPasswordDialog(
            state = state,
            onDismiss = viewModel::dismissForgotPassword,
            onEmailChange = viewModel::onForgotEmailChange,
            onCodeChange = viewModel::onForgotCodeChange,
            onNewPasswordChange = viewModel::onForgotNewPasswordChange,
            onConfirmPasswordChange = viewModel::onForgotConfirmPasswordChange,
            onSendCode = viewModel::sendForgotCode,
            onResetPassword = viewModel::submitPasswordReset
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    state: LoginUiState,
    onDismiss: () -> Unit,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onResetPassword: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!state.forgotLoading) onDismiss() },
        containerColor = OnclickSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (state.forgotStep == ForgotStep.REQUEST_CODE) "Recuperar contraseña" else "Nueva contraseña",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!state.forgotMessage.isNullOrBlank()) {
                    InfoBanner(message = state.forgotMessage, tone = BannerTone.SUCCESS)
                }
                if (!state.forgotError.isNullOrBlank()) {
                    InfoBanner(message = state.forgotError, tone = BannerTone.ERROR)
                }

                if (state.forgotStep == ForgotStep.REQUEST_CODE) {
                    Text(
                        text = "Te enviaremos un código de 6 dígitos a tu correo registrado.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OnclickTextField(
                        value = state.forgotEmail,
                        onValueChange = onEmailChange,
                        label = "Correo electrónico",
                        leadingIcon = Icons.Outlined.Email,
                        enabled = !state.forgotLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                } else {
                    OnclickTextField(
                        value = state.forgotCode,
                        onValueChange = onCodeChange,
                        label = "Código de 6 dígitos",
                        leadingIcon = Icons.Outlined.Pin,
                        enabled = !state.forgotLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OnclickTextField(
                        value = state.forgotNewPassword,
                        onValueChange = onNewPasswordChange,
                        label = "Nueva contraseña",
                        leadingIcon = Icons.Outlined.Lock,
                        enabled = !state.forgotLoading,
                        visualTransformation = PasswordVisualTransformation(),
                        supportingHint = "Mín. 8 caracteres, mayúscula, minúscula y número."
                    )
                    OnclickTextField(
                        value = state.forgotConfirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        label = "Confirmar contraseña",
                        leadingIcon = Icons.Outlined.Lock,
                        enabled = !state.forgotLoading,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            }
        },
        confirmButton = {
            val isRequest = state.forgotStep == ForgotStep.REQUEST_CODE
            TextButton(
                onClick = if (isRequest) onSendCode else onResetPassword,
                enabled = !state.forgotLoading
            ) {
                if (state.forgotLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = OnclickPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (isRequest) "Enviar código" else "Actualizar contraseña",
                    color = OnclickPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.forgotLoading) {
                Text("Cancelar", color = OnclickTextSecondary)
            }
        }
    )
}
