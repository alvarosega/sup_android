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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import com.alvarosega.trackingventas.data.local.entity.requiereCorreccion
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
private val IosSystemBlue = IosColors.SystemBlue
private val IosSystemGreen = IosColors.SystemGreen
private val IosSystemRed = IosColors.SystemRed
private val IosSystemAmber = IosColors.SystemAmber
private val IosSystemPurple = IosColors.SystemPurple
private val IosLabelPrimary = IosColors.LabelPrimary
private val IosLabelSecondary = IosColors.LabelSecondary
private val IosFillQuaternary = IosColors.FillQuaternary

enum class StoreMarkerStatus {
    VISITED_OK,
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
    val showUnvisited by viewModel.showUnvisited.collectAsState()
    val routeBoundary by viewModel.routeBoundary.collectAsState()
    val activeDay by viewModel.activeDay.collectAsState()
    val isOperationActive by viewModel.isOperationActive.collectAsState()
    val allClients by viewModel.allClients.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val isRefreshingGps by viewModel.isRefreshingGps.collectAsState()

    val showOpportunities by viewModel.showOpportunities.collectAsState()
    val opportunities by viewModel.opportunities.collectAsState()
    val isLoadingOpportunities by viewModel.isLoadingOpportunities.collectAsState()

    val baseClientsForMap = remember(allClients, mapMode, showUnvisited) {
        if (mapMode == MapMode.VISITAS) {
            if (showUnvisited) {
                allClients
            } else {
                allClients.filter { !isReferencialClient(it) }
            }
        } else {
            allClients
        }
    }

    val filteredClients = remember(baseClientsForMap, selectedFilter) {
        when (selectedFilter) {
            MapFilterType.TODOS -> baseClientsForMap
            MapFilterType.PENDIENTES -> baseClientsForMap.filter { !it.isVisited }
            MapFilterType.VISITADOS -> baseClientsForMap.filter { it.isVisited }
        }
    }

    var selectedClient by remember { mutableStateOf<PlanRuteoEntity?>(null) }
    var selectedClientsGroup by remember { mutableStateOf<List<PlanRuteoEntity>>(emptyList()) }
    var selectedClientIndex by remember { mutableIntStateOf(0) }
    var selectedClientDistance by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var hasCenteredOnInitialLocation by remember { mutableStateOf(false) }
    var showLegend by remember { mutableStateOf(true) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            val initialLoc = latestLocation
            val initialValidClients = filteredClients.filter { it.latitude != 0.0 && it.longitude != 0.0 }
            val startPoint = when {
                initialLoc != null && initialLoc.latitude != 0.0 && initialLoc.longitude != 0.0 ->
                    GeoPoint(initialLoc.latitude, initialLoc.longitude)
                initialValidClients.isNotEmpty() ->
                    GeoPoint(initialValidClients.map { it.latitude }.average(), initialValidClients.map { it.longitude }.average())
                else -> GeoPoint(-16.5000, -68.1500)
            }
            controller.setCenter(startPoint)
            controller.setZoom(18.5)
        }
    }

    BackHandler {
        if (selectedClient != null) {
            selectedClient = null
        } else {
            onBack()
        }
    }

    // Estado para blur del mapa detrás de la tarjeta de cliente (solo captura al asentarse el mapa, sin parpadeos)
    var mapContainerRootPos by remember { mutableStateOf(Offset.Zero) }
    var blurredMapBackdrop by remember { mutableStateOf<ImageBitmap?>(null) }
    var backdropStripTopPx by remember { mutableIntStateOf(0) }
    var backdropStripWidthPx by remember { mutableIntStateOf(0) }
    var backdropStripHeightPx by remember { mutableIntStateOf(0) }

    val backdropCaptureRunnable = remember(mapView, context) {
        Runnable {
            val stripHeight = (300f * context.resources.displayMetrics.density).toInt()
            val captured = captureBlurredMapBottomStrip(mapView, stripHeight)
            if (captured != null) {
                blurredMapBackdrop = captured.bitmap
                backdropStripTopPx = captured.stripTopPx
                backdropStripWidthPx = captured.stripWidthPx
                backdropStripHeightPx = captured.stripHeightPx
            }
        }
    }

    val scheduleBackdropCapture = remember(mapView, backdropCaptureRunnable) {
        { delayMs: Long ->
            mapView.removeCallbacks(backdropCaptureRunnable)
            mapView.postDelayed(backdropCaptureRunnable, delayMs)
        }
    }

    DisposableEffect(mapView) {
        val mapListener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                scheduleBackdropCapture(260L)
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean {
                scheduleBackdropCapture(260L)
                return false
            }
        }
        mapView.addMapListener(mapListener)
        scheduleBackdropCapture(800L)
        onDispose {
            mapView.removeCallbacks(backdropCaptureRunnable)
            mapView.removeMapListener(mapListener)
        }
    }

    DisposableEffect(lifecycleOwner) {
        var isFirstResume = true
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (isFirstResume) {
                        isFirstResume = false
                    } else {
                        viewModel.forceRefreshGps()
                        viewModel.syncPlanRuteo()
                    }
                    scheduleBackdropCapture(500L)
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
        }
    }

    val clientsSortedByDistance = remember(filteredClients, latestLocation) {
        val loc = latestLocation
        if (loc != null) {
            filteredClients.sortedBy { client ->
                val res = FloatArray(1)
                Location.distanceBetween(loc.latitude, loc.longitude, client.latitude, client.longitude, res)
                res[0]
            }
        } else {
            filteredClients
        }
    }

    // Auto-seleccionar el cliente más cercano por defecto para que el carrusel esté SIEMPRE VISIBLE
    LaunchedEffect(clientsSortedByDistance) {
        if (selectedClient == null && clientsSortedByDistance.isNotEmpty()) {
            selectedClient = clientsSortedByDistance.first()
            selectedClientsGroup = clientsSortedByDistance
            selectedClientIndex = 0
        }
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

    LaunchedEffect(filteredClients) {
        if (!hasCenteredOnInitialLocation && latestLocation == null && filteredClients.isNotEmpty()) {
            val validClients = filteredClients.filter { it.latitude != 0.0 && it.longitude != 0.0 }
            if (validClients.isNotEmpty()) {
                val avgLat = validClients.map { it.latitude }.average()
                val avgLon = validClients.map { it.longitude }.average()
                mapView.controller.setCenter(GeoPoint(avgLat, avgLon))
                mapView.controller.setZoom(18.5)
            }
        }
    }

    LaunchedEffect(latestLocation) {
        latestLocation?.let { loc ->
            if (!hasCenteredOnInitialLocation && loc.latitude != 0.0 && loc.longitude != 0.0) {
                mapView.controller.setCenter(GeoPoint(loc.latitude, loc.longitude))
                mapView.controller.setZoom(18.5)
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

    LaunchedEffect(
        latestLocation,
        filteredClients,
        selectedClient,
        showOpportunities,
        opportunities,
        mapMode,
        routeBoundary
    ) {
        val newOverlays = ArrayList<org.osmdroid.views.overlay.Overlay>(filteredClients.size + 5)

        // Dibujo de Geocerca / Polígono de Frontera de Ruta (Server o Cálculo Automático de Envolvente)
        val serverPoints = routeBoundary?.puntos?.filter { it.latitud != 0.0 && it.longitud != 0.0 }?.map { GeoPoint(it.latitud, it.longitud) } ?: emptyList()
        val polygonPoints = if (serverPoints.size >= 3) {
            serverPoints
        } else {
            val clientPoints = filteredClients.filter { it.latitude != 0.0 && it.longitude != 0.0 }.map { GeoPoint(it.latitude, it.longitude) }
            if (clientPoints.size >= 3) {
                calculateConvexHull(clientPoints)
            } else {
                emptyList()
            }
        }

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
            newOverlays.add(boundaryPolygon)
        }

        // Receptor de toque en fondo del mapa con amplio área táctil de 60m para tocar pines fácilmente
        val mapTouchOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                if (p == null) return false
                val nearest = filteredClients.minByOrNull { client ->
                    val res = FloatArray(1)
                    Location.distanceBetween(p.latitude, p.longitude, client.latitude, client.longitude, res)
                    res[0]
                }
                if (nearest != null) {
                    val res = FloatArray(1)
                    Location.distanceBetween(p.latitude, p.longitude, nearest.latitude, nearest.longitude, res)
                    if (res[0] <= 60.0f) { // Amplia área táctil de 60m alrededor del pin
                        selectedClient = nearest
                        val idx = clientsSortedByDistance.indexOf(nearest)
                        if (idx >= 0) {
                            selectedClientIndex = idx
                            selectedClientsGroup = clientsSortedByDistance
                        }
                        mapView.controller.animateTo(GeoPoint(nearest.latitude, nearest.longitude))
                        return true
                    }
                }
                return false
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        })
        newOverlays.add(mapTouchOverlay)

        // Perímetro del cliente seleccionado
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
            newOverlays.add(perimeter)
        }

        // Marcadores de Clientes con jerarquía de 4 estados
        filteredClients.forEach { client ->
            val clientPoint = GeoPoint(client.latitude, client.longitude)
            val dist = if (latestLocation != null) {
                val res = FloatArray(1)
                Location.distanceBetween(
                    latestLocation!!.latitude,
                    latestLocation!!.longitude,
                    client.latitude,
                    client.longitude,
                    res
                )
                res[0]
            } else Float.MAX_VALUE

            // Jerarquía Bicolor de Estados (2 Dimensiones: Visita x Calidad de Datos)
            val isCensoMode = mapMode == MapMode.CENSO
            val isReferencial = isReferencialClient(client)

            val markerStatus = if (!isCensoMode) {
                if (isReferencial) {
                    StoreMarkerStatus.REFERENCIAL
                } else if (client.isVisited) {
                    StoreMarkerStatus.VISITED_OK
                } else {
                    StoreMarkerStatus.PENDING_OK
                }
            } else {
                // EN MODO CENSO: UN SOLO COLOR SÓLIDO EXCLUSIVO DE LA LEYENDA CENSO
                when {
                    client.hasPendingReview -> StoreMarkerStatus.PENDING_REVIEW // Morado
                    client.requiereCorreccion() || client.requiereSaneamiento -> StoreMarkerStatus.PENDING_SANEAMIENTO // Naranja
                    else -> StoreMarkerStatus.PENDING_OK // Azul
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
                    inRange = dist <= PROXIMITY_RADIUS_METERS
                )
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    if (!viewModel.isGpsEnabled()) {
                        Toast.makeText(context, "El GPS está desactivado. Actívalo para interactuar con las visitas.", Toast.LENGTH_SHORT).show()
                        return@setOnMarkerClickListener true
                    }
                    if (!isOperationActive) {
                        Toast.makeText(context, "Debe iniciar jornada laboral para registrar visitas.", Toast.LENGTH_SHORT).show()
                        return@setOnMarkerClickListener true
                    }
                    val nearby = filteredClients.filter { other ->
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
                    true
                }
            }
            newOverlays.add(marker)
        }

        // Marcador del Vendedor (DIBUJADO AL FINAL PARA ESTAR SIEMPRE EN LA CAPA SUPERIOR)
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
            newOverlays.add(userMarker)
        }

        // Oportunidades
        if (showOpportunities) {
            val oppOverlay = FolderOverlay()
            opportunities.forEach { opp ->
                val oppMarker = Marker(mapView).apply {
                    position = GeoPoint(opp.latitude, opp.longitude)
                    title = null
                    snippet = null
                    icon = getOpportunityMarkerDrawable(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ -> true }
                }
                oppOverlay.add(oppMarker)
            }
            newOverlays.add(oppOverlay)
        }

        mapView.overlays.clear()
        mapView.overlays.addAll(newOverlays)
        mapView.postInvalidate()
        scheduleBackdropCapture(450L)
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
                            viewModel.syncPlanRuteo()
                            viewModel.refreshAppModules()
                            viewModel.checkWorkdayStatus()
                            viewModel.forceRefreshGps()
                            Toast.makeText(context, "Sincronizando plan de ruta y permisos...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (isRefreshingGps) {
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
                                val baseClientsForCounts = allClients.filter { !isReferencialClient(it) }
                                val totalCount = baseClientsForCounts.size

                                Text(
                                    text = if (isCensoMode) "EDICIÓN CLIENTE (${allClients.size})" else "VISITAS ($totalCount)",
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
                                val baseClientsForCounts = allClients.filter { !isReferencialClient(it) }
                                val pendingCount = baseClientsForCounts.count { !it.isVisited }
                                val visitedCount = baseClientsForCounts.count { it.isVisited }
                                val referencialCount = allClients.count { isReferencialClient(it) }

                                // 1. Azul: no visitado (n)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemBlue, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("no visitado ($pendingCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // 2. Verde: visitado (n)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemGreen, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("visitado ($visitedCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // 3. Gris: referencia (n)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosLabelSecondary, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("referencia ($referencialCount)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }
                            } else {
                                // LEYENDA EXCLUSIVA MODO CENSO / DATOS (CON CONTEO # POR TIPO)
                                val censoCountReview = allClients.count { it.hasPendingReview }
                                val censoCountSaneamiento = allClients.count { !it.hasPendingReview && (it.requiereCorreccion() || it.requiereSaneamiento) }
                                val censoCountOk = allClients.count { !it.hasPendingReview && !it.requiereCorreccion() && !it.requiereSaneamiento }

                                // 1. Azul: Datos Correctos
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemBlue, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("datos correctos ($censoCountOk)", fontSize = 11.sp, color = IosLabelPrimary, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // 2. Naranja: Datos Incorrectos / Requerido
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemAmber, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("datos incorrectos ($censoCountSaneamiento)", fontSize = 10.sp, color = IosLabelPrimary, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // 3. Morado: Edición en Revisión
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(IosSystemPurple, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("validación en revisión ($censoCountReview)", fontSize = 10.sp, color = IosLabelPrimary, fontWeight = FontWeight.Bold)
                                }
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

                    // Toggle Clientes Referenciales (Unvisited)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (showUnvisited) {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(IosSystemPurple)
                                        .border(1.dp, Color(0x80FFFFFF), CircleShape)
                                } else {
                                    Modifier.glassFloatingCard(shape = CircleShape)
                                }
                            )
                            .clickable { viewModel.toggleShowUnvisited() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Ver / Ocultar Referenciales (Casas)",
                            tint = if (showUnvisited) Color.White else IosLabelSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Botón Alta Cliente (Solo visible en Modo Saneamiento)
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

                // Carrusel Deslizable Horizontal (HorizontalPager 90% Ancho / 10% Siguiente)
                if (clientsSortedByDistance.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { clientsSortedByDistance.size })

                    // Sincronización limpia cuando el pager se ASienta en una página (settledPage) para evitar brincos
                    LaunchedEffect(pagerState.settledPage, clientsSortedByDistance) {
                        if (clientsSortedByDistance.isNotEmpty() && pagerState.settledPage in clientsSortedByDistance.indices) {
                            val activeClient = clientsSortedByDistance[pagerState.settledPage]
                            if (selectedClient?.clientId != activeClient.clientId) {
                                selectedClient = activeClient
                                mapView.controller.animateTo(GeoPoint(activeClient.latitude, activeClient.longitude))
                            }
                        }
                    }

                    // Sincronizar el pager de forma instantánea al tocar un pin en el mapa
                    LaunchedEffect(selectedClient) {
                        selectedClient?.let { sc ->
                            val targetIndex = clientsSortedByDistance.indexOf(sc)
                            if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
                                pagerState.scrollToPage(targetIndex)
                            }
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(start = 10.dp, end = 36.dp),
                        pageSpacing = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) { page ->
                        val client = clientsSortedByDistance[page]

                        val distToClient = if (latestLocation != null) {
                            val res = FloatArray(1)
                            Location.distanceBetween(
                                latestLocation!!.latitude,
                                latestLocation!!.longitude,
                                client.latitude,
                                client.longitude,
                                res
                            )
                            res[0].toDouble()
                        } else null

                        val isInRange = (distToClient ?: Float.MAX_VALUE.toDouble()) <= PROXIMITY_RADIUS_METERS.toDouble()
                        val necesitaCorreccion = client.requiereCorreccion()
                        val isCensoMode = mapMode == MapMode.CENSO

                        val cardBorderColor = if (!isCensoMode) {
                            if (client.isVisited) IosSystemGreen else IosSystemBlue
                        } else {
                            when {
                                client.isVisited -> IosSystemGreen
                                client.hasPendingReview -> IosSystemPurple
                                necesitaCorreccion || client.requiereSaneamiento -> IosSystemAmber
                                else -> IosSystemBlue
                            }
                        }

                        val cardShape = RoundedCornerShape(20.dp)
                        var cardRootPos by remember { mutableStateOf(Offset.Zero) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    cardRootPos = coords.positionInRoot()
                                }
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
                            // Capa 1: Fondo real del mapa blureado detrás de la tarjeta (sin RenderEffect sobre AndroidView para evitar parpadeo)
                            val backdrop = blurredMapBackdrop
                            if (backdrop != null && backdropStripWidthPx > 0 && backdropStripHeightPx > 0) {
                                ComposeCanvas(
                                    modifier = Modifier.matchParentSize()
                                ) {
                                    val scaleX = backdrop.width.toFloat() / backdropStripWidthPx.toFloat()
                                    val scaleY = backdrop.height.toFloat() / backdropStripHeightPx.toFloat()
                                    val relX = cardRootPos.x - mapContainerRootPos.x
                                    val relY = cardRootPos.y - (mapContainerRootPos.y + backdropStripTopPx)

                                    val srcLeft = (relX * scaleX).toInt().coerceIn(0, (backdrop.width - 1).coerceAtLeast(0))
                                    val srcTop = (relY * scaleY).toInt().coerceIn(0, (backdrop.height - 1).coerceAtLeast(0))
                                    val srcWidth = (size.width * scaleX).toInt().coerceIn(1, (backdrop.width - srcLeft).coerceAtLeast(1))
                                    val srcHeight = (size.height * scaleY).toInt().coerceIn(1, (backdrop.height - srcTop).coerceAtLeast(1))

                                    drawImage(
                                        image = backdrop,
                                        srcOffset = IntOffset(srcLeft, srcTop),
                                        srcSize = IntSize(srcWidth, srcHeight),
                                        dstOffset = IntOffset.Zero,
                                        dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                                        filterQuality = FilterQuality.High
                                    )
                                }
                            }

                            // Capa 2: Velo Glass translúcido esmerilado sobre el mapa blureado
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x9EFFFFFF),
                                                Color(0x80F2F8FF)
                                            )
                                        )
                                    )
                            )

                            // Capa 3: Contenido limpio de la tarjeta
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                // Nombre del Cliente, Día de Visita, Código, Cluster y Teléfono
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = client.clientName,
                                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val diaVisita = client.day ?: ""
                                            if (diaVisita.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(IosColors.SystemBlueLight)
                                                        .border(0.6.dp, IosSystemBlue.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = diaVisita,
                                                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                                                    )
                                                }
                                            }

                                            if (isCensoMode) {
                                                val isSaneamientoRequerido = necesitaCorreccion || client.requiereSaneamiento || client.saneamientoObligatorio
                                                CensoEditButton(
                                                    isSaneamientoRequerido = isSaneamientoRequerido,
                                                    onClick = { onNavigateToEditarCliente(client) }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    val rawPhone = client.celular?.ifBlank { null } ?: client.telefono?.ifBlank { null } ?: ""
                                    val cleanPhone = rawPhone.filter { it.isDigit() }
                                    val hasWhatsApp = cleanPhone.length >= 7

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${client.clientId} • ${client.tipoNegocio ?: "General"}",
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

                                val pctAvance = if (client.objetivoAlDia > 0.0) {
                                    (client.ventaAcumulada / client.objetivoAlDia) * 100.0
                                } else {
                                    0.0
                                }
                                val avanceColor = when {
                                    client.objetivoAlDia <= 0.0 -> IosLabelSecondary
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
                                                text = "Bs. ${String.format(java.util.Locale.US, "%.2f", client.objetivoAlDia)}",
                                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Acumulado a la fecha",
                                                style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                            )
                                            Text(
                                                text = "Bs. ${String.format(java.util.Locale.US, "%.2f", client.ventaAcumulada)}",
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

                            // Caja de Alerta de Saneamiento solo en Modo Censo
                            val isSaneamientoRequerido = necesitaCorreccion || client.requiereSaneamiento || client.saneamientoObligatorio
                            if (isCensoMode && isSaneamientoRequerido) {
                                val alertas = client.getSaneamientoAlertas()
                                val alertaTexto = if (alertas.isNotEmpty()) alertas.joinToString(" • ") else "Datos incompletos o pendientes de corrección."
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Botón de Acción Principal (Visitas: "Registrar Visita" | Saneamiento: "Editar Datos Cliente" | Inventario: "Toma de Stock")
                            when (mapMode) {
                                MapMode.CENSO -> {
                                    Button(
                                        onClick = { onNavigateToEditarCliente(client) },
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
                                                client = client,
                                                distanceMeters = (distToClient ?: Float.MAX_VALUE.toDouble()).toFloat(),
                                                lat = loc.latitude,
                                                lon = loc.longitude,
                                                accuracy = loc.accuracy
                                            )
                                            onNavigateToInventario(client.clientId)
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
                                                client = client,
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
}

@Composable
private fun CensoEditButton(
    isSaneamientoRequerido: Boolean,
    onClick: () -> Unit
) {
    val pulseAlpha = if (isSaneamientoRequerido) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulsePencil")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        animated
    } else {
        1f
    }

    val buttonBg = if (isSaneamientoRequerido) IosColors.SystemRedLight.copy(alpha = pulseAlpha) else IosFillQuaternary
    val iconTint = if (isSaneamientoRequerido) IosSystemRed else IosSystemBlue

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(buttonBg)
            .border(if (isSaneamientoRequerido) 1.dp else 0.dp, IosSystemRed.copy(alpha = pulseAlpha), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = iconTint, modifier = Modifier.size(14.dp))
    }
}

private data class BlurredMapStrip(
    val bitmap: ImageBitmap,
    val stripTopPx: Int,
    val stripWidthPx: Int,
    val stripHeightPx: Int
)

private fun captureBlurredMapBottomStrip(mapView: MapView, desiredStripHeightPx: Int): BlurredMapStrip? {
    if (!mapView.isLaidOut) return null
    val mapW = mapView.width
    val mapH = mapView.height
    if (mapW <= 0 || mapH <= 0) return null

    val stripH = desiredStripHeightPx.coerceAtMost(mapH).coerceAtLeast(1)
    val stripTop = (mapH - stripH).coerceAtLeast(0)
    val scale = 0.20f
    val bmpW = (mapW * scale).toInt().coerceAtLeast(8)
    val bmpH = (stripH * scale).toInt().coerceAtLeast(8)

    return try {
        val rawBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rawBmp)
        canvas.save()
        canvas.scale(scale, scale)
        canvas.translate(0f, -stripTop.toFloat())
        mapView.draw(canvas)
        canvas.restore()

        fastBoxBlurInPlace(rawBmp, radius = 6, passes = 2)
        BlurredMapStrip(
            bitmap = rawBmp.asImageBitmap(),
            stripTopPx = stripTop,
            stripWidthPx = mapW,
            stripHeightPx = stripH
        )
    } catch (_: Throwable) {
        null
    }
}

/**
 * Desenfoque separable rápido O(w*h) en 2 pasadas sobre bitmap reducido (equivale a un blur gaussiano ~20dp).
 */
private fun fastBoxBlurInPlace(bitmap: Bitmap, radius: Int, passes: Int) {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 2 || h < 2 || radius < 1) return

    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val window = radius * 2 + 1

    repeat(passes) {
        // Pasada horizontal
        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = pixels[rowOffset + k.coerceIn(0, w - 1)]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                temp[rowOffset + x] = (0xFF shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)
                val outPx = pixels[rowOffset + (x - radius).coerceIn(0, w - 1)]
                val inPx = pixels[rowOffset + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
        // Pasada vertical
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = temp[k.coerceIn(0, h - 1) * w + x]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                pixels[y * w + x] = (0xFF shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)
                val outPx = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                val inPx = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

private object MarkerDrawableCache {
    private var userBitmap: Bitmap? = null
    private var opportunityBitmap: Bitmap? = null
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

    fun getStoreMarker(context: Context, status: StoreMarkerStatus, inRange: Boolean): Drawable {
        val key = "$status-$inRange"
        val bitmap = storeBitmaps[key] ?: run {
            if (status == StoreMarkerStatus.REFERENCIAL) {
                val width = 42
                val height = 48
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
                    moveTo(4f, 16f)
                    lineTo(width / 2f, 4f)
                    lineTo(width - 4f, 16f)
                    close()
                }
                canvas.drawPath(roofPath, darkGrayPaint)

                // Fachada Principal de la Tienda
                canvas.drawRect(8f, 16f, width - 8f, height - 8f, grayPaint)

                // Puerta y Ventana en Blanco
                canvas.drawRect(width / 2f - 4f, height - 18f, width / 2f + 4f, height - 8f, whitePaint)
                canvas.drawRect(12f, 20f, 18f, 26f, whitePaint)

                storeBitmaps[key] = bmp
                bmp
            } else {
                val width = 48
                val height = 60
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)

                val pinSolidColor = when (status) {
                    StoreMarkerStatus.PENDING_REVIEW -> 0xFF5856D6.toInt() // Morado (Validación en revisión)
                    StoreMarkerStatus.PENDING_SANEAMIENTO -> 0xFFFF9500.toInt() // Naranja (Datos incorrectos / requerido)
                    StoreMarkerStatus.VISITED_OK -> 0xFF34C759.toInt() // Verde (Visitado)
                    else -> 0xFF007AFF.toInt() // Azul (Datos correctos / No visitado)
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
                    moveTo(width / 2f - 18f, 24f)
                    lineTo(width / 2f + 18f, 24f)
                    lineTo(width / 2f, height.toFloat())
                    close()
                }

                if (!isBicolor) {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = leftColor
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(width / 2f, 22f, 20f, paint)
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
                    canvas.clipRect(0f, 0f, width / 2f, height.toFloat())
                    canvas.drawCircle(width / 2f, 22f, 20f, paintLeft)
                    canvas.drawPath(path, paintLeft)
                    canvas.restore()

                    // Mitad Derecha (Naranja Saneamiento)
                    canvas.save()
                    canvas.clipRect(width / 2f, 0f, width.toFloat(), height.toFloat())
                    canvas.drawCircle(width / 2f, 22f, 20f, paintRight)
                    canvas.drawPath(path, paintRight)
                    canvas.restore()
                }

                // Círculo Central Blanco
                val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(width / 2f, 22f, 8f, centerPaint)

                storeBitmaps[key] = bmp
                bmp
            }
        }

        return BitmapDrawable(context.resources, bitmap)
    }

    fun getOpportunityMarker(context: Context): Drawable {
        val bitmap = opportunityBitmap ?: run {
            val width = 48
            val height = 60
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val pinColor = 0xFFFFCC00.toInt()

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pinColor
                style = Paint.Style.FILL
            }

            canvas.drawCircle(width / 2f, 22f, 20f, paint)

            val path = android.graphics.Path().apply {
                moveTo(width / 2f - 18f, 24f)
                lineTo(width / 2f + 18f, 24f)
                lineTo(width / 2f, height.toFloat())
                close()
            }
            canvas.drawPath(path, paint)

            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(width / 2f, 22f, 8f, centerPaint)

            opportunityBitmap = bmp
            bmp
        }

        return BitmapDrawable(context.resources, bitmap)
    }
}

private fun calculateConvexHull(points: List<GeoPoint>): List<GeoPoint> {
    if (points.size < 3) return points
    val sorted = points.distinctBy { Pair(it.latitude, it.longitude) }.sortedWith(compareBy({ it.latitude }, { it.longitude }))
    if (sorted.size < 3) return sorted

    fun crossProduct(o: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        return (a.longitude - o.longitude) * (b.latitude - o.latitude) - (a.latitude - o.latitude) * (b.longitude - o.longitude)
    }

    val lower = mutableListOf<GeoPoint>()
    for (p in sorted) {
        while (lower.size >= 2 && crossProduct(lower[lower.size - 2], lower.last(), p) <= 0) {
            lower.removeAt(lower.size - 1)
        }
        lower.add(p)
    }

    val upper = mutableListOf<GeoPoint>()
    for (p in sorted.reversed()) {
        while (upper.size >= 2 && crossProduct(upper[upper.size - 2], upper.last(), p) <= 0) {
            upper.removeAt(upper.size - 1)
        }
        upper.add(p)
    }

    lower.removeAt(lower.size - 1)
    upper.removeAt(upper.size - 1)
    return lower + upper
}

private fun isReferencialClient(client: PlanRuteoEntity): Boolean {
    val statusClean = client.status.trim().lowercase()
    return statusClean == "unvisited" || statusClean == "referencial"
}

private fun getUserMarkerDrawable(context: Context): Drawable =
    MarkerDrawableCache.getUserMarker(context)

private fun getStoreMarkerDrawable(context: Context, status: StoreMarkerStatus, inRange: Boolean): Drawable =
    MarkerDrawableCache.getStoreMarker(context, status, inRange)

private fun getOpportunityMarkerDrawable(context: Context): Drawable =
    MarkerDrawableCache.getOpportunityMarker(context)