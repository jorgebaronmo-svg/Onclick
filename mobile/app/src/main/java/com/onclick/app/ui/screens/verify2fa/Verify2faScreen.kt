package com.onclick.app.ui.screens.verify2fa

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onclick.app.core.util.Formatters
import com.onclick.app.ui.components.BannerTone
import com.onclick.app.ui.components.InfoBanner
import com.onclick.app.ui.components.OnclickCard
import com.onclick.app.ui.components.OnclickOutlinedButton
import com.onclick.app.ui.components.OnclickPrimaryButton
import com.onclick.app.ui.theme.OnclickBackground
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickPrimaryContainer
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary

@Composable
fun Verify2faScreen(
    viewModel: Verify2faViewModel,
    onBackToLogin: () -> Unit,
    onVerified: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val authenticated by viewModel.authenticated.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(authenticated) {
        if (authenticated) onVerified()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnclickBackground)
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        Surface(
            color = OnclickPrimary,
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackToLogin, enabled = !state.isLoading) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver a iniciar sesión",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Verificación en dos pasos",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MarkEmailRead,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Revisa tu correo electrónico",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.mailSent) {
                InfoBanner(
                    message = state.infoMessage
                        ?: "No pudimos confirmar el envío del código por correo en este momento. Vuelve a iniciar sesión para solicitar uno nuevo.",
                    tone = BannerTone.WARNING
                )
            } else if (!state.infoMessage.isNullOrBlank()) {
                InfoBanner(message = state.infoMessage.orEmpty(), tone = BannerTone.SUCCESS)
            }

            if (!state.errorMessage.isNullOrBlank()) {
                InfoBanner(message = state.errorMessage.orEmpty(), tone = BannerTone.ERROR)
            }

            OnclickCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Ingresa el código de 6 dígitos",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnclickTextPrimary
                    )

                    OutlinedTextField(
                        value = state.code,
                        onValueChange = viewModel::onCodeChange,
                        placeholder = {
                            Text(
                                text = "000000",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                letterSpacing = 10.sp,
                                color = OnclickTextSecondary.copy(alpha = 0.45f)
                            )
                        },
                        textStyle = TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 10.sp,
                            textAlign = TextAlign.Center,
                            color = OnclickPrimary
                        ),
                        singleLine = true,
                        enabled = !state.isLoading && !state.isExpired,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.submitCode()
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OnclickPrimary,
                            unfocusedBorderColor = OnclickOutline,
                            focusedContainerColor = OnclickSurface,
                            unfocusedContainerColor = OnclickSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (state.isExpired) OnclickError.copy(alpha = 0.12f) else OnclickPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (state.isExpired) OnclickError else OnclickPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isExpired) {
                                    "Código vencido"
                                } else {
                                    "Vigencia restante: ${Formatters.formatCountdown(state.secondsRemaining)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.isExpired) OnclickError else OnclickPrimary
                            )
                        }
                    }

                    OnclickPrimaryButton(
                        text = if (state.isLoading) "Verificando..." else "Verificar e ingresar",
                        loading = state.isLoading,
                        enabled = !state.isExpired && state.code.length == 6,
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.submitCode()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            InfoBanner(
                message = "Revisa también Spam o Promociones. Si reenvías, usa siempre el código más reciente.",
                tone = BannerTone.INFO
            )

            OnclickOutlinedButton(
                text = when {
                    state.isResending -> "Reenviando código..."
                    state.resendCooldownSeconds > 0 -> "Reenviar código (${state.resendCooldownSeconds}s)"
                    else -> "Reenviar código"
                },
                onClick = viewModel::resendCode,
                enabled = state.canResend,
                modifier = Modifier.fillMaxWidth()
            )

            OnclickOutlinedButton(
                text = "Volver a iniciar sesión",
                onClick = onBackToLogin,
                enabled = !state.isLoading && !state.isResending,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
