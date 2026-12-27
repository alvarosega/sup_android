package com.alvarosega.trackingventas.ui.rechazos

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.alvarosega.trackingventas.ui.camera.VisitaCameraPreview
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.IosDimensions
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoPrimaryButton
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.glassTintedButton
import com.alvarosega.trackingventas.ui.theme.tabular
import androidx.compose.foundation.text.BasicTextField

// Tokens Glass Sobrio
private val IosBorderSeparator get() = IosColors.BorderSeparator
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemOrange get() = IosColors.SystemOrange
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosRechazadosScreen(
    viewModel: PedidosRechazadosViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = remember { context.applicationContext }

    val statusMsg by viewModel.statusMessage.collectAsState()
    val localRechazos by viewModel.localRechazos.collectAsState()
    val preventasPendientes by viewModel.preventasPendientes.collectAsState()
    val selectedPreventa by viewModel.selectedPreventa.collectAsState()
    val tipoRechazo by viewModel.tipoRechazo.collectAsState()
    val motivosList by viewModel.motivosList.collectAsState()
    val selectedMotivo by viewModel.selectedMotivo.collectAsState()
    val comentarios by viewModel.comentarios.collectAsState()
    val itemsState by viewModel.itemsState.collectAsState()
    val capturedPhotoFile by viewModel.capturedPhotoFile.collectAsState()
    val isLoadingPreventas by viewModel.isLoadingPreventas.collectAsState()
    val historialRechazos by viewModel.historialRechazos.collectAsState()
    val isLoadingHistorial by viewModel.isLoadingHistorial.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val distribuidoresList by viewModel.distribuidoresList.collectAsState()
    val selectedDistribuidor by viewModel.selectedDistribuidor.collectAsState()

    val pendingLocalRechazos = remember(localRechazos) {
        localRechazos.filter { !it.isSynced }
    }
    val historialCount = remember(historialRechazos, pendingLocalRechazos, localRechazos) {
        if (historialRechazos.isNotEmpty()) pendingLocalRechazos.size + historialRechazos.size
        else localRechazos.size
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Preventas Pendientes, 1: Historial (30 días + local pendiente)
    var pendingFilter by remember { mutableStateOf("TODOS") } // "TODOS", "PARCIAL", "TOTAL"
    var showCameraPreview by remember { mutableStateOf(false) }
    var showJustifySheet by remember { mutableStateOf(false) }
    var showMotivoDropdown by remember { mutableStateOf(false) }
    var showDistribuidorDropdown by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCameraPreview = true
        } else {
            Toast.makeText(appContext, "Permiso de cámara obligatorio", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.savePhotoFromGalleryUri(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchPreventasPendientes()
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            viewModel.fetchHistorialRechazos(dias = 30)
        }
    }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    if (showCameraPreview) {
        val photoFile = remember(showCameraPreview) { viewModel.createPrivatePhotoFile() }
        VisitaCameraPreview(
            targetFile = photoFile,
            title = "EVIDENCIA DE RECHAZO",
            onPhotoCaptured = {
                viewModel.processCapturedPhoto {
                    showCameraPreview = false
                    Toast.makeText(context, "Fotografía de evidencia capturada", Toast.LENGTH_SHORT).show()
                }
            },
            onClose = {
                showCameraPreview = false
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NexoTopBar(
            title = "Pedidos Rechazados",
            onNavigateBack = onNavigateBack,
            actions = {
                NexoGlassCircleButton(
                    onClick = {
                        if (selectedTab == 0) {
                            viewModel.fetchPreventasPendientes()
                        } else {
                            viewModel.fetchHistorialRechazos(dias = 30)
                        }
                    },
                    contentDescription = "Actualizar",
                    icon = Icons.Default.Refresh,
                    tint = IosSystemBlue,
                    isLoading = if (selectedTab == 0) isLoadingPreventas else isLoadingHistorial
                )
            }
        )

        // SEGMENTED CONTROL LIQUID GLASS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .glassSubtleCard(shape = RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .then(
                        if (selectedTab == 0) {
                            Modifier.glassTintedButton(
                                accentStart = if (preventasPendientes.isNotEmpty()) IosSystemRed else IosSystemBlue,
                                accentEnd = (if (preventasPendientes.isNotEmpty()) IosSystemRed else IosSystemBlue).copy(alpha = 0.84f),
                                shape = RoundedCornerShape(50)
                            )
                        } else Modifier.clip(RoundedCornerShape(50))
                    )
                    .clickable { selectedTab = 0 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Pendientes (${preventasPendientes.size})",
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            selectedTab == 0 -> Color.White
                            preventasPendientes.isNotEmpty() -> IosSystemRed
                            else -> IosLabelPrimary
                        }
                    ).tabular()
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .then(
                        if (selectedTab == 1) {
                            Modifier.glassTintedButton(
                                accentStart = IosSystemBlue,
                                accentEnd = IosSystemBlue.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(50)
                            )
                        } else Modifier.clip(RoundedCornerShape(50))
                    )
                    .clickable { selectedTab = 1 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Historial ($historialCount)",
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selectedTab == 1) Color.White else IosLabelPrimary
                    ).tabular()
                )
            }
        }

        if (selectedTab == 0) {
            // TAB 0: PREVENTAS RECHAZADAS PENDIENTES DE JUSTIFICAR
            if (isLoadingPreventas) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = IosSystemBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Text("Consultando preventas rechazadas...", color = IosLabelSecondary, fontSize = 13.5.sp)
                    }
                }
            } else if (preventasPendientes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(shape = RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = IosSystemGreen, modifier = Modifier.size(40.dp))
                        Text("Al día", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = IosLabelPrimary)
                        Text(
                            "No tienes preventas rechazadas pendientes de justificar.",
                            color = IosLabelSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Filtros por Tipo de Rechazo (Todos, Parciales, Totales)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("TODOS", "PARCIAL", "TOTAL").forEach { filter ->
                            val isSel = pendingFilter == filter
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .then(
                                        if (isSel) {
                                            Modifier.glassTintedButton(
                                                accentStart = IosSystemBlue,
                                                accentEnd = IosSystemBlue.copy(alpha = 0.84f),
                                                shape = RoundedCornerShape(50)
                                            )
                                        } else {
                                            Modifier.glassPillButton(shape = RoundedCornerShape(50))
                                        }
                                    )
                                    .clickable { pendingFilter = filter }
                                    .padding(horizontal = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (filter) {
                                        "PARCIAL" -> "Parciales"
                                        "TOTAL" -> "Totales"
                                        else -> "Todos (${preventasPendientes.size})"
                                    },
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSel) Color.White else IosLabelPrimary
                                    ).tabular()
                                )
                            }
                        }
                    }

                    val filteredList = remember(preventasPendientes, pendingFilter) {
                        when (pendingFilter) {
                            "PARCIAL" -> preventasPendientes.filter { (it.tipoSugerido ?: "PARCIAL") == "PARCIAL" }
                            "TOTAL" -> preventasPendientes.filter { (it.tipoSugerido ?: "PARCIAL") == "TOTAL" }
                            else -> preventasPendientes
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        items(filteredList) { preventa ->
                        var showDetails by remember { mutableStateOf(false) }
                        val rejectedItems = remember(preventa) {
                            val list1 = preventa.itemsRechazados ?: emptyList()
                            val list2 = preventa.items ?: emptyList()
                            if (list1.isNotEmpty()) {
                                list1
                            } else {
                                list2.filter { (it.cantidadRechazada ?: 0) > 0 }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(22.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preventa.clienteNombre ?: "Cliente #${preventa.clienteId}",
                                        style = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Preventa #${preventa.nroPreventa} · Ruta: ${preventa.ruta ?: "General"}",
                                        style = TextStyle(fontSize = 12.5.sp, color = IosSystemBlue, fontWeight = FontWeight.SemiBold).tabular()
                                    )
                                    Text(
                                        text = "Fecha: ${preventa.fechaPreventa}",
                                        style = TextStyle(fontSize = 11.5.sp, color = IosLabelSecondary).tabular()
                                    )
                                }

                                NexoStatusPill(
                                    text = preventa.tipoSugerido ?: "RECHAZO",
                                    accentColor = if (preventa.tipoSugerido == "TOTAL") IosSystemRed else IosSystemOrange
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Preventa: Bs. ${preventa.montoTotalPreventa ?: 0.0} · Facturado: Bs. ${preventa.montoTotalFacturado ?: 0.0}",
                                    style = TextStyle(fontSize = 12.5.sp, color = IosLabelSecondary).tabular()
                                )
                                Text(
                                    text = "Rechazado: Bs. ${preventa.montoTotalRechazado ?: 0.0} (${preventa.totalItemsRechazados ?: (preventa.items?.size ?: 0)} ítems)",
                                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = IosSystemRed).tabular()
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Detalle desplegable de productos rechazados
                            if (rejectedItems.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showDetails = !showDetails }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (showDetails) "Ocultar productos (${rejectedItems.size})" else "Ver productos rechazados (${rejectedItems.size})",
                                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IosSystemBlue).tabular()
                                    )
                                    Icon(
                                        imageVector = if (showDetails) Icons.Default.ArrowDropDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = IosSystemBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                if (showDetails) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    rejectedItems.forEach { item ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .glassSubtleCard(shape = RoundedCornerShape(12.dp))
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(item.productoNombre ?: "Producto", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = IosLabelPrimary)
                                            Text(
                                                text = "Pedidas: ${item.cantidadPreventa} · Facturadas: ${item.cantidadFacturada ?: 0} · Rechazadas: ${item.cantidadRechazada ?: 0}",
                                                style = TextStyle(fontSize = 11.sp, color = IosSystemRed, fontWeight = FontWeight.SemiBold).tabular()
                                            )
                                            if ((item.montoRechazado ?: 0.0) > 0.0) {
                                                Text(
                                                    text = "Monto rechazado: Bs. ${item.montoRechazado}",
                                                    style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary).tabular()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            NexoPrimaryButton(
                                text = "Justificar Rechazo",
                                leadingIcon = Icons.Default.Edit,
                                accentStart = IosSystemRed,
                                accentEnd = IosSystemRed.copy(alpha = 0.84f),
                                onClick = {
                                    viewModel.selectPreventa(preventa)
                                    showJustifySheet = true
                                },
                                modifier = Modifier.height(42.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    } else {
            // TAB 1: HISTORIAL DE JUSTIFICACIONES (Últimos 30 días desde backend + pendientes locales)
            if (isLoadingHistorial && historialRechazos.isEmpty() && localRechazos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = IosSystemBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Cargando historial de rechazos...", color = IosLabelSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                val showRemote = historialRechazos.isNotEmpty()
                val localToDisplay = if (showRemote) pendingLocalRechazos else localRechazos

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (localToDisplay.isEmpty() && historialRechazos.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Sin justificaciones de rechazo en los últimos 30 días", color = IosLabelSecondary, fontSize = 14.sp)
                            }
                        }
                    } else {
                        // Registros locales pendientes de sincronizar (o historial local si no hay conexión)
                        items(localToDisplay, key = { "local_${it.uuid}" }) { rechazo ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassCard(shape = RoundedCornerShape(20.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rechazo.clienteNombre ?: "Cliente #${rechazo.clienteId}",
                                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary),
                                        modifier = Modifier.weight(1f)
                                    )

                                    NexoStatusPill(
                                        text = if (rechazo.isSynced) "Sincronizado" else "Pendiente",
                                        accentColor = if (rechazo.isSynced) IosSystemGreen else IosSystemOrange
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Motivo: ${rechazo.motivo} · Tipo: ${rechazo.tipoRechazo}", fontSize = 12.5.sp, color = IosSystemRed, fontWeight = FontWeight.SemiBold)
                                Text("Fecha: ${rechazo.fechaRechazo}", style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary).tabular())
                                if (!rechazo.nroPreventa.isNullOrBlank()) {
                                    Text("Preventa: #${rechazo.nroPreventa}", style = TextStyle(fontSize = 12.sp, color = IosSystemBlue).tabular())
                                }
                                if (!rechazo.comentarios.isNullOrBlank()) {
                                    Text("Obs: ${rechazo.comentarios}", fontSize = 12.sp, color = IosLabelSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Historial remoto (GET /api/pedidos-rechazados/historial?dias=30)
                        items(historialRechazos, key = { "remote_${it.id}_${it.uuid}" }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassCard(shape = RoundedCornerShape(20.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.clienteNombre ?: "Cliente #${item.clienteId}",
                                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary),
                                        modifier = Modifier.weight(1f)
                                    )

                                    NexoStatusPill(
                                        text = "Sincronizado",
                                        accentColor = IosSystemGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Motivo: ${item.motivo}${item.tipoRechazo?.let { " · Tipo: $it" } ?: ""}",
                                    fontSize = 12.5.sp,
                                    color = IosSystemRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                                item.fechaRechazo?.takeIf { it.isNotBlank() }?.let { fecha ->
                                    Text("Fecha: $fecha", style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary).tabular())
                                }
                                item.nroPreventa?.let { nro ->
                                    Text("Preventa: #$nro", style = TextStyle(fontSize = 12.sp, color = IosSystemBlue).tabular())
                                }
                                if ((item.montoTotalRechazado ?: 0.0) > 0.0 || (item.totalItemsRechazados ?: 0) > 0) {
                                    Text(
                                        text = "Rechazado: Bs. ${item.montoTotalRechazado ?: 0.0} (${item.totalItemsRechazados ?: item.items.size} ítems)",
                                        style = TextStyle(fontSize = 12.sp, color = IosLabelSecondary).tabular()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }

    // MODAL SHEET / DIÁLOGO DE JUSTIFICACIÓN DE RECHAZO
    if (showJustifySheet && selectedPreventa != null) {
        val preventa = selectedPreventa!!

        ModalBottomSheet(
            onDismissRequest = { showJustifySheet = false },
            sheetState = sheetState,
            containerColor = IosColors.DialogGlassSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JUSTIFICAR RECHAZO",
                        style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = IosSystemRed)
                    )

                    IconButton(onClick = { showJustifySheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = IosLabelSecondary)
                    }
                }

                Text(
                    text = "${preventa.clienteNombre ?: "Cliente"} • Cliente ID: #${preventa.clienteId}",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 1. TIPO DE RECHAZO
                Text(
                    text = "TIPO DE RECHAZO",
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (tipoRechazo == "TOTAL") IosColors.SystemRedLight else IosColors.SystemBlueLight)
                        .border(1.dp, if (tipoRechazo == "TOTAL") IosSystemRed else IosSystemBlue, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (tipoRechazo == "TOTAL") "RECHAZO TOTAL" else "RECHAZO PARCIAL",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (tipoRechazo == "TOTAL") IosSystemRed else IosSystemBlue)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. MOTIVO PRINCIPAL
                Text(
                    text = "MOTIVO DE RECHAZO (OBLIGATORIO)",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selectedMotivo == null) IosSystemRed else IosLabelSecondary, letterSpacing = 0.6.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSubtleCard(
                                shape = RoundedCornerShape(14.dp),
                                borderColor = if (selectedMotivo == null) IosSystemRed.copy(alpha = 0.65f) else null
                            )
                            .clickable { showMotivoDropdown = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedMotivo?.nombre ?: "Seleccionar motivo...",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedMotivo != null) IosLabelPrimary else IosLabelSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                    }

                    DropdownMenu(
                        expanded = showMotivoDropdown,
                        onDismissRequest = { showMotivoDropdown = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        motivosList.forEach { motivo ->
                            DropdownMenuItem(
                                text = { Text(motivo.nombre, fontSize = 14.sp) },
                                onClick = {
                                    viewModel.setSelectedMotivo(motivo)
                                    showMotivoDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. DISTRIBUIDOR / REPARTIDOR
                Text(
                    text = "DISTRIBUIDOR / REPARTIDOR (OBLIGATORIO)",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selectedDistribuidor == null) IosSystemRed else IosLabelSecondary, letterSpacing = 0.6.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSubtleCard(
                                shape = RoundedCornerShape(14.dp),
                                borderColor = if (selectedDistribuidor == null) IosSystemRed.copy(alpha = 0.65f) else null
                            )
                            .clickable { showDistribuidorDropdown = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDistribuidor?.nombre ?: "Seleccionar distribuidor...",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedDistribuidor != null) IosLabelPrimary else IosLabelSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                    }

                    DropdownMenu(
                        expanded = showDistribuidorDropdown,
                        onDismissRequest = { showDistribuidorDropdown = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        distribuidoresList.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text(dist.nombre, fontSize = 14.sp) },
                                onClick = {
                                    viewModel.selectDistribuidor(dist)
                                    showDistribuidorDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. PRODUCTOS DE LA PREVENTA
                Text(
                    text = "PRODUCTOS A JUSTIFICAR (${itemsState.size})",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary, letterSpacing = 0.6.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                itemsState.forEachIndexed { _, editable ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = editable.item.productoNombre ?: "Producto",
                                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Cód: ${editable.item.codigoProducto} · Bs. ${editable.item.precioUnitario}",
                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary).tabular()
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Pedida: ${editable.item.cantidadPreventa} · Facturada: ${editable.item.cantidadFacturada ?: 0}",
                                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = IosSystemBlue).tabular()
                                )
                            }

                            NexoStatusPill(
                                text = if (editable.cantidadRechazada > 0) "Rechazado: ${editable.cantidadRechazada}" else "Entregado: ${editable.item.cantidadFacturada ?: editable.item.cantidadPreventa}",
                                accentColor = if (editable.cantidadRechazada > 0) IosSystemRed else IosSystemGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. COMENTARIOS Y EVIDENCIA
                Text(
                    text = "OBSERVACIONES Y FOTO DE EVIDENCIA",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary, letterSpacing = 0.6.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (comentarios.isEmpty()) {
                        Text(
                            text = "Comentarios u observaciones adicionales...",
                            style = TextStyle(fontSize = 13.5.sp, color = IosLabelSecondary)
                        )
                    }
                    BasicTextField(
                        value = comentarios,
                        onValueChange = { viewModel.setComentarios(it) },
                        maxLines = 3,
                        cursorBrush = SolidColor(IosSystemBlue),
                        textStyle = TextStyle(fontSize = 14.sp, color = IosLabelPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (capturedPhotoFile != null && capturedPhotoFile!!.exists()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSubtleCard(shape = RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        val photoPath = capturedPhotoFile?.absolutePath ?: ""
                        val bitmap = remember(photoPath) {
                            if (photoPath.isNotBlank()) BitmapFactory.decodeFile(photoPath) else null
                        }

                        if (bitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(IosDimensions.GlassHairlineBorder, IosBorderSeparator, RoundedCornerShape(10.dp))
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Foto evidencia",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { viewModel.removeCapturedPhoto() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Fotografía de evidencia guardada", fontSize = 13.sp, color = IosSystemGreen, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NexoGlassButton(
                            text = "Cámara",
                            leadingIcon = Icons.Default.Add,
                            tintColor = IosSystemBlue,
                            modifier = Modifier.weight(1f),
                            height = 44.dp,
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    showCameraPreview = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        )

                        NexoGlassButton(
                            text = "Galería",
                            tintColor = IosSystemBlue,
                            modifier = Modifier.weight(1f),
                            height = 44.dp,
                            onClick = {
                                galleryLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 5. BOTÓN CONFIRMAR Y ENVIAR JUSTIFICACIÓN
                NexoPrimaryButton(
                    text = "Confirmar y Enviar Justificación",
                    accentStart = IosSystemRed,
                    accentEnd = IosSystemRed.copy(alpha = 0.84f),
                    enabled = !isSaving,
                    isLoading = isSaving,
                    onClick = {
                        viewModel.guardarRechazo {
                            showJustifySheet = false
                        }
                    },
                    modifier = Modifier.height(50.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}
