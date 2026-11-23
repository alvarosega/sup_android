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
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.glassCard
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.alvarosega.trackingventas.ui.tracking.MainMapViewModel
import kotlinx.coroutines.delay

// Tokens Apple Human Interface Guidelines
private val IosBackgroundGrouped = Color(0xFFF2F2F7)
private val IosCardSurface = Color(0xFFFFFFFF)
private val IosBorderSeparator = Color(0xFFE5E5EA)
private val IosSystemBlue = Color(0xFF007AFF)
private val IosSystemGreen = Color(0xFF34C759)
private val IosSystemGreenLight = Color(0xFFE8F9ED)
private val IosSystemRed = Color(0xFFFF3B30)
private val IosSystemRedLight = Color(0xFFFFEBEA)
private val IosSystemPurple = Color(0xFF5856D6)
private val IosSystemAmber = Color(0xFFB25E00)
private val IosAmberBackground = Color(0xFFFFF5E5)
private val IosLabelPrimary = Color(0xFF000000)
private val IosLabelSecondary = Color(0xFF8E8E93)
private val IosFillQuaternary = Color(0xFFF2F2F7)

@Composable
fun MonsterWorkdaySwitch(
    isOperationActive: Boolean,
    onToggle: () -> Unit
) {
    val lidAngle by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isOperationActive) -110f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "lidAngle"
    )

    val monsterTopOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isOperationActive) (-16).dp else 45.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "monsterTopOffset"
    )

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "pupilsAnimation")

    val pupilOffsetX by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pupilOffsetX"
    )

    val pupilOffsetY by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pupilOffsetY"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(110.dp)
        ) {
            // MONSTER (Sale por detrás de la tapa)
            Box(
                modifier = Modifier
                    .offset(x = 76.dp, y = monsterTopOffset)
                    .size(68.dp, 60.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(Color(0xFF2ECC71)),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Ojo 1
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = pupilOffsetX.dp, y = pupilOffsetY.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                    }

                    // Ojo 2
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = pupilOffsetX.dp, y = pupilOffsetY.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                    }
                }
            }

            // TAPA DE LA CAJA (Gira -110 grados)
            Box(
                modifier = Modifier
                    .offset(x = 22.dp, y = 38.dp)
                    .size(85.dp, 8.dp)
                    .graphicsLayer {
                        rotationZ = lidAngle
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF34495E))
            )

            // CAJA PRINCIPAL DE LA MÁQUINA
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(68.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0xFF1A252F))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF2C3E50))
                    .border(1.dp, Color(0xFF34495E), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                // BOTÓN INTERACTIVO PUSH
                Box(
                    modifier = Modifier
                        .size(180.dp, 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2ECC71))
                        .border(
                            width = 1.dp,
                            color = Color(0xFF27AE60),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOperationActive) "JORNADA INICIADA" else "INICIAR JORNADA",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    onNavigateToMap: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToPizarra: () -> Unit = {},
    onNavigateToRechazos: () -> Unit = {},
    onNavigateToAltaCliente: () -> Unit = {},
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
            .background(IosColors.BackgroundMesh)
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

            // 1. Apple Top Navigation Header con Glass Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val userName by viewModel.userName.collectAsState()

                Box(
                    modifier = Modifier
                        .glassCard(shape = RoundedCornerShape(14.dp), elevation = 4.dp)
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
                            text = if (userName.isNotBlank()) "👤 $userName" else if (activeRoute.isNotBlank()) "👤 $activeRoute" else "👤 VENDEDOR",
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
                            .shadow(3.dp, CircleShape)
                            .clip(CircleShape)
                            .background(IosCardSurface.copy(alpha = 0.9f))
                            .border(1.dp, Color.White, CircleShape)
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
                            .shadow(3.dp, CircleShape)
                            .clip(CircleShape)
                            .background(IosCardSurface.copy(alpha = 0.9f))
                            .border(1.dp, Color.White, CircleShape)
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

            // 2. Dynamic Status Hero Card (Control de Jornada en Vidrio Esmerilado)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(shape = RoundedCornerShape(24.dp), elevation = 6.dp)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    IosColors.SystemGreen,
                                    CircleShape
                                )
                                .border(2.dp, Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOperationActive) "JORNADA EN CURSO" else "JORNADA DETENIDA",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosColors.SystemGreen,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Switch Animado del Monstruo Mecánico
                MonsterWorkdaySwitch(
                    isOperationActive = isOperationActive,
                    onToggle = {
                        if (isOperationActive) {
                            showStopDialog = true
                        } else {
                            requestStartPermissions()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 3. Módulo de Operación (Hero Plan de Ruta)
            Text(
                text = "OPERACIÓN COMERCIAL",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosLabelSecondary,
                    letterSpacing = 0.6.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            val isVisitasModuleActive = viewModel.isModuleActive("visitas") || viewModel.isModuleActive("ruteo")

            // Celda Navegable Estilo Apple Inset Grouped: Visitas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x08000000),
                        spotColor = Color(0x08000000)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isVisitasModuleActive && isOperationActive) IosCardSurface else IosFillQuaternary)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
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
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isVisitasModuleActive && isOperationActive) Color(0xFFE8F1FF) else IosFillQuaternary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isVisitasModuleActive) Icons.Default.Place else Icons.Default.Lock,
                            contentDescription = "Visitas",
                            tint = if (isVisitasModuleActive && isOperationActive) IosSystemBlue else IosLabelSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "Visitas",
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isVisitasModuleActive && isOperationActive) IosLabelPrimary else IosLabelSecondary
                            )
                        )
                        Text(
                            text = when {
                                !isVisitasModuleActive -> "Deshabilitado por supervisión"
                                !isOperationActive -> "Requiere jornada activa"
                                else -> "Visualizar mapa y registrar atención"
                            },
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = IosLabelSecondary
                            )
                        )
                    }
                }

                Icon(
                    imageVector = if (isVisitasModuleActive && isOperationActive) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.Lock,
                    contentDescription = null,
                    tint = IosLabelSecondary,
                    modifier = Modifier.size(if (isVisitasModuleActive && isOperationActive) 20.dp else 18.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Celda Navegable Estilo Apple Inset Grouped: Pizarra de Métricas (Módulo Laravel)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x08000000),
                        spotColor = Color(0x08000000)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isOperationActive) IosCardSurface else IosFillQuaternary)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
                    .clickable {
                        if (!isOperationActive) {
                            Toast.makeText(context, "Debe iniciar jornada primero para consultar la Pizarra", Toast.LENGTH_SHORT).show()
                            return@clickable
                        }
                        onNavigateToPizarra()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isOperationActive) Color(0xFFEBF3FF) else IosFillQuaternary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Pizarra de Métricas",
                            tint = if (isOperationActive) IosSystemBlue else IosLabelSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "Pizarra Modelo Unilever",
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOperationActive) IosLabelPrimary else IosLabelSecondary
                            )
                        )
                        val scoreTotal = pizarraState?.miRuta?.scoreTotal
                        Text(
                            text = if (!isOperationActive) "Requiere jornada activa" else if (scoreTotal != null) "Logrado: $scoreTotal pts ($scoreTotal / 80 pts)" else "Scoring diario, KPIs y ranking de rutas",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = if (scoreTotal != null && isOperationActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (scoreTotal != null && isOperationActive) IosSystemBlue else IosLabelSecondary
                            )
                        )
                    }
                }

                Icon(
                    imageVector = if (isOperationActive) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.Lock,
                    contentDescription = null,
                    tint = IosLabelSecondary,
                    modifier = Modifier.size(if (isOperationActive) 20.dp else 18.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isSaneamientoModuleActive = viewModel.isModuleActive("saneamiento")
            var isAltaExpanded by remember { mutableStateOf(false) }

            // Card Desplegable Estilo Apple Inset Grouped: Alta Cliente
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x08000000),
                        spotColor = Color(0x08000000)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSaneamientoModuleActive && isOperationActive) IosCardSurface else IosFillQuaternary)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
            ) {
                // Cabecera Principal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSaneamientoModuleActive && isOperationActive) Color(0xFFF3F0FF) else IosFillQuaternary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSaneamientoModuleActive) Icons.Default.Add else Icons.Default.Lock,
                                contentDescription = "Alta Cliente",
                                tint = if (isSaneamientoModuleActive && isOperationActive) IosSystemPurple else IosLabelSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Alta Cliente",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSaneamientoModuleActive && isOperationActive) IosLabelPrimary else IosLabelSecondary
                                )
                            )
                            Text(
                                text = when {
                                    !isSaneamientoModuleActive -> "Deshabilitado por supervisión"
                                    !isOperationActive -> "Requiere jornada activa"
                                    else -> "Registrar alta o consultar historial"
                                },
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = IosLabelSecondary
                                )
                            )
                        }
                    }

                    Icon(
                        imageVector = if (!isSaneamientoModuleActive || !isOperationActive) Icons.Default.Lock else if (isAltaExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = IosLabelSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Sub-opciones Desplegables Estilo Apple
                androidx.compose.animation.AnimatedVisibility(
                    visible = isAltaExpanded && isSaneamientoModuleActive && isOperationActive,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF9F9FB))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = IosBorderSeparator, thickness = 0.5.dp)

                        // Opción 1: Registrar Alta
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosCardSurface)
                                .border(0.6.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!viewModel.isGpsEnabled()) {
                                        Toast.makeText(context, "El GPS está desactivado. Actívalo para registrar Altas.", Toast.LENGTH_LONG).show()
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        return@clickable
                                    }
                                    onNavigateToAltaCliente()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF3F0FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = IosSystemPurple, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Registrar Alta", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                    Text("Nuevo punto comercial con GPS y foto", fontSize = 11.sp, color = IosLabelSecondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = IosSystemPurple, modifier = Modifier.size(18.dp))
                        }

                        // Opción 2: Histórico de Altas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosCardSurface)
                                .border(0.6.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                .clickable { onNavigateToHistorialAltas() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEBF9EF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemGreen, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Histórico de Altas", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                    Text("Consultar registros y estado de revisión", fontSize = 11.sp, color = IosLabelSecondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = IosSystemGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            var isEdicionExpanded by remember { mutableStateOf(false) }

            // Card Desplegable Estilo Apple Inset Grouped: Edición Cliente
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x08000000),
                        spotColor = Color(0x08000000)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSaneamientoModuleActive && isOperationActive) IosCardSurface else IosFillQuaternary)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
            ) {
                // Cabecera Principal Edición Cliente
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isSaneamientoModuleActive) {
                                Toast.makeText(context, "Módulo de Edición Cliente deshabilitado por supervisión", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (!isOperationActive) {
                                Toast.makeText(context, "Debe iniciar jornada primero para editar Clientes", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            isEdicionExpanded = !isEdicionExpanded
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSaneamientoModuleActive && isOperationActive) IosAmberBackground else IosFillQuaternary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSaneamientoModuleActive) Icons.Default.Place else Icons.Default.Lock,
                                contentDescription = "Edición Cliente",
                                tint = if (isSaneamientoModuleActive && isOperationActive) IosSystemAmber else IosLabelSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Edición Cliente",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSaneamientoModuleActive && isOperationActive) IosLabelPrimary else IosLabelSecondary
                                )
                            )
                            Text(
                                text = when {
                                    !isSaneamientoModuleActive -> "Deshabilitado por supervisión"
                                    !isOperationActive -> "Requiere jornada activa"
                                    else -> "Editar datos o geolocalización GPS"
                                },
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = IosLabelSecondary
                                )
                            )
                        }
                    }

                    Icon(
                        imageVector = if (!isSaneamientoModuleActive || !isOperationActive) Icons.Default.Lock else if (isEdicionExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = IosLabelSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Sub-opciones Desplegables Estilo Apple: Edición Cliente
                androidx.compose.animation.AnimatedVisibility(
                    visible = isEdicionExpanded && isSaneamientoModuleActive && isOperationActive,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF9F9FB))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = IosBorderSeparator, thickness = 0.5.dp)

                        // Opción 1: Editar Cliente en Mapa
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosCardSurface)
                                .border(0.6.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                .clickable {
                                    onNavigateToMap()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(IosAmberBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemAmber, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Editar Cliente en Mapa", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                    Text("Seleccionar cliente de la ruta para editar", fontSize = 11.sp, color = IosLabelSecondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = IosSystemAmber, modifier = Modifier.size(18.dp))
                        }

                        // Opción 2: Histórico de Ediciones
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosCardSurface)
                                .border(0.6.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                .clickable { onNavigateToHistorialAltas() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEBF9EF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemGreen, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Histórico de Ediciones", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                    Text("Consultar sugerencias de edición enviadas", fontSize = 11.sp, color = IosLabelSecondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = IosSystemGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isRechazosModuleActive = viewModel.isModuleActive("pedidos_rechazados")

            // Celda Navegable Estilo Apple Inset Grouped: Pedidos Rechazados
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x08000000),
                        spotColor = Color(0x08000000)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isRechazosModuleActive) IosCardSurface else IosFillQuaternary)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
                    .clickable {
                        if (!isRechazosModuleActive) {
                            Toast.makeText(context, "Módulo de Pedidos Rechazados deshabilitado para tu ruta por supervisión", Toast.LENGTH_SHORT).show()
                            return@clickable
                        }
                        onNavigateToRechazos()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isRechazosModuleActive) Color(0xFFFFEBEA) else IosFillQuaternary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRechazosModuleActive) Icons.Default.Close else Icons.Default.Lock,
                            contentDescription = "Pedidos Rechazados",
                            tint = if (isRechazosModuleActive) IosSystemRed else IosLabelSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Pedidos Rechazados",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isRechazosModuleActive) IosLabelPrimary else IosLabelSecondary
                                )
                            )
                        }
                        Text(
                            text = if (isRechazosModuleActive) "Gestión y justificación de rechazos de preventas" else "Deshabilitado por supervisión",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = IosLabelSecondary
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isRechazosModuleActive && pendingRechazosCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(IosSystemRed)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pendingRechazosCount",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Icon(
                        imageVector = if (isRechazosModuleActive) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.Lock,
                        contentDescription = null,
                        tint = IosLabelSecondary,
                        modifier = Modifier.size(if (isRechazosModuleActive) 20.dp else 18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 4. Inset Grouped: Diagnóstico y Parámetros del Sistema
            Text(
                text = "ESTADO DEL SERVICIO",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosLabelSecondary,
                    letterSpacing = 0.6.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(IosCardSurface)
                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(16.dp))
            ) {
                // Fila 1: Precisión GPS


                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp)
                        .height(0.5.dp)
                        .background(IosBorderSeparator)
                )

                // Fila 2: Ventana de Trabajo Legal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = IosLabelSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Horario Laboral",
                            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = IosLabelPrimary)
                        )
                    }
                    Text(
                        text = if (!workdayLimitTime.isNullOrBlank()) "Límite: $workdayLimitTime" else "Según Ruta Asignada",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary)
                    )
                }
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
            containerColor = IosCardSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }

    // Modal de Detención de Jornada Estilo iOS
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
            containerColor = IosCardSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

@Composable
fun MonsterWorkdaySwitch(
    isOperationActive: Boolean,
    onToggle: () -> Unit
) {
    val lidAngle by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isOperationActive) -110f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "lidAngle"
    )

    val monsterTopOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isOperationActive) (-16).dp else 45.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "monsterTopOffset"
    )

    val pupilOffsetX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isOperationActive) 2f else -2f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pupilOffsetX"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(110.dp)
        ) {
            // MONSTER (Sale por detrás de la tapa)
            Box(
                modifier = Modifier
                    .offset(x = 76.dp, y = monsterTopOffset)
                    .size(68.dp, 60.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(Color(0xFF2ECC71)),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Ojo 1
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = pupilOffsetX.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                    }

                    // Ojo 2
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = pupilOffsetX.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                    }
                }
            }

            // TAPA DE LA CAJA (Gira -110 grados)
            Box(
                modifier = Modifier
                    .offset(x = 22.dp, y = 38.dp)
                    .size(85.dp, 8.dp)
                    .graphicsLayer {
                        rotationZ = lidAngle
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF34495E))
            )

            // CAJA PRINCIPAL DE LA MÁQUINA
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(68.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0xFF1A252F))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF2C3E50))
                    .border(1.dp, Color(0xFF34495E), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                // BOTÓN INTERACTIVO PUSH
                Box(
                    modifier = Modifier
                        .size(180.dp, 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2ECC71))
                        .border(
                            width = 1.dp,
                            color = Color(0xFF27AE60),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOperationActive) "JORNADA INICIADA" else "INICIAR JORNADA",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
            }
        }
    }
}
}