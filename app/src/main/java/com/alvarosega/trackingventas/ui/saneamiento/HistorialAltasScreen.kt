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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassInputField
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.glassTintedButton
import com.alvarosega.trackingventas.ui.theme.tabular
import java.util.Locale

private val IosBorderSeparator get() = IosColors.BorderSeparator
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemAmber get() = IosColors.SystemAmber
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

            NexoTopBar(
                title = if (uiState.activeTab == HistorialTab.ALTAS) "Historial de Altas" else "Historial de Ediciones",
                onNavigateBack = onNavigateBack,
                actions = {
                    NexoGlassCircleButton(
                        onClick = { viewModel.fetchCurrentTab() },
                        contentDescription = "Actualizar",
                        icon = Icons.Default.Refresh,
                        tint = IosSystemBlue,
                        isLoading = uiState.isLoading
                    )
                }
            )

            // CONTROLES LIQUID GLASS: PESTAÑAS + BUSCADOR + FILTROS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Selector de Pestaña: Altas / Ediciones
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSubtleCard(shape = RoundedCornerShape(50))
                        .padding(4.dp),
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
                                .height(34.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.glassTintedButton(
                                            accentStart = IosSystemBlue,
                                            accentEnd = IosSystemBlue.copy(alpha = 0.84f),
                                            shape = RoundedCornerShape(50)
                                        )
                                    } else Modifier.clip(RoundedCornerShape(50))
                                )
                                .clickable { viewModel.selectTab(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else IosLabelSecondary
                            )
                        }
                    }
                }

                // Buscador Liquid Glass
                NexoGlassInputField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = if (uiState.activeTab == HistorialTab.ALTAS) {
                        "Buscar cliente, CI, NIT o dirección..."
                    } else {
                        "Buscar cliente, código, celular o dirección..."
                    },
                    leadingIcon = Icons.Default.Search,
                    trailingContent = if (uiState.searchQuery.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(IosFillQuaternary)
                                    .clickable { viewModel.setSearchQuery("") },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpiar",
                                    tint = IosLabelSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    } else null
                )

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
                                .height(30.dp)
                                .then(
                                    if (isSel) {
                                        Modifier.glassTintedButton(
                                            accentStart = IosSystemBlue,
                                            accentEnd = IosSystemBlue.copy(alpha = 0.84f),
                                            shape = RoundedCornerShape(50)
                                        )
                                    } else {
                                        Modifier.glassPillButton(shape = RoundedCornerShape(50))
                                    }
                                )
                                .clickable { viewModel.setDiasFilter(diasVal) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSel) Color.White else IosLabelSecondary
                                ).tabular()
                            )
                        }
                    }
                }

                // Fila 2: Filtro por Estado de Revisión
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("TODOS", "PENDIENTE", "APROBADO", "RECHAZADO").forEach { st ->
                        val isSel = uiState.selectedEstado == st
                        val accent = when (st) {
                            "PENDIENTE" -> IosSystemAmber
                            "APROBADO" -> IosSystemGreen
                            "RECHAZADO" -> IosSystemRed
                            else -> IosSystemBlue
                        }

                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .then(
                                    if (isSel) {
                                        Modifier.glassTintedButton(
                                            accentStart = accent,
                                            accentEnd = accent.copy(alpha = 0.84f),
                                            shape = RoundedCornerShape(50)
                                        )
                                    } else {
                                        Modifier.glassPillButton(
                                            tintColor = if (st == "TODOS") null else accent,
                                            shape = RoundedCornerShape(50)
                                        )
                                    }
                                )
                                .clickable { viewModel.setEstadoFilter(st) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = st,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSel) Color.White else if (st == "TODOS") IosLabelSecondary else accent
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
    val stateColor = when (stateStr) {
        "APROBADO" -> IosSystemGreen
        "RECHAZADO" -> IosSystemRed
        else -> IosSystemAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(20.dp))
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
                            .clip(RoundedCornerShape(12.dp))
                            .border(IosDimensions.GlassHairlineBorder, IosBorderSeparator, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = item.cliente ?: "Alta de Cliente",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.tipoNegocio ?: "Comercio"} · ${item.zona ?: "Zona"}",
                        style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            NexoStatusPill(
                text = stateStr,
                accentColor = stateColor
            )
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
                style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.SemiBold).tabular()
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
    val stateColor = when (stateStr) {
        "APROBADO" -> IosSystemGreen
        "RECHAZADO" -> IosSystemRed
        else -> IosSystemAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(20.dp))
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
                            .clip(RoundedCornerShape(12.dp))
                            .border(IosDimensions.GlassHairlineBorder, IosBorderSeparator, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = item.cliente ?: "Edición de Cliente",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val codePrefix = item.clienteId?.let { "#$it · " } ?: ""
                    Text(
                        text = "$codePrefix${item.tipoNegocio ?: "Comercio"} · ${item.ruta ?: "Ruta"}",
                        style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium).tabular()
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            NexoStatusPill(
                text = stateStr,
                accentColor = stateColor
            )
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
                style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.SemiBold).tabular()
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
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary).tabular()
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
                    .clip(RoundedCornerShape(16.dp))
                    .border(IosDimensions.GlassHairlineBorder, IosBorderSeparator, RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = item.cliente ?: "Cliente",
            style = TextStyle(fontSize = 17.5.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
        )
        Text(
            text = "Tipo: ${item.tipoNegocio ?: "-"} · Zona: ${item.zona ?: "-"}",
            style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSubtleCard(shape = RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val ciStr = if (!item.documentoIdentidad.isNullOrBlank()) "${item.documentoIdentidad} ${item.expedido ?: ""}".trim() else "No registrado"
            Text("Documento / CI: $ciStr", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium).tabular())
            Text("Dirección: ${item.direccion ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Referencia: ${item.referencia ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Contacto: ${item.celular ?: item.telefono ?: "No registrado"}", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary).tabular())
            Text("Registro: ${item.createdAt ?: item.fecha ?: "-"}", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary).tabular())
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val phone = item.celular?.ifBlank { null } ?: item.telefono?.ifBlank { null }
            if (!phone.isNullOrBlank()) {
                NexoPrimaryButton(
                    text = "Llamar",
                    leadingIcon = Icons.Default.Call,
                    accentStart = IosSystemGreen,
                    accentEnd = IosSystemGreen.copy(alpha = 0.84f),
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }

            if (item.latitud != null && item.longitud != null) {
                NexoGlassButton(
                    text = "Ver en Mapa",
                    leadingIcon = Icons.Default.Place,
                    tintColor = IosSystemBlue,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        runCatching {
                            val gmmIntentUri = Uri.parse("geo:${item.latitud},${item.longitud}?q=${item.latitud},${item.longitud}(${item.cliente ?: "Cliente"})")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                            context.startActivity(mapIntent)
                        }
                    }
                )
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
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary).tabular()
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
                    .clip(RoundedCornerShape(16.dp))
                    .border(IosDimensions.GlassHairlineBorder, IosBorderSeparator, RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = item.cliente ?: "Cliente",
            style = TextStyle(fontSize = 17.5.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
        )
        Text(
            text = "Cliente #${item.clienteId ?: "-"} · ${item.tipoNegocio ?: "-"} · Ruta: ${item.ruta ?: "-"}",
            style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium).tabular()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSubtleCard(shape = RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Estado: ${item.estadoRevision ?: "PENDIENTE"}", fontSize = 12.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
            Text("Dirección: ${item.direccion ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Referencia: ${item.referencia ?: "-"}", fontSize = 12.sp, color = IosLabelPrimary)
            Text("Celular: ${item.celular ?: "No registrado"}", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary).tabular())
            val fechaHora = listOfNotNull(item.fecha, item.hora).filter { it.isNotBlank() }.joinToString(" ")
            Text("Edición: ${fechaHora.ifBlank { item.createdAt ?: "-" }}", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary).tabular())
            if (!item.revisadoAt.isNullOrBlank()) {
                Text("Revisado: ${item.revisadoAt}", style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary).tabular())
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val phone = item.celular?.ifBlank { null }
            if (!phone.isNullOrBlank()) {
                NexoPrimaryButton(
                    text = "Llamar",
                    leadingIcon = Icons.Default.Call,
                    accentStart = IosSystemGreen,
                    accentEnd = IosSystemGreen.copy(alpha = 0.84f),
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }

            if (item.latitud != null && item.longitud != null) {
                NexoGlassButton(
                    text = "Ver en Mapa",
                    leadingIcon = Icons.Default.Place,
                    tintColor = IosSystemBlue,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        runCatching {
                            val gmmIntentUri = Uri.parse("geo:${item.latitud},${item.longitud}?q=${item.latitud},${item.longitud}(${item.cliente ?: "Cliente"})")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                            context.startActivity(mapIntent)
                        }
                    }
                )
            }
        }
    }
}
