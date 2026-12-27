package com.alvarosega.trackingventas.ui.inventario

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassInputField
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.tabular
import java.util.Locale

private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

@Composable
fun InventarioScreen(
    viewModel: InventarioViewModel,
    clientId: Long,
    onNavigateBack: () -> Unit,
    onSavedSuccessfully: () -> Unit
) {
    val context = LocalContext.current

    val selectedClient by viewModel.selectedClient.collectAsState()
    val productosHistorial by viewModel.productosHistorial.collectAsState()
    val stockMap by viewModel.stockMap.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val isLoadingProductos by viewModel.isLoadingProductos.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()

    LaunchedEffect(clientId) {
        viewModel.initForClient(clientId)
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    val countedProductsCount = remember(stockMap) {
        stockMap.values.count { it.isNotBlank() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Barra superior Liquid Glass unificada
        val headerSubtitle = selectedClient?.let { client ->
            val name = client.clientName.ifBlank { "Cliente #${client.clientId}" }
            "$name · #${client.clientId}"
        }
        NexoTopBar(
            title = "Inventario en PDV",
            subtitle = headerSubtitle,
            onNavigateBack = onNavigateBack,
            actions = {
                if (countedProductsCount > 0) {
                    NexoStatusPill(
                        text = "$countedProductsCount",
                        accentColor = IosSystemGreen
                    )
                }
            }
        )

        if (isLoadingProductos) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = IosSystemBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Cargando historial del cliente...",
                        fontSize = 13.5.sp,
                        color = IosLabelSecondary
                    )
                }
            }
        } else if (productosHistorial.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(shape = RoundedCornerShape(24.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Sin productos en el historial de este cliente.",
                        style = TextStyle(
                            fontSize = 14.sp,
                            color = IosLabelSecondary,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    NexoGlassButton(
                        text = "Reintentar",
                        tintColor = IosSystemBlue,
                        onClick = { viewModel.fetchHistorialProductos(clientId) }
                    )
                }
            }
        } else {
            var searchQuery by remember { mutableStateOf("") }

            val filteredList = remember(productosHistorial, searchQuery) {
                if (searchQuery.isBlank()) {
                    productosHistorial
                } else {
                    val q = searchQuery.trim().lowercase(Locale.US)
                    productosHistorial.filter { p ->
                        (p.producto ?: "").lowercase(Locale.US).contains(q) ||
                            (p.codigo ?: "").lowercase(Locale.US).contains(q) ||
                            (p.categoria ?: "").lowercase(Locale.US).contains(q) ||
                            (p.jerarquia1 ?: "").lowercase(Locale.US).contains(q)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                // Buscador minimalista Liquid Glass
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NexoGlassInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Buscar producto, código o categoría...",
                        leadingIcon = Icons.Default.Search,
                        trailingContent = if (searchQuery.isNotEmpty()) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(IosFillQuaternary)
                                        .clickable { searchQuery = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        tint = IosLabelSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        } else null
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredList.size} productos",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = IosLabelSecondary
                            ).tabular()
                        )
                        Text(
                            text = "$countedProductsCount registrados",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (countedProductsCount > 0) IosSystemGreen else IosColors.LabelTertiary
                            ).tabular()
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredList) { idx, prod ->
                        val prodKey = viewModel.getProdKey(prod, idx)
                        val currentStockStr = stockMap[prodKey] ?: ""
                        val hasValue = currentStockStr.isNotBlank()

                        val fechaUltima = prod.ultimaCompra?.fecha?.ifBlank { null }
                            ?: prod.historialCompras?.firstOrNull()?.fecha?.ifBlank { null }
                            ?: "Sin compra reciente"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = prod.producto ?: "Producto",
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosLabelPrimary
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Últ. compra: $fechaUltima",
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        color = IosLabelSecondary,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Stepper Liquid Glass minimalista
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .glassPillButton(shape = CircleShape)
                                        .clickable { viewModel.adjustStockFisico(prodKey, -1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "−",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        color = IosLabelPrimary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(54.dp)
                                        .height(36.dp)
                                        .glassSubtleCard(
                                            shape = RoundedCornerShape(12.dp),
                                            borderColor = if (hasValue) {
                                                IosSystemGreen.copy(alpha = 0.65f)
                                            } else {
                                                null
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (currentStockStr.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = IosColors.LabelTertiary,
                                                textAlign = TextAlign.Center
                                            ).tabular()
                                        )
                                    }
                                    BasicTextField(
                                        value = currentStockStr,
                                        onValueChange = { input -> viewModel.updateStockInput(prodKey, input) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        cursorBrush = SolidColor(IosSystemGreen),
                                        textStyle = TextStyle(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IosSystemGreen,
                                            textAlign = TextAlign.Center
                                        ).tabular(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .glassPillButton(tintColor = IosSystemBlue, shape = CircleShape)
                                        .clickable { viewModel.adjustStockFisico(prodKey, 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        color = IosSystemBlue
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "OBSERVACIONES (OPCIONAL)",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosLabelSecondary,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp)
                                .glassCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            if (comments.isEmpty()) {
                                Text(
                                    text = "Comentarios sobre el estado del estante...",
                                    fontSize = 13.5.sp,
                                    color = IosColors.LabelTertiary
                                )
                            }
                            BasicTextField(
                                value = comments,
                                onValueChange = { viewModel.setComments(it) },
                                cursorBrush = SolidColor(IosSystemBlue),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = IosLabelPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }

            // Barra fija inferior Liquid Glass
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                NexoPrimaryButton(
                    text = "Guardar Inventario en PDV",
                    isLoading = isSaving,
                    enabled = !isSaving,
                    accentStart = Color(0xFF1EC767),
                    accentEnd = Color(0xFF0C8F44),
                    onClick = {
                        if (!viewModel.isGpsEnabled()) {
                            Toast.makeText(
                                context,
                                "El GPS debe estar encendido para guardar el inventario",
                                Toast.LENGTH_LONG
                            ).show()
                            return@NexoPrimaryButton
                        }
                        viewModel.guardarInventario {
                            Toast.makeText(
                                context,
                                "Inventario de PDV registrado con éxito",
                                Toast.LENGTH_SHORT
                            ).show()
                            onSavedSuccessfully()
                        }
                    }
                )
            }
        }
    }
}
