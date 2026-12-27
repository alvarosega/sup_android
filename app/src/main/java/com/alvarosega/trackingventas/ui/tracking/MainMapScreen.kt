package com.alvarosega.trackingventas.ui.tracking

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Location
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.animation.animateContentSize
import com.alvarosega.trackingventas.data.local.entity.getSaneamientoAlertas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassFloatingCard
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
    var showLegend by remember { mutableStateOf(true) }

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
        if (selectedClient != null) {
            selectedClient = null
        } else {
            onBack()
        }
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

    // Capa 1: Polígono oficial de frontera (solo se redibuja si cambia routeBoundary)
    LaunchedEffect(routeBoundary) {
        boundaryFolder.items.clear()
        val polygonPoints = routeBoundary?.puntos
            ?.filter { it.latitud != 0.0 && it.longitud != 0.0 }
            ?.map { GeoPoint(it.latitud, it.longitud) }
            ?: emptyList()

        if (polygonPoints.size >= 3) {
            val density = context.resources.displayMetrics.density
            val boundaryPolygon = Polygon(mapView).apply {
                points = polygonPoints
                outlinePaint.color = 0xB3007AFF.toInt() // Borde azul segmentado equilibrado (~70%)
                outlinePaint.strokeWidth = 1.8f * density
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.isAntiAlias = true
                outlinePaint.pathEffect = DashPathEffect(floatArrayOf(8f * density, 6f * density), 0f)
                fillPaint.color = 0x13007AFF.toInt() // Relleno azul sutil equilibrado (~7.5%)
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
        // BARRA SUPERIOR GLASS CON Z-INDEX 10F SOBRE EL MAPA Y STATUS BAR
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassBackground()
                .glassBar()
                .zIndex(10f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onBack() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Panel", style = TextStyle(fontSize = 16.sp, color = IosSystemBlue, fontWeight = FontWeight.Normal))
                    }

                    Text(
                        text = "Mapa de Visitas",
                        style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                    )

                    IconButton(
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
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (isRefreshingGps || isLoadingClients) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = IosSystemBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sincronizar",
                                tint = IosSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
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

            // Alerta GPS Desactivado Banner
            if (!viewModel.isGpsEnabled()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosSystemAmber)
                        .clickable { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "GPS Desactivado. Toca aquí para encender la ubicación.",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

                // Leyenda de Colores Flotante en Mapa (Top-Left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 10.dp, start = 12.dp)
                ) {
                    if (showLegend) {
                        Column(
                            modifier = Modifier
                                .width(170.dp)
                                .glassFloatingCard(shape = RoundedCornerShape(14.dp))
                                .padding(10.dp)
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
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosLabelSecondary,
                                    letterSpacing = 0.5.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Ocultar Leyenda",
                                    tint = IosLabelSecondary,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { showLegend = false }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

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

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemBlue, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("pendiente ($pendingCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemGreen, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("preventa ($preventaCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemRed, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("sin preventa ($sinPreventaCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                if (showAllClients || otherDayCount > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(10.dp).background(IosLabelSecondary, CircleShape))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("otro día ($otherDayCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }

                                val doubleVisitCount = allClients.count { doubleVisitClientIds.contains(it.clientId) }
                                if (doubleVisitCount > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(IosSystemBlue, CircleShape)
                                                .border(1.5.dp, IosSystemRed, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("doble día ($doubleVisitCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemBlue, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("clientes (${allClients.size})", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Toca un pin para cargar datos",
                                    fontSize = 10.sp,
                                    color = IosLabelSecondary
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .glassFloatingCard(shape = RoundedCornerShape(20.dp))
                                .clickable { showLegend = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎨 Leyenda", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                        }
                    }
                }

                // Botones Superiores Derechos
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 16.dp, end = 16.dp),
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
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = IosSystemBlue)
                        } else {
                            Icon(imageVector = Icons.Default.Place, contentDescription = "Actualizar GPS", tint = IosSystemBlue, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Toggle solo con ícono de casa (GET /api/plan-ruteo?todos=1 vs GET /api/plan-ruteo)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (showAllClients) {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(IosSystemPurple)
                                        .border(1.dp, Color(0x80FFFFFF), CircleShape)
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
                                strokeWidth = 2.dp,
                                color = if (showAllClients) Color.White else IosSystemBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Ver todos los clientes",
                                tint = if (showAllClients) Color.White else IosLabelSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Botón Alta Cliente (Solo visible en Modo Saneamiento sin pin seleccionado)
                if (mapMode == MapMode.CENSO && selectedClient == null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .shadow(3.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(IosSystemBlue)
                            .clickable { onNavigateToAltaCliente() }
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

                    val cardShape = RoundedCornerShape(20.dp)

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .clip(cardShape)
                            .border(
                                width = 0.75.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xC8FFFFFF),
                                        cardBorderColor.copy(alpha = 0.42f)
                                    )
                                ),
                                shape = cardShape
                            )
                    ) {
                        // Velo Glass esmerilado ligero
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xEBFFFFFF),
                                            Color(0xDCF2F8FF)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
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

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(IosColors.CardSurfaceSubtle)
                                            .border(0.6.dp, IosColors.BorderSubtle.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Column {
                                                Text(
                                                    text = "Objetivo a la fecha",
                                                    style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                )
                                                Text(
                                                    text = "Bs. ${String.format(java.util.Locale.US, "%.2f", displayClient.objetivoAlDia)}",
                                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "Acumulado a la fecha",
                                                    style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                )
                                                Text(
                                                    text = "Bs. ${String.format(java.util.Locale.US, "%.2f", displayClient.ventaAcumulada)}",
                                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                                                )
                                            }
                                        }
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f%%", pctAvance),
                                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = avanceColor)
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
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(IosColors.SystemAmberLight)
                                            .border(0.8.dp, IosSystemAmber.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .padding(8.dp)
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Botón de Acción Principal
                            when (mapMode) {
                                MapMode.CENSO -> {
                                    Button(
                                        onClick = { onNavigateToEditarCliente(displayClient) },
                                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemPurple),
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
                                MapMode.INVENTARIO -> {
                                    Button(
                                        onClick = {
                                            if (!viewModel.isGpsEnabled()) {
                                                Toast.makeText(context, "El GPS está apagado. Debe activar la ubicación para realizar la toma de stock.", Toast.LENGTH_LONG).show()
                                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                return@Button
                                            }
                                            val loc = latestLocation
                                            if (loc == null) {
                                                Toast.makeText(context, "Esperando señal GPS...", Toast.LENGTH_SHORT).show()
                                                return@Button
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
                                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                    ) {
                                        Text(
                                            text = "Toma de Stock",
                                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        )
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = {
                                            if (!viewModel.isGpsEnabled()) {
                                                Toast.makeText(context, "El GPS está apagado. Debe activar la ubicación para registrar una visita.", Toast.LENGTH_LONG).show()
                                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                return@Button
                                            }
                                            val loc = latestLocation
                                            if (loc == null) {
                                                Toast.makeText(context, "Esperando señal GPS...", Toast.LENGTH_SHORT).show()
                                                return@Button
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
                                        enabled = isInRange,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IosSystemGreen,
                                            disabledContainerColor = IosFillQuaternary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                    ) {
                                        Text(
                                            text = if (isInRange) "Registrar Visita" else "Acércate a menos de ${PROXIMITY_RADIUS_METERS.toInt()}m",
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isInRange) Color.White else IosLabelSecondary
                                            )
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