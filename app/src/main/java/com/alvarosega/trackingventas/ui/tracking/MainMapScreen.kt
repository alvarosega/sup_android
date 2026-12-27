package com.alvarosega.trackingventas.ui.tracking

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Location
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import com.alvarosega.trackingventas.data.local.entity.getSaneamientoAlertas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassInputField
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassFloatingCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.tabular
import com.alvarosega.trackingventas.ui.visita.VisitaViewModel
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

private const val PROXIMITY_RADIUS_METERS = 150.0f

// Tokens Glass Sobrio
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemAmber get() = IosColors.SystemAmber
private val IosSystemPurple get() = IosColors.SystemPurple
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

enum class StoreMarkerStatus {
    VISITED_OK,
    VISITED_NO_PREVENTA,
    VISITED_SANEAMIENTO,
    VISITED_REVIEW,
    PENDING_SANEAMIENTO,
    PENDING_REVIEW,
    PENDING_OK,
    REFERENCIAL
}

@Composable
fun MainMapScreen(
    viewModel: MainMapViewModel = hiltViewModel(),
    visitaViewModel: VisitaViewModel,
    onBack: () -> Unit,
    onNavigateToVisita: () -> Unit,
    onNavigateToAltaCliente: () -> Unit,
    onNavigateToEditarCliente: (PlanRuteoEntity) -> Unit = {},
    onNavigateToInventario: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestLocation by viewModel.latestLocation.collectAsState()
    val mapMode by viewModel.mapMode.collectAsState()
    val showAllClients by viewModel.showAllClients.collectAsState()
    val isLoadingClients by viewModel.isLoadingClients.collectAsState()
    val clientDetails by viewModel.clientDetails.collectAsState()
    val clientSearchDirectory by viewModel.clientSearchDirectory.collectAsState()
    val isLoadingClientDirectory by viewModel.isLoadingClientDirectory.collectAsState()
    val doubleVisitClientIds by viewModel.doubleVisitClientIds.collectAsState()
    val loadingClientDetailId by viewModel.loadingClientDetailId.collectAsState()
    val clientDetailErrorId by viewModel.clientDetailErrorId.collectAsState()
    val routeBoundary by viewModel.routeBoundary.collectAsState()
    val isOperationActive by viewModel.isOperationActive.collectAsState()
    val allClients by viewModel.allClients.collectAsState()
    val visitasHoySummary by viewModel.visitasHoySummary.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val isRefreshingGps by viewModel.isRefreshingGps.collectAsState()
    val isDark = IosColors.isDark
    val keyboardController = LocalSoftwareKeyboardController.current

    // GET /api/plan-ruteo devuelve los pines del día (o todos con ?todos=1);
    // el estado visitado proviene de GET /api/visitas/hoy + visitas locales de hoy en Room
    val filteredClients = remember(allClients, selectedFilter, visitasHoySummary) {
        when (selectedFilter) {
            MapFilterType.TODOS -> allClients
            MapFilterType.PENDIENTES -> allClients.filter { !visitasHoySummary.isVisited(it.clientId) }
            MapFilterType.VISITADOS -> allClients.filter { visitasHoySummary.isVisited(it.clientId) }
        }
    }

    var selectedClient by remember { mutableStateOf<PlanRuteoEntity?>(null) }
    var selectedClientsGroup by remember { mutableStateOf<List<PlanRuteoEntity>>(emptyList()) }
    var selectedClientIndex by remember { mutableIntStateOf(0) }
    var selectedClientDistance by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val savedCamera = remember { viewModel.lastCameraState }
    var hasCenteredOnInitialLocation by remember {
        mutableStateOf(savedCamera != null || (latestLocation != null && latestLocation!!.latitude != 0.0 && latestLocation!!.longitude != 0.0))
    }
    var showLegend by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val searchResults = remember(isSearchOpen, allClients, searchQuery, clientSearchDirectory, clientDetails) {
        if (!isSearchOpen) emptyList()
        else MapClientSearchMatcher.filter(
            clients = allClients,
            query = searchQuery,
            directoryNames = clientSearchDirectory,
            detailClients = clientDetails
        )
    }

    val latestFilteredClients by rememberUpdatedState(filteredClients)
    val latestIsOperationActive by rememberUpdatedState(isOperationActive)

    // Capas independientes para evitar limpiar/reconstruir todos los marcadores en cada cambio de GPS o selección
    val boundaryFolder = remember { FolderOverlay() }
    val perimeterFolder = remember { FolderOverlay() }
    val clientMarkersFolder = remember { FolderOverlay() }
    val userMarkerFolder = remember { FolderOverlay() }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            val initialLoc = latestLocation
            val initialValidClients = filteredClients.filter { it.latitude != 0.0 && it.longitude != 0.0 }
            val (startPoint, startZoom) = when {
                savedCamera != null ->
                    GeoPoint(savedCamera.latitude, savedCamera.longitude) to savedCamera.zoomLevel
                initialLoc != null && initialLoc.latitude != 0.0 && initialLoc.longitude != 0.0 ->
                    GeoPoint(initialLoc.latitude, initialLoc.longitude) to 18.5
                initialValidClients.isNotEmpty() ->
                    GeoPoint(
                        initialValidClients.map { it.latitude }.average(),
                        initialValidClients.map { it.longitude }.average()
                    ) to 18.5
                else -> GeoPoint(-16.5000, -68.1500) to 18.5
            }
            controller.setCenter(startPoint)
            controller.setZoom(startZoom)

            val mapTouchOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    if (p == null) return false
                    val currentClients = latestFilteredClients
                    val nearest = currentClients.minByOrNull { client ->
                        val res = FloatArray(1)
                        Location.distanceBetween(p.latitude, p.longitude, client.latitude, client.longitude, res)
                        res[0]
                    }
                    if (nearest != null) {
                        val res = FloatArray(1)
                        Location.distanceBetween(p.latitude, p.longitude, nearest.latitude, nearest.longitude, res)
                        if (res[0] <= 60.0f) { // Amplia área táctil de 60m alrededor del pin
                            val nearby = currentClients.filter { other ->
                                val r = FloatArray(1)
                                Location.distanceBetween(nearest.latitude, nearest.longitude, other.latitude, other.longitude, r)
                                r[0] <= 30.0f
                            }
                            if (nearby.size > 1) {
                                selectedClientsGroup = nearby
                                selectedClientIndex = nearby.indexOf(nearest).coerceAtLeast(0)
                                selectedClient = nearby[selectedClientIndex]
                            } else {
                                selectedClientsGroup = listOf(nearest)
                                selectedClientIndex = 0
                                selectedClient = nearest
                            }
                            controller.animateTo(GeoPoint(nearest.latitude, nearest.longitude))
                            return true
                        }
                    }
                    return false
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            })

            // Orden fijo de capas (fondo -> frente): frontera, eventos, perímetro, pines clientes, marcador usuario
            overlays.add(boundaryFolder)
            overlays.add(mapTouchOverlay)
            overlays.add(perimeterFolder)
            overlays.add(clientMarkersFolder)
            overlays.add(userMarkerFolder)

            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    val center = mapCenter
                    viewModel.saveCameraState(center.latitude, center.longitude, zoomLevelDouble)
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    val center = mapCenter
                    viewModel.saveCameraState(center.latitude, center.longitude, zoomLevelDouble)
                    return false
                }
            })
        }
    }

    BackHandler {
        when {
            isSearchOpen -> {
                isSearchOpen = false
                searchQuery = ""
                keyboardController?.hide()
            }
            selectedClient != null -> {
                selectedClient = null
            }
            else -> onBack()
        }
    }

    // Filtro nocturno refinado para tiles OSMDroid cuando el modo oscuro está activo
    LaunchedEffect(isDark) {
        mapView.overlayManager.tilesOverlay.setColorFilter(
            if (isDark) createDarkMapColorFilter() else null
        )
        mapView.invalidate()
    }

    // Posición raíz del mapa (sin captura/blur de bitmap en CPU para ahorro máximo de batería)
    var mapContainerRootPos by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(lifecycleOwner) {
        var isFirstResume = true
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (isFirstResume) {
                        isFirstResume = false
                        // Actualización silenciosa de GPS solo si pasó la ventana de frescura (sin spinner)
                        viewModel.forceRefreshGps(silent = true)
                        viewModel.fetchVisitasHoy()
                    } else {
                        viewModel.checkWorkdayStatus(forceRefresh = false)
                        viewModel.forceRefreshGps(silent = true)
                        viewModel.syncPlanRuteo(forceRefresh = false)
                        viewModel.fetchVisitasHoy()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val center = mapView.mapCenter
                    viewModel.saveCameraState(center.latitude, center.longitude, mapView.zoomLevelDouble)
                    mapView.onPause()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            val center = mapView.mapCenter
            viewModel.saveCameraState(center.latitude, center.longitude, mapView.zoomLevelDouble)
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
        }
    }

    // Si la lista de pines cambia (ej. al desactivar ?todos=1), cerrar tarjeta si el pin ya no está visible
    LaunchedEffect(filteredClients) {
        val currentSel = selectedClient
        if (currentSel != null && filteredClients.none { it.clientId == currentSel.clientId }) {
            selectedClient = null
            selectedClientsGroup = emptyList()
            selectedClientIndex = 0
        }
        if (!hasCenteredOnInitialLocation && latestLocation == null && filteredClients.isNotEmpty()) {
            val validClients = filteredClients.filter { it.latitude != 0.0 && it.longitude != 0.0 }
            if (validClients.isNotEmpty()) {
                val avgLat = validClients.map { it.latitude }.average()
                val avgLon = validClients.map { it.longitude }.average()
                mapView.controller.setCenter(GeoPoint(avgLat, avgLon))
                mapView.controller.setZoom(18.5)
                viewModel.saveCameraState(avgLat, avgLon, 18.5)
            }
        }
    }

    // Carga bajo demanda del detalle del cliente ÚNICAMENTE al seleccionar un pin
    LaunchedEffect(selectedClient?.clientId) {
        val clientId = selectedClient?.clientId ?: return@LaunchedEffect
        viewModel.loadClientDetail(clientId)
    }

    LaunchedEffect(latestLocation, selectedClient) {
        val client = selectedClient
        val loc = latestLocation
        if (client != null && loc != null) {
            val results = FloatArray(1)
            Location.distanceBetween(loc.latitude, loc.longitude, client.latitude, client.longitude, results)
            selectedClientDistance = results[0]
        } else {
            selectedClientDistance = Float.MAX_VALUE
        }
    }

    LaunchedEffect(latestLocation) {
        latestLocation?.let { loc ->
            if (!hasCenteredOnInitialLocation && loc.latitude != 0.0 && loc.longitude != 0.0) {
                mapView.controller.setCenter(GeoPoint(loc.latitude, loc.longitude))
                mapView.controller.setZoom(18.5)
                viewModel.saveCameraState(loc.latitude, loc.longitude, 18.5)
                hasCenteredOnInitialLocation = true
            }
        }
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    // Capa 1: Polígono oficial de frontera (solo se redibuja si cambia routeBoundary o el tema)
    LaunchedEffect(routeBoundary, isDark) {
        boundaryFolder.items.clear()
        val polygonPoints = routeBoundary?.puntos
            ?.filter { it.latitud != 0.0 && it.longitud != 0.0 }
            ?.map { GeoPoint(it.latitud, it.longitud) }
            ?: emptyList()

        if (polygonPoints.size >= 3) {
            val density = context.resources.displayMetrics.density
            val boundaryPolygon = Polygon(mapView).apply {
                points = polygonPoints
                outlinePaint.color = if (isDark) 0xCC54A8FF.toInt() else 0xB3007AFF.toInt()
                outlinePaint.strokeWidth = 1.8f * density
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.isAntiAlias = true
                outlinePaint.pathEffect = DashPathEffect(floatArrayOf(8f * density, 6f * density), 0f)
                fillPaint.color = if (isDark) 0x1A54A8FF else 0x13007AFF
                infoWindow = null
                setOnClickListener { _, _, _ -> false }
            }
            boundaryFolder.add(boundaryPolygon)
        }
        mapView.postInvalidate()
    }

    // Capa 2: Perímetro de 150m del cliente seleccionado (solo se redibuja al seleccionar/cerrar pin)
    LaunchedEffect(selectedClient) {
        perimeterFolder.items.clear()
        selectedClient?.let { client ->
            val circlePoints = Polygon.pointsAsCircle(
                GeoPoint(client.latitude, client.longitude),
                PROXIMITY_RADIUS_METERS.toDouble()
            )
            val perimeter = Polygon(mapView).apply {
                points = circlePoints
                fillPaint.color = 0x22007AFF
                fillPaint.style = Paint.Style.FILL
                outlinePaint.color = 0xFF007AFF.toInt()
                outlinePaint.strokeWidth = 3f
                infoWindow = null
                setOnClickListener { _, _, _ -> false }
            }
            perimeterFolder.add(perimeter)
        }
        mapView.postInvalidate()
    }

    // Capa 3: Marcadores de clientes (NO se reconstruyen al mover GPS ni al tocar un pin)
    val censoDetailsKey = if (mapMode == MapMode.CENSO) clientDetails else null
    LaunchedEffect(filteredClients, visitasHoySummary, doubleVisitClientIds, mapMode, censoDetailsKey) {
        clientMarkersFolder.items.clear()
        val isCensoMode = mapMode == MapMode.CENSO

        filteredClients.forEach { client ->
            val clientPoint = GeoPoint(client.latitude, client.longitude)
            val detailLoaded = if (isCensoMode) clientDetails[client.clientId] else null
            val isOtherDay = client.status.equals("referencial", ignoreCase = true)
            val visitedPreventaToday = visitasHoySummary.isPreventa(client.clientId)

            val markerStatus = if (!isCensoMode) {
                when (visitedPreventaToday) {
                    true -> StoreMarkerStatus.VISITED_OK // Verde: visitado hoy con Preventa
                    false -> StoreMarkerStatus.VISITED_NO_PREVENTA // Rojo: visitado hoy sin preventa
                    null -> if (isOtherDay) StoreMarkerStatus.REFERENCIAL else StoreMarkerStatus.PENDING_OK
                }
            } else {
                if (detailLoaded != null) {
                    when {
                        detailLoaded.hasPendingReview -> StoreMarkerStatus.PENDING_REVIEW
                        detailLoaded.getSaneamientoAlertas().isNotEmpty() || detailLoaded.requiereSaneamiento -> StoreMarkerStatus.PENDING_SANEAMIENTO
                        else -> StoreMarkerStatus.PENDING_OK
                    }
                } else {
                    StoreMarkerStatus.PENDING_OK
                }
            }

            val marker = Marker(mapView).apply {
                position = clientPoint
                title = null
                snippet = null
                infoWindow = null
                icon = getStoreMarkerDrawable(
                    context,
                    status = markerStatus,
                    hasDoubleVisit = doubleVisitClientIds.contains(client.clientId)
                )
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    if (!viewModel.isGpsEnabled()) {
                        Toast.makeText(context, "El GPS está desactivado. Actívalo para interactuar con las visitas.", Toast.LENGTH_SHORT).show()
                        return@setOnMarkerClickListener true
                    }
                    if (!latestIsOperationActive) {
                        Toast.makeText(context, "Fuera de horario laboral. No se pueden registrar visitas en este momento.", Toast.LENGTH_SHORT).show()
                        return@setOnMarkerClickListener true
                    }
                    val currentClients = latestFilteredClients
                    val nearby = currentClients.filter { other ->
                        val res = FloatArray(1)
                        Location.distanceBetween(client.latitude, client.longitude, other.latitude, other.longitude, res)
                        res[0] <= 30.0f
                    }
                    if (nearby.size > 1) {
                        selectedClientsGroup = nearby
                        selectedClientIndex = nearby.indexOf(client).coerceAtLeast(0)
                        selectedClient = nearby[selectedClientIndex]
                    } else {
                        selectedClientsGroup = listOf(client)
                        selectedClientIndex = 0
                        selectedClient = client
                    }
                    mapView.controller.animateTo(clientPoint)
                    true
                }
            }
            clientMarkersFolder.add(marker)
        }
        mapView.postInvalidate()
    }

    // Capa 4: Marcador del vendedor (solo actualiza 1 marcador cuando cambia la ubicación GPS)
    LaunchedEffect(latestLocation) {
        userMarkerFolder.items.clear()
        latestLocation?.let { loc ->
            val userPoint = GeoPoint(loc.latitude, loc.longitude)
            val userMarker = Marker(mapView).apply {
                position = userPoint
                title = null
                snippet = null
                infoWindow = null
                icon = getUserMarkerDrawable(context)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                setOnMarkerClickListener { _, _ -> true }
            }
            userMarkerFolder.add(userMarker)
        }
        mapView.postInvalidate()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
    ) {
        // BARRA SUPERIOR LIQUID GLASS UNIFICADA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassBackground()
                .zIndex(10f)
        ) {
            val topTitle = when (mapMode) {
                MapMode.CENSO -> "Mapa de Clientes"
                MapMode.INVENTARIO -> "Toma de Stock"
                MapMode.VISITAS -> "Mapa de Visitas"
            }
            NexoTopBar(
                title = topTitle,
                onNavigateBack = onBack,
                modifier = Modifier.statusBarsPadding(),
                actions = {
                    NexoGlassCircleButton(
                        onClick = {
                            val opening = !isSearchOpen
                            isSearchOpen = opening
                            if (opening) {
                                viewModel.ensureClientSearchDirectoryLoaded()
                            } else {
                                searchQuery = ""
                                keyboardController?.hide()
                            }
                        },
                        contentDescription = if (isSearchOpen) "Cerrar buscador" else "Buscar cliente",
                        icon = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                        tint = if (isSearchOpen) IosSystemBlue else IosLabelPrimary,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    NexoGlassCircleButton(
                        onClick = {
                            viewModel.syncPlanRuteo(clearDetailCache = true, forceRefresh = true)
                            viewModel.fetchVisitasHoy()
                            viewModel.fetchFronteraRuta(forceRefresh = true)
                            selectedClient?.let { viewModel.loadClientDetail(it.clientId, forceRefresh = true) }
                            viewModel.refreshAppModules(forceRefresh = true)
                            viewModel.checkWorkdayStatus(forceRefresh = true)
                            viewModel.forceRefreshGps()
                            Toast.makeText(context, "Sincronizando plan de ruta y permisos...", Toast.LENGTH_SHORT).show()
                        },
                        contentDescription = "Sincronizar",
                        icon = Icons.Default.Refresh,
                        tint = IosSystemBlue,
                        size = 38.dp,
                        isLoading = isRefreshingGps || isLoadingClients
                    )
                }
            )
        }

        // ÁREA DEL MAPA (RESTRINGIDA EN CAPA Z-INDEX 0F)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .zIndex(0f)
                .navigationBarsPadding()
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        mapContainerRootPos = coords.positionInRoot()
                    }
            )

            val isGpsOn = viewModel.isGpsEnabled()
            val showQuickFilterBar = mapMode != MapMode.CENSO && !isSearchOpen
            val topOverlayOffset = when {
                !isGpsOn && showQuickFilterBar -> 92.dp
                !isGpsOn -> 44.dp
                showQuickFilterBar -> 60.dp
                else -> 12.dp
            }

            // Alerta GPS Desactivado Banner
            if (!isGpsOn) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(IosSystemAmber)
                        .clickable { context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "GPS desactivado · Toca para encender la ubicación",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Píldora segmentada Liquid Glass de filtros rápidos (Todos · Pendientes · Visitados)
            if (showQuickFilterBar) {
                val totalCount = allClients.size
                val visitedCount = remember(allClients, visitasHoySummary) {
                    allClients.count { visitasHoySummary.isVisited(it.clientId) }
                }
                val pendingCount = (totalCount - visitedCount).coerceAtLeast(0)

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (!isGpsOn) 44.dp else 10.dp, start = 12.dp, end = 12.dp)
                        .fillMaxWidth()
                        .glassFloatingCard(shape = RoundedCornerShape(50))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapFilterPillItem(
                        label = "Todos",
                        count = totalCount,
                        selected = selectedFilter == MapFilterType.TODOS,
                        accentColor = IosSystemBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setFilter(MapFilterType.TODOS) }
                    )
                    MapFilterPillItem(
                        label = "Pendientes",
                        count = pendingCount,
                        selected = selectedFilter == MapFilterType.PENDIENTES,
                        accentColor = IosSystemBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setFilter(MapFilterType.PENDIENTES) }
                    )
                    MapFilterPillItem(
                        label = "Visitados",
                        count = visitedCount,
                        selected = selectedFilter == MapFilterType.VISITADOS,
                        accentColor = IosSystemGreen,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setFilter(MapFilterType.VISITADOS) }
                    )
                }
            }

            // Buscador flotante Liquid Glass (por nombre o código de cliente)
            androidx.compose.animation.AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (!isGpsOn) 44.dp else 10.dp, start = 12.dp, end = 12.dp)
                    .zIndex(20f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassFloatingCard(shape = RoundedCornerShape(22.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NexoGlassInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Buscar por nombre o código...",
                        leadingIcon = Icons.Default.Search,
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isLoadingClientDirectory) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 1.8.dp,
                                        color = IosSystemBlue
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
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
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val scopeText = if (showAllClients) {
                            "${searchResults.size} de ${allClients.size} clientes"
                        } else {
                            "${searchResults.size} en ruta de hoy"
                        }
                        Text(
                            text = scopeText,
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = IosLabelSecondary
                            ).tabular()
                        )
                        if (!showAllClients) {
                            Text(
                                text = "Incluir todos los días",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosSystemBlue
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isLoadingClients) {
                                        viewModel.toggleShowAllClients()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Sin clientes cargados en el mapa"
                                } else {
                                    "Sin coincidencias para \"$searchQuery\""
                                },
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    color = IosLabelSecondary
                                )
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(searchResults, key = { it.client.clientId }) { candidate ->
                                val pin = candidate.client
                                val visitedPreventa = visitasHoySummary.isPreventa(pin.clientId)
                                val isOtherDay = pin.status.equals("referencial", ignoreCase = true)
                                val dotColor = when (visitedPreventa) {
                                    true -> IosSystemGreen
                                    false -> IosSystemRed
                                    null -> if (isOtherDay) IosLabelSecondary else IosSystemBlue
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            isSearchOpen = false
                                            searchQuery = ""
                                            keyboardController?.hide()
                                            if (selectedFilter != MapFilterType.TODOS &&
                                                filteredClients.none { it.clientId == pin.clientId }
                                            ) {
                                                viewModel.setFilter(MapFilterType.TODOS)
                                            }
                                            selectedClientsGroup = listOf(pin)
                                            selectedClientIndex = 0
                                            selectedClient = pin
                                            if (pin.latitude != 0.0 && pin.longitude != 0.0) {
                                                val target = GeoPoint(pin.latitude, pin.longitude)
                                                mapView.controller.setZoom(19.0)
                                                mapView.controller.animateTo(target)
                                                viewModel.saveCameraState(pin.latitude, pin.longitude, 19.0)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.displayName.ifBlank { "Cliente #${pin.clientId}" },
                                            style = TextStyle(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IosLabelPrimary
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "#${pin.clientId}" + if (candidate.dayLabel.isNotBlank()) " · ${candidate.dayLabel}" else "",
                                            style = TextStyle(
                                                fontSize = 11.sp,
                                                color = IosLabelSecondary
                                            ).tabular(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = IosColors.LabelTertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Leyenda de Colores Flotante en Mapa (Colapsada por defecto, Top-Start)
            if (!isSearchOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = topOverlayOffset, start = 12.dp)
                ) {
                    if (showLegend) {
                        Column(
                            modifier = Modifier
                                .width(174.dp)
                                .glassFloatingCard(shape = RoundedCornerShape(16.dp))
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isCensoMode = mapMode == MapMode.CENSO
                                val headerTitle = when {
                                    isCensoMode -> "EDICIÓN (${allClients.size})"
                                    showAllClients -> "TODOS (${allClients.size})"
                                    else -> "RUTA HOY (${allClients.size})"
                                }

                                Text(
                                    text = headerTitle,
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IosLabelSecondary,
                                        letterSpacing = 0.5.sp
                                    ).tabular()
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Ocultar leyenda",
                                    tint = IosLabelSecondary,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { showLegend = false }
                                )
                            }

                            val isCensoMode = mapMode == MapMode.CENSO

                            if (!isCensoMode) {
                                val todayClients = allClients.filter { !it.status.equals("referencial", ignoreCase = true) }
                                val pendingCount = todayClients.count { !visitasHoySummary.isVisited(it.clientId) }
                                val preventaCount = allClients.count { visitasHoySummary.isPreventa(it.clientId) == true }
                                val sinPreventaCount = allClients.count { visitasHoySummary.isPreventa(it.clientId) == false }
                                val otherDayCount = allClients.count {
                                    it.status.equals("referencial", ignoreCase = true) &&
                                        !visitasHoySummary.isVisited(it.clientId)
                                }

                                LegendDotRow(color = IosSystemBlue, label = "Pendiente", count = pendingCount)
                                LegendDotRow(color = IosSystemGreen, label = "Preventa", count = preventaCount)
                                LegendDotRow(color = IosSystemRed, label = "Sin preventa", count = sinPreventaCount)

                                if (showAllClients || otherDayCount > 0) {
                                    LegendDotRow(color = IosLabelSecondary, label = "Otro día", count = otherDayCount)
                                }

                                val doubleVisitCount = allClients.count { doubleVisitClientIds.contains(it.clientId) }
                                if (doubleVisitCount > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .background(IosSystemBlue, CircleShape)
                                                    .border(1.4.dp, IosSystemRed, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text("Doble día", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                        }
                                        Text(
                                            text = "$doubleVisitCount",
                                            style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary, fontWeight = FontWeight.SemiBold).tabular()
                                        )
                                    }
                                }
                            } else {
                                LegendDotRow(color = IosSystemBlue, label = "Clientes", count = allClients.size)
                                Text(
                                    text = "Toca un pin para ver datos",
                                    fontSize = 10.sp,
                                    color = IosLabelSecondary
                                )
                            }
                        }
                    } else {
                        val todayClientsCount = allClients.count { !it.status.equals("referencial", ignoreCase = true) }
                        val visitedTodayCount = allClients.count { visitasHoySummary.isVisited(it.clientId) }

                        Row(
                            modifier = Modifier
                                .glassFloatingCard(shape = RoundedCornerShape(50))
                                .clickable { showLegend = true }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(6.5.dp).background(IosSystemBlue, CircleShape))
                            Box(modifier = Modifier.size(6.5.dp).background(IosSystemGreen, CircleShape))
                            Box(modifier = Modifier.size(6.5.dp).background(IosSystemRed, CircleShape))
                            if (mapMode != MapMode.CENSO && todayClientsCount > 0) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "$visitedTodayCount/$todayClientsCount",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosLabelPrimary
                                    ).tabular()
                                )
                            }
                        }
                    }
                }

                // Botones Superiores Derechos (GPS + Todos los clientes)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = topOverlayOffset, end = 12.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Refrescar GPS
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .glassFloatingCard(shape = CircleShape)
                            .clickable {
                                val currentLoc = latestLocation
                                if (currentLoc != null) {
                                    mapView.controller.animateTo(GeoPoint(currentLoc.latitude, currentLoc.longitude))
                                    mapView.controller.setZoom(19.0)
                                }
                                viewModel.forceRefreshGps { lat, lon ->
                                    mapView.controller.animateTo(GeoPoint(lat, lon))
                                    mapView.controller.setZoom(19.0)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRefreshingGps) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 1.8.dp, color = IosSystemBlue)
                        } else {
                            Icon(imageVector = Icons.Default.Place, contentDescription = "Actualizar GPS", tint = IosSystemBlue, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Toggle todos los clientes (GET /api/plan-ruteo?todos=1 vs día actual)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (showAllClients) {
                                    Modifier.glassPillButton(tintColor = IosSystemPurple, shape = CircleShape)
                                } else {
                                    Modifier.glassFloatingCard(shape = CircleShape)
                                }
                            )
                            .clickable(enabled = !isLoadingClients) { viewModel.toggleShowAllClients() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoadingClients) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 1.8.dp,
                                color = if (showAllClients) IosSystemPurple else IosSystemBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Ver todos los clientes",
                                tint = if (showAllClients) IosSystemPurple else IosLabelSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Botón Alta Cliente (Solo visible en Modo Saneamiento sin pin seleccionado)
            if (mapMode == MapMode.CENSO && selectedClient == null && !isSearchOpen) {
                NexoPrimaryButton(
                    text = "Alta Cliente",
                    leadingIcon = Icons.Default.Add,
                    onClick = onNavigateToAltaCliente,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .width(164.dp)
                )
            }

                // Tarjeta bajo demanda del pin seleccionado al tocar el mapa
                selectedClient?.let { activePin ->
                    val cachedDetail = clientDetails[activePin.clientId]
                    val latestPin = allClients.firstOrNull { it.clientId == activePin.clientId } ?: activePin
                    val displayClient = if (cachedDetail != null) {
                        cachedDetail.copy(day = latestPin.day.ifBlank { cachedDetail.day })
                    } else {
                        latestPin
                    }
                    val hasLoadedDetail = cachedDetail != null || displayClient.clientName.isNotBlank()
                    val isLoadingDetail = loadingClientDetailId == activePin.clientId && !hasLoadedDetail
                    val hasDetailError = clientDetailErrorId == activePin.clientId && !hasLoadedDetail

                    val distToClient = if (latestLocation != null) {
                        val res = FloatArray(1)
                        Location.distanceBetween(
                            latestLocation!!.latitude,
                            latestLocation!!.longitude,
                            activePin.latitude,
                            activePin.longitude,
                            res
                        )
                        res[0].toDouble()
                    } else null

                    val isInRange = (distToClient ?: Float.MAX_VALUE.toDouble()) <= PROXIMITY_RADIUS_METERS.toDouble()
                    val isCensoMode = mapMode == MapMode.CENSO
                    val backendAlertas = if (hasLoadedDetail) displayClient.getSaneamientoAlertas() else emptyList()
                    val hasBackendAlertas = backendAlertas.isNotEmpty() || (hasLoadedDetail && (displayClient.requiereSaneamiento || displayClient.saneamientoObligatorio))

                    val selectedPreventaToday = visitasHoySummary.isPreventa(displayClient.clientId)
                    val cardBorderColor = if (!isCensoMode) {
                        when (selectedPreventaToday) {
                            true -> IosSystemGreen
                            false -> IosSystemRed
                            null -> IosSystemBlue
                        }
                    } else {
                        when {
                            selectedPreventaToday == true -> IosSystemGreen
                            selectedPreventaToday == false -> IosSystemRed
                            hasLoadedDetail && displayClient.hasPendingReview -> IosSystemPurple
                            hasBackendAlertas -> IosSystemAmber
                            else -> IosSystemBlue
                        }
                    }

                    val cardShape = RoundedCornerShape(24.dp)

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .clip(cardShape)
                            .background(IosColors.DialogGlassSurface)
                            .border(
                                width = 0.6.dp,
                                brush = IosColors.GlassStrongBorderGradient,
                                shape = cardShape
                            )
                    ) {
                        // Acento superior hairline según estado del pin
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(0.36f)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(cardBorderColor.copy(alpha = 0.78f))
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            // Selector compacto si hay varios pines superpuestos en <= 30m
                            if (selectedClientsGroup.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pin ${selectedClientIndex + 1} de ${selectedClientsGroup.size} en esta zona",
                                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IosSystemBlue)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(IosColors.SystemBlueLight)
                                                .clickable {
                                                    val prevIdx = if (selectedClientIndex > 0) selectedClientIndex - 1 else selectedClientsGroup.lastIndex
                                                    selectedClientIndex = prevIdx
                                                    selectedClient = selectedClientsGroup[prevIdx]
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Anterior", tint = IosSystemBlue, modifier = Modifier.size(14.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(IosColors.SystemBlueLight)
                                                .clickable {
                                                    val nextIdx = (selectedClientIndex + 1) % selectedClientsGroup.size
                                                    selectedClientIndex = nextIdx
                                                    selectedClient = selectedClientsGroup[nextIdx]
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Siguiente", tint = IosSystemBlue, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }

                            // Cabecera: Nombre (o Cliente #ID mientras carga), Día(s) y botón cerrar
                            val diasVisitaList = displayClient.day
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .distinct()
                            val isDoubleVisitClient = doubleVisitClientIds.contains(displayClient.clientId) || diasVisitaList.size >= 2

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayClient.clientName.ifBlank { "Cliente #${displayClient.clientId}" },
                                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (diasVisitaList.size == 1) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(IosColors.SystemBlueLight)
                                                .border(0.6.dp, IosSystemBlue.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = diasVisitaList.first(),
                                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                                            )
                                        }
                                    }

                                    if (isDoubleVisitClient) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(IosColors.SystemRedLight)
                                                .border(0.8.dp, IosSystemRed.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "2x",
                                                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = IosSystemRed)
                                            )
                                        }
                                    }

                                    if (isCensoMode && hasLoadedDetail) {
                                        CensoEditButton(
                                            isSaneamientoRequerido = hasBackendAlertas,
                                            onClick = { onNavigateToEditarCliente(displayClient) }
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(IosFillQuaternary)
                                            .clickable {
                                                selectedClient = null
                                                selectedClientsGroup = emptyList()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Cerrar tarjeta",
                                            tint = IosLabelSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            // Chips de días de visita cuando el cliente tiene múltiples días (ej. Lunes, Jueves)
                            if (diasVisitaList.size > 1) {
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Días de visita:",
                                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary)
                                    )
                                    diasVisitaList.forEach { dia ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(IosColors.SystemBlueLight)
                                                .border(0.6.dp, IosSystemRed.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = dia,
                                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isLoadingDetail) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(IosColors.CardSurfaceSubtle)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = IosSystemBlue
                                    )
                                    Text(
                                        text = "Cargando datos del cliente #${displayClient.clientId}...",
                                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(4.dp))

                                val rawPhone = displayClient.celular?.ifBlank { null } ?: displayClient.telefono?.ifBlank { null } ?: ""
                                val cleanPhone = rawPhone.filter { it.isDigit() }
                                val hasWhatsApp = cleanPhone.length >= 7

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${displayClient.clientId} • ${displayClient.tipoNegocio?.ifBlank { null } ?: "General"}",
                                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rawPhone.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = if (hasWhatsApp) {
                                                Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(IosColors.SystemGreenLight)
                                                    .border(0.6.dp, IosSystemGreen.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val waPhone = if (cleanPhone.startsWith("591")) cleanPhone else "591$cleanPhone"
                                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$waPhone"))
                                                        context.startActivity(intent)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            } else Modifier
                                        ) {
                                            if (hasWhatsApp) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(IosSystemGreen),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Call,
                                                        contentDescription = "WhatsApp",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(9.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = rawPhone,
                                                style = TextStyle(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hasWhatsApp) IosSystemGreen else IosSystemBlue
                                                )
                                            )
                                        }
                                    }
                                }

                                if (!displayClient.address.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = displayClient.address,
                                        style = TextStyle(fontSize = 11.5.sp, color = IosLabelSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (hasDetailError) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(IosColors.SystemAmberLight)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Detalle no disponible sin conexión",
                                            style = TextStyle(fontSize = 11.sp, color = IosSystemAmber, fontWeight = FontWeight.Medium)
                                        )
                                        Text(
                                            text = "Reintentar",
                                            style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.clickable {
                                                viewModel.loadClientDetail(activePin.clientId, forceRefresh = true)
                                            }
                                        )
                                    }
                                } else {
                                    val pctAvance = if (displayClient.objetivoAlDia > 0.0) {
                                        (displayClient.ventaAcumulada / displayClient.objetivoAlDia) * 100.0
                                    } else {
                                        0.0
                                    }
                                    val avanceColor = when {
                                        displayClient.objetivoAlDia <= 0.0 -> IosLabelSecondary
                                        pctAvance >= 100.0 -> IosSystemGreen
                                        pctAvance >= 50.0 -> IosColors.SystemOrange
                                        else -> IosSystemRed
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            Column {
                                                Text(
                                                    text = "Objetivo",
                                                    style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                )
                                                Text(
                                                    text = "Bs. ${String.format(java.util.Locale.US, "%.2f", displayClient.objetivoAlDia)}",
                                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary).tabular()
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "Acumulado",
                                                    style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                )
                                                Text(
                                                    text = "Bs. ${String.format(java.util.Locale.US, "%.2f", displayClient.ventaAcumulada)}",
                                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue).tabular()
                                                )
                                            }
                                        }
                                        NexoStatusPill(
                                            text = String.format(java.util.Locale.US, "%.1f%%", pctAvance),
                                            accentColor = avanceColor
                                        )
                                    }
                                }

                                // Mostrar únicamente alertas entregadas por el backend (sin validaciones locales)
                                if (isCensoMode && backendAlertas.isNotEmpty()) {
                                    val alertaTexto = backendAlertas.joinToString(" • ")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(IosColors.SystemAmberLight)
                                            .border(IosDimensions.GlassHairlineBorder, IosSystemAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Edit, contentDescription = null, tint = IosSystemAmber, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = alertaTexto,
                                                fontSize = 11.sp,
                                                color = IosSystemAmber,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Botón de Acción Principal Liquid Glass
                            when (mapMode) {
                                MapMode.CENSO -> {
                                    NexoPrimaryButton(
                                        text = "Editar Datos Cliente",
                                        leadingIcon = Icons.Default.Edit,
                                        accentStart = Color(0xFF8854F6),
                                        accentEnd = Color(0xFF6225DB),
                                        onClick = { onNavigateToEditarCliente(displayClient) },
                                        modifier = Modifier.height(46.dp)
                                    )
                                }
                                MapMode.INVENTARIO -> {
                                    NexoPrimaryButton(
                                        text = "Toma de Stock",
                                        accentStart = Color(0xFF1EC767),
                                        accentEnd = Color(0xFF0C8F44),
                                        onClick = {
                                            if (!viewModel.isGpsEnabled()) {
                                                Toast.makeText(context, "El GPS está apagado. Debe activar la ubicación para realizar la toma de stock.", Toast.LENGTH_LONG).show()
                                                context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                return@NexoPrimaryButton
                                            }
                                            val loc = latestLocation
                                            if (loc == null) {
                                                Toast.makeText(context, "Esperando señal GPS...", Toast.LENGTH_SHORT).show()
                                                return@NexoPrimaryButton
                                            }
                                            visitaViewModel.startVisitaForClient(
                                                client = displayClient,
                                                distanceMeters = (distToClient ?: Float.MAX_VALUE.toDouble()).toFloat(),
                                                lat = loc.latitude,
                                                lon = loc.longitude,
                                                accuracy = loc.accuracy
                                            )
                                            onNavigateToInventario(displayClient.clientId)
                                        },
                                        modifier = Modifier.height(46.dp)
                                    )
                                }
                                else -> {
                                    if (isInRange) {
                                        NexoPrimaryButton(
                                            text = "Registrar Visita",
                                            accentStart = Color(0xFF1EC767),
                                            accentEnd = Color(0xFF0C8F44),
                                            onClick = {
                                                if (!viewModel.isGpsEnabled()) {
                                                    Toast.makeText(context, "El GPS está apagado. Debe activar la ubicación para registrar una visita.", Toast.LENGTH_LONG).show()
                                                    context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                    return@NexoPrimaryButton
                                                }
                                                val loc = latestLocation
                                                if (loc == null) {
                                                    Toast.makeText(context, "Esperando señal GPS...", Toast.LENGTH_SHORT).show()
                                                    return@NexoPrimaryButton
                                                }
                                                visitaViewModel.startVisitaForClient(
                                                    client = displayClient,
                                                    distanceMeters = (distToClient ?: Float.MAX_VALUE.toDouble()).toFloat(),
                                                    lat = loc.latitude,
                                                    lon = loc.longitude,
                                                    accuracy = loc.accuracy
                                                )
                                                onNavigateToVisita()
                                            },
                                            modifier = Modifier.height(46.dp)
                                        )
                                    } else {
                                        val distLabel = distToClient?.takeIf { it < 100_000 }?.let {
                                            " (${it.toInt()}m)"
                                        }.orEmpty()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .glassPillButton(shape = RoundedCornerShape(50)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Acércate a menos de ${PROXIMITY_RADIUS_METERS.toInt()}m$distLabel",
                                                style = TextStyle(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = IosLabelSecondary
                                                ).tabular()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun MapFilterPillItem(
    label: String,
    count: Int,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) {
                    Modifier.glassPillButton(tintColor = accentColor, shape = RoundedCornerShape(50))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label ($count)",
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else IosLabelSecondary
            ).tabular(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegendDotRow(
    color: Color,
    label: String,
    count: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).background(color, CircleShape))
            Spacer(modifier = Modifier.width(7.dp))
            Text(label, fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
        }
        Text(
            text = "$count",
            style = TextStyle(
                fontSize = 11.sp,
                color = IosLabelSecondary,
                fontWeight = FontWeight.SemiBold
            ).tabular()
        )
    }
}

/**
 * Filtro nocturno equilibrado para tiles OSMDroid en Modo Oscuro:
 * desatura ligeramente tonos cálidos e invierte hacia azul-pizarra oscuro (`#121A29`)
 * manteniendo calles y etiquetas altamente legibles sin colores neón agresivos.
 */
private fun createDarkMapColorFilter(): ColorMatrixColorFilter {
    val desaturate = ColorMatrix().apply { setSaturation(0.35f) }
    val coolInvert = ColorMatrix(
        floatArrayOf(
            -0.86f, 0f, 0f, 0f, 226f,
            0f, -0.85f, 0f, 0f, 229f,
            0f, 0f, -0.82f, 0f, 232f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    desaturate.postConcat(coolInvert)
    return ColorMatrixColorFilter(desaturate)
}

@Composable
private fun CensoEditButton(
    isSaneamientoRequerido: Boolean,
    onClick: () -> Unit
) {
    // Indicador estático de alta visibilidad (sin animación infinita para minimizar consumo GPU/batería)
    val buttonBg = if (isSaneamientoRequerido) IosColors.SystemRedLight else IosFillQuaternary
    val iconTint = if (isSaneamientoRequerido) IosSystemRed else IosSystemBlue

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(buttonBg)
            .border(if (isSaneamientoRequerido) 1.2.dp else 0.dp, IosSystemRed, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = iconTint, modifier = Modifier.size(14.dp))
    }
}

private object MarkerDrawableCache {
    private var userBitmap: Bitmap? = null
    private val storeBitmaps = HashMap<String, Bitmap>()

    fun getUserMarker(context: Context): Drawable {
        val bitmap = userBitmap ?: run {
            val size = 72
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Resplandor externo cian translúcido
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x55007AFF
                style = Paint.Style.FILL
            }
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, haloPaint)

            // Anillo blanco
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(size / 2f, size / 2f, 22f, borderPaint)

            // Núcleo azul brillante de alta visibilidad
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF007AFF.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(size / 2f, size / 2f, 16f, corePaint)

            // Punto blanco central de referencia
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(size / 2f, size / 2f, 5f, dotPaint)

            userBitmap = bmp
            bmp
        }
        return BitmapDrawable(context.resources, bitmap)
    }

    fun getStoreMarker(
        context: Context,
        status: StoreMarkerStatus,
        hasDoubleVisit: Boolean = false
    ): Drawable {
        val key = "$status-$hasDoubleVisit"
        val bitmap = storeBitmaps[key] ?: run {
            val redBorderPaint = if (hasDoubleVisit) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (status == StoreMarkerStatus.VISITED_NO_PREVENTA) {
                        0xFF7A0B0B.toInt() // Contraste oscuro para doble visita sobre pin rojo
                    } else {
                        0xFFFF3B30.toInt()
                    }
                    style = Paint.Style.STROKE
                    strokeWidth = 7f
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                }
            } else {
                null
            }

            if (status == StoreMarkerStatus.REFERENCIAL) {
                val pad = 4f
                val width = 50
                val height = 56
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)

                val grayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF8E8E93.toInt()
                    style = Paint.Style.FILL
                }
                val darkGrayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF6E6E73.toInt()
                    style = Paint.Style.FILL
                }
                val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.FILL
                }

                // Techo / Toldo de Tienda Comercial Referencial
                val roofPath = android.graphics.Path().apply {
                    moveTo(4f + pad, 16f + pad)
                    lineTo(width / 2f, 4f + pad)
                    lineTo(width - 4f - pad, 16f + pad)
                    close()
                }
                val facadeLeft = 8f + pad
                val facadeTop = 16f + pad
                val facadeRight = width - 8f - pad
                val facadeBottom = height - 8f - pad

                // Borde rojo exterior para clientes repetidos (doble día de visita) de otro día
                if (redBorderPaint != null) {
                    canvas.drawPath(roofPath, redBorderPaint)
                    canvas.drawRect(facadeLeft, facadeTop, facadeRight, facadeBottom, redBorderPaint)
                }

                canvas.drawPath(roofPath, darkGrayPaint)

                // Fachada Principal de la Tienda
                canvas.drawRect(facadeLeft, facadeTop, facadeRight, facadeBottom, grayPaint)

                // Puerta y Ventana en Blanco
                canvas.drawRect(width / 2f - 4f, facadeBottom - 10f, width / 2f + 4f, facadeBottom, whitePaint)
                canvas.drawRect(facadeLeft + 4f, facadeTop + 4f, facadeLeft + 10f, facadeTop + 10f, whitePaint)

                storeBitmaps[key] = bmp
                bmp
            } else {
                val pad = 4f
                val width = 56
                val height = 68
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val cx = width / 2f
                val cy = 22f + pad

                val pinSolidColor = when (status) {
                    StoreMarkerStatus.PENDING_REVIEW -> 0xFF5856D6.toInt() // Morado (Validación en revisión)
                    StoreMarkerStatus.PENDING_SANEAMIENTO -> 0xFFFF9500.toInt() // Naranja (Datos incorrectos / requerido)
                    StoreMarkerStatus.VISITED_OK -> 0xFF34C759.toInt() // Verde (Visitado con Preventa)
                    StoreMarkerStatus.VISITED_NO_PREVENTA -> 0xFFFF3B30.toInt() // Rojo (Visitado sin preventa)
                    else -> 0xFF007AFF.toInt() // Azul (No visitado / pendiente)
                }

                val isBicolor = (status == StoreMarkerStatus.VISITED_SANEAMIENTO ||
                        status == StoreMarkerStatus.VISITED_REVIEW)

                val leftColor = if (isBicolor) 0xFF34C759.toInt() else pinSolidColor
                val rightColor = when (status) {
                    StoreMarkerStatus.VISITED_SANEAMIENTO -> 0xFFFF9500.toInt()
                    StoreMarkerStatus.VISITED_REVIEW -> 0xFF5856D6.toInt()
                    else -> leftColor
                }

                val path = android.graphics.Path().apply {
                    moveTo(cx - 18f, 24f + pad)
                    lineTo(cx + 18f, 24f + pad)
                    lineTo(cx, 60f + pad)
                    close()
                }

                // Borde rojo exterior para clientes con doble día de visita
                if (redBorderPaint != null) {
                    canvas.drawCircle(cx, cy, 20f, redBorderPaint)
                    canvas.drawPath(path, redBorderPaint)
                }

                if (!isBicolor) {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = leftColor
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(cx, cy, 20f, paint)
                    canvas.drawPath(path, paint)
                } else {
                    val paintLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = leftColor
                        style = Paint.Style.FILL
                    }
                    val paintRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = rightColor
                        style = Paint.Style.FILL
                    }

                    // Mitad Izquierda (Estado de Visita)
                    canvas.save()
                    canvas.clipRect(0f, 0f, cx, height.toFloat())
                    canvas.drawCircle(cx, cy, 20f, paintLeft)
                    canvas.drawPath(path, paintLeft)
                    canvas.restore()

                    // Mitad Derecha (Naranja Saneamiento)
                    canvas.save()
                    canvas.clipRect(cx, 0f, width.toFloat(), height.toFloat())
                    canvas.drawCircle(cx, cy, 20f, paintRight)
                    canvas.drawPath(path, paintRight)
                    canvas.restore()
                }

                // Círculo Central Blanco
                val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, 8f, centerPaint)

                storeBitmaps[key] = bmp
                bmp
            }
        }

        return BitmapDrawable(context.resources, bitmap)
    }
}

private fun getUserMarkerDrawable(context: Context): Drawable =
    MarkerDrawableCache.getUserMarker(context)

private fun getStoreMarkerDrawable(
    context: Context,
    status: StoreMarkerStatus,
    hasDoubleVisit: Boolean = false
): Drawable = MarkerDrawableCache.getStoreMarker(context, status, hasDoubleVisit)