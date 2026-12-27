package com.alvarosega.trackingventas.ui.saneamiento

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.alvarosega.trackingventas.data.remote.dto.ItemAltaHistorialDto
import com.alvarosega.trackingventas.data.remote.dto.ItemEdicionHistorialDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import java.util.Locale

private val IosCardSurface get() = IosColors.CardSurface
private val IosBorderSeparator get() = IosColors.BorderSeparator
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemAmber get() = IosColors.SystemAmber
private val IosAmberBackground get() = IosColors.SystemAmberLight
private val IosGreenBackground get() = IosColors.SystemGreenLight
private val IosRedBackground get() = IosColors.SystemRedLight
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialAltasScreen(
    viewModel: HistorialAltasViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // TOP BAR GLASS SOBRIO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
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
                    Text("Atrás", style = TextStyle(fontSize = 15.sp, color = IosSystemBlue))
                }

                Text(
                    text = if (uiState.activeTab == HistorialTab.ALTAS) "Histórico de Altas" else "Histórico de Ediciones",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                )

                IconButton(onClick = { viewModel.fetchCurrentTab() }) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = IosSystemBlue, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = IosSystemBlue)
                    }
                }
            }

            // BARRA DE BÚSQUEDA, SELECTOR ALTAS/EDICIONES Y FILTROS RÁPIDOS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Selector de Pestaña: Altas / Ediciones
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(IosFillQuaternary)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        HistorialTab.ALTAS to "Altas",
                        HistorialTab.EDICIONES to "Ediciones"
                    ).forEach { (tab, label) ->
                        val isSelected = uiState.activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) IosSystemBlue else Color.Transparent)
                                .clickable { viewModel.selectTab(tab) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else IosLabelSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Buscador
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = {
                        Text(
                            if (uiState.activeTab == HistorialTab.ALTAS) {
                                "Buscar por cliente, CI, NIT o dirección..."
                            } else {
                                "Buscar por cliente, código, celular o dirección..."
                            },
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = IosLabelSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = IosLabelSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = IosCardSurface,
                        unfocusedContainerColor = IosFillQuaternary,
                        focusedBorderColor = IosSystemBlue,
                        unfocusedBorderColor = IosBorderSeparator
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Fila 1: Filtro de Días
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(7 to "7 Días", 30 to "30 Días", 60 to "60 Días").forEach { (diasVal, label) ->
                        val isSel = uiState.selectedDias == diasVal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) IosSystemBlue else IosFillQuaternary)
                                .clickable { viewModel.setDiasFilter(diasVal) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) Color.White else IosLabelSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Fila 2: Filtro por Estado de Revisión
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("TODOS", "PENDIENTE", "APROBADO", "RECHAZADO").forEach { st ->
                        val isSel = uiState.selectedEstado == st
                        val bgCol = when (st) {
                            "PENDIENTE" -> if (isSel) IosSystemAmber else IosAmberBackground
                            "APROBADO" -> if (isSel) IosSystemGreen else IosGreenBackground
                            "RECHAZADO" -> if (isSel) IosSystemRed else IosRedBackground
                            else -> if (isSel) IosLabelPrimary else IosFillQuaternary
                        }
                        val textCol = when (st) {
                            "PENDIENTE" -> if (isSel) Color.White else IosSystemAmber
                            "APROBADO" -> if (isSel) Color.White else IosSystemGreen
                            "RECHAZADO" -> if (isSel) Color.White else IosSystemRed
                            else -> if (isSel) Color.White else IosLabelSecondary
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(bgCol)
                                .clickable { viewModel.setEstadoFilter(st) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = st,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = textCol
                            )
                        }
                    }
                }
            }

            if (uiState.activeTab == HistorialTab.ALTAS) {
                // LISTADO DE ALTAS
                val filteredItems = remember(uiState.items, uiState.searchQuery) {
                    if (uiState.searchQuery.isBlank()) {
                        uiState.items
                    } else {
                        val q = uiState.searchQuery.trim().lowercase(Locale.US)
                        uiState.items.filter { item ->
                            (item.cliente ?: "").lowercase(Locale.US).contains(q) ||
                                (item.nombres ?: "").lowercase(Locale.US).contains(q) ||
                                (item.apellidoPaterno ?: "").lowercase(Locale.US).contains(q) ||
                                (item.documentoIdentidad ?: "").lowercase(Locale.US).contains(q) ||
                                (item.nit ?: "").lowercase(Locale.US).contains(q) ||
                                (item.direccion ?: "").lowercase(Locale.US).contains(q)
                        }
                    }
                }

                if (uiState.isLoading && filteredItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IosSystemBlue)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Cargando histórico de altas...", fontSize = 14.sp, color = IosLabelSecondary)
                        }
                    }
                } else if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron altas registradas en el periodo o estado seleccionado.",
                            style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary),
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredItems, key = { "alta_${it.id}" }) { item ->
                            AltaCardItem(
                                item = item,
                                onClick = { viewModel.selectItemDetail(item) }
                            )
                        }
                    }
                }
            } else {
                // LISTADO DE EDICIONES
                val filteredEdiciones = remember(uiState.edicionesItems, uiState.searchQuery) {
                    if (uiState.searchQuery.isBlank()) {
                        uiState.edicionesItems
                    } else {
                        val q = uiState.searchQuery.trim().lowercase(Locale.US)
                        uiState.edicionesItems.filter { item ->
                            (item.cliente ?: "").lowercase(Locale.US).contains(q) ||
                                (item.clienteId?.toString() ?: "").contains(q) ||
                                (item.celular ?: "").lowercase(Locale.US).contains(q) ||
                                (item.direccion ?: "").lowercase(Locale.US).contains(q) ||
                                (item.ruta ?: "").lowercase(Locale.US).contains(q)
                        }
                    }
                }

                if (uiState.isLoading && filteredEdiciones.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IosSystemBlue)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Cargando histórico de ediciones...", fontSize = 14.sp, color = IosLabelSecondary)
                        }
                    }
                } else if (filteredEdiciones.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron ediciones registradas en el periodo o estado seleccionado.",
                            style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary),
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredEdiciones, key = { "edicion_${it.id}" }) { item ->
                            EdicionCardItem(
                                item = item,
                                onClick = { viewModel.selectEdicionDetail(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    // MODAL DE DETALLE DEL ALTA
    uiState.selectedItemDetail?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectItemDetail(null) },
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            containerColor = IosColors.DialogGlassSurface
        ) {
            AltaDetailSheetContent(
                item = item,
                onClose = { viewModel.selectItemDetail(null) }
            )
        }
    }

    // MODAL DE DETALLE DE LA EDICIÓN
    uiState.selectedEdicionDetail?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectEdicionDetail(null) },
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            containerColor = IosColors.DialogGlassSurface
        ) {
            EdicionDetailSheetContent(
                item = item,
                onClose = { viewModel.selectEdicionDetail(null) }
            )
        }
    }
}

@Composable
private fun AltaCardItem(
    item: ItemAltaHistorialDto,
    onClick: () -> Unit
) {
    val stateStr = (item.estadoRevision ?: "PENDIENTE").uppercase(Locale.US)
    val stateBg = when (stateStr) {
        "APROBADO" -> IosGreenBackground
        "RECHAZADO" -> IosRedBackground
        else -> IosAmberBackground
    }
    val stateColor = when (stateStr) {
        "APROBADO" -> IosSystemGreen
        "RECHAZADO" -> IosSystemRed
        else -> IosSystemAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (!item.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.photoUrl,
                        contentDescription = "Fachada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.5.dp, IosBorderSeparator, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = item.cliente ?: "Alta de Cliente",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.tipoNegocio ?: "Comercio"} • ${item.zona ?: "Zona"}",
                        style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(stateBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stateStr,
                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = stateColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dir: ${item.direccion ?: "Sin dirección"}",
                style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val dateStr = item.fecha ?: item.createdAt?.take(10) ?: ""
            Text(
                text = dateStr,
                style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun EdicionCardItem(
    item: ItemEdicionHistorialDto,
    onClick: () -> Unit
) {
    val stateStr = (item.estadoRevision ?: "PENDIENTE").uppercase(Locale.US)
    val stateBg = when (stateStr) {
        "APROBADO" -> IosGreenBackground
        "RECHAZADO" -> IosRedBackground
        else -> IosAmberBackground
    }
    val stateColor = when (stateStr) {
        "APROBADO" -> IosSystemGreen
        "RECHAZADO" -> IosSystemRed
        else -> IosSystemAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (!item.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.photoUrl,
                        contentDescription = "Foto Edición",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.5.dp, IosBorderSeparator, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = item.cliente ?: "Edición de Cliente",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val codePrefix = item.clienteId?.let { "#$it • " } ?: ""
                    Text(
                        text = "$codePrefix${item.tipoNegocio ?: "Comercio"} • ${item.ruta ?: "Ruta"}",
                        style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(stateBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stateStr,
                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = stateColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dir: ${item.direccion ?: "Sin dirección"}",
                style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val dateStr = listOfNotNull(item.fecha ?: item.createdAt?.take(10), item.hora)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            Text(
                text = dateStr,
                style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun AltaDetailSheetContent(
    item: ItemAltaHistorialDto,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Detalle de Alta #${item.id}",
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
            )

            IconButton(onClick = { onClose() }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = IosLabelSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!item.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = "Foto Fachada",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = item.cliente ?: "Cliente",
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
        )
        Text(
            text = "Tipo: ${item.tipoNegocio ?: "-"} • Zona: ${item.zona ?: "-"}",
            style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(IosFillQuaternary)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val ciStr = if (!item.documentoIdentidad.isNullOrBlank()) "${item.documentoIdentidad} ${item.expedido ?: ""}".trim() else "No registrado"
            Text("Documento / CI: $ciStr", fontSize = 12.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
            Text("Dirección: ${item.direccion ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Referencia: ${item.referencia ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Contacto Celular: ${item.celular ?: item.telefono ?: "No registrado"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Fecha de Registro: ${item.createdAt ?: item.fecha ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val phone = item.celular?.ifBlank { null } ?: item.telefono?.ifBlank { null }
            if (!phone.isNullOrBlank()) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemGreen)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Llamar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            if (item.latitud != null && item.longitud != null) {
                OutlinedButton(
                    onClick = {
                        val gmmIntentUri = Uri.parse("geo:${item.latitud},${item.longitud}?q=${item.latitud},${item.longitud}(${item.cliente ?: "Cliente"})")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        context.startActivity(mapIntent)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Mapa", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                }
            }
        }
    }
}

@Composable
private fun EdicionDetailSheetContent(
    item: ItemEdicionHistorialDto,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Detalle de Edición #${item.id}",
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
            )

            IconButton(onClick = { onClose() }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = IosLabelSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!item.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = "Foto Edición",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = item.cliente ?: "Cliente",
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
        )
        Text(
            text = "Cliente #${item.clienteId ?: "-"} • ${item.tipoNegocio ?: "-"} • Ruta: ${item.ruta ?: "-"}",
            style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(IosFillQuaternary)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Estado: ${item.estadoRevision ?: "PENDIENTE"}", fontSize = 12.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
            Text("Dirección: ${item.direccion ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Referencia: ${item.referencia ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Celular: ${item.celular ?: "No registrado"}", fontSize = 12.sp, color = IosLabelPrimary)
            val fechaHora = listOfNotNull(item.fecha, item.hora).filter { it.isNotBlank() }.joinToString(" ")
            Text("Fecha de Edición: ${fechaHora.ifBlank { item.createdAt ?: "-" }}", fontSize = 12.sp, color = IosLabelPrimary)
            if (!item.revisadoAt.isNullOrBlank()) {
                Text("Revisado: ${item.revisadoAt}", fontSize = 12.sp, color = IosLabelPrimary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val phone = item.celular?.ifBlank { null }
            if (!phone.isNullOrBlank()) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemGreen)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Llamar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            if (item.latitud != null && item.longitud != null) {
                OutlinedButton(
                    onClick = {
                        val gmmIntentUri = Uri.parse("geo:${item.latitud},${item.longitud}?q=${item.latitud},${item.longitud}(${item.cliente ?: "Cliente"})")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        context.startActivity(mapIntent)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Mapa", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                }
            }
        }
    }
}
