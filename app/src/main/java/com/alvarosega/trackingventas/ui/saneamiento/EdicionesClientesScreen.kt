package com.alvarosega.trackingventas.ui.saneamiento

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.location.Location
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alvarosega.trackingventas.data.remote.dto.ClienteEdicionItemDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassFloatingCard
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

private val EdCardSurface get() = IosColors.CardSurface
private val EdBorderSeparator get() = IosColors.BorderSeparator
private val EdSystemBlue get() = IosColors.SystemBlue
private val EdSystemBlueLight get() = IosColors.SystemBlueLight
private val EdSystemGreen get() = IosColors.SystemGreen
private val EdSystemGreenLight get() = IosColors.SystemGreenLight
private val EdSystemRed get() = IosColors.SystemRed
private val EdSystemRedLight get() = IosColors.SystemRedLight
private val EdSystemAmber get() = IosColors.SystemAmber
private val EdSystemAmberLight get() = IosColors.SystemAmberLight
private val EdSystemPurple get() = IosColors.SystemPurple
private val EdSystemPurpleLight get() = IosColors.SystemPurpleLight
private val EdLabelPrimary get() = IosColors.LabelPrimary
private val EdLabelSecondary get() = IosColors.LabelSecondary
private val EdFillQuaternary get() = IosColors.FillQuaternary

@Composable
fun EdicionesClientesScreen(
    viewModel: EdicionesClientesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEditarCliente: (Long) -> Unit,
    onNavigateToAltaCliente: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    // Recargar al regresar del formulario de edición (OkHttp aprovecha ETag / 304 Not Modified)
    DisposableEffect(lifecycleOwner) {
        var firstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) {
                    firstResume = false
                } else {
                    viewModel.fetchClientes()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    BackHandler {
        if (uiState.viewMode == EdicionesViewMode.MAPA && uiState.selectedClientOnMap != null) {
            viewModel.selectClientOnMap(null)
        } else {
            onNavigateBack()
        }
    }

    val filteredClientes = remember(uiState.clientes, uiState.soloConAlertas, uiState.searchQuery) {
        val base = if (uiState.soloConAlertas) {
            uiState.clientes.filter { it.tieneAlertas }
        } else {
            uiState.clientes
        }
        val q = uiState.searchQuery.trim().lowercase(Locale.US)
        if (q.isBlank()) {
            base
        } else {
            base.filter { c ->
                c.nombre.lowercase(Locale.US).contains(q) ||
                    c.clienteId.toString().contains(q) ||
                    c.estadoNormalizado.lowercase(Locale.US).contains(q) ||
                    c.alertas.any { it.lowercase(Locale.US).contains(q) }
            }
        }
    }

    val diaRowState = rememberLazyListState()
    LaunchedEffect(uiState.selectedDia) {
        val targetIndex = uiState.selectedDia?.let { sel ->
            val idx = EdicionesClientesViewModel.DIAS_SEMANA.indexOfFirst { it.equals(sel, ignoreCase = true) }
            if (idx >= 0) idx + 1 else 0
        } ?: 0
        diaRowState.animateScrollToItem(targetIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
    ) {
        // CABECERA + CONTROLES CON FONDO SÓLIDO Y Z-INDEX 10F (evita desfase/desborde visual del MapView)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassBackground()
                .glassBar()
                .statusBarsPadding()
                .zIndex(10f)
        ) {
            // TOP BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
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
                        contentDescription = "Volver",
                        tint = EdSystemBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Panel", style = TextStyle(fontSize = 15.sp, color = EdSystemBlue))
                }

                Text(
                    text = "Edición de Clientes",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = EdLabelPrimary)
                )

                IconButton(onClick = { viewModel.fetchClientes() }) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = EdSystemBlue, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = EdSystemBlue)
                    }
                }
            }

            // CONTROLES: SELECTOR LISTA / MAPA + FILTROS (?dia=Lunes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Switcher Lista / Mapa
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EdFillQuaternary)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            EdicionesViewMode.LISTA to "Lista (${filteredClientes.size})",
                            EdicionesViewMode.MAPA to "Mapa"
                        ).forEach { (mode, label) ->
                            val selected = uiState.viewMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) EdSystemBlue else Color.Transparent)
                                    .clickable { viewModel.setViewMode(mode) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else EdLabelSecondary
                                )
                            }
                        }
                    }

                    // Filtro local rápido sobre las alertas devueltas por el backend
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (uiState.soloConAlertas) EdSystemAmber else EdSystemAmberLight)
                            .border(
                                width = 0.8.dp,
                                color = EdSystemAmber.copy(alpha = if (uiState.soloConAlertas) 1f else 0.45f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.toggleSoloConAlertas() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (uiState.soloConAlertas) Color.White else EdSystemAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Alertas",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.soloConAlertas) Color.White else EdSystemAmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filtro backend: ?dia=Lunes... (marcado por defecto con el día de visita actual)
                LazyRow(
                    state = diaRowState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        val isAll = uiState.selectedDia == null
                        DiaChip(
                            label = "Todos",
                            selected = isAll,
                            onClick = { viewModel.setDiaFilter(null) }
                        )
                    }
                    items(EdicionesClientesViewModel.DIAS_SEMANA) { dia ->
                        DiaChip(
                            label = dia,
                            selected = uiState.selectedDia.equals(dia, ignoreCase = true),
                            onClick = { viewModel.setDiaFilter(dia) }
                        )
                    }
                }

                if (uiState.viewMode == EdicionesViewMode.LISTA) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Buscar por cliente, código o alerta...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = EdLabelSecondary, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = EdLabelSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EdCardSurface,
                            unfocusedContainerColor = EdFillQuaternary,
                            focusedBorderColor = EdSystemBlue,
                            unfocusedBorderColor = EdBorderSeparator
                        )
                    )
                }
            }
        }

        // CONTENIDO PRINCIPAL: LISTA O MAPA (restringido a zIndex 0f y clipToBounds estricto)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .zIndex(0f)
                .clipToBounds()
                .navigationBarsPadding()
        ) {
                when (uiState.viewMode) {
                    EdicionesViewMode.LISTA -> {
                        if (uiState.isLoading && filteredClientes.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = EdSystemBlue)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Cargando clientes de edición...", fontSize = 14.sp, color = EdLabelSecondary)
                                }
                            }
                        } else if (filteredClientes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (uiState.soloConAlertas) {
                                        "No se encontraron clientes con alertas para los filtros seleccionados."
                                    } else {
                                        "No se encontraron clientes para los filtros seleccionados."
                                    },
                                    style = TextStyle(fontSize = 14.sp, color = EdLabelSecondary),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 72.dp)
                            ) {
                                items(filteredClientes, key = { "ed_cli_${it.clienteId}" }) { item ->
                                    ClienteEdicionListItem(
                                        item = item,
                                        onClick = { onNavigateToEditarCliente(item.clienteId) }
                                    )
                                }
                            }
                        }

                        // Botón Alta Cliente
                        AltaClienteFloatingButton(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp),
                            onClick = onNavigateToAltaCliente
                        )
                    }

                    EdicionesViewMode.MAPA -> {
                        EdicionesClientesMapView(
                            clientes = filteredClientes,
                            selectedDia = uiState.selectedDia,
                            selectedClient = uiState.selectedClientOnMap,
                            userLat = uiState.userLat,
                            userLon = uiState.userLon,
                            onSelectClient = { viewModel.selectClientOnMap(it) },
                            onEditClient = { onNavigateToEditarCliente(it.clienteId) },
                            onNavigateToAltaCliente = onNavigateToAltaCliente
                        )
                    }
                }
            }
        }
}

@Composable
private fun DiaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) EdSystemBlue else EdFillQuaternary)
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else EdLabelSecondary
        )
    }
}

@Composable
private fun ClienteEdicionListItem(
    item: ClienteEdicionItemDto,
    onClick: () -> Unit
) {
    val badgeStyle = resolveEstadoEdicionBadge(item.estadoNormalizado)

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
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.nombre.ifBlank { "Cliente #${item.clienteId}" },
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EdLabelPrimary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Código #${item.clienteId}",
                    style = TextStyle(fontSize = 12.sp, color = EdLabelSecondary, fontWeight = FontWeight.Medium)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            EstadoEdicionBadge(badgeStyle)
        }

        if (item.diasVisita.isNotEmpty() || item.dobleVisita) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.diasVisita.forEach { dia ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EdSystemBlueLight)
                            .border(0.6.dp, EdSystemBlue.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = dia,
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EdSystemBlue)
                        )
                    }
                }
                if (item.dobleVisita) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EdSystemRedLight)
                            .border(0.8.dp, EdSystemRed.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "2x",
                            style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = EdSystemRed)
                        )
                    }
                }
            }
        }

        // Alertas entregadas directamente por el backend (cero validaciones locales)
        if (item.alertas.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            BackendAlertasBox(alertas = item.alertas)
        }
    }
}

@Composable
private fun BackendAlertasBox(alertas: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(EdSystemAmberLight)
            .border(0.8.dp, EdSystemAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        alertas.forEach { alerta ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = EdSystemAmber,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = alerta,
                    style = TextStyle(fontSize = 11.5.sp, color = EdSystemAmber, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

private data class EstadoBadgeStyle(
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

private fun resolveEstadoEdicionBadge(estado: String): EstadoBadgeStyle {
    return when (estado) {
        ClienteEdicionItemDto.ESTADO_PENDIENTE -> EstadoBadgeStyle(
            label = "PENDIENTE",
            bgColor = EdSystemPurpleLight,
            textColor = EdSystemPurple
        )
        ClienteEdicionItemDto.ESTADO_APROBADO -> EstadoBadgeStyle(
            label = "APROBADO",
            bgColor = EdSystemGreenLight,
            textColor = EdSystemGreen
        )
        ClienteEdicionItemDto.ESTADO_RECHAZADO -> EstadoBadgeStyle(
            label = "RECHAZADO",
            bgColor = EdSystemRedLight,
            textColor = EdSystemRed
        )
        else -> EstadoBadgeStyle(
            label = "SIN EDICIÓN",
            bgColor = EdFillQuaternary,
            textColor = EdLabelSecondary
        )
    }
}

@Composable
private fun EstadoEdicionBadge(style: EstadoBadgeStyle) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(style.bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = style.label,
            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = style.textColor)
        )
    }
}

@Composable
private fun AltaClienteFloatingButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(EdSystemBlue)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Alta Cliente", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White))
        }
    }
}

@Composable
private fun EdicionesClientesMapView(
    clientes: List<ClienteEdicionItemDto>,
    selectedDia: String?,
    selectedClient: ClienteEdicionItemDto?,
    userLat: Double?,
    userLon: Double?,
    onSelectClient: (ClienteEdicionItemDto?) -> Unit,
    onEditClient: (ClienteEdicionItemDto) -> Unit,
    onNavigateToAltaCliente: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestClientes by rememberUpdatedState(clientes)
    val markersFolder = remember { FolderOverlay() }
    var showLegend by remember { mutableStateOf(true) }
    var hasCenteredForDia by remember(selectedDia) { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 21.0
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false

            val validClients = clientes.filter { it.latitud != 0.0 && it.longitud != 0.0 }
            val startPoint = when {
                validClients.isNotEmpty() -> GeoPoint(
                    validClients.map { it.latitud }.average(),
                    validClients.map { it.longitud }.average()
                )
                userLat != null && userLon != null -> GeoPoint(userLat, userLon)
                else -> GeoPoint(-16.5000, -68.1500)
            }
            controller.setCenter(startPoint)
            controller.setZoom(16.5)

            val touchOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    if (p == null) return false
                    val nearest = latestClientes
                        .filter { it.latitud != 0.0 && it.longitud != 0.0 }
                        .minByOrNull { c ->
                            val r = FloatArray(1)
                            Location.distanceBetween(p.latitude, p.longitude, c.latitud, c.longitud, r)
                            r[0]
                        }
                    if (nearest != null) {
                        val r = FloatArray(1)
                        Location.distanceBetween(p.latitude, p.longitude, nearest.latitud, nearest.longitud, r)
                        if (r[0] <= 60f) {
                            onSelectClient(nearest)
                            controller.animateTo(GeoPoint(nearest.latitud, nearest.longitud))
                            return true
                        }
                    }
                    onSelectClient(null)
                    return false
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            })

            overlays.add(touchOverlay)
            overlays.add(markersFolder)
        }
    }

    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(clientes, selectedDia) {
        markersFolder.items.clear()
        val valid = clientes.filter { it.latitud != 0.0 && it.longitud != 0.0 }
        valid.forEach { cliente ->
            val point = GeoPoint(cliente.latitud, cliente.longitud)
            val marker = Marker(mapView).apply {
                position = point
                title = null
                snippet = null
                infoWindow = null
                icon = EdicionPinDrawableCache.getPin(
                    context = context,
                    estado = cliente.estadoNormalizado,
                    hasAlertas = cliente.tieneAlertas,
                    dobleVisita = cliente.dobleVisita
                )
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    onSelectClient(cliente)
                    mapView.controller.animateTo(point)
                    true
                }
            }
            markersFolder.add(marker)
        }
        if (!hasCenteredForDia && valid.isNotEmpty()) {
            mapView.controller.setCenter(
                GeoPoint(valid.map { it.latitud }.average(), valid.map { it.longitud }.average())
            )
            hasCenteredForDia = true
        }
        mapView.postInvalidate()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        AndroidView(
            factory = { ctx ->
                (mapView.parent as? ViewGroup)?.removeView(mapView)
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    clipChildren = true
                    clipToPadding = true
                    clipToOutline = true
                    addView(
                        mapView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        )

        // Leyenda basada estrictamente en estado_edicion y alertas del backend
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 10.dp, start = 12.dp)
        ) {
            if (showLegend) {
                val conAlertas = clientes.count { it.estadoNormalizado == ClienteEdicionItemDto.ESTADO_SIN_EDICION && it.tieneAlertas }
                val pendientes = clientes.count { it.estadoNormalizado == ClienteEdicionItemDto.ESTADO_PENDIENTE }
                val aprobados = clientes.count { it.estadoNormalizado == ClienteEdicionItemDto.ESTADO_APROBADO }
                val rechazados = clientes.count { it.estadoNormalizado == ClienteEdicionItemDto.ESTADO_RECHAZADO }
                val sinAlertas = clientes.count { it.estadoNormalizado == ClienteEdicionItemDto.ESTADO_SIN_EDICION && !it.tieneAlertas }

                Column(
                    modifier = Modifier
                        .width(172.dp)
                        .glassFloatingCard(shape = RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EDICIONES (${clientes.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = EdLabelSecondary
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Ocultar leyenda",
                            tint = EdLabelSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { showLegend = false }
                        )
                    }
                    LegendRow(EdSystemAmber, "Con alertas ($conAlertas)")
                    LegendRow(EdSystemPurple, "Pendiente ($pendientes)")
                    LegendRow(EdSystemGreen, "Aprobado ($aprobados)")
                    LegendRow(EdSystemRed, "Rechazado ($rechazados)")
                    if (sinAlertas > 0) {
                        LegendRow(EdSystemBlue, "Sin edición ($sinAlertas)")
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .glassFloatingCard(shape = RoundedCornerShape(20.dp))
                        .clickable { showLegend = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Leyenda", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EdSystemBlue)
                }
            }
        }

        // Centrar en GPS si disponible
        if (userLat != null && userLon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(42.dp)
                    .glassFloatingCard(shape = CircleShape)
                    .clickable {
                        mapView.controller.animateTo(GeoPoint(userLat, userLon))
                        mapView.controller.setZoom(18.0)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Place, contentDescription = "Mi ubicación", tint = EdSystemBlue, modifier = Modifier.size(20.dp))
            }
        }

        if (selectedClient == null) {
            AltaClienteFloatingButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                onClick = onNavigateToAltaCliente
            )
        } else {
            // Tarjeta del cliente seleccionado en el mapa
            val badgeStyle = resolveEstadoEdicionBadge(selectedClient.estadoNormalizado)
            val borderColor = when {
                selectedClient.estadoNormalizado == ClienteEdicionItemDto.ESTADO_PENDIENTE -> EdSystemPurple
                selectedClient.estadoNormalizado == ClienteEdicionItemDto.ESTADO_APROBADO -> EdSystemGreen
                selectedClient.estadoNormalizado == ClienteEdicionItemDto.ESTADO_RECHAZADO -> EdSystemRed
                selectedClient.tieneAlertas -> EdSystemAmber
                else -> EdSystemBlue
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 0.8.dp,
                        brush = Brush.linearGradient(listOf(Color(0xC8FFFFFF), borderColor.copy(alpha = 0.48f))),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .background(
                        Brush.verticalGradient(listOf(Color(0xF0FFFFFF), Color(0xE0F2F8FF)))
                    )
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedClient.nombre.ifBlank { "Cliente #${selectedClient.clienteId}" },
                                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EdLabelPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Código #${selectedClient.clienteId}",
                                style = TextStyle(fontSize = 12.sp, color = EdLabelSecondary)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EstadoEdicionBadge(badgeStyle)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(EdFillQuaternary)
                                    .clickable { onSelectClient(null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = EdLabelSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    if (selectedClient.diasVisita.isNotEmpty() || selectedClient.dobleVisita) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            selectedClient.diasVisita.forEach { dia ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EdSystemBlueLight)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(dia, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EdSystemBlue)
                                }
                            }
                            if (selectedClient.dobleVisita) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EdSystemRedLight)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("2x", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = EdSystemRed)
                                }
                            }
                        }
                    }

                    if (selectedClient.alertas.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BackendAlertasBox(alertas = selectedClient.alertas)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { onEditClient(selectedClient) },
                        colors = ButtonDefaults.buttonColors(containerColor = EdSystemPurple),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Editar Datos Cliente",
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, color = EdLabelPrimary, fontWeight = FontWeight.Medium)
    }
}

private object EdicionPinDrawableCache {
    private val cache = mutableMapOf<String, Bitmap>()

    fun getPin(
        context: Context,
        estado: String,
        hasAlertas: Boolean,
        dobleVisita: Boolean
    ): Drawable {
        val colorInt = when {
            estado == ClienteEdicionItemDto.ESTADO_PENDIENTE -> 0xFF5856D6.toInt()
            estado == ClienteEdicionItemDto.ESTADO_APROBADO -> 0xFF34C759.toInt()
            estado == ClienteEdicionItemDto.ESTADO_RECHAZADO -> 0xFFFF3B30.toInt()
            hasAlertas -> 0xFFFF9500.toInt()
            else -> 0xFF007AFF.toInt()
        }
        val key = "${colorInt}_$dobleVisita"
        val bmp = cache.getOrPut(key) {
            val pad = 4f
            val width = 56
            val height = 68
            val bitmap = createBitmap(width, height)
            val canvas = Canvas(bitmap)
            val cx = width / 2f
            val cy = 22f + pad

            val path = android.graphics.Path().apply {
                moveTo(cx - 18f, 24f + pad)
                lineTo(cx + 18f, 24f + pad)
                lineTo(cx, 60f + pad)
                close()
            }

            if (dobleVisita) {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFF3B30.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawCircle(cx, cy, 20f, borderPaint)
                canvas.drawPath(path, borderPaint)
            }

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorInt
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, 20f, fillPaint)
            canvas.drawPath(path, fillPaint)

            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, 8f, centerPaint)
            bitmap
        }
        return bmp.toDrawable(context.resources)
    }
}
