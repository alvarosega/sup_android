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
import androidx.compose.ui.window.Dialog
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
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.LocalNexoThemeController
import com.alvarosega.trackingventas.ui.theme.NexoBentoHeroTile
import com.alvarosega.trackingventas.ui.theme.NexoBentoTile
import com.alvarosega.trackingventas.ui.theme.NexoBrandMark
import com.alvarosega.trackingventas.ui.theme.NexoGlassActionCapsule
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlyph
import com.alvarosega.trackingventas.ui.theme.NexoOfflineOutboxBanner
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoVectorGlyph
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.tabular
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel
import com.alvarosega.trackingventas.worker.SyncScheduler
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Filas dinámicas del Bento Grid que preservan estrictamente `order` e `is_active`
 * de `GET /api/app/modulos` sin dejar huecos ni celdas huérfanas.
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
    val themeController = LocalNexoThemeController.current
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
    val visitasHoySummary by viewModel.visitasHoySummary.collectAsState()
    val todayScheduledClientsCount by viewModel.todayScheduledClientsCount.collectAsState()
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
                viewModel.fetchVisitasHoy()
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
            userName.isNotBlank() && activeRoute.isNotBlank() && userName != activeRoute ->
                "$userName · $activeRoute"
            userName.isNotBlank() -> userName
            activeRoute.isNotBlank() -> activeRoute
            else -> "Vendedor"
        }
    }

    val workdayShortText = remember(isOperationActive, scheduleRange, workdayStatus) {
        when {
            isOperationActive && !scheduleRange.isNullOrBlank() -> scheduleRange
            isOperationActive -> "En horario"
            workdayStatus?.isWorkingDay == false -> "No laboral"
            else -> "Fuera de horario"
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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Cabecera minimalista + cápsula Liquid Glass (Tema · Sync · Salir)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_tdb_logo),
                        contentDescription = "Logo NEXO by TDB",
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    NexoBrandMark(compact = true)
                }

                NexoGlassActionCapsule(
                    isDark = themeController.isDark,
                    isSyncing = isMorningSyncRunning,
                    onToggleTheme = themeController.onToggleDark,
                    onSyncClick = {
                        viewModel.runMorningSync(forceRefresh = true)
                        pizarraViewModel.fetchPizarraResumen()
                        Toast.makeText(
                            context,
                            "Actualizando día y verificando pendientes...",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onLogoutClick = { showLogoutDialog = true },
                    syncIcon = Icons.Default.Refresh,
                    logoutIcon = Icons.AutoMirrored.Filled.ExitToApp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Línea silenciosa de identidad y horario laboral
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displaySeller,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary,
                        letterSpacing = (-0.15).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .background(
                                when {
                                    isOperationActive -> IosColors.SystemGreen
                                    workdayStatus != null -> IosColors.SystemAmber
                                    else -> IosColors.LabelTertiary
                                },
                                CircleShape
                            )
                    )
                    Text(
                        text = workdayShortText,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelSecondary
                        ).tabular(),
                        maxLines = 1
                    )
                }
            }

            // 3. Banner de cola segura offline (si existen registros pendientes o error 422)
            if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                NexoOfflineOutboxBanner(
                    pendingOutboxCount = pendingOutboxCount,
                    failedValidationCount = failedValidationCount,
                    onOpenDetails = { showPendingSyncDialog = true },
                    onSyncNow = { viewModel.triggerManualOutboxSync() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Bento Grid Liquid Glass (orden y visibilidad estrictos de GET /api/app/modulos)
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
                                visitasHoySummary = visitasHoySummary,
                                todayScheduledClientsCount = todayScheduledClientsCount,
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
                                visitasHoySummary = visitasHoySummary,
                                todayScheduledClientsCount = todayScheduledClientsCount,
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
                                    visitasHoySummary = visitasHoySummary,
                                    todayScheduledClientsCount = todayScheduledClientsCount,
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
                                    visitasHoySummary = visitasHoySummary,
                                    todayScheduledClientsCount = todayScheduledClientsCount,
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

            Spacer(modifier = Modifier.height(30.dp))

            // 5. Pie minimalista
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "NEXO by TDB · MARHDIMACEA",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelTertiary,
                        letterSpacing = 1.4.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "© Álvaro Sega · v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        color = IosColors.LabelTertiary.copy(alpha = 0.72f)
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
                            .width(36.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(IosColors.LabelTertiary.copy(alpha = 0.30f))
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
                        text = "Alta Cliente",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.LabelPrimary,
                            letterSpacing = (-0.25).sp
                        )
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    if (isAltasActive) {
                        AltasSheetActionButton(
                            title = "Registrar Alta",
                            subtitle = "Nuevo cliente con GPS y fachada",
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
                        AltasSheetActionButton(
                            title = "Edición Cliente",
                            subtitle = if (alertasEdicion > 0) {
                                "$alertasEdicion cliente(s) con alertas"
                            } else {
                                "Actualizar datos, GPS o foto"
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

                    AltasSheetActionButton(
                        title = "Histórico Altas / Ediciones",
                        subtitle = "Estado de solicitudes enviadas",
                        glyph = NexoGlyph.HISTORY,
                        accentColor = IosColors.SystemBlue,
                        onClick = {
                            showAltasSheet = false
                            onNavigateToHistorialAltas()
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NexoGlassButton(
                        text = "Cerrar",
                        onClick = { showAltasSheet = false },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Modal "Pendientes de sincronizar"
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

        // Modal Liquid Glass de Cierre de Sesión con botones píldora
        if (showLogoutDialog) {
            Dialog(onDismissRequest = { if (!isLoggingOut) showLogoutDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(IosColors.DialogGlassSurface)
                        .border(
                            IosDimensions.GlassHairlineBorder,
                            IosColors.GlassStrongBorderGradient,
                            RoundedCornerShape(28.dp)
                        )
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Cerrar sesión",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.LabelPrimary
                        )
                    )
                    Text(
                        text = if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                            "Tienes registros pendientes guardados de forma segura en el dispositivo. Se pausará el envío hasta tu próximo inicio de sesión y no se borrarán."
                        } else {
                            "¿Deseas cerrar sesión en NEXO by TDB?"
                        },
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            color = IosColors.LabelSecondary,
                            lineHeight = 19.sp
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NexoGlassButton(
                            text = "Cancelar",
                            enabled = !isLoggingOut,
                            onClick = { showLogoutDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        NexoGlassButton(
                            text = if (isLoggingOut) "Saliendo..." else "Salir",
                            enabled = !isLoggingOut,
                            tintColor = IosColors.SystemRed,
                            onClick = {
                                isLoggingOut = true
                                viewModel.logout(
                                    onComplete = {
                                        isLoggingOut = false
                                        showLogoutDialog = false
                                        onLogout()
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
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
    visitasHoySummary: com.alvarosega.trackingventas.data.remote.dto.VisitasHoySummary,
    todayScheduledClientsCount: Int,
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
            val visitedTotal = visitasHoySummary.totalVisitedCount
            val preventaCount = visitasHoySummary.preventaCount
            val sinPreventaCount = visitasHoySummary.sinPreventaCount
            val counterBadge = when {
                todayScheduledClientsCount > 0 -> "$visitedTotal/$todayScheduledClientsCount"
                visitedTotal > 0 -> "$visitedTotal"
                else -> null
            }

            if (isHero) {
                NexoBentoHeroTile(
                    title = "Visitas",
                    subtitle = if (isOperationActive) "Mapa GPS y ruta" else outOfScheduleMessage,
                    glyph = NexoGlyph.VISITAS,
                    actionLabel = "Ruta",
                    badgeText = if (isOperationActive && activeRoute.isNotBlank()) activeRoute else null,
                    isLocked = !isOperationActive,
                    onClick = onVisitasClick,
                    footerContent = if (visitedTotal > 0 || todayScheduledClientsCount > 0) {
                        {
                            VisitasHoyHeroFooter(
                                visitedTotal = visitedTotal,
                                scheduledTotal = todayScheduledClientsCount,
                                preventaCount = preventaCount,
                                sinPreventaCount = sinPreventaCount
                            )
                        }
                    } else null,
                    modifier = modifier
                )
            } else {
                NexoBentoTile(
                    title = "Visitas",
                    subtitle = if (isOperationActive) "Mapa y ruta" else "Fuera de horario",
                    glyph = NexoGlyph.VISITAS,
                    accentColor = IosColors.SystemBlue,
                    badgeText = counterBadge,
                    badgeColor = IosColors.SystemGreen,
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
                title = "Pizarra",
                subtitle = if (isOperationActive) "Avance Unilever" else "Fuera de horario",
                glyph = NexoGlyph.PIZARRA,
                accentColor = scoreColor,
                badgeText = if (isOperationActive && pizarraScoreTotal != null) "$pizarraScoreTotal/80" else null,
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
                subtitle = if (isOperationActive) "Altas y edición" else "Fuera de horario",
                glyph = NexoGlyph.ALTAS,
                accentColor = IosColors.SystemPurple,
                badgeText = if (edicionesAlertas > 0) "$edicionesAlertas" else null,
                badgeColor = IosColors.SystemAmber,
                badgeFilled = true,
                isLocked = !isOperationActive,
                isWide = isWide,
                onClick = onAltasClick,
                modifier = modifier
            )
        }

        HomeMenuSection.PEDIDOS_RECHAZADOS -> {
            NexoBentoTile(
                title = "Rechazos",
                subtitle = if (pendingRechazosCount > 0) "Por gestionar" else "Al día",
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
                title = "Precios",
                subtitle = "Lista y marcaje",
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
                subtitle = "Lanzamientos y visor 3D",
                glyph = NexoGlyph.INNOVACIONES,
                accentColor = IosColors.SystemIndigo,
                isLocked = false,
                isWide = isWide,
                onClick = onInnovacionesClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AltasSheetActionButton(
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
            .glassCard(shape = RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NexoVectorGlyph(
            glyph = glyph,
            tint = accentColor,
            modifier = Modifier.size(22.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IosColors.LabelPrimary
                )
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    color = IosColors.LabelTertiary
                ),
                maxLines = 1,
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
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .glassPillButton(shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = IosColors.LabelSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Pie minimalista del Hero de Visitas con contador diario (`visitados / plan del día`),
 * desglose por Preventa (verde) / Sin preventa (rojo) y barra cristalina de avance.
 */
@Composable
private fun VisitasHoyHeroFooter(
    visitedTotal: Int,
    scheduledTotal: Int,
    preventaCount: Int,
    sinPreventaCount: Int
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (scheduledTotal > 0) "$visitedTotal / $scheduledTotal" else "$visitedTotal",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary
                    ).tabular()
                )
                Text(
                    text = if (visitedTotal == 1 && scheduledTotal == 0) "visitado hoy" else "visitados hoy",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = IosColors.LabelSecondary
                    )
                )
            }

            if (preventaCount > 0 || sinPreventaCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (preventaCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(IosColors.SystemGreen, CircleShape)
                            )
                            Text(
                                text = "$preventaCount",
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosColors.SystemGreen
                                ).tabular()
                            )
                        }
                    }
                    if (sinPreventaCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(IosColors.SystemRed, CircleShape)
                            )
                            Text(
                                text = "$sinPreventaCount",
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosColors.SystemRed
                                ).tabular()
                            )
                        }
                    }
                }
            }
        }

        if (scheduledTotal > 0) {
            val denom = maxOf(scheduledTotal, visitedTotal).toFloat()
            val preventaRatio = (preventaCount / denom).coerceIn(0f, 1f)
            val sinPreventaRatio = (sinPreventaCount / denom).coerceIn(0f, (1f - preventaRatio).coerceAtLeast(0f))
            val remainingRatio = (1f - preventaRatio - sinPreventaRatio).coerceAtLeast(0f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(IosColors.FillQuaternary)
            ) {
                if (preventaRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(preventaRatio)
                            .background(IosColors.SystemGreen)
                    )
                }
                if (sinPreventaRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(sinPreventaRatio)
                            .background(IosColors.SystemRed)
                    )
                }
                if (remainingRatio > 0f) {
                    Spacer(modifier = Modifier.weight(remainingRatio))
                }
            }
        }
    }
}
