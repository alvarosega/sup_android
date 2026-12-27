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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard

// Tokens Glass Sobrio
private val IosCardSurface get() = IosColors.CardSurface
private val IosBorderSeparator get() = IosColors.BorderSeparator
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // TOP BAR GLASS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .glassBar()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateBack() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Atrás",
                    tint = IosSystemBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Visita", style = TextStyle(fontSize = 16.sp, color = IosSystemBlue))
            }

            Text(
                text = "Inventario en PDV",
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
            )

            Box(modifier = Modifier.width(60.dp))
        }

        // CARGO O HEADER DE CLIENTE
        selectedClient?.let { client ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = IosSystemBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = client.clientName,
                        style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "#${client.clientId} • ${client.address ?: "Sin dirección"}",
                    style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary)
                )
            }
        }

        if (isLoadingProductos) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = IosSystemBlue)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Cargando historial de compras del cliente...", fontSize = 14.sp, color = IosLabelSecondary)
                }
            }
        } else if (productosHistorial.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No hay productos registrados en el historial de este cliente.",
                        style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.fetchHistorialProductos(clientId) },
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue)
                    ) {
                        Text("Cargar Catálogo / Reintentar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            var searchQuery by remember { mutableStateOf("") }

            val filteredList = remember(productosHistorial, searchQuery) {
                if (searchQuery.isBlank()) {
                    productosHistorial
                } else {
                    val q = searchQuery.trim().lowercase(java.util.Locale.US)
                    productosHistorial.filter { p ->
                        (p.producto ?: "").lowercase(java.util.Locale.US).contains(q) ||
                        (p.codigo ?: "").lowercase(java.util.Locale.US).contains(q) ||
                        (p.categoria ?: "").lowercase(java.util.Locale.US).contains(q) ||
                        (p.jerarquia1 ?: "").lowercase(java.util.Locale.US).contains(q)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                // Buscador de productos
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar por producto, código o categoría...", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = IosCardSurface,
                            unfocusedContainerColor = IosCardSurface,
                            focusedBorderColor = IosSystemBlue,
                            unfocusedBorderColor = IosBorderSeparator
                        )
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    itemsIndexed(filteredList) { idx, prod ->
                        val prodKey = viewModel.getProdKey(prod, idx)
                        val currentStockStr = stockMap[prodKey] ?: ""

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val fechaUltima = prod.ultimaCompra?.fecha?.ifBlank { null }
                                    ?: prod.historialCompras?.firstOrNull()?.fecha?.ifBlank { null }
                                    ?: "Sin compra reciente"

                                Text(
                                    text = prod.producto ?: "Producto",
                                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Última compra: $fechaUltima",
                                    style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                                )
                            }

                            // Stepper de Conteo de Stock Físico Independiente
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.adjustStockFisico(prodKey, -1) },
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(IosFillQuaternary)
                                ) {
                                    Text("-", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = IosLabelPrimary)
                                }

                                OutlinedTextField(
                                    value = currentStockStr,
                                    onValueChange = { input ->
                                        viewModel.updateStockInput(prodKey, input)
                                    },
                                    singleLine = true,
                                    placeholder = { Text("Cant", fontSize = 12.sp, color = IosLabelSecondary) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen),
                                    modifier = Modifier.width(60.dp),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                IconButton(
                                    onClick = { viewModel.adjustStockFisico(prodKey, 1) },
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(IosFillQuaternary)
                                ) {
                                    Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = IosLabelPrimary)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "OBSERVACIONES (OPCIONAL)",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = comments,
                        onValueChange = { viewModel.setComments(it) },
                        label = { Text("Comentarios sobre el estado del estante...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = IosCardSurface,
                            unfocusedContainerColor = IosCardSurface,
                            focusedBorderColor = IosSystemBlue,
                            unfocusedBorderColor = IosBorderSeparator
                        )
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // BOTÓN DE CONFIRMACIÓN FIJO INFERIOR
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        if (!viewModel.isGpsEnabled()) {
                            Toast.makeText(context, "El GPS debe estar encendido para guardar el inventario", Toast.LENGTH_LONG).show()
                            return@Button
                        }
                        viewModel.guardarInventario {
                            Toast.makeText(context, "Inventario de PDV registrado con éxito", Toast.LENGTH_SHORT).show()
                            onSavedSuccessfully()
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemGreen)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    } else {
                        Text("Confirmar y Guardar Inventario en PDV", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    }
                }
            }
        }
    }
}
}
