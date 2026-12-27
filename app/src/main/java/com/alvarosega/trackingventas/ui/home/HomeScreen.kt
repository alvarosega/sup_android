package com.alvarosega.trackingventas.ui.home

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.alvarosega.trackingventas.BuildConfig
import com.alvarosega.trackingventas.R
import com.alvarosega.trackingventas.data.local.HomeMenuSection
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.ui.pizarra.PizarraSemaforoCalculator
import com.alvarosega.trackingventas.ui.pizarra.SemaforoNivel
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.NexoBentoHeroTile
import com.alvarosega.trackingventas.ui.theme.NexoBentoTile
import com.alvarosega.trackingventas.ui.theme.NexoBrandMark
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoGlyph
import com.alvarosega.trackingventas.ui.theme.NexoOfflineOutboxBanner
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoVectorGlyph
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.tabular
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel
import com.alvarosega.trackingventas.worker.SyncScheduler
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Representación de filas del Bento Grid que conserva estrictamente el orden dinámico
 * entregado por `GET /api/app/modulos` sin dejar huecos ni celdas huérfanas.
 */
private sealed interface BentoGridRow {
    data class Hero(val section: HomeMenuSection) : BentoGridRow
    data class Wide(val section: HomeMenuSection) : BentoGridRow
    data class Pair(val left: HomeMenuSection, val right: HomeMenuSection) : BentoGridRow
}

private fun buildBentoGridRows(sections: List<HomeMenuSection>): List<BentoGridRow> {
    val rows = mutableListOf<BentoGridRow>()
    val pendingPairBuffer = mutableListOf<HomeMenuSection>()

    fun flushBuffer() {
        var i = 0
        while (i < pendingPairBuffer.size) {
            if (i + 1 < pendingPairBuffer.size) {
                rows.add(BentoGridRow.Pair(pendingPairBuffer[i], pendingPairBuffer[i + 1]))
                i += 2
            } else {
                rows.add(BentoGridRow.Wide(pendingPairBuffer[i]))
                i += 1
            }
        }
        pendingPairBuffer.clear()
    }

    sections.forEach { section ->
        if (section == HomeMenuSection.VISITAS) {
            flushBuffer()
            rows.add(BentoGridRow.Hero(section))
        } else {
            pendingPairBuffer.add(section)
        }
    }
    flushBuffer()
    return rows
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToMap: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToPizarra: () -> Unit = {},
    onNavigateToRechazos: () -> Unit = {},
    onNavigateToAltaCliente: () -> Unit = {},
    onNavigateToEdicionCliente: () -> Unit = {},
    onNavigateToHistorialAltas: () -> Unit = {},
    onNavigateToPrecioProductos: () -> Unit = {},
    onNavigateToInnovaciones: () -> Unit = {},
    viewModel: MainMapViewModel = hiltViewModel(),
    pizarraViewModel: com.alvarosega.trackingventas.ui.pizarra.PizarraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isOperationActive by viewModel.isOperationActive.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()
    val workdayLimitTime by viewModel.workdayLimitTime.collectAsState()
    val workdayStatus by viewModel.workdayStatus.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val pendingRechazosCount by viewModel.pendingRechazosCount.collectAsState()
    val activeModules by viewModel.activeModules.collectAsState()
    val homeMenuSections by viewModel.homeMenuSections.collectAsState()
    val edicionesResumen by viewModel.edicionesResumen.collectAsState()
    val pendingOutboxCount by viewModel.pendingOutboxCount.collectAsState()
    val failedValidationCount by viewModel.failedValidationCount.collectAsState()
    val activeOutboxItems by viewModel.activeOutboxItems.collectAsState()
    val isMorningSyncRunning by viewModel.isMorningSyncRunning.collectAsState()
    val pizarraState by pizarraViewModel.pizarraState.collectAsState()
    val pizarraCurrentTimeMillis by pizarraViewModel.currentTimeMillis.collectAsState()

    val scheduleRange = remember(workdayStatus, workdayLimitTime) {
        workdayStatus?.formattedScheduleRange() ?: workdayLimitTime?.trim()?.takeIf { it.isNotBlank() }
    }
    val outOfScheduleMessage = remember(scheduleRange, workdayStatus) {
        when {
            workdayStatus?.isWorkingDay == false -> "Fuera de horario laboral (día no laboral)"
            !scheduleRange.isNullOrBlank() -> "Fuera de horario laboral ($scheduleRange)"
            else -> "Fuera de horario laboral"
        }
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPendingSyncDialog by remember { mutableStateOf(false) }
    var showAltasSheet by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
    var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    BackHandler {
        (context as? Activity)?.moveTaskToBack(true)
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.checkWorkdayStatus(forceRefresh = false)
                viewModel.fetchEdicionesResumen()
                viewModel.fetchPedidosRechazadosResumen()
                pizarraViewModel.fetchPizarraResumen()
                SyncScheduler.enqueueAllPendingSyncs(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isOperationActive) {
        if (isOperationActive) {
            pizarraViewModel.fetchPizarraResumen()
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(60.seconds)
                pizarraViewModel.refreshCurrentTime()
                viewModel.refreshLocalWorkdaySchedule()
                viewModel.checkWorkdayStatus(forceRefresh = false)
            }
        }
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val action = pendingLocationAction
        pendingLocationAction = null
        if (fine || coarse) {
            action?.invoke()
        } else {
            Toast.makeText(
                context,
                "Los permisos de ubicación son necesarios para esta función",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun runWithLocationPermission(onGranted: () -> Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine) {
            onGranted()
        } else {
            pendingLocationAction = onGranted
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Semáforo ponderado de Pizarra Unilever
    val pizarraKpis = pizarraState?.miRuta?.kpis
    val pizarraSemaforo = remember(
        isOperationActive,
        pizarraKpis,
        workdayLimitTime,
        pizarraState?.fecha,
        pizarraCurrentTimeMillis
    ) {
        if (isOperationActive && pizarraKpis != null) {
            PizarraSemaforoCalculator.calcular(
                kpis = pizarraKpis,
                workdayLimitTime = workdayLimitTime,
                pizarraFecha = pizarraState?.fecha,
                currentTimeMillis = pizarraCurrentTimeMillis
            )
        } else {
            null
        }
    }
    val semaforoBorderColor = when (pizarraSemaforo?.nivel) {
        SemaforoNivel.ROJO -> IosColors.SystemRed
        SemaforoNivel.AMARILLO -> IosColors.SystemAmber
        SemaforoNivel.VERDE -> IosColors.SystemGreen
        else -> null
    }

    val isAltasActive = remember(activeModules) {
        viewModel.isModuleActive(ModuleConfigManager.CODE_ALTAS)
    }
    val isEdicionesActive = remember(activeModules) {
        viewModel.isModuleActive(ModuleConfigManager.CODE_EDICIONES)
    }
    val bentoRows = remember(homeMenuSections) { buildBentoGridRows(homeMenuSections) }

    val displaySeller = remember(userName, activeRoute) {
        when {
            userName.isNotBlank() -> userName
            activeRoute.isNotBlank() -> activeRoute
            else -> "VENDEDOR"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Cabecera NEXO by TDB + acciones rápidas de sincronización y cierre de sesión
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassCard(shape = RoundedCornerShape(13.dp), elevation = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_tdb_logo),
                            contentDescription = "Logo NEXO by TDB",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                    }
                    NexoBrandMark(compact = true)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    NexoGlassCircleButton(
                        onClick = {
                            viewModel.runMorningSync(forceRefresh = true)
                            pizarraViewModel.fetchPizarraResumen()
                            Toast.makeText(
                                context,
                                "Actualizando día y verificando pendientes...",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        contentDescription = "Actualizar día",
                        icon = Icons.Default.Refresh,
                        tint = IosColors.SystemBlue,
                        enabled = !isMorningSyncRunning,
                        isLoading = isMorningSyncRunning
                    )

                    NexoGlassCircleButton(
                        onClick = { showLogoutDialog = true },
                        contentDescription = "Cerrar Sesión",
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        tint = IosColors.SystemRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Tarjeta resumen de vendedor, ruta y jornada laboral del día
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(shape = RoundedCornerShape(22.dp), elevation = 6.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    if (isOperationActive) IosColors.SystemGreen else IosColors.SystemAmber,
                                    CircleShape
                                )
                        )
                        Text(
                            text = displaySeller,
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosColors.LabelPrimary,
                                letterSpacing = (-0.15).sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeRoute.isNotBlank() && activeRoute != displaySeller) {
                        Spacer(modifier = Modifier.width(8.dp))
                        NexoStatusPill(
                            text = activeRoute,
                            accentColor = IosColors.SystemBlue,
                            showDot = false
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(IosColors.BorderSubtle.copy(alpha = 0.45f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val workdayText = when {
                        isOperationActive && !scheduleRange.isNullOrBlank() -> "En horario · $scheduleRange"
                        isOperationActive -> "En horario laboral"
                        workdayStatus?.isWorkingDay == false -> "Día no laboral"
                        else -> "Fuera de horario laboral"
                    }
                    val workdayColor = when {
                        isOperationActive -> IosColors.SystemGreen
                        workdayStatus != null -> IosColors.SystemAmber
                        else -> IosColors.LabelSecondary
                    }

                    NexoStatusPill(
                        text = workdayText,
                        accentColor = workdayColor,
                        showDot = true
                    )

                    if (!isOperationActive && workdayStatus?.isWorkingDay != false && !scheduleRange.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = scheduleRange,
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosColors.LabelTertiary
                            ).tabular(),
                            maxLines = 1
                        )
                    }
                }
            }

            // 3. Banner de cola segura offline (si existen registros pendientes o con error 422)
            if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                NexoOfflineOutboxBanner(
                    pendingOutboxCount = pendingOutboxCount,
                    failedValidationCount = failedValidationCount,
                    onOpenDetails = { showPendingSyncDialog = true },
                    onSyncNow = { viewModel.triggerManualOutboxSync() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Bento Grid Dinámico (respeta estrictamente `is_active` y `order` del backend)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                bentoRows.forEach { row ->
                    when (row) {
                        is BentoGridRow.Hero -> {
                            RenderHomeBentoTile(
                                section = row.section,
                                isHero = true,
                                isWide = true,
                                isOperationActive = isOperationActive,
                                activeRoute = activeRoute,
                                outOfScheduleMessage = outOfScheduleMessage,
                                semaforoBorderColor = semaforoBorderColor,
                                pizarraScoreTotal = pizarraState?.miRuta?.scoreTotal,
                                edicionesAlertas = if (isEdicionesActive) (edicionesResumen?.totalConAlertas ?: 0) else 0,
                                pendingRechazosCount = pendingRechazosCount,
                                onVisitasClick = {
                                    if (!isOperationActive) {
                                        Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                        return@RenderHomeBentoTile
                                    }
                                    runWithLocationPermission {
                                        if (!viewModel.isGpsEnabled()) {
                                            Toast.makeText(
                                                context,
                                                "El GPS está desactivado. Actívalo para acceder al Plan de Rutas.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                            return@runWithLocationPermission
                                        }
                                        onNavigateToMap()
                                    }
                                },
                                onPizarraClick = {
                                    if (!isOperationActive) {
                                        Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                    } else {
                                        onNavigateToPizarra()
                                    }
                                },
                                onAltasClick = {
                                    if (!isOperationActive) {
                                        Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                    } else {
                                        showAltasSheet = true
                                    }
                                },
                                onRechazosClick = onNavigateToRechazos,
                                onPreciosClick = onNavigateToPrecioProductos,
                                onInnovacionesClick = onNavigateToInnovaciones
                            )
                        }

                        is BentoGridRow.Wide -> {
                            RenderHomeBentoTile(
                                section = row.section,
                                isHero = false,
                                isWide = true,
                                isOperationActive = isOperationActive,
                                activeRoute = activeRoute,
                                outOfScheduleMessage = outOfScheduleMessage,
                                semaforoBorderColor = semaforoBorderColor,
                                pizarraScoreTotal = pizarraState?.miRuta?.scoreTotal,
                                edicionesAlertas = if (isEdicionesActive) (edicionesResumen?.totalConAlertas ?: 0) else 0,
                                pendingRechazosCount = pendingRechazosCount,
                                onVisitasClick = {},
                                onPizarraClick = {
                                    if (!isOperationActive) {
                                        Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                    } else {
                                        onNavigateToPizarra()
                                    }
                                },
                                onAltasClick = {
                                    if (!isOperationActive) {
                                        Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                    } else {
                                        showAltasSheet = true
                                    }
                                },
                                onRechazosClick = onNavigateToRechazos,
                                onPreciosClick = onNavigateToPrecioProductos,
                                onInnovacionesClick = onNavigateToInnovaciones
                            )
                        }

                        is BentoGridRow.Pair -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RenderHomeBentoTile(
                                    section = row.left,
                                    isHero = false,
                                    isWide = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    isOperationActive = isOperationActive,
                                    activeRoute = activeRoute,
                                    outOfScheduleMessage = outOfScheduleMessage,
                                    semaforoBorderColor = semaforoBorderColor,
                                    pizarraScoreTotal = pizarraState?.miRuta?.scoreTotal,
                                    edicionesAlertas = if (isEdicionesActive) (edicionesResumen?.totalConAlertas ?: 0) else 0,
                                    pendingRechazosCount = pendingRechazosCount,
                                    onVisitasClick = {},
                                    onPizarraClick = {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                        } else {
                                            onNavigateToPizarra()
                                        }
                                    },
                                    onAltasClick = {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                        } else {
                                            showAltasSheet = true
                                        }
                                    },
                                    onRechazosClick = onNavigateToRechazos,
                                    onPreciosClick = onNavigateToPrecioProductos,
                                    onInnovacionesClick = onNavigateToInnovaciones
                                )

                                RenderHomeBentoTile(
                                    section = row.right,
                                    isHero = false,
                                    isWide = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    isOperationActive = isOperationActive,
                                    activeRoute = activeRoute,
                                    outOfScheduleMessage = outOfScheduleMessage,
                                    semaforoBorderColor = semaforoBorderColor,
                                    pizarraScoreTotal = pizarraState?.miRuta?.scoreTotal,
                                    edicionesAlertas = if (isEdicionesActive) (edicionesResumen?.totalConAlertas ?: 0) else 0,
                                    pendingRechazosCount = pendingRechazosCount,
                                    onVisitasClick = {},
                                    onPizarraClick = {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                        } else {
                                            onNavigateToPizarra()
                                        }
                                    },
                                    onAltasClick = {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                        } else {
                                            showAltasSheet = true
                                        }
                                    },
                                    onRechazosClick = onNavigateToRechazos,
                                    onPreciosClick = onNavigateToPrecioProductos,
                                    onInnovacionesClick = onNavigateToInnovaciones
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 5. Pie de marca NEXO by TDB
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "NEXO by TDB · MARHDIMACEA",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosColors.LabelPrimary.copy(alpha = 0.78f),
                        letterSpacing = 1.6.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "© Álvaro Sega · @alvarosega",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary.copy(alpha = 0.62f),
                        letterSpacing = 0.2.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelTertiary
                    ).tabular(),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Sheet Liquid Glass para sub-acciones de Alta / Edición de Clientes
        if (showAltasSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val alertasEdicion = edicionesResumen?.totalConAlertas ?: 0

            ModalBottomSheet(
                onDismissRequest = { showAltasSheet = false },
                sheetState = sheetState,
                containerColor = IosColors.DialogGlassSurface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 6.dp)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(IosColors.LabelTertiary.copy(alpha = 0.35f))
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Alta y Edición de Clientes",
                        style = TextStyle(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary,
                            letterSpacing = (-0.3).sp
                        )
                    )
                    Text(
                        text = "Selecciona la gestión que deseas realizar en campo",
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = IosColors.LabelSecondary
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (isAltasActive) {
                        AltasSheetActionCard(
                            title = "Registrar Alta",
                            subtitle = "Crear cliente nuevo con geolocalización y fachada",
                            glyph = NexoGlyph.ADD_CLIENT,
                            accentColor = IosColors.SystemPurple,
                            onClick = {
                                showAltasSheet = false
                                runWithLocationPermission {
                                    if (!viewModel.isGpsEnabled()) {
                                        Toast.makeText(
                                            context,
                                            "El GPS está desactivado. Actívalo para registrar Altas.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        return@runWithLocationPermission
                                    }
                                    onNavigateToAltaCliente()
                                }
                            }
                        )
                    }

                    if (isEdicionesActive) {
                        AltasSheetActionCard(
                            title = "Edición Cliente",
                            subtitle = if (alertasEdicion > 0) {
                                "$alertasEdicion cliente(s) con datos por actualizar"
                            } else {
                                "Actualizar ubicación, teléfono o fotografía"
                            },
                            glyph = NexoGlyph.EDIT_CLIENT,
                            accentColor = IosColors.SystemAmber,
                            badgeText = if (alertasEdicion > 0) "$alertasEdicion" else null,
                            onClick = {
                                showAltasSheet = false
                                runWithLocationPermission {
                                    if (!viewModel.isGpsEnabled()) {
                                        Toast.makeText(
                                            context,
                                            "El GPS está desactivado. Actívalo para editar Clientes.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        return@runWithLocationPermission
                                    }
                                    onNavigateToEdicionCliente()
                                }
                            }
                        )
                    }

                    AltasSheetActionCard(
                        title = "Histórico Altas / Ediciones",
                        subtitle = "Consultar solicitudes enviadas y su estado",
                        glyph = NexoGlyph.HISTORY,
                        accentColor = IosColors.SystemBlue,
                        onClick = {
                            showAltasSheet = false
                            onNavigateToHistorialAltas()
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Modal "Pendientes de sincronizar" (PENDING + FAILED_VALIDATION 422)
        if (showPendingSyncDialog) {
            PendingSyncDialog(
                items = activeOutboxItems,
                pendingCount = pendingOutboxCount,
                failedValidationCount = failedValidationCount,
                onSyncNow = { viewModel.triggerManualOutboxSync() },
                onRetryItem = { id -> viewModel.retryFailedOutboxItem(id) },
                onDismiss = { showPendingSyncDialog = false }
            )
        }

        // Modal de Cierre de Sesión Liquid Glass
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { if (!isLoggingOut) showLogoutDialog = false },
                title = {
                    Text(
                        text = "Cerrar Sesión",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary
                        )
                    )
                },
                text = {
                    Text(
                        text = if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                            "Tienes registros pendientes guardados de forma segura en el dispositivo. Se pausará el envío hasta tu próximo inicio de sesión y no se borrarán."
                        } else {
                            "¿Deseas cerrar sesión en NEXO by TDB?"
                        },
                        style = TextStyle(fontSize = 14.sp, color = IosColors.LabelSecondary)
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !isLoggingOut,
                        onClick = {
                            isLoggingOut = true
                            viewModel.logout(
                                onComplete = {
                                    isLoggingOut = false
                                    showLogoutDialog = false
                                    onLogout()
                                }
                            )
                        }
                    ) {
                        Text(
                            text = if (isLoggingOut) "Cerrando..." else "Cerrar Sesión",
                            color = IosColors.SystemRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isLoggingOut,
                        onClick = { showLogoutDialog = false }
                    ) {
                        Text(
                            text = "Cancelar",
                            color = IosColors.SystemBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                containerColor = IosColors.DialogGlassSurface,
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

@Composable
private fun RenderHomeBentoTile(
    section: HomeMenuSection,
    isHero: Boolean,
    isWide: Boolean,
    isOperationActive: Boolean,
    activeRoute: String,
    outOfScheduleMessage: String,
    semaforoBorderColor: Color?,
    pizarraScoreTotal: Int?,
    edicionesAlertas: Int,
    pendingRechazosCount: Int,
    onVisitasClick: () -> Unit,
    onPizarraClick: () -> Unit,
    onAltasClick: () -> Unit,
    onRechazosClick: () -> Unit,
    onPreciosClick: () -> Unit,
    onInnovacionesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (section) {
        HomeMenuSection.VISITAS -> {
            if (isHero) {
                NexoBentoHeroTile(
                    title = "Visitas",
                    subtitle = if (isOperationActive) {
                        "Plan de rutas, mapa GPS y registro en punto de venta"
                    } else {
                        outOfScheduleMessage
                    },
                    glyph = NexoGlyph.VISITAS,
                    badgeText = if (isOperationActive && activeRoute.isNotBlank()) activeRoute else null,
                    isLocked = !isOperationActive,
                    onClick = onVisitasClick,
                    modifier = modifier
                )
            } else {
                NexoBentoTile(
                    title = "Visitas",
                    subtitle = if (isOperationActive) "Mapa y ruta diaria" else "Fuera de horario",
                    glyph = NexoGlyph.VISITAS,
                    accentColor = IosColors.SystemBlue,
                    isLocked = !isOperationActive,
                    isWide = isWide,
                    onClick = onVisitasClick,
                    modifier = modifier
                )
            }
        }

        HomeMenuSection.PIZARRA_AVANCE -> {
            val scoreColor = semaforoBorderColor ?: IosColors.SystemBlue
            NexoBentoTile(
                title = "Pizarra Unilever",
                subtitle = if (isOperationActive) "Avance y KPIs del día" else "Fuera de horario",
                glyph = NexoGlyph.PIZARRA,
                accentColor = scoreColor,
                badgeText = if (isOperationActive && pizarraScoreTotal != null) "$pizarraScoreTotal / 80" else null,
                badgeColor = scoreColor,
                badgeFilled = false,
                highlightBorderColor = semaforoBorderColor,
                isLocked = !isOperationActive,
                isWide = isWide,
                onClick = onPizarraClick,
                modifier = modifier
            )
        }

        HomeMenuSection.ALTAS_EDICIONES -> {
            NexoBentoTile(
                title = "Alta Cliente",
                subtitle = if (isOperationActive) "Altas, edición e histórico" else "Fuera de horario",
                glyph = NexoGlyph.ALTAS,
                accentColor = IosColors.SystemPurple,
                badgeText = if (edicionesAlertas > 0) "$edicionesAlertas alertas" else null,
                badgeColor = IosColors.SystemAmber,
                badgeFilled = false,
                isLocked = !isOperationActive,
                isWide = isWide,
                onClick = onAltasClick,
                modifier = modifier
            )
        }

        HomeMenuSection.PEDIDOS_RECHAZADOS -> {
            NexoBentoTile(
                title = "Pedidos Rechazados",
                subtitle = if (pendingRechazosCount > 0) "Pendientes por gestionar" else "Sin pendientes hoy",
                glyph = NexoGlyph.RECHAZOS,
                accentColor = IosColors.SystemRed,
                badgeText = if (pendingRechazosCount > 0) "$pendingRechazosCount" else null,
                badgeColor = IosColors.SystemRed,
                badgeFilled = true,
                isLocked = false,
                isWide = isWide,
                onClick = onRechazosClick,
                modifier = modifier
            )
        }

        HomeMenuSection.PRECIOS -> {
            NexoBentoTile(
                title = "Precio Productos",
                subtitle = "Lista y marcaje vigente",
                glyph = NexoGlyph.PRECIOS,
                accentColor = IosColors.SystemTeal,
                isLocked = false,
                isWide = isWide,
                onClick = onPreciosClick,
                modifier = modifier
            )
        }

        HomeMenuSection.INNOVACIONES -> {
            NexoBentoTile(
                title = "Innovaciones",
                subtitle = "Lanzamientos del mes y visor 3D",
                glyph = NexoGlyph.INNOVACIONES,
                accentColor = IosColors.SystemIndigo,
                badgeText = if (isWide) "3D · Foto" else null,
                badgeColor = IosColors.SystemIndigo,
                badgeFilled = false,
                isLocked = false,
                isWide = isWide,
                onClick = onInnovacionesClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AltasSheetActionCard(
    title: String,
    subtitle: String,
    glyph: NexoGlyph,
    accentColor: Color,
    onClick: () -> Unit,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(18.dp), elevation = 3.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(0.8.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            NexoVectorGlyph(
                glyph = glyph,
                tint = accentColor,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosColors.LabelPrimary
                )
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 12.sp,
                    color = IosColors.LabelSecondary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!badgeText.isNullOrBlank()) {
            NexoStatusPill(
                text = badgeText,
                accentColor = accentColor,
                showDot = false,
                filled = true
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = IosColors.LabelTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
