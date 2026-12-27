package com.alvarosega.trackingventas.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxType
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.tabular

/**
 * Modal "Pendientes de sincronizar":
 * - Muestra todos los registros en cola segura (`PENDING`) y los rechazados por validación (`FAILED_VALIDATION` HTTP 422).
 * - Nunca borra silenciosamente un registro: muestra el error exacto devuelto por el servidor y permite reintentar.
 * - Incluye botón "Sincronizar ahora" con política `ExistingWorkPolicy.KEEP` (1 por 1, anti-saturación).
 */
@Composable
fun PendingSyncDialog(
    items: List<SyncOutboxEntity>,
    pendingCount: Int,
    failedValidationCount: Int,
    onSyncNow: () -> Unit,
    onRetryItem: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(IosColors.DialogGlassSurface)
                .border(1.dp, IosColors.GlassStrongBorderGradient, RoundedCornerShape(26.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pendientes de sincronizar",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary,
                            letterSpacing = (-0.25).sp
                        )
                    )
                    val subtitle = buildString {
                        append("$pendingCount pendiente(s) por subir")
                        if (failedValidationCount > 0) {
                            append(" · $failedValidationCount con error de validación")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = TextStyle(fontSize = 12.sp, color = IosColors.LabelSecondary).tabular()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x99FFFFFF))
                        .border(0.8.dp, IosColors.BorderSeparator, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosColors.LabelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Aviso informativo anti-pérdida
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IosColors.SystemBlueLight)
                    .border(0.75.dp, IosColors.SystemBlue.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "Cola segura 1 por 1: tus registros y fotos están guardados en el dispositivo y no se pierden si cae la señal o el servidor.",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosColors.SystemBlueDark
                    )
                )
            }

            // Lista de registros
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NexoStatusPill(
                        text = "Todo está sincronizado al día",
                        accentColor = IosColors.SystemGreen,
                        showDot = true
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = items, key = { "outbox_${it.id}" }) { entry ->
                        OutboxItemCard(
                            entry = entry,
                            onRetry = { onRetryItem(entry.id) }
                        )
                    }
                }
            }

            // Acciones inferiores
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.38f)
                        .height(48.dp)
                        .glassCard(shape = RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cerrar",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.LabelPrimary
                        )
                    )
                }

                NexoPrimaryButton(
                    text = "Sincronizar ahora",
                    onClick = onSyncNow,
                    enabled = pendingCount > 0,
                    leadingIcon = Icons.Default.Refresh,
                    modifier = Modifier
                        .weight(0.62f)
                        .height(48.dp)
                )
            }
        }
    }
}

@Composable
private fun OutboxItemCard(
    entry: SyncOutboxEntity,
    onRetry: () -> Unit
) {
    val isValidationError = entry.status == SyncOutboxStatus.FAILED_VALIDATION
    val typeLabel = when (entry.entityType) {
        SyncOutboxType.VISITA -> "VISITA"
        SyncOutboxType.ALTA -> "ALTA"
        SyncOutboxType.EDICION -> "EDICIÓN"
        SyncOutboxType.PEDIDO_RECHAZADO -> "RECHAZO"
        SyncOutboxType.INVENTARIO -> "INVENTARIO"
        else -> entry.entityType
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isValidationError) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xEBFFF0F0))
                        .border(1.dp, IosColors.SystemRed.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                } else {
                    Modifier.glassCard(shape = RoundedCornerShape(16.dp))
                }
            )
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexoStatusPill(
                    text = typeLabel,
                    accentColor = IosColors.SystemBlue,
                    showDot = false
                )

                NexoStatusPill(
                    text = if (isValidationError) "Error 422" else "Pendiente",
                    accentColor = if (isValidationError) IosColors.SystemRed else IosColors.SystemAmber,
                    showDot = false,
                    filled = true
                )
            }

            Text(
                text = entry.createdAt,
                style = TextStyle(fontSize = 10.5.sp, color = IosColors.LabelTertiary).tabular()
            )
        }

        Text(
            text = entry.title.ifBlank { "$typeLabel #${entry.localEntityId}" },
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = IosColors.LabelPrimary
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!entry.lastErrorMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isValidationError) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = IosColors.SystemRed,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(14.dp)
                    )
                }
                Text(
                    text = entry.lastErrorMessage,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        color = if (isValidationError) IosColors.SystemRedDark else IosColors.LabelSecondary
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (entry.retryCount > 0) "Reintentos: ${entry.retryCount}" else "En cola segura",
                style = TextStyle(fontSize = 11.sp, color = IosColors.LabelTertiary).tabular()
            )

            if (isValidationError) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(IosColors.SystemBlue)
                        .clickable { onRetry() }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Reintentar",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}
