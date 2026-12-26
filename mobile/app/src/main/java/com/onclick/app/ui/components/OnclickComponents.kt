package com.onclick.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onclick.app.ui.theme.OnclickAccent
import com.onclick.app.ui.theme.OnclickError
import com.onclick.app.ui.theme.OnclickErrorContainer
import com.onclick.app.ui.theme.OnclickOnAccent
import com.onclick.app.ui.theme.OnclickOutline
import com.onclick.app.ui.theme.OnclickPrimary
import com.onclick.app.ui.theme.OnclickPrimaryContainer
import com.onclick.app.ui.theme.OnclickSurface
import com.onclick.app.ui.theme.OnclickTextPrimary
import com.onclick.app.ui.theme.OnclickTextSecondary
import com.onclick.app.ui.theme.StatusNeutralBg
import com.onclick.app.ui.theme.StatusNeutralText
import com.onclick.app.ui.theme.StatusSuccessBg
import com.onclick.app.ui.theme.StatusSuccessText
import com.onclick.app.ui.theme.StatusWarningBg
import com.onclick.app.ui.theme.StatusWarningText

@Composable
fun OnclickPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = OnclickPrimary,
    contentColor: Color = Color.White,
    leadingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = OnclickPrimary.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun OnclickOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = OnclickPrimary,
    contentColor: Color = OnclickPrimary,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, if (enabled) borderColor else OnclickOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun OnclickTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    supportingHint: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it, color = OnclickTextSecondary.copy(alpha = 0.7f)) } },
            enabled = enabled,
            singleLine = singleLine,
            maxLines = maxLines,
            isError = !errorText.isNullOrBlank(),
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = OnclickPrimary) }
            },
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OnclickPrimary,
                unfocusedBorderColor = OnclickOutline,
                focusedLabelColor = OnclickPrimary,
                unfocusedLabelColor = OnclickTextSecondary,
                focusedContainerColor = OnclickSurface,
                unfocusedContainerColor = OnclickSurface,
                disabledContainerColor = OnclickSurface.copy(alpha = 0.7f),
                errorBorderColor = OnclickError,
                errorLabelColor = OnclickError,
                cursorColor = OnclickPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = OnclickError,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        } else if (!supportingHint.isNullOrBlank()) {
            Text(
                text = supportingHint,
                style = MaterialTheme.typography.bodySmall,
                color = OnclickTextSecondary,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun OnclickBrandBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = OnclickAccent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.SportsSoccer,
                contentDescription = null,
                tint = OnclickOnAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "ONCLICK",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = OnclickOnAccent
            )
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val normalized = text.trim().lowercase()
    val (bg, fg) = when {
        normalized in listOf("confirmada", "pagado", "disponible", "activa", "activo", "usuario", "ok") ->
            StatusSuccessBg to StatusSuccessText
        normalized in listOf("pendiente", "administrador") ->
            StatusWarningBg to StatusWarningText
        normalized in listOf("cancelada", "inactiva", "inactivo") ->
            OnclickErrorContainer to OnclickError
        normalized in listOf("mantenimiento") ->
            StatusWarningBg to Color(0xFFE65100)
        else ->
            StatusNeutralBg to StatusNeutralText
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = text.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

enum class BannerTone { INFO, SUCCESS, WARNING, ERROR }

@Composable
fun InfoBanner(
    message: String,
    tone: BannerTone = BannerTone.INFO,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (tone) {
        BannerTone.INFO -> Triple(OnclickPrimaryContainer, OnclickPrimary, Icons.Outlined.Info)
        BannerTone.SUCCESS -> Triple(StatusSuccessBg, StatusSuccessText, Icons.Outlined.Info)
        BannerTone.WARNING -> Triple(StatusWarningBg, StatusWarningText, Icons.Outlined.WarningAmber)
        BannerTone.ERROR -> Triple(OnclickErrorContainer, OnclickError, Icons.Outlined.ErrorOutline)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = fg,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun OnclickCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = OnclickSurface,
    border: BorderStroke? = BorderStroke(1.dp, OnclickOutline.copy(alpha = 0.65f)),
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            border = border
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            border = border
        ) {
            content()
        }
    }
}

@Composable
fun LoadingState(
    message: String = "Cargando información...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = OnclickPrimary, strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = OnclickTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(OnclickPrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OnclickPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = OnclickTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = OnclickTextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            OnclickOutlinedButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    retryText: String = "Reintentar",
    isNetwork: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(OnclickErrorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isNetwork) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = OnclickError,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isNetwork) "Sin conexión con el servidor" else "No pudimos cargar los datos",
            style = MaterialTheme.typography.titleMedium,
            color = OnclickTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = OnclickTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        OnclickPrimaryButton(text = retryText, onClick = onRetry)
    }
}

@Composable
fun ConfirmCancelReservaDialog(
    codigoComprobante: String?,
    loading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (motivo: String) -> Unit
) {
    var motivo by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = OnclickSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Cancelar reserva",
                style = MaterialTheme.typography.titleLarge,
                color = OnclickTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (!codigoComprobante.isNullOrBlank()) {
                        "¿Seguro que deseas cancelar la reserva $codigoComprobante? Cuéntanos brevemente el motivo."
                    } else {
                        "¿Seguro que deseas cancelar esta reserva? Cuéntanos brevemente el motivo."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnclickTextSecondary
                )
                OnclickTextField(
                    value = motivo,
                    onValueChange = {
                        motivo = it
                        localError = null
                    },
                    label = "Motivo de cancelación",
                    placeholder = "Ej: Cambio de horario del equipo",
                    singleLine = false,
                    maxLines = 3,
                    enabled = !loading,
                    errorText = localError ?: errorMessage,
                    supportingHint = "Mínimo 5 caracteres."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = motivo.trim()
                    if (trimmed.length < 5) {
                        localError = "Escribe un motivo de al menos 5 caracteres."
                    } else {
                        onConfirm(trimmed)
                    }
                },
                enabled = !loading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnclickError,
                    contentColor = Color.White
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Confirmar cancelación")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Volver", color = OnclickTextSecondary)
            }
        }
    )
}
