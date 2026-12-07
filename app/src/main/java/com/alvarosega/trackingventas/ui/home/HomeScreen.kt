package com.alvarosega.trackingventas.ui.home

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.glassTintedButton
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel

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
    viewModel: MainMapViewModel = hiltViewModel(),
    rechazosViewModel: com.alvarosega.trackingventas.ui.rechazos.PedidosRechazadosViewModel = hiltViewModel(),
    pizarraViewModel: com.alvarosega.trackingventas.ui.pizarra.PizarraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isOperationActive by viewModel.isOperationActive.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()
    val workdayLimitTime by viewModel.workdayLimitTime.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val pendingRechazosCount by rechazosViewModel.pendingRechazosCount.collectAsState()
    val activeModules by viewModel.activeModules.collectAsState()
    val pizarraState by pizarraViewModel.pizarraState.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }

    BackHandler {
        (context as? Activity)?.moveTaskToBack(true)
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.checkWorkdayStatus()
                rechazosViewModel.fetchPreventasPendientes()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("TrackingPeriodicSync")
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("TrackingForegroundSync")
        viewModel.checkWorkdayStatus()
        rechazosViewModel.fetchPreventasPendientes()
    }

    LaunchedEffect(isOperationActive) {
        while (isOperationActive) {
            kotlinx.coroutines.delay(60000)
            viewModel.checkWorkdayStatus()
        }
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    fun checkAndStartOperation() {
        if (!viewModel.isGpsEnabled()) {
            Toast.makeText(context, "El GPS es obligatorio para iniciar operación", Toast.LENGTH_SHORT).show()
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        viewModel.setOperationState(true)
    }

    val bgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        checkAndStartOperation()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasBg = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasBg) {
                checkAndStartOperation()
            } else {
                bgLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        } else {
            checkAndStartOperation()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fine) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                bgLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                checkAndStartOperation()
            }
        } else {
            Toast.makeText(context, "Los permisos de ubicación son obligatorios", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestStartPermissions() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine) {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            bgLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            checkAndStartOperation()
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
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Top Navigation Header con Glass Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val userName by viewModel.userName.collectAsState()

                Box(
                    modifier = Modifier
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
                            )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Botón Refrescar / Sincronizar Permisos y Datos
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .glassCard(shape = CircleShape)
                            .clickable {
                                viewModel.refreshAppModules()
                                viewModel.syncPlanRuteo()
                                viewModel.checkWorkdayStatus()
                                rechazosViewModel.fetchPreventasPendientes()
                                Toast.makeText(context, "Sincronizando permisos y datos...", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar Permisos",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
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

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Control de Jornada Simple con Estilo Glass Sobrio (sin animación)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(shape = RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    if (isOperationActive) IosColors.SystemGreen else IosLabelSecondary.copy(alpha = 0.45f),
                                    CircleShape
                                )
                                .border(0.6.dp, Color(0x99FFFFFF), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOperationActive) "JORNADA EN CURSO" else "JORNADA DETENIDA",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOperationActive) IosColors.SystemGreen else IosLabelSecondary,
                                letterSpacing = 0.7.sp
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .glassTintedButton(
                            accentStart = if (isOperationActive) IosColors.SystemGreen else IosColors.SystemBlue,
                            accentEnd = if (isOperationActive) IosColors.SystemGreenDark else IosColors.SystemBlueDark,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .clickable {
                            if (isOperationActive) {
                                showStopDialog = true
                            } else {
                                requestStartPermissions()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOperationActive) "JORNADA INICIADA" else "INICIAR JORNADA",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.7.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val isVisitasModuleActive = viewModel.isModuleActive("visitas") || viewModel.isModuleActive("ruteo")

            // Botón Glass Translúcido: Visitas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .then(
                        if (isVisitasModuleActive && isOperationActive) {
                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                        } else {
                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                        }
                    )
                    .clickable {
                        if (!isVisitasModuleActive) {
                            Toast.makeText(context, "Módulo de Visitas deshabilitado para tu ruta por supervisión", Toast.LENGTH_SHORT).show()
                            return@clickable
                        }
                        if (!isOperationActive) {
                            Toast.makeText(context, "Debe iniciar jornada primero", Toast.LENGTH_SHORT).show()
                            return@clickable
                        }
                        if (!viewModel.isGpsEnabled()) {
                            Toast.makeText(context, "El GPS está desactivado. Actívalo para acceder al Plan de Rutas.", Toast.LENGTH_LONG).show()
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            return@clickable
                        }
                        onNavigateToMap()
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
                        color = if (isVisitasModuleActive && isOperationActive) IosLabelPrimary else IosLabelSecondary,
                        letterSpacing = (-0.2).sp
                    )
                )

                if (!isVisitasModuleActive || !isOperationActive) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = IosLabelSecondary.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Botón Glass Translúcido: Pizarra Unilever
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
                            Toast.makeText(context, "Debe iniciar jornada primero para consultar la Pizarra", Toast.LENGTH_SHORT).show()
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

            Spacer(modifier = Modifier.height(12.dp))

            val isSaneamientoModuleActive = viewModel.isModuleActive("saneamiento")
            var isAltaExpanded by remember { mutableStateOf(false) }

            // Botón Desplegable Glass Translúcido: Alta Cliente
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSaneamientoModuleActive && isOperationActive) {
                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                        } else {
                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                        }
                    )
            ) {
                // Cabecera Principal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 58.dp)
                        .clickable {
                            if (!isSaneamientoModuleActive) {
                                Toast.makeText(context, "Módulo de Alta Cliente deshabilitado para tu ruta por supervisión", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (!isOperationActive) {
                                Toast.makeText(context, "Debe iniciar jornada primero para registrar Altas", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            isAltaExpanded = !isAltaExpanded
                        }
                        .padding(horizontal = 20.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Alta Cliente",
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSaneamientoModuleActive && isOperationActive) IosLabelPrimary else IosLabelSecondary,
                            letterSpacing = (-0.2).sp
                        )
                    )

                    Icon(
                        imageVector = if (!isSaneamientoModuleActive || !isOperationActive) Icons.Default.Lock else if (isAltaExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = IosLabelSecondary.copy(alpha = 0.85f),
                        modifier = Modifier.size(if (!isSaneamientoModuleActive || !isOperationActive) 18.dp else 22.dp)
                    )
                }

                // Sub-opciones Desplegables Glass
                androidx.compose.animation.AnimatedVisibility(
                    visible = isAltaExpanded && isSaneamientoModuleActive && isOperationActive,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        // Opción 1: Registrar Alta
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                .clickable {
                                    if (!viewModel.isGpsEnabled()) {
                                        Toast.makeText(context, "El GPS está desactivado. Actívalo para registrar Altas.", Toast.LENGTH_LONG).show()
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        return@clickable
                                    }
                                    onNavigateToAltaCliente()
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

                        // Opción 2: Edición Cliente
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                .clickable {
                                    if (!viewModel.isGpsEnabled()) {
                                        Toast.makeText(context, "El GPS está desactivado. Actívalo para editar Clientes.", Toast.LENGTH_LONG).show()
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        return@clickable
                                    }
                                    onNavigateToEdicionCliente()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Edición Cliente",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosLabelPrimary
                            )
                        }

                        // Opción 3: Histórico de Altas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSubtleCard(shape = RoundedCornerShape(13.dp))
                                .clickable { onNavigateToHistorialAltas() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Histórico de Altas",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosLabelPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isRechazosModuleActive = viewModel.isModuleActive("pedidos_rechazados")

            // Botón Glass Translúcido: Pedidos Rechazados
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .then(
                        if (isRechazosModuleActive) {
                            Modifier.glassCard(shape = RoundedCornerShape(18.dp))
                        } else {
                            Modifier.glassSubtleCard(shape = RoundedCornerShape(18.dp))
                        }
                    )
                    .clickable {
                        if (!isRechazosModuleActive) {
                            Toast.makeText(context, "Módulo de Pedidos Rechazados deshabilitado para tu ruta por supervisión", Toast.LENGTH_SHORT).show()
                            return@clickable
                        }
                        onNavigateToRechazos()
                    }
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
                        color = if (isRechazosModuleActive) IosLabelPrimary else IosLabelSecondary,
                        letterSpacing = (-0.2).sp
                    )
                )

                if (!isRechazosModuleActive) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = IosLabelSecondary.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                } else if (pendingRechazosCount > 0) {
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

            Spacer(modifier = Modifier.height(16.dp))

            // Horario Laboral en tarjeta Glass translúcida minimalista
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSubtleCard(shape = RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Horario Laboral",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    )
                )
                Text(
                    text = if (!workdayLimitTime.isNullOrBlank()) "Límite: $workdayLimitTime" else "Según Ruta Asignada",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosLabelPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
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
                    text = "¿Deseas salir del sistema? Si la jornada está en curso, se detendrá el rastreo de ubicación.",
                    style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                        onLogout()
                    }
                ) {
                    Text("Cerrar Sesión", color = IosSystemRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = IosSystemBlue)
                }
            },
            containerColor = IosColors.DialogGlassSurface,
            shape = RoundedCornerShape(18.dp)
        )
    }

    // Modal de Detención de Jornada Glass Sobrio
    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = {
                Text(
                    text = "Finalizar Jornada",
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                )
            },
            text = {
                Text(
                    text = "¿Deseas finalizar la jornada laboral? La telemetría en segundo plano se apagará.",
                    style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStopDialog = false
                        viewModel.setOperationState(false)
                        Toast.makeText(context, "Jornada finalizada", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Finalizar", color = IosSystemRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text("Continuar Ruta", color = IosSystemBlue)
                }
            },
            containerColor = IosColors.DialogGlassSurface,
            shape = RoundedCornerShape(18.dp)
        )
    }
}
}