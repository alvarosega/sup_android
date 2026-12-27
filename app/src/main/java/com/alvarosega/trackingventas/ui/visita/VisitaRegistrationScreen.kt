package com.alvarosega.trackingventas.ui.visita

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.remote.dto.ProductoInventarioDto
import com.alvarosega.trackingventas.data.remote.dto.UltimaVisitaItem
import com.alvarosega.trackingventas.sugerido.ui.SugeridoViewModel
import com.alvarosega.trackingventas.ui.camera.VisitaCameraPreview
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import java.util.Locale

private data class EventoTimelineData(
    val fecha: String,
    val tipo: String,
    val cantidad: Int
)

// Tokens Glass Sobrio
private val IosCardSurface get() = IosColors.CardSurface
private val IosBorderSeparator get() = IosColors.BorderSeparator
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemBlueLight get() = IosColors.SystemBlueLight
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemGreenLight get() = IosColors.SystemGreenLight
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemAmber get() = IosColors.SystemAmber
private val IosSystemPurple get() = IosColors.SystemPurple
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

@Composable
fun VisitaRegistrationScreen(
    viewModel: VisitaViewModel,
    sellerCode: String,
    isInventarioOnlyMode: Boolean = false,
    onNavigateBack: () -> Unit,
    onRegisteredSuccessfully: () -> Unit,
    onNavigateToSaneamiento: (Long?) -> Unit,
    onNavigateToInventario: (Long) -> Unit = {},
    sugeridoViewModel: SugeridoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val haptic = LocalHapticFeedback.current

    val proximityState by viewModel.proximityState.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()
    val capturedEvidences by viewModel.capturedEvidences.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()
    val activeModules by viewModel.activeModules.collectAsState()
    val isOperationActive by viewModel.isOperationActive.collectAsState()

    val productosHistorial by viewModel.productosHistorial.collectAsState()
    val stockMap by viewModel.stockMap.collectAsState()
    val isLoadingProductos by viewModel.isLoadingProductos.collectAsState()

    val sugeridoState by sugeridoViewModel.sugeridoState.collectAsState()
    val isLoadingSugerido by sugeridoViewModel.isLoadingSugerido.collectAsState()
    val ultimasVisitasState by viewModel.ultimasVisitasState.collectAsState()
    val isLoadingUltimasVisitas by viewModel.isLoadingUltimasVisitas.collectAsState()
    val ultimasVisitasError by viewModel.ultimasVisitasError.collectAsState()
    var selectedUltimaVisitaForDetail by remember { mutableStateOf<UltimaVisitaItem?>(null) }

    val isInventarioActive = activeModules["inventario_cliente"] ?: true
    val isSugeridoActive = activeModules["sugerido"] ?: true
    val isAvanceMensualActive = activeModules["avance_mensual"] ?: true

    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedActivityType by remember { mutableStateOf(VisitaActivityType.EXHIBICION_POP) }
    var selectedClient by remember { mutableStateOf<PlanRuteoEntity?>(null) }
    var comments by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var showCameraPreview by remember { mutableStateOf(false) }

    val activeMatchedClient = remember(proximityState) {
        when (val state = proximityState) {
            is ProximityUiState.SingleClientMatch -> state.client
            else -> null
        }
    }
    val effectiveClient = selectedClient ?: activeMatchedClient

    // Evaluación automática de proximidad si la pantalla inicia en estado Idle
    LaunchedEffect(Unit) {
        if (viewModel.proximityState.value is ProximityUiState.Idle) {
            viewModel.evaluateProximity("Lunes")
        }
    }

    var lastClientId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(effectiveClient?.clientId) {
        val newId = effectiveClient?.clientId
        if (newId != null) {
            if (newId != lastClientId) {
                lastClientId = newId
                selectedStatus = null
                selectedActivityType = VisitaActivityType.EXHIBICION_POP
                comments = ""
                isSaving = false
            }
            if (productosHistorial.isEmpty()) {
                viewModel.fetchHistorialProductos(newId)
            }
            if (!isInventarioOnlyMode && isSugeridoActive && sugeridoState?.clienteId != newId && !isLoadingSugerido) {
                sugeridoViewModel.fetchSugeridoCliente(
                    clienteId = newId,
                    onLoaded = { body ->
                        viewModel.applyClienteAvance(
                            clienteId = newId,
                            objetivoAlDia = body.objetivoAlDia,
                            ventaAcumulada = body.ventaAcumulada,
                            clienteNombre = body.cliente,
                            diaVisita = body.diaVisita
                        )
                    },
                    onError = {
                        if (isAvanceMensualActive) {
                            viewModel.fetchAvanceCliente(newId)
                        }
                    }
                )
            } else if (!isInventarioOnlyMode && !isSugeridoActive && isAvanceMensualActive) {
                viewModel.fetchAvanceCliente(newId)
            }
            if (!isInventarioOnlyMode && ultimasVisitasState?.clienteId?.toLong() != newId && !isLoadingUltimasVisitas) {
                viewModel.fetchUltimasVisitasCliente(newId)
            }
        }
    }

    val statusOptions = listOf("PREVENTA", "SIN_DINERO", "TIENDA_CERRADA", "AUSENTE")

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCameraPreview = true
        } else {
            Toast.makeText(appContext, "Permiso de cámara obligatorio", Toast.LENGTH_SHORT).show()
        }
    }

    fun dispatchCameraCapture() {
        if (!viewModel.isGpsEnabled()) {
            Toast.makeText(appContext, "El GPS debe estar encendido para tomar la fotografía de evidencia", Toast.LENGTH_LONG).show()
            context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            showCameraPreview = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(appContext, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
            isSaving = false
        }
    }

    BackHandler {
        if (!isSaving) {
            sugeridoViewModel.clear()
            viewModel.resetForm()
            onNavigateBack()
        }
    }

    if (showCameraPreview) {
        val targetFile = remember(showCameraPreview) { viewModel.createPrivatePhotoFile() }
        VisitaCameraPreview(
            targetFile = targetFile,
            onPhotoCaptured = {
                viewModel.processCapturedPhoto(
                    sellerCode = sellerCode.ifBlank { activeRoute },
                    activityType = selectedActivityType
                ) {
                    showCameraPreview = false
                }
            },
            onClose = { showCameraPreview = false }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Top Bar Glass con datos del cliente seleccionado y avance a la fecha
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (!isSaving) {
                                    sugeridoViewModel.clear()
                                    viewModel.resetForm()
                                    onNavigateBack()
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ruta",
                            style = TextStyle(fontSize = 15.sp, color = IosSystemBlue, fontWeight = FontWeight.Normal)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = effectiveClient?.clientName?.ifBlank { "Cliente #${effectiveClient.clientId}" }
                                ?: if (isInventarioOnlyMode) "Toma de Stock" else "Registrar Visita",
                            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            effectiveClient?.clientId?.let {
                                Text(
                                    text = "#$it",
                                    style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            val phoneNum = effectiveClient?.telefono?.ifBlank { null } ?: effectiveClient?.celular?.ifBlank { null }
                            if (!phoneNum.isNullOrBlank()) {
                                Text(
                                    text = "Tel: $phoneNum",
                                    style = TextStyle(fontSize = 11.sp, color = IosSystemBlue, fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            val tipo = effectiveClient?.tipoNegocio
                            if (!tipo.isNullOrBlank()) {
                                Text(
                                    text = tipo,
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemRed)
                                )
                            }
                        }
                    }
                }

                // Resumen de Objetivo y Acumulado a la fecha del cliente en el encabezado
                if (effectiveClient != null) {
                    val objetivoAlDia = sugeridoState?.takeIf { it.clienteId == effectiveClient.clientId }?.objetivoAlDia
                        ?: effectiveClient.objetivoAlDia
                    val ventaAcumulada = sugeridoState?.takeIf { it.clienteId == effectiveClient.clientId }?.ventaAcumulada
                        ?: effectiveClient.ventaAcumulada
                    val pctAvanceCliente = if (objetivoAlDia > 0.0) {
                        (ventaAcumulada / objetivoAlDia) * 100.0
                    } else {
                        0.0
                    }
                    val avanceColor = when {
                        objetivoAlDia <= 0.0 -> IosLabelSecondary
                        pctAvanceCliente >= 100.0 -> IosSystemGreen
                        pctAvanceCliente >= 50.0 -> IosColors.SystemOrange
                        else -> IosSystemRed
                    }
                    val clampedProgress = pctAvanceCliente.toFloat().coerceIn(0f, 100f) / 100f

                    HorizontalDivider(
                        color = IosColors.BorderSubtle.copy(alpha = 0.2f),
                        thickness = 0.6.dp
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Objetivo a la fecha",
                                        style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = "Bs. ${String.format(Locale.US, "%.2f", objetivoAlDia)}",
                                        style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary, fontWeight = FontWeight.Bold)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Acumulado a la fecha",
                                        style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary, fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = "Bs. ${String.format(Locale.US, "%.2f", ventaAcumulada)}",
                                        style = TextStyle(fontSize = 12.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            Text(
                                text = String.format(Locale.US, "%.1f%%", pctAvanceCliente),
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = avanceColor
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(avanceColor.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(clampedProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(avanceColor)
                            )
                        }
                    }
                }
            }

            // CONTENIDO UNIFICADO DE PASO ÚNICO SEGÚN EL MODO
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (!isInventarioOnlyMode) {
                    // MODO REGISTRO DE VISITA: 0. ÚLTIMAS VISITAS DEL CLIENTE (CRONOLÓGICO HORIZONTAL + MINIATURA)
                    UltimasVisitasCronologicoSection(
                        isLoading = isLoadingUltimasVisitas,
                        hasError = ultimasVisitasError,
                        visitas = ultimasVisitasState?.visitas ?: emptyList(),
                        onVisitaClick = { item -> selectedUltimaVisitaForDetail = item }
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // MODO REGISTRO DE VISITA: 1. PEDIDO SUGERIDO (ASÍNCRONO EN SEGUNDO PLANO — SOLO SI `sugerido` ACTIVO)
                    if (isSugeridoActive) {
                        if (isLoadingSugerido) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(16.dp), elevation = 3.dp)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = IosSystemBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cargando pedido sugerido...", fontSize = 12.sp, color = IosLabelSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    } else if (sugeridoState == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(14.dp), elevation = 2.dp)
                                .padding(12.dp)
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
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(IosSystemAmber)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pedido sugerido no disponible por falta de red (no requerido para registrar la visita)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = IosLabelSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    } else if (sugeridoState!!.sugeridos.isNotEmpty()) {
                        val sug = sugeridoState!!

                        // Título minimalista + leyendas resumidas (sin nombre, SKUs ni monto redundantes)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "PEDIDO SUGERIDO",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosLabelSecondary,
                                    letterSpacing = 0.5.sp
                                )
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    "Hábito" to IosSystemGreen,
                                    "Infaltables (PPA)" to IosColors.SystemOrange,
                                    "Ampliación" to IosSystemBlue
                                ).forEach { (label, color) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(color)
                                        )
                                        Text(
                                            text = label,
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IosLabelSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Lista directa minimalista en el orden exacto entregado por el backend (con detalle expandible)
                        var expandedProductIndex by remember(sug.clienteId, sug.sugeridos) {
                            mutableStateOf<Int?>(null)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            sug.sugeridos.forEachIndexed { index, prod ->
                                val isInfaltable = prod.estado.equals("Infaltable (PPA)", ignoreCase = true) ||
                                    prod.estado.contains("Infaltable", ignoreCase = true)
                                val canExpand = !isInfaltable
                                val isExpanded = canExpand && expandedProductIndex == index
                                val isAmpliacion = prod.estado == "Ampliación de Portafolio"
                                val (estadoColor, estadoBg) = when (prod.estado) {
                                    "Hábito de compra" -> IosSystemGreen to IosSystemGreenLight
                                    "Infaltable (PPA)" -> IosColors.SystemOrange to IosColors.SystemOrangeLight
                                    "Ampliación de Portafolio" -> IosSystemBlue to IosSystemBlueLight
                                    else -> IosLabelSecondary to IosFillQuaternary
                                }
                                val pctText = if (prod.pctAvance % 1.0 == 0.0) {
                                    "${prod.pctAvance.toInt()}%"
                                } else {
                                    String.format(Locale.US, "%.1f%%", prod.pctAvance)
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .clip(RoundedCornerShape(8.dp))
                                            .then(
                                                if (canExpand) {
                                                    Modifier.clickable {
                                                        expandedProductIndex = if (isExpanded) null else index
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Línea vertical indicadora del tipo de producto
                                        Box(
                                            modifier = Modifier
                                                .width(3.5.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(estadoColor)
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = prod.producto,
                                                    style = TextStyle(
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = IosLabelPrimary
                                                    ),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                Spacer(modifier = Modifier.width(6.dp))

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isAmpliacion && prod.cantSugerida == 0) {
                                                            "-"
                                                        } else {
                                                            "${prod.cantSugerida} un."
                                                        },
                                                        style = TextStyle(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = IosLabelSecondary
                                                        )
                                                    )

                                                    Text(
                                                        text = if (isAmpliacion) "Comprado" else pctText,
                                                        style = TextStyle(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = estadoColor
                                                        )
                                                    )

                                                    if (canExpand) {
                                                        Icon(
                                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                            contentDescription = if (isExpanded) "Contraer detalle" else "Ver detalle",
                                                            tint = IosLabelSecondary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Precios de referencia (Lista y Marcaje/PVP) siempre visibles junto al producto ("-" si no tiene)
                                            val precioListaText = prod.precioLista?.let {
                                                "Bs. ${String.format(Locale.US, "%.2f", it)}"
                                            } ?: "-"
                                            val precioMarcajeText = prod.precioMarcaje?.let {
                                                "Bs. ${String.format(Locale.US, "%.2f", it)}"
                                            } ?: "-"

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Lista:",
                                                        style = TextStyle(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = IosLabelSecondary
                                                        )
                                                    )
                                                    Text(
                                                        text = precioListaText,
                                                        style = TextStyle(
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (prod.precioLista != null) IosLabelPrimary else IosLabelSecondary
                                                        )
                                                    )
                                                }

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Marcaje:",
                                                        style = TextStyle(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = IosLabelSecondary
                                                        )
                                                    )
                                                    Text(
                                                        text = precioMarcajeText,
                                                        style = TextStyle(
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (prod.precioMarcaje != null) IosSystemBlue else IosLabelSecondary
                                                        )
                                                    )
                                                }
                                            }

                                            // Línea fina de progreso visual (ancho acotado a 0..100%)
                                            if (!isAmpliacion) {
                                                val clampedProgress = prod.pctAvance.toFloat().coerceIn(0f, 100f) / 100f
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(estadoBg.copy(alpha = 0.55f))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(clampedProgress)
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(estadoColor)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Nivel 2 expandible: Histórico de compras minimalista sin cuadros
                                    AnimatedVisibility(visible = isExpanded) {
                                        val historicoCompras = prod.historicoCompras

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 13.dp, top = 2.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "HISTÓRICO DE COMPRAS",
                                                style = TextStyle(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = IosLabelSecondary,
                                                    letterSpacing = 0.4.sp
                                                )
                                            )

                                            if (historicoCompras.isEmpty()) {
                                                Text(
                                                    text = "Sin compras previas",
                                                    style = TextStyle(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = IosLabelSecondary
                                                    )
                                                )
                                            } else {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    historicoCompras.forEach { compra ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (compra.esMesActual) IosSystemBlue else IosLabelSecondary.copy(alpha = 0.45f)
                                                                        )
                                                                )
                                                                Text(
                                                                    text = formatDiaMesCorto(compra.fecha),
                                                                    style = TextStyle(
                                                                        fontSize = 11.sp,
                                                                        fontWeight = if (compra.esMesActual) FontWeight.Bold else FontWeight.Medium,
                                                                        color = if (compra.esMesActual) IosSystemBlue else IosLabelPrimary
                                                                    )
                                                                )
                                                                if (compra.esMesActual) {
                                                                    Text(
                                                                        text = "Actual",
                                                                        style = TextStyle(
                                                                            fontSize = 9.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = IosSystemBlue
                                                                        )
                                                                    )
                                                                }
                                                            }

                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "${compra.cantidad} un.",
                                                                    style = TextStyle(
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = IosLabelSecondary
                                                                    )
                                                                )
                                                                Text(
                                                                    text = "Bs. ${String.format(Locale.US, "%.2f", compra.montoBs)}",
                                                                    style = TextStyle(
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = IosLabelPrimary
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

                                if (index < sug.sugeridos.lastIndex) {
                                    HorizontalDivider(
                                        color = IosColors.BorderSubtle.copy(alpha = 0.22f),
                                        thickness = 0.6.dp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                    }
                    }

                    // MODO REGISTRO DE VISITA: 2. Estado de Atención
                    Text(
                        text = "ESTADO DE ATENCIÓN",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Fila 1: PREVENTA ocupando todo el ancho (verde al seleccionar)
                        val preventaStatus = statusOptions.first()
                        val isPreventaSelected = selectedStatus == preventaStatus
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .glassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    elevation = if (isPreventaSelected) 6.dp else 2.dp,
                                    borderGradient = if (isPreventaSelected) IosColors.GreenGradient else IosColors.GlassBorderGradient
                                )
                                .background(if (isPreventaSelected) IosSystemGreen else Color.Transparent)
                                .clickable {
                                    if (!isSaving) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedStatus = preventaStatus
                                        if (selectedActivityType == VisitaActivityType.TIENDA_CERRADA) {
                                            selectedActivityType = VisitaActivityType.EXHIBICION_POP
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preventaStatus.replace("_", " "),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = if (isPreventaSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isPreventaSelected) Color.White else IosLabelPrimary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            )
                        }

                        // Fila 2: Resto de estados en una sola fila (rojo al seleccionar)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            statusOptions.drop(1).forEach { status ->
                                val isSelected = selectedStatus == status
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .glassCard(
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = if (isSelected) 6.dp else 2.dp,
                                            borderGradient = if (isSelected) IosColors.RedGradient else IosColors.GlassBorderGradient
                                        )
                                        .background(if (isSelected) IosSystemRed else Color.Transparent)
                                        .clickable {
                                            if (!isSaving) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedStatus = status
                                                selectedActivityType = if (status == "TIENDA_CERRADA") {
                                                    VisitaActivityType.TIENDA_CERRADA
                                                } else if (selectedActivityType == VisitaActivityType.TIENDA_CERRADA) {
                                                    VisitaActivityType.EXHIBICION_POP
                                                } else {
                                                    selectedActivityType
                                                }
                                            }
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = status.replace("_", " "),
                                        maxLines = 2,
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else IosLabelPrimary,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // MODO REGISTRO DE VISITA: 3. EVIDENCIA FOTOGRÁFICA (1:N con tipo de actividad)
                    Text(
                        text = "EVIDENCIA FOTOGRÁFICA (${capturedEvidences.size})",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(shape = RoundedCornerShape(22.dp), elevation = 6.dp)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Tipo de actividad para la siguiente foto:",
                            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(VisitaActivityType.entries.size) { typeIdx ->
                                val activity = VisitaActivityType.entries[typeIdx]
                                val isSelectedType = selectedActivityType == activity
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelectedType) IosSystemBlue else IosFillQuaternary)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (isSelectedType) IosSystemBlue else IosBorderSeparator,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (!isSaving) {
                                                selectedActivityType = activity
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = activity.label,
                                        style = TextStyle(
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelectedType) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelectedType) Color.White else IosLabelPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (capturedEvidences.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(capturedEvidences.size) { index ->
                                    val evidence = capturedEvidences[index]
                                    val photoFile = evidence.file
                                    val bitmap = remember(photoFile, photoFile.lastModified(), photoFile.length()) {
                                        if (photoFile.exists() && photoFile.length() > 0) {
                                            val opts = BitmapFactory.Options().apply {
                                                inSampleSize = 2
                                                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                                            }
                                            BitmapFactory.decodeFile(photoFile.absolutePath, opts)?.asImageBitmap()
                                        } else null
                                    }
                                    if (bitmap != null) {
                                        Box(
                                            modifier = Modifier
                                                .width(150.dp)
                                                .height(176.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(0.5.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                        ) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = "Foto ${index + 1} (${evidence.activityType.label})",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.Black.copy(alpha = 0.6f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "FOTO #${index + 1}",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.65f))
                                                    .clickable { viewModel.removeCapturedPhoto(photoFile) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Eliminar",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            // Etiqueta de tipo de actividad (tocable para cambiar entre los 4 tipos válidos)
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .background(Color.Black.copy(alpha = 0.72f))
                                                    .clickable {
                                                        val entries = VisitaActivityType.entries
                                                        val nextType = entries[(entries.indexOf(evidence.activityType) + 1) % entries.size]
                                                        viewModel.updateEvidenceActivityType(photoFile, nextType)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = evidence.activityType.label,
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { dispatchCameraCapture() },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = IosSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (capturedEvidences.isEmpty()) "Tomar Fotografía" else "Agregar Otra Fotografía",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosSystemBlue
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // MODO REGISTRO DE VISITA: 4. Observaciones
                    Text(
                        text = "OBSERVACIONES (OPCIONAL)",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .glassCard(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                            .padding(14.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (comments.isEmpty()) {
                            Text("Detalles adicionales...", fontSize = 14.sp, color = IosLabelSecondary)
                        }
                        BasicTextField(
                            value = comments,
                            onValueChange = { comments = it },
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 14.sp, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                } else {
                    // MODO TOMA DE STOCK EN PDV: EXCLUSIVAMENTE Censo de Inventario con Historial de Movimientos
                    if (isLoadingProductos) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = IosSystemBlue)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Cargando historial de productos del cliente...", fontSize = 14.sp, color = IosLabelSecondary)
                            }
                        }
                    } else if (productosHistorial.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No se encontraron productos en el historial de este cliente.",
                                    style = TextStyle(fontSize = 14.sp, color = IosLabelSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        effectiveClient?.clientId?.let { id -> viewModel.fetchHistorialProductos(id) }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue)
                                ) {
                                    Text("Cargar Catálogo / Reintentar", color = Color.White)
                                }
                            }
                        }
                    } else if (isInventarioActive) {
                        Text(
                            text = "CENSO DE STOCK EN PDV E HISTORIAL DE MOVIMIENTOS",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue, letterSpacing = 0.5.sp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Chips de Filtrado y Agrupamiento Jerárquico Multicapa (J1 -> J2 -> J3)
                        var selectedJ1 by remember { mutableStateOf("Todos") }
                        var selectedJ2 by remember { mutableStateOf("Todos") }
                        var selectedJ3 by remember { mutableStateOf("Todos") }

                        val j1List = remember(productosHistorial) {
                            val list = mutableListOf("Todos")
                            productosHistorial.mapNotNull { it.jerarquia1 ?: it.categoria }.distinct().forEach {
                                if (!list.contains(it) && it.isNotBlank()) list.add(it)
                            }
                            list
                        }

                        val j2List = remember(productosHistorial, selectedJ1) {
                            val base = if (selectedJ1 == "Todos") productosHistorial else productosHistorial.filter { (it.jerarquia1 ?: it.categoria) == selectedJ1 }
                            val list = mutableListOf("Todos")
                            base.mapNotNull { it.jerarquia2 }.distinct().forEach {
                                if (!list.contains(it) && it.isNotBlank()) list.add(it)
                            }
                            list
                        }

                        val j3List = remember(productosHistorial, selectedJ1, selectedJ2) {
                            var base = if (selectedJ1 == "Todos") productosHistorial else productosHistorial.filter { (it.jerarquia1 ?: it.categoria) == selectedJ1 }
                            if (selectedJ2 != "Todos") base = base.filter { it.jerarquia2 == selectedJ2 }
                            val list = mutableListOf("Todos")
                            base.mapNotNull { it.jerarquia3 }.distinct().forEach {
                                if (!list.contains(it) && it.isNotBlank()) list.add(it)
                            }
                            list
                        }

                        val filteredProductsList = remember(productosHistorial, selectedJ1, selectedJ2, selectedJ3) {
                            var list = productosHistorial
                            if (selectedJ1 != "Todos") list = list.filter { (it.jerarquia1 ?: it.categoria) == selectedJ1 }
                            if (selectedJ2 != "Todos") list = list.filter { it.jerarquia2 == selectedJ2 }
                            if (selectedJ3 != "Todos") list = list.filter { it.jerarquia3 == selectedJ3 }
                            list
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Fila 1: Jerarquía 1 / Categoría Principal
                            if (j1List.size > 2) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(j1List, key = { "j1_$it" }) { jer ->
                                        val isSel = selectedJ1 == jer
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) IosSystemBlue else IosFillQuaternary)
                                                .clickable {
                                                    selectedJ1 = jer
                                                    selectedJ2 = "Todos"
                                                    selectedJ3 = "Todos"
                                                }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = jer,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) Color.White else IosLabelSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // Fila 2: Jerarquía 2 / Subcategoría
                            if (j2List.size > 2) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(j2List, key = { "j2_$it" }) { jer ->
                                        val isSel = selectedJ2 == jer
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) IosSystemPurple else IosFillQuaternary)
                                                .clickable {
                                                    selectedJ2 = jer
                                                    selectedJ3 = "Todos"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = jer,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSel) Color.White else IosLabelSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // Fila 3: Jerarquía 3 / Marca
                            if (j3List.size > 2) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(j3List, key = { "j3_$it" }) { jer ->
                                        val isSel = selectedJ3 == jer
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) IosSystemGreen else IosFillQuaternary)
                                                .clickable { selectedJ3 = jer }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = jer,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSel) Color.White else IosLabelSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                filteredProductsList.forEachIndexed { idx, prod ->
                                    val prodKey = viewModel.getProdKey(prod, idx)
                                    val currentStockStr = stockMap[prodKey] ?: ""
                                    var showHistoryDetail by remember { mutableStateOf(false) }

                                    val timelineList = remember(prod) {
                                        val comprasList = (prod.historialCompras ?: emptyList()).map {
                                            EventoTimelineData(fecha = it.fecha ?: "-", tipo = "COMPRA", cantidad = it.cantidad ?: 0)
                                        }
                                        val stocksList = (prod.historicoStocks ?: emptyList()).map {
                                            EventoTimelineData(fecha = it.fecha, tipo = "STOCK", cantidad = it.stockFisico)
                                        }
                                        (comprasList + stocksList).sortedByDescending { it.fecha }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .glassCard(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { showHistoryDetail = !showHistoryDetail }
                                            ) {
                                                Text(
                                                    text = prod.producto ?: "Producto",
                                                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                                                )

                                                if (timelineList.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = if (showHistoryDetail) "Ocultar historial" else "Ver historial completo (${timelineList.size})",
                                                        style = TextStyle(fontSize = 12.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }

                                            // Stepper de Conteo de Stock Físico Independiente
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // Botón Menos
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(IosFillQuaternary)
                                                        .border(1.dp, IosBorderSeparator, CircleShape)
                                                        .clickable { viewModel.adjustStockFisico(prodKey, -1) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("-", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = IosLabelPrimary)
                                                }

                                                // Campo Numérico
                                                OutlinedTextField(
                                                    value = currentStockStr,
                                                    onValueChange = { input ->
                                                        viewModel.updateStockInput(prodKey, input)
                                                    },
                                                    singleLine = true,
                                                    placeholder = { Text("Cant", fontSize = 12.sp, color = IosLabelSecondary) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                                    modifier = Modifier.width(58.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = IosCardSurface,
                                                        unfocusedContainerColor = IosCardSurface,
                                                        focusedBorderColor = IosSystemGreen,
                                                        unfocusedBorderColor = if (currentStockStr.isBlank()) IosSystemRed else IosBorderSeparator
                                                    )
                                                )

                                                // Botón Más
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(IosSystemBlue)
                                                        .clickable { viewModel.adjustStockFisico(prodKey, 1) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("+", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
                                                }
                                            }
                                        }

                                        // Despliegue Cronológico Unificado de Compras y Censos de Stock Físico
                                        if (showHistoryDetail && timelineList.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(IosFillQuaternary)
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = "HISTORIAL CRONOLÓGICO DE MOVIMIENTOS",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = IosLabelSecondary,
                                                    letterSpacing = 0.5.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                timelineList.forEach { ev ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (ev.tipo == "COMPRA") {
                                                            Text("Compra: +${ev.cantidad} un.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                                                        } else {
                                                            Text("Stock en PDV: ${ev.cantidad} un.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen)
                                                        }
                                                        Text(ev.fecha, fontSize = 11.sp, color = IosLabelSecondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Botón de Confirmación Fijo Inferior
            val isFormValid = if (isInventarioOnlyMode) {
                isOperationActive && effectiveClient != null
            } else {
                isOperationActive && capturedEvidences.isNotEmpty() && selectedStatus != null && effectiveClient != null
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        if (!viewModel.isGpsEnabled()) {
                            Toast.makeText(appContext, "El GPS debe estar encendido para guardar", Toast.LENGTH_LONG).show()
                            context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            return@Button
                        }
                        if (!isFormValid || isSaving) return@Button
                        isSaving = true
                        val distance = (proximityState as? ProximityUiState.SingleClientMatch)?.distance?.toDouble()
                        viewModel.saveVisita(
                            selectedClient = effectiveClient,
                            isOpportunity = false,
                            opportunityClientName = null,
                            status = if (isInventarioOnlyMode) "ATENDIDO" else selectedStatus,
                            comments = comments,
                            distanceToClientMeters = distance,
                            onSuccess = {
                                val msg = if (isInventarioOnlyMode) "Toma de Stock guardada correctamente" else "Visita registrada correctamente"
                                Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                                onRegisteredSuccessfully()
                            }
                        )
                    },
                    enabled = isFormValid && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IosSystemGreen,
                        disabledContainerColor = IosSystemGreen.copy(alpha = 0.4f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        val btnText = if (effectiveClient == null) {
                            "Seleccione un cliente"
                        } else if (isInventarioOnlyMode) {
                            "Confirmar y Guardar Toma de Stock"
                        } else {
                            "Confirmar y Guardar Visita"
                        }
                        Text(
                            text = btnText,
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                }
            }
        }

        selectedUltimaVisitaForDetail?.let { visita ->
            UltimaVisitaDetailDialog(
                visita = visita,
                onDismiss = { selectedUltimaVisitaForDetail = null }
            )
        }
    }
}

@Composable
private fun UltimasVisitasCronologicoSection(
    isLoading: Boolean,
    hasError: Boolean,
    visitas: List<UltimaVisitaItem>,
    onVisitaClick: (UltimaVisitaItem) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ÚLTIMAS VISITAS",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosLabelSecondary,
                    letterSpacing = 0.5.sp
                )
            )
            if (visitas.isNotEmpty()) {
                Text(
                    text = "${visitas.size} recientes",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosLabelSecondary
                    )
                )
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(shape = RoundedCornerShape(16.dp), elevation = 3.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = IosSystemBlue,
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Consultando últimas visitas...",
                            fontSize = 12.sp,
                            color = IosLabelSecondary
                        )
                    }
                }
            }

            hasError -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(shape = RoundedCornerShape(14.dp), elevation = 2.dp)
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(IosSystemAmber)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Últimas visitas no disponibles sin conexión",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosLabelSecondary
                        )
                    }
                }
            }

            visitas.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(shape = RoundedCornerShape(14.dp), elevation = 2.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Sin visitas previas registradas para este cliente",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    )
                }
            }

            else -> {
                val latestPhotoVisit = remember(visitas) {
                    visitas.firstOrNull { !it.primaryPhotoUrl().isNullOrBlank() }
                }
                val latestPhotoUrl = latestPhotoVisit?.primaryPhotoUrl()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Miniatura fija de la última foto registrada (desde evidences[i].photo_url)
                    if (latestPhotoVisit != null && !latestPhotoUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(104.dp)
                                .glassCard(shape = RoundedCornerShape(14.dp), elevation = 4.dp)
                                .clickable { onVisitaClick(latestPhotoVisit) }
                        ) {
                            AsyncImage(
                                model = latestPhotoUrl,
                                contentDescription = "Última foto de visita",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Color.Black.copy(alpha = 0.58f),
                                        RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Últ. foto",
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Línea cronológica horizontal con cuadros de las últimas visitas (más reciente primero)
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        itemsIndexed(visitas) { index, item ->
                            val isFirst = index == 0
                            val isLast = index == visitas.lastIndex
                            val (statusColor, statusBg) = resolveUltimaVisitaColors(item)

                            Column(
                                modifier = Modifier.width(126.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                // Barra de timeline superior conectando los cuadros cronológicamente
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(1.5.dp)
                                            .background(
                                                if (isFirst) Color.Transparent
                                                else IosColors.BorderSeparator.copy(alpha = 0.65f)
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(if (isFirst) 9.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                            .then(
                                                if (isFirst) {
                                                    Modifier.border(1.5.dp, Color.White, CircleShape)
                                                } else Modifier
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.5.dp)
                                            .background(
                                                if (isLast) Color.Transparent
                                                else IosColors.BorderSeparator.copy(alpha = 0.65f)
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Cuadro horizontal de la visita
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = if (isLast) 0.dp else 8.dp)
                                        .height(86.dp)
                                        .glassCard(
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = if (isFirst) 4.dp else 2.dp
                                        )
                                        .clickable { onVisitaClick(item) }
                                        .padding(horizontal = 9.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Fecha y hora
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatDiaMesCorto(item.fecha),
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isFirst) IosSystemBlue else IosLabelPrimary
                                            ),
                                            maxLines = 1
                                        )
                                        if (item.hora.isNotBlank()) {
                                            Text(
                                                text = item.hora.take(5),
                                                style = TextStyle(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = IosLabelSecondary
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // Badge de estado principal
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(statusBg)
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = item.estado.ifBlank { "Sin estado" },
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Pie: Monto Bs. si hubo venta, o comentario/motivo + indicador de foto
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (item.monto > 0.0) {
                                            Text(
                                                text = "Bs. ${String.format(Locale.US, "%,.2f", item.monto)}",
                                                style = TextStyle(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = IosLabelPrimary
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            val note = item.comentario?.takeIf { it.isNotBlank() }
                                                ?: item.motivo?.takeIf { it.isNotBlank() }
                                                ?: "Sin venta"
                                            Text(
                                                text = note,
                                                style = TextStyle(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = IosLabelSecondary
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        if (!item.primaryPhotoUrl().isNullOrBlank()) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(IosSystemBlue)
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
}

private fun resolveUltimaVisitaColors(item: UltimaVisitaItem): Pair<Color, Color> {
    val estadoLower = item.estado.lowercase(Locale.ROOT)
    return when {
        item.monto > 0.0 || estadoLower.contains("preventa") || estadoLower.contains("venta") ->
            IosSystemGreen to IosSystemGreenLight
        estadoLower.contains("sin dinero") || estadoLower.contains("cerrad") || estadoLower.contains("ausente") || estadoLower.contains("rechaz") ->
            IosSystemRed to IosSystemRed.copy(alpha = 0.13f)
        else ->
            IosColors.SystemOrange to IosColors.SystemOrangeLight
    }
}

@Composable
private fun UltimaVisitaDetailDialog(
    visita: UltimaVisitaItem,
    onDismiss: () -> Unit
) {
    val (statusColor, statusBg) = resolveUltimaVisitaColors(visita)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(shape = RoundedCornerShape(20.dp), elevation = 10.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Detalle de Visita",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosLabelPrimary
                        )
                    )
                    Text(
                        text = visita.fechaHora.ifBlank { "${visita.fecha} ${visita.hora}".trim() },
                        style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosLabelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val validEvidences = remember(visita) { visita.validEvidences() }
            if (validEvidences.size == 1) {
                val singleEv = validEvidences.first()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AsyncImage(
                        model = singleEv.photoUrl,
                        contentDescription = singleEv.activityType ?: "Foto de visita",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 300.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.08f))
                    )
                    singleEv.activityType?.takeIf { it.isNotBlank() }?.let { act ->
                        Text(
                            text = act.replace('_', ' '),
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary)
                        )
                    }
                }
            } else if (validEvidences.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(validEvidences) { idx, ev ->
                        Column(
                            modifier = Modifier.width(220.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AsyncImage(
                                model = ev.photoUrl,
                                contentDescription = ev.activityType ?: "Evidencia ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.08f))
                            )
                            val meta = listOfNotNull(
                                ev.activityType?.takeIf { it.isNotBlank() }?.replace('_', ' '),
                                ev.auditStatus?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = visita.estado.ifBlank { "Sin estado" },
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    )
                }

                if (visita.monto > 0.0) {
                    Text(
                        text = "Bs. ${String.format(Locale.US, "%,.2f", visita.monto)}",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemGreen
                        )
                    )
                }
            }

            visita.motivo?.takeIf { it.isNotBlank() && !it.equals(visita.estado, ignoreCase = true) }?.let {
                Text(
                    text = "Motivo: $it",
                    style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary)
                )
            }

            visita.comentario?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = "Comentario: $it",
                    style = TextStyle(fontSize = 12.sp, color = IosLabelPrimary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val metaText = listOfNotNull(
                    visita.vendedor?.takeIf { it.isNotBlank() },
                    visita.ruta?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (metaText.isNotBlank()) {
                    Text(
                        text = metaText,
                        style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (visita.origen.isNotBlank()) {
                    Text(
                        text = visita.origen,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue
                        )
                    )
                }
            }
        }
    }
}

private val MESES_CORTOS_ES = listOf(
    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
)

private fun formatDiaMesCorto(fechaRaw: String): String {
    val clean = fechaRaw.trim().take(10)
    val parts = clean.split("-", "/")
    if (parts.size != 3) return fechaRaw
    val (day, month) = if (parts[0].length == 4) {
        // YYYY-MM-DD
        parts[2].toIntOrNull() to parts[1].toIntOrNull()
    } else {
        // DD/MM/YYYY o DD-MM-YYYY
        parts[0].toIntOrNull() to parts[1].toIntOrNull()
    }
    if (day == null || month == null || month !in 1..12) return fechaRaw
    return String.format(Locale.US, "%02d %s", day, MESES_CORTOS_ES[month - 1])
}
