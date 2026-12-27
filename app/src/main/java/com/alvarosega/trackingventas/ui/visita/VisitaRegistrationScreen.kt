package com.alvarosega.trackingventas.ui.visita

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.remote.dto.UltimaVisitaItem
import com.alvarosega.trackingventas.sugerido.ui.SugeridoViewModel
import com.alvarosega.trackingventas.ui.camera.VisitaCameraPreview
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.glassTintedButton
import com.alvarosega.trackingventas.ui.theme.tabular
import java.util.Locale

private data class EventoTimelineData(
    val fecha: String,
    val tipo: String,
    val cantidad: Int
)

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

    // Bloques secundarios colapsados por defecto para mantener el formulario despejado y accesible
    var expandAvanceSugerido by remember { mutableStateOf(false) }
    var expandUltimasVisitas by remember { mutableStateOf(false) }

    val activeMatchedClient = remember(proximityState) {
        when (val state = proximityState) {
            is ProximityUiState.SingleClientMatch -> state.client
            else -> null
        }
    }
    val effectiveClient = selectedClient ?: activeMatchedClient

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
                expandAvanceSugerido = false
                expandUltimasVisitas = false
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
            Toast.makeText(
                appContext,
                "El GPS debe estar encendido para tomar la fotografía de evidencia",
                Toast.LENGTH_LONG
            ).show()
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

    // Cálculo de avance del cliente (para el resumen del acordeón)
    val objetivoAlDia = effectiveClient?.let { client ->
        sugeridoState?.takeIf { it.clienteId == client.clientId }?.objetivoAlDia ?: client.objetivoAlDia
    } ?: 0.0
    val ventaAcumulada = effectiveClient?.let { client ->
        sugeridoState?.takeIf { it.clienteId == client.clientId }?.ventaAcumulada ?: client.ventaAcumulada
    } ?: 0.0
    val pctAvanceCliente = if (objetivoAlDia > 0.0) (ventaAcumulada / objetivoAlDia) * 100.0 else 0.0
    val avanceColor = when {
        objetivoAlDia <= 0.0 -> IosLabelSecondary
        pctAvanceCliente >= 100.0 -> IosSystemGreen
        pctAvanceCliente >= 50.0 -> IosColors.SystemOrange
        else -> IosSystemRed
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

            // Barra superior minimalista Liquid Glass
            val topBarTitle = effectiveClient?.clientName?.ifBlank { "Cliente #${effectiveClient.clientId}" }
                ?: if (isInventarioOnlyMode) "Toma de Stock" else "Registrar Visita"
            val topBarSubtitle = effectiveClient?.let { client ->
                buildList {
                    add("#${client.clientId}")
                    client.tipoNegocio?.takeIf { it.isNotBlank() }?.let { add(it) }
                    val phone = client.telefono?.ifBlank { null } ?: client.celular?.ifBlank { null }
                    if (!phone.isNullOrBlank()) add(phone)
                }.joinToString(" · ")
            }

            NexoTopBar(
                title = topBarTitle,
                subtitle = topBarSubtitle,
                onNavigateBack = {
                    if (!isSaving) {
                        sugeridoViewModel.clear()
                        viewModel.resetForm()
                        onNavigateBack()
                    }
                }
            )

            // CONTENIDO PRINCIPAL DESPEJADO Y ACCESIBLE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isInventarioOnlyMode) {

                    // 1. ESTADO DE ATENCIÓN (SIEMPRE PRIMERO Y AL ALCANCE INMEDIATO)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ESTADO DE ATENCIÓN",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosLabelSecondary,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            if (selectedStatus != null) {
                                NexoStatusPill(
                                    text = selectedStatus!!.replace("_", " "),
                                    accentColor = if (selectedStatus == "PREVENTA") IosSystemGreen else IosSystemRed
                                )
                            }
                        }

                        // PREVENTA (ancho completo, verde cristalino al seleccionar)
                        val preventaStatus = statusOptions.first()
                        val isPreventaSelected = selectedStatus == preventaStatus
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .then(
                                    if (isPreventaSelected) {
                                        Modifier.glassTintedButton(
                                            accentStart = Color(0xFF1EC767),
                                            accentEnd = Color(0xFF0C8F44),
                                            shape = RoundedCornerShape(50)
                                        )
                                    } else {
                                        Modifier.glassPillButton(shape = RoundedCornerShape(50))
                                    }
                                )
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
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isPreventaSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isPreventaSelected) Color.White else IosLabelPrimary
                                )
                            )
                        }

                        // Resto de estados (3 píldoras compactas, rojo cristalino al seleccionar)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            statusOptions.drop(1).forEach { status ->
                                val isSelected = selectedStatus == status
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .then(
                                            if (isSelected) {
                                                Modifier.glassTintedButton(
                                                    accentStart = Color(0xFFFF4B42),
                                                    accentEnd = Color(0xFFD12017),
                                                    shape = RoundedCornerShape(50)
                                                )
                                            } else {
                                                Modifier.glassPillButton(shape = RoundedCornerShape(50))
                                            }
                                        )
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
                                        .padding(horizontal = 6.dp),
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
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 2. EVIDENCIA FOTOGRÁFICA (1:N con selector de actividad)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "EVIDENCIA FOTOGRÁFICA",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosLabelSecondary,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            NexoStatusPill(
                                text = if (capturedEvidences.isEmpty()) "Requerida" else "${capturedEvidences.size} foto(s)",
                                accentColor = if (capturedEvidences.isNotEmpty()) IosSystemGreen else IosColors.LabelTertiary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(22.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(VisitaActivityType.entries.size) { typeIdx ->
                                    val activity = VisitaActivityType.entries[typeIdx]
                                    val isSelectedType = selectedActivityType == activity
                                    Box(
                                        modifier = Modifier
                                            .height(32.dp)
                                            .then(
                                                if (isSelectedType) {
                                                    Modifier.glassPillButton(
                                                        tintColor = IosSystemBlue,
                                                        shape = RoundedCornerShape(50)
                                                    )
                                                } else {
                                                    Modifier.glassPillButton(shape = RoundedCornerShape(50))
                                                }
                                            )
                                            .clickable {
                                                if (!isSaving) {
                                                    selectedActivityType = activity
                                                }
                                            }
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activity.label,
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelectedType) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelectedType) IosSystemBlue else IosLabelSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            if (capturedEvidences.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                                    .width(136.dp)
                                                    .height(158.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .border(
                                                        IosDimensions.GlassHairlineBorder,
                                                        IosColors.GlassStrongBorderGradient,
                                                        RoundedCornerShape(14.dp)
                                                    )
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
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Color.Black.copy(alpha = 0.58f))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "#${index + 1}",
                                                        style = TextStyle(
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ).tabular()
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.62f))
                                                        .clickable { viewModel.removeCapturedPhoto(photoFile) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Eliminar",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }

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
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            NexoGlassButton(
                                text = if (capturedEvidences.isEmpty()) "Tomar Fotografía" else "Agregar Otra Foto",
                                leadingIcon = Icons.Default.Add,
                                tintColor = IosSystemBlue,
                                height = 44.dp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { dispatchCameraCapture() }
                            )
                        }
                    }

                    // 3. OBSERVACIONES (OPCIONAL)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "OBSERVACIONES (OPCIONAL)",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosLabelSecondary,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .glassCard(shape = RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            if (comments.isEmpty()) {
                                Text(
                                    text = "Nota breve opcional...",
                                    fontSize = 13.5.sp,
                                    color = IosColors.LabelTertiary
                                )
                            }
                            BasicTextField(
                                value = comments,
                                onValueChange = { comments = it },
                                cursorBrush = SolidColor(IosSystemBlue),
                                textStyle = TextStyle(fontSize = 14.sp, color = IosLabelPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // --- INFORMACIÓN DE REFERENCIA (ACORDEONES COLAPSADOS POR DEFECTO) ---
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "REFERENCIA DEL CLIENTE",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosColors.LabelTertiary,
                                letterSpacing = 0.6.sp
                            )
                        )

                        // Acordeón A: Avance y Pedido Sugerido
                        if (effectiveClient != null && (isSugeridoActive || isAvanceMensualActive)) {
                            val sugeridosCount = sugeridoState?.sugeridos?.size ?: 0
                            NexoExpandableGlassSection(
                                title = if (isSugeridoActive) "Avance y sugerido" else "Avance del cliente",
                                expanded = expandAvanceSugerido,
                                onToggle = { expandAvanceSugerido = !expandAvanceSugerido },
                                trailingContent = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (objetivoAlDia > 0.0) {
                                            NexoStatusPill(
                                                text = String.format(Locale.US, "%.0f%%", pctAvanceCliente),
                                                accentColor = avanceColor
                                            )
                                        }
                                        if (isSugeridoActive) {
                                            if (isLoadingSugerido) {
                                                CircularProgressIndicator(
                                                    color = IosSystemBlue,
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 1.8.dp
                                                )
                                            } else if (sugeridosCount > 0) {
                                                NexoStatusPill(
                                                    text = "$sugeridosCount SKUs",
                                                    accentColor = IosSystemBlue
                                                )
                                            }
                                        }
                                    }
                                }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Tarjeta compacta de Objetivo vs Acumulado
                                    val clampedProgress = pctAvanceCliente.toFloat().coerceIn(0f, 100f) / 100f
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                Column {
                                                    Text(
                                                        text = "Objetivo",
                                                        style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                    )
                                                    Text(
                                                        text = "Bs. ${String.format(Locale.US, "%.2f", objetivoAlDia)}",
                                                        style = TextStyle(
                                                            fontSize = 12.5.sp,
                                                            color = IosLabelPrimary,
                                                            fontWeight = FontWeight.Bold
                                                        ).tabular()
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "Acumulado",
                                                        style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
                                                    )
                                                    Text(
                                                        text = "Bs. ${String.format(Locale.US, "%.2f", ventaAcumulada)}",
                                                        style = TextStyle(
                                                            fontSize = 12.5.sp,
                                                            color = IosSystemBlue,
                                                            fontWeight = FontWeight.Bold
                                                        ).tabular()
                                                    )
                                                }
                                            }
                                            Text(
                                                text = String.format(Locale.US, "%.1f%%", pctAvanceCliente),
                                                style = TextStyle(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = avanceColor
                                                ).tabular()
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

                                    // Contenido de Pedido Sugerido
                                    if (isSugeridoActive) {
                                        when {
                                            isLoadingSugerido -> {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CircularProgressIndicator(
                                                        color = IosSystemBlue,
                                                        modifier = Modifier.size(15.dp),
                                                        strokeWidth = 1.8.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "Cargando pedido sugerido...",
                                                        fontSize = 12.sp,
                                                        color = IosLabelSecondary
                                                    )
                                                }
                                            }
                                            sugeridoState == null -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(IosSystemAmber)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "Pedido sugerido no disponible sin red (opcional para registrar visita)",
                                                        fontSize = 11.5.sp,
                                                        color = IosLabelSecondary
                                                    )
                                                }
                                            }
                                            sugeridoState!!.sugeridos.isEmpty() -> {
                                                Text(
                                                    text = "Sin productos sugeridos para este cliente.",
                                                    fontSize = 12.sp,
                                                    color = IosLabelSecondary
                                                )
                                            }
                                            else -> {
                                                val sug = sugeridoState!!
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    listOf(
                                                        "Hábito" to IosSystemGreen,
                                                        "Infaltables" to IosColors.SystemOrange,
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

                                                var expandedProductIndex by remember(sug.clienteId, sug.sugeridos) {
                                                    mutableStateOf<Int?>(null)
                                                }

                                                Column(modifier = Modifier.fillMaxWidth()) {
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
                                                                        } else Modifier
                                                                    )
                                                                    .padding(vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .width(3.dp)
                                                                        .fillMaxHeight()
                                                                        .clip(RoundedCornerShape(2.dp))
                                                                        .background(estadoColor)
                                                                )

                                                                Spacer(modifier = Modifier.width(10.dp))

                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = prod.producto,
                                                                            style = TextStyle(
                                                                                fontSize = 12.5.sp,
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
                                                                                ).tabular()
                                                                            )
                                                                            Text(
                                                                                text = if (isAmpliacion) "Comprado" else pctText,
                                                                                style = TextStyle(
                                                                                    fontSize = 11.sp,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    color = estadoColor
                                                                                ).tabular()
                                                                            )
                                                                            if (canExpand) {
                                                                                Icon(
                                                                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                                    contentDescription = if (isExpanded) "Contraer" else "Ver detalle",
                                                                                    tint = IosLabelSecondary,
                                                                                    modifier = Modifier.size(15.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                    }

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
                                                                        Text(
                                                                            text = "Lista: $precioListaText",
                                                                            style = TextStyle(
                                                                                fontSize = 10.sp,
                                                                                fontWeight = FontWeight.Medium,
                                                                                color = IosLabelSecondary
                                                                            ).tabular()
                                                                        )
                                                                        Text(
                                                                            text = "Marcaje: $precioMarcajeText",
                                                                            style = TextStyle(
                                                                                fontSize = 10.sp,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                color = if (prod.precioMarcaje != null) IosSystemBlue else IosLabelSecondary
                                                                            ).tabular()
                                                                        )
                                                                    }

                                                                    if (!isAmpliacion) {
                                                                        val clampedProd = prod.pctAvance.toFloat().coerceIn(0f, 100f) / 100f
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .fillMaxWidth()
                                                                                .height(3.dp)
                                                                                .clip(RoundedCornerShape(2.dp))
                                                                                .background(estadoBg.copy(alpha = 0.55f))
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth(clampedProd)
                                                                                    .fillMaxHeight()
                                                                                    .clip(RoundedCornerShape(2.dp))
                                                                                    .background(estadoColor)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            AnimatedVisibility(visible = isExpanded) {
                                                                val historicoCompras = prod.historicoCompras
                                                                Column(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(start = 13.dp, top = 2.dp, bottom = 10.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "HISTÓRICO DE COMPRAS",
                                                                        style = TextStyle(
                                                                            fontSize = 9.5.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = IosLabelSecondary,
                                                                            letterSpacing = 0.4.sp
                                                                        )
                                                                    )
                                                                    if (historicoCompras.isEmpty()) {
                                                                        Text(
                                                                            text = "Sin compras previas",
                                                                            fontSize = 11.sp,
                                                                            color = IosLabelSecondary
                                                                        )
                                                                    } else {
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
                                                                                                if (compra.esMesActual) IosSystemBlue
                                                                                                else IosLabelSecondary.copy(alpha = 0.45f)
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
                                                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                                    Text(
                                                                                        text = "${compra.cantidad} un.",
                                                                                        style = TextStyle(
                                                                                            fontSize = 11.sp,
                                                                                            fontWeight = FontWeight.SemiBold,
                                                                                            color = IosLabelSecondary
                                                                                        ).tabular()
                                                                                    )
                                                                                    Text(
                                                                                        text = "Bs. ${String.format(Locale.US, "%.2f", compra.montoBs)}",
                                                                                        style = TextStyle(
                                                                                            fontSize = 11.sp,
                                                                                            fontWeight = FontWeight.Bold,
                                                                                            color = IosLabelPrimary
                                                                                        ).tabular()
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        if (index < sug.sugeridos.lastIndex) {
                                                            HorizontalDivider(
                                                                color = IosColors.BorderSubtle,
                                                                thickness = IosDimensions.GlassHairlineBorder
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

                        // Acordeón B: Últimas Visitas
                        val ultimasList = ultimasVisitasState?.visitas ?: emptyList()
                        NexoExpandableGlassSection(
                            title = "Últimas visitas",
                            expanded = expandUltimasVisitas,
                            onToggle = { expandUltimasVisitas = !expandUltimasVisitas },
                            trailingContent = {
                                when {
                                    isLoadingUltimasVisitas -> {
                                        CircularProgressIndicator(
                                            color = IosSystemBlue,
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.8.dp
                                        )
                                    }
                                    ultimasList.isNotEmpty() -> {
                                        val latest = ultimasList.first()
                                        val (c, _) = resolveUltimaVisitaColors(latest)
                                        NexoStatusPill(
                                            text = "${ultimasList.size} · ${formatDiaMesCorto(latest.fecha)}",
                                            accentColor = c
                                        )
                                    }
                                    ultimasVisitasError -> {
                                        NexoStatusPill(text = "Sin red", accentColor = IosSystemAmber)
                                    }
                                    else -> {
                                        NexoStatusPill(text = "0", accentColor = IosColors.LabelTertiary)
                                    }
                                }
                            }
                        ) {
                            UltimasVisitasCronologicoSection(
                                isLoading = isLoadingUltimasVisitas,
                                hasError = ultimasVisitasError,
                                visitas = ultimasList,
                                onVisitaClick = { item -> selectedUltimaVisitaForDetail = item }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    // MODO TOMA DE STOCK EN PDV: Censo de Inventario con Historial de Movimientos
                    if (isLoadingProductos) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = IosSystemBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "Cargando historial de productos...",
                                    fontSize = 13.5.sp,
                                    color = IosLabelSecondary
                                )
                            }
                        }
                    } else if (productosHistorial.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(22.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No se encontraron productos en el historial de este cliente.",
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    color = IosLabelSecondary,
                                    textAlign = TextAlign.Center
                                )
                            )
                            NexoGlassButton(
                                text = "Reintentar",
                                tintColor = IosSystemBlue,
                                onClick = {
                                    effectiveClient?.clientId?.let { id -> viewModel.fetchHistorialProductos(id) }
                                }
                            )
                        }
                    } else if (isInventarioActive) {
                        Text(
                            text = "STOCK EN PDV E HISTORIAL",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosSystemBlue,
                                letterSpacing = 0.6.sp
                            )
                        )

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

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (j1List.size > 2) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(j1List, key = { "j1_$it" }) { jer ->
                                        HierarchyFilterPill(
                                            label = jer,
                                            selected = selectedJ1 == jer,
                                            accent = IosSystemBlue,
                                            onClick = {
                                                selectedJ1 = jer
                                                selectedJ2 = "Todos"
                                                selectedJ3 = "Todos"
                                            }
                                        )
                                    }
                                }
                            }

                            if (j2List.size > 2) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(j2List, key = { "j2_$it" }) { jer ->
                                        HierarchyFilterPill(
                                            label = jer,
                                            selected = selectedJ2 == jer,
                                            accent = IosSystemPurple,
                                            onClick = {
                                                selectedJ2 = jer
                                                selectedJ3 = "Todos"
                                            }
                                        )
                                    }
                                }
                            }

                            if (j3List.size > 2) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(j3List, key = { "j3_$it" }) { jer ->
                                        HierarchyFilterPill(
                                            label = jer,
                                            selected = selectedJ3 == jer,
                                            accent = IosSystemGreen,
                                            onClick = { selectedJ3 = jer }
                                        )
                                    }
                                }
                            }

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
                                        .glassCard(shape = RoundedCornerShape(20.dp))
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
                                                .padding(end = 10.dp)
                                                .clickable { showHistoryDetail = !showHistoryDetail }
                                        ) {
                                            Text(
                                                text = prod.producto ?: "Producto",
                                                style = TextStyle(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = IosLabelPrimary
                                                )
                                            )
                                            if (timelineList.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = if (showHistoryDetail) "Ocultar historial" else "Historial (${timelineList.size})",
                                                    style = TextStyle(
                                                        fontSize = 11.5.sp,
                                                        color = IosSystemBlue,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .glassPillButton(shape = CircleShape)
                                                    .clickable { viewModel.adjustStockFisico(prodKey, -1) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("−", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = IosLabelPrimary)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .width(54.dp)
                                                    .height(36.dp)
                                                    .glassSubtleCard(
                                                        shape = RoundedCornerShape(12.dp),
                                                        borderColor = if (currentStockStr.isNotBlank()) {
                                                            IosSystemGreen.copy(alpha = 0.65f)
                                                        } else {
                                                            IosSystemRed.copy(alpha = 0.45f)
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (currentStockStr.isEmpty()) {
                                                    Text(
                                                        text = "0",
                                                        style = TextStyle(
                                                            fontSize = 13.5.sp,
                                                            color = IosColors.LabelTertiary,
                                                            textAlign = TextAlign.Center
                                                        ).tabular()
                                                    )
                                                }
                                                BasicTextField(
                                                    value = currentStockStr,
                                                    onValueChange = { input -> viewModel.updateStockInput(prodKey, input) },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    cursorBrush = SolidColor(IosSystemGreen),
                                                    textStyle = TextStyle(
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = IosSystemGreen,
                                                        textAlign = TextAlign.Center
                                                    ).tabular(),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 4.dp)
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .glassPillButton(tintColor = IosSystemBlue, shape = CircleShape)
                                                    .clickable { viewModel.adjustStockFisico(prodKey, 1) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("+", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = IosSystemBlue)
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = showHistoryDetail && timelineList.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .glassSubtleCard(shape = RoundedCornerShape(12.dp))
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "HISTORIAL DE MOVIMIENTOS",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IosLabelSecondary,
                                                letterSpacing = 0.5.sp
                                            )
                                            timelineList.forEach { ev ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (ev.tipo == "COMPRA") {
                                                        Text(
                                                            text = "Compra: +${ev.cantidad} un.",
                                                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue).tabular()
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "Stock PDV: ${ev.cantidad} un.",
                                                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen).tabular()
                                                        )
                                                    }
                                                    Text(ev.fecha, fontSize = 11.sp, color = IosLabelSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // BARRA INFERIOR FIJA LIQUID GLASS (SIEMPRE ACCESIBLE CON UN PULGAR)
            val isFormValid = if (isInventarioOnlyMode) {
                isOperationActive && effectiveClient != null
            } else {
                isOperationActive && capturedEvidences.isNotEmpty() && selectedStatus != null && effectiveClient != null
            }

            val missingHint = when {
                !isOperationActive -> "Fuera de horario laboral"
                effectiveClient == null -> null
                isInventarioOnlyMode -> null
                selectedStatus == null && capturedEvidences.isEmpty() -> "Selecciona estado y toma al menos 1 foto"
                selectedStatus == null -> "Selecciona el estado de atención"
                capturedEvidences.isEmpty() -> "Toma al menos 1 fotografía de evidencia"
                else -> null
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (missingHint != null) {
                    Text(
                        text = missingHint,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosLabelSecondary
                        )
                    )
                }

                val btnText = when {
                    effectiveClient == null -> "Seleccione un cliente"
                    isInventarioOnlyMode -> "Guardar Toma de Stock"
                    else -> "Guardar Visita"
                }

                NexoPrimaryButton(
                    text = btnText,
                    enabled = isFormValid && !isSaving,
                    isLoading = isSaving,
                    accentStart = Color(0xFF1EC767),
                    accentEnd = Color(0xFF0C8F44),
                    onClick = {
                        if (!viewModel.isGpsEnabled()) {
                            Toast.makeText(
                                appContext,
                                "El GPS debe estar encendido para guardar",
                                Toast.LENGTH_LONG
                            ).show()
                            context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            return@NexoPrimaryButton
                        }
                        if (!isFormValid || isSaving) return@NexoPrimaryButton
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
                    }
                )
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
private fun NexoExpandableGlassSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    trailingContent: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IosLabelPrimary
                ),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trailingContent()
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Contraer" else "Expandir",
                    tint = IosLabelSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 15.dp, bottom = 14.dp)
            ) {
                HorizontalDivider(
                    color = IosColors.BorderSubtle,
                    thickness = IosDimensions.GlassHairlineBorder
                )
                Spacer(modifier = Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun HierarchyFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .then(
                if (selected) {
                    Modifier.glassPillButton(tintColor = accent, shape = RoundedCornerShape(50))
                } else {
                    Modifier.glassPillButton(shape = RoundedCornerShape(50))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else IosLabelSecondary
        )
    }
}

@Composable
private fun UltimasVisitasCronologicoSection(
    isLoading: Boolean,
    hasError: Boolean,
    visitas: List<UltimaVisitaItem>,
    onVisitaClick: (UltimaVisitaItem) -> Unit
) {
    when {
        isLoading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = IosSystemBlue,
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 1.8.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Consultando últimas visitas...",
                    fontSize = 12.sp,
                    color = IosLabelSecondary
                )
            }
        }

        hasError -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(IosSystemAmber)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Últimas visitas no disponibles sin conexión",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosLabelSecondary
                )
            }
        }

        visitas.isEmpty() -> {
            Text(
                text = "Sin visitas previas registradas para este cliente.",
                fontSize = 12.sp,
                color = IosLabelSecondary
            )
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
                if (latestPhotoVisit != null && !latestPhotoUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                IosDimensions.GlassHairlineBorder,
                                IosColors.GlassStrongBorderGradient,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onVisitaClick(latestPhotoVisit) }
                    ) {
                        AsyncImage(
                            model = latestPhotoUrl,
                            contentDescription = "Última foto de visita",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.58f))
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(1.2.dp)
                                        .background(
                                            if (isFirst) Color.Transparent
                                            else IosBorderSeparator
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(if (isFirst) 8.5.dp else 6.5.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.2.dp)
                                        .background(
                                            if (isLast) Color.Transparent
                                            else IosBorderSeparator
                                        )
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = if (isLast) 0.dp else 8.dp)
                                    .height(86.dp)
                                    .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                                    .clickable { onVisitaClick(item) }
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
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
                                            ).tabular(),
                                            maxLines = 1
                                        )
                                    }
                                }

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
                                            ).tabular(),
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

private fun resolveUltimaVisitaColors(item: UltimaVisitaItem): Pair<Color, Color> {
    val estadoLower = item.estado.lowercase(Locale.ROOT)
    return when {
        item.monto > 0.0 || estadoLower.contains("preventa") || estadoLower.contains("venta") ->
            IosSystemGreen to IosSystemGreenLight
        estadoLower.contains("sin dinero") || estadoLower.contains("cerrad") || estadoLower.contains("ausente") || estadoLower.contains("rechaz") ->
            IosSystemRed to IosColors.SystemRedLight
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
    val dialogShape = RoundedCornerShape(IosDimensions.DialogCornerRadius)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dialogShape)
                .background(IosColors.DialogGlassSurface)
                .border(0.6.dp, IosColors.GlassStrongBorderGradient, dialogShape)
                .padding(18.dp),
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
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosLabelPrimary
                        )
                    )
                    Text(
                        text = visita.fechaHora.ifBlank { "${visita.fecha} ${visita.hora}".trim() },
                        style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary).tabular()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .glassPillButton(shape = CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = IosLabelSecondary,
                        modifier = Modifier.size(16.dp)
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
                        .clip(RoundedCornerShape(50))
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
                        ).tabular()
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
        parts[2].toIntOrNull() to parts[1].toIntOrNull()
    } else {
        parts[0].toIntOrNull() to parts[1].toIntOrNull()
    }
    if (day == null || month == null || month !in 1..12) return fechaRaw
    return String.format(Locale.US, "%02d %s", day, MESES_CORTOS_ES[month - 1])
}
