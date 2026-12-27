package com.alvarosega.trackingventas.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard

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
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(IosColors.DialogGlassSurface)
                .border(0.8.dp, Color(0x99FFFFFF), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pendientes de sincronizar",
                        style = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary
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
                        style = TextStyle(fontSize = 12.sp, color = IosColors.LabelSecondary)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosColors.LabelSecondary
                    )
                }
            }

            // Aviso informativo anti-pérdida
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(IosColors.SystemBlueLight)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Cola segura 1 por 1: tus registros y fotos están guardados en el dispositivo y no se pierden si cae la señal o el servidor.",
                    style = TextStyle(fontSize = 11.5.sp, color = IosColors.SystemBlue)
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
                    Text(
                        text = "Todo está sincronizado al día.",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.SystemGreen
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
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
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(0.4f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cerrar", color = IosColors.LabelPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onSyncNow,
                    enabled = pendingCount > 0,
                    modifier = Modifier
                        .weight(0.6f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosColors.SystemBlue)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sincronizar ahora", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(IosColors.SystemRed.copy(alpha = 0.08f))
                        .border(1.dp, IosColors.SystemRed.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                } else {
                    Modifier.glassSubtleCard(shape = RoundedCornerShape(14.dp))
                }
            )
            .padding(12.dp),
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(IosColors.SystemBlue.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = typeLabel,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = IosColors.SystemBlue
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isValidationError) IosColors.SystemRed else IosColors.SystemAmber
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isValidationError) "Error validación (422)" else "Pendiente",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }

            Text(
                text = entry.createdAt,
                style = TextStyle(fontSize = 10.5.sp, color = IosColors.LabelSecondary)
            )
        }

        Text(
            text = entry.title.ifBlank { "$typeLabel #${entry.localEntityId}" },
            style = TextStyle(
                fontSize = 13.5.sp,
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
                style = TextStyle(fontSize = 11.sp, color = IosColors.LabelSecondary)
            )

            if (isValidationError) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(IosColors.SystemBlue)
                        .clickable { onRetry() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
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
