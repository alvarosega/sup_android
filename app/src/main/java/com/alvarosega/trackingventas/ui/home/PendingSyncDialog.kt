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
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.tabular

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
                .border(
                    IosDimensions.GlassHairlineBorder,
                    IosColors.GlassStrongBorderGradient,
                    RoundedCornerShape(28.dp)
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pendientes",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.LabelPrimary,
                            letterSpacing = (-0.25).sp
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
                        .size(32.dp)
                        .glassPillButton(shape = CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosColors.LabelSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "Cola segura 1 por 1: tus registros y fotos permanecen guardados hasta confirmarse en servidor.",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = IosColors.LabelSecondary,
                    lineHeight = 16.sp
                )
            )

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexoGlassButton(
                    text = "Cerrar",
                    onClick = onDismiss,
                    height = 46.dp,
                    modifier = Modifier.weight(0.38f)
                )

                NexoPrimaryButton(
                    text = "Sincronizar",
                    onClick = onSyncNow,
                    enabled = pendingCount > 0,
                    leadingIcon = Icons.Default.Refresh,
                    modifier = Modifier
                        .weight(0.62f)
                        .height(46.dp)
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
                        .border(
                            IosDimensions.GlassHairlineBorder,
                            IosColors.SystemRed.copy(alpha = 0.45f),
                            RoundedCornerShape(18.dp)
                        )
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
                NexoGlassButton(
                    text = "Reintentar",
                    tintColor = IosColors.SystemBlue,
                    height = 30.dp,
                    onClick = onRetry
                )
            }
        }
    }
}
