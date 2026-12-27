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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(IosColors.DialogGlassSurface)
                .border(1.dp, IosColors.GlassStrongBorderGradient, RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pendientes",
                        style = TextStyle(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary,
                            letterSpacing = (-0.3).sp
                        )
                    )
                    val subtitle = buildString {
                        append("$pendingCount por subir")
                        if (failedValidationCount > 0) {
                            append(" · $failedValidationCount con error")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = TextStyle(fontSize = 12.sp, color = IosColors.LabelTertiary).tabular()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(IosColors.CardSurfaceSubtle)
                        .border(0.75.dp, IosColors.BorderSeparator, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosColors.LabelSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Aviso informativo compacto
            Text(
                text = "Cola segura 1 por 1: tus registros y fotos permanecen guardados en el dispositivo hasta confirmarse en servidor.",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = IosColors.LabelSecondary,
                    lineHeight = 16.sp
                )
            )

            // Lista de registros
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NexoStatusPill(
                        text = "Todo sincronizado al día",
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
                        .glassCard(shape = RoundedCornerShape(15.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cerrar",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelPrimary
                        )
                    )
                }

                NexoPrimaryButton(
                    text = "Sincronizar",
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
                        .clip(RoundedCornerShape(18.dp))
                        .background(IosColors.SystemRedLight)
                        .border(0.9.dp, IosColors.SystemRed.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                } else {
                    Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                }
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                fontWeight = FontWeight.SemiBold,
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
                        color = if (isValidationError) IosColors.SystemRed else IosColors.LabelSecondary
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
                        .clip(RoundedCornerShape(50))
                        .background(IosColors.SystemBlue)
                        .clickable { onRetry() }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Reintentar",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}
