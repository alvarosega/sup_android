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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.alvarosega.trackingventas.BuildConfig
import com.alvarosega.trackingventas.data.local.HomeMenuSection
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.ui.pizarra.PizarraSemaforoCalculator
import com.alvarosega.trackingventas.ui.pizarra.SemaforoNivel
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel
import com.alvarosega.trackingventas.worker.SyncScheduler
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

// Tokens Glass Premium
private val IosSystemBlue = IosColors.SystemBlue
private val IosSystemRed = IosColors.SystemRed
private val IosLabelPrimary = IosColors.LabelPrimary
private val IosLabelSecondary = IosColors.LabelSecondary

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

    // Al habilitarse automáticamente dentro del horario laboral, actualiza el semáforo de Pizarra
    LaunchedEffect(isOperationActive) {
        if (isOperationActive) {
            pizarraViewModel.fetchPizarraResumen()
        }
    }

    // Consumo mínimo de datos y batería: evalúa localmente [start_time, end_time] cada 60s (0 red).
    // Solo consulta GET /api/workday/status si cambia la fecha del día (sin polling repetitivo).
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
            Toast.makeText(context, "Los permisos de ubicación son necesarios para esta función", Toast.LENGTH_SHORT).show()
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

            // 1. Título de Marca "NEXO" centrado arriba
            val userName by viewModel.userName.collectAsState()

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NEXO",
                    style = TextStyle(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = IosLabelPrimary,
                        letterSpacing = 6.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1.5. Barra de Vendedor + Botones de Sincronizar y Salir una línea abajo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .glassCard(shape = RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(IosColors.SystemGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (userName.isNotBlank()) userName else if (activeRoute.isNotBlank()) activeRoute else "VENDEDOR",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosLabelPrimary,
                                letterSpacing = 0.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Botón Actualizar Día (Sincronización matutina ligera + cola pendiente)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .glassCard(shape = CircleShape)
                            .clickable(enabled = !isMorningSyncRunning) {
                                viewModel.runMorningSync(forceRefresh = true)
                                pizarraViewModel.fetchPizarraResumen()
                                Toast.makeText(context, "Actualizando día y verificando pendientes...", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isMorningSyncRunning) {
                            CircularProgressIndicator(
                                color = IosSystemBlue,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualizar día",
                                tint = IosSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Botón Salir / Logout
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .glassCard(shape = CircleShape)
                            .clickable { showLogoutDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar Sesión",
                            tint = IosSystemRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 1.7. Indicador visual de cola offline ("X pendientes por subir" + botón "Sincronizar ahora")
            if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                val hasValidationErrors = failedValidationCount > 0
                val accentColor = if (hasValidationErrors) IosSystemRed else IosColors.SystemAmber
                val bgColor = if (hasValidationErrors) {
                    IosSystemRed.copy(alpha = 0.10f)
                } else {
                    IosColors.SystemAmberLight
                }
                val labelText = when {
                    pendingOutboxCount > 0 && failedValidationCount > 0 ->
                        "$pendingOutboxCount pendientes por subir · $failedValidationCount error"
                    pendingOutboxCount == 1 -> "1 pendiente por subir"
                    pendingOutboxCount > 1 -> "$pendingOutboxCount pendientes por subir"
                    failedValidationCount == 1 -> "1 registro con error de validación"
                    else -> "$failedValidationCount registros con error de validación"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(0.9.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { showPendingSyncDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = labelText,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Toca para ver detalles · Envío seguro 1 por 1",
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = IosLabelSecondary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(IosSystemBlue)
                            .clickable {
                                if (pendingOutboxCount > 0) {
                                    viewModel.triggerManualOutboxSync()
                                } else {
                                    showPendingSyncDialog = true
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (pendingOutboxCount > 0) "Sincronizar ahora" else "Ver detalle",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Indicador informativo automático del horario laboral del día
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSubtleCard(shape = RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                when {
                                    isOperationActive -> IosColors.SystemGreen
                                    workdayStatus != null -> IosColors.SystemAmber
                                    else -> IosLabelSecondary.copy(alpha = 0.45f)
                                },
                                CircleShape
                            )
                            .border(0.6.dp, Color(0x99FFFFFF), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when {
                            isOperationActive && !scheduleRange.isNullOrBlank() -> "En horario: $scheduleRange"
                            isOperationActive -> "En horario laboral"
                            else -> "Fuera de horario laboral"
                        },
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOperationActive) IosColors.SystemGreen else IosLabelSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isOperationActive) {
                    val secondaryScheduleText = when {
                        workdayStatus?.isWorkingDay == false -> "Día no laboral"
                        !scheduleRange.isNullOrBlank() -> scheduleRange
                        else -> null
                    }
                    if (secondaryScheduleText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = secondaryScheduleText,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = IosLabelSecondary.copy(alpha = 0.85f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Semáforo de desempeño ponderado según horario laboral -> solo colorea el borde de Pizarra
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

            var isAltaExpanded by remember { mutableStateOf(false) }

            val isAltasActive = remember(activeModules) {
                viewModel.isModuleActive(ModuleConfigManager.CODE_ALTAS)
            }
            val isEdicionesActive = remember(activeModules) {
                viewModel.isModuleActive(ModuleConfigManager.CODE_EDICIONES)
            }

            // Menú principal dinámico: muestra/oculta cada módulo según `is_active` y ordena por `order`
            // (los códigos retirados `tracking`, `oportunidades` y `saneamiento` son ignorados siempre).
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                homeMenuSections.forEach { section ->
                    when (section) {
                        HomeMenuSection.VISITAS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 58.dp)
                                    .then(
                                        if (isOperationActive) {
                                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                                        } else {
                                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                                        }
                                    )
                                    .clickable {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                            return@clickable
                                        }
                                        runWithLocationPermission {
                                            if (!viewModel.isGpsEnabled()) {
                                                Toast.makeText(context, "El GPS está desactivado. Actívalo para acceder al Plan de Rutas.", Toast.LENGTH_LONG).show()
                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                return@runWithLocationPermission
                                            }
                                            onNavigateToMap()
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Visitas",
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isOperationActive) IosLabelPrimary else IosLabelSecondary,
                                        letterSpacing = (-0.2).sp
                                    )
                                )

                                if (!isOperationActive) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = IosLabelSecondary.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HomeMenuSection.PIZARRA_AVANCE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 58.dp)
                                    .then(
                                        if (isOperationActive) {
                                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                                        } else {
                                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                                        }
                                    )
                                    .then(
                                        if (semaforoBorderColor != null) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = semaforoBorderColor,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        if (!isOperationActive) {
                                            Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                            return@clickable
                                        }
                                        onNavigateToPizarra()
                                    }
                                    .padding(horizontal = 20.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pizarra Unilever",
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isOperationActive) IosLabelPrimary else IosLabelSecondary,
                                        letterSpacing = (-0.2).sp
                                    )
                                )

                                val scoreTotal = pizarraState?.miRuta?.scoreTotal
                                if (!isOperationActive) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = IosLabelSecondary.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (scoreTotal != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(IosColors.SystemBlue.copy(alpha = 0.14f))
                                            .border(0.5.dp, IosColors.SystemBlue.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$scoreTotal / 80 pts",
                                            style = TextStyle(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IosSystemBlue
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        HomeMenuSection.ALTAS_EDICIONES -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isOperationActive) {
                                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                                        } else {
                                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 58.dp)
                                        .clickable {
                                            if (!isOperationActive) {
                                                Toast.makeText(context, outOfScheduleMessage, Toast.LENGTH_SHORT).show()
                                                return@clickable
                                            }
                                            isAltaExpanded = !isAltaExpanded
                                        }
                                        .padding(horizontal = 20.dp, vertical = 17.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val totalConAlertas = if (isEdicionesActive) (edicionesResumen?.totalConAlertas ?: 0) else 0

                                    Text(
                                        text = "Alta Cliente",
                                        modifier = Modifier.weight(1f),
                                        style = TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isOperationActive) IosLabelPrimary else IosLabelSecondary,
                                            letterSpacing = (-0.2).sp
                                        )
                                    )

                                    if (totalConAlertas > 0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(IosColors.SystemAmberLight)
                                                .border(0.8.dp, IosColors.SystemAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "$totalConAlertas alertas",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IosColors.SystemAmber
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = if (!isOperationActive) Icons.Default.Lock else if (isAltaExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = IosLabelSecondary.copy(alpha = 0.85f),
                                        modifier = Modifier.size(if (!isOperationActive) 18.dp else 22.dp)
                                    )
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isAltaExpanded && isOperationActive,
                                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isAltasActive) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                                    .clickable {
                                                        runWithLocationPermission {
                                                            if (!viewModel.isGpsEnabled()) {
                                                                Toast.makeText(context, "El GPS está desactivado. Actívalo para registrar Altas.", Toast.LENGTH_LONG).show()
                                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                                return@runWithLocationPermission
                                                            }
                                                            onNavigateToAltaCliente()
                                                        }
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Registrar Alta",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = IosLabelPrimary
                                                )
                                            }
                                        }

                                        if (isEdicionesActive) {
                                            val alertasEdicion = edicionesResumen?.totalConAlertas ?: 0
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                                    .clickable {
                                                        runWithLocationPermission {
                                                            if (!viewModel.isGpsEnabled()) {
                                                                Toast.makeText(context, "El GPS está desactivado. Actívalo para editar Clientes.", Toast.LENGTH_LONG).show()
                                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                                return@runWithLocationPermission
                                                            }
                                                            onNavigateToEdicionCliente()
                                                        }
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Edición Cliente",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = IosLabelPrimary
                                                )

                                                if (alertasEdicion > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(IosColors.SystemAmber)
                                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = "$alertasEdicion",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                                .clickable { onNavigateToHistorialAltas() }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Histórico Altas / Ediciones",
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IosLabelPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HomeMenuSection.PEDIDOS_RECHAZADOS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 58.dp)
                                    .glassCard(shape = RoundedCornerShape(18.dp))
                                    .clickable { onNavigateToRechazos() }
                                    .padding(horizontal = 20.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pedidos Rechazados",
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosLabelPrimary,
                                        letterSpacing = (-0.2).sp
                                    )
                                )

                                if (pendingRechazosCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(IosSystemRed.copy(alpha = 0.85f))
                                            .border(0.5.dp, Color(0x80FFFFFF), CircleShape)
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$pendingRechazosCount",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        HomeMenuSection.PRECIOS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 58.dp)
                                    .glassCard(shape = RoundedCornerShape(18.dp))
                                    .clickable { onNavigateToPrecioProductos() }
                                    .padding(horizontal = 20.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Precio Productos",
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosLabelPrimary,
                                        letterSpacing = (-0.2).sp
                                    )
                                )
                            }
                        }

                        HomeMenuSection.INNOVACIONES -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 58.dp)
                                    .glassCard(shape = RoundedCornerShape(18.dp))
                                    .clickable { onNavigateToInnovaciones() }
                                    .padding(horizontal = 20.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Innovaciones",
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosLabelPrimary,
                                        letterSpacing = (-0.2).sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Pie de Copyright
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "MARHDIMACEA",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosLabelPrimary.copy(alpha = 0.80f),
                        letterSpacing = 2.2.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "© Álvaro Sega · @alvarosega",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosLabelPrimary.copy(alpha = 0.68f),
                        letterSpacing = 0.3.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosLabelSecondary.copy(alpha = 0.78f),
                        letterSpacing = 0.4.sp
                    ),
                    textAlign = TextAlign.Center
                )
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

        // Modal de Cierre de Sesión Estilo iOS
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = {
                    Text(
                        text = "Cerrar Sesión",
                        style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                    )
                },
                text = {
                    Text(
                        text = if (pendingOutboxCount > 0 || failedValidationCount > 0) {
                            "Tienes registros pendientes guardados de forma segura en el dispositivo. Se pausará el envío hasta tu próximo inicio de sesión y no se borrarán."
                        } else {
                            "¿Deseas cerrar sesión en este dispositivo?"
                        },
                        style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary)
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
                            color = IosSystemRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isLoggingOut,
                        onClick = { showLogoutDialog = false }
                    ) {
                        Text("Cancelar", color = IosSystemBlue)
                    }
                },
                containerColor = IosColors.DialogGlassSurface,
                shape = RoundedCornerShape(18.dp)
            )
        }
    }
}