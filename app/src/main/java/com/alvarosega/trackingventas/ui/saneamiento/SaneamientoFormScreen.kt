package com.alvarosega.trackingventas.ui.saneamiento

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.provider.MediaStore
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.util.CatalogoTiposNegocio

private val IosCardSurface get() = IosColors.CardSurface
private val IosBorderSeparator get() = IosColors.BorderSeparator
private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemGreen get() = IosColors.SystemGreen
private val IosSystemRed get() = IosColors.SystemRed
private val IosSystemAmber get() = IosColors.SystemAmber
private val IosAmberBackground get() = IosColors.SystemAmberLight
private val IosAmberSurfaceTint get() = IosColors.SystemAmberLight
private val IosGreenBackground get() = IosColors.SystemGreenLight
private val IosSystemPurple get() = IosColors.SystemPurple
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

@Composable
fun SaneamientoFormScreen(
    viewModel: SaneamientoViewModel,
    clientId: Long?,
    sellerCode: String,
    onNavigateBack: () -> Unit,
    onSavedSuccessfully: () -> Unit
) {
    val context = LocalContext.current
    val formState by viewModel.uiState.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    var dropdownTipoNegocioExpanded by remember { mutableStateOf(false) }
    var dropdownZonaExpanded by remember { mutableStateOf(false) }
    var dropdownExpedidoExpanded by remember { mutableStateOf(false) }
    var dropdownTipoDocExpanded by remember { mutableStateOf(false) }
    var dropdownTipoNitExpanded by remember { mutableStateOf(false) }

    var isGpsEditingEnabled by remember(formState.esEdicion) { mutableStateOf(!formState.esEdicion) }
    val gpsTrigger by viewModel.gpsRecalculateTrigger.collectAsState()
    var lastHandledTrigger by remember { mutableStateOf(0L) }
    val gpsVisitaTrigger by viewModel.gpsVisitaRecalculateTrigger.collectAsState()
    var lastHandledVisitaTrigger by remember { mutableStateOf(0L) }
    val capturedLocState by viewModel.capturedLocation.collectAsState()
    val originalLoc = remember(formState.esEdicion) { if (formState.esEdicion) capturedLocState else null }

    LaunchedEffect(clientId) {
        viewModel.initForm(clientId)
    }

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    var showCameraPreview by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCameraPreview = true
        } else {
            Toast.makeText(context, "Permiso de cámara obligatorio", Toast.LENGTH_SHORT).show()
        }
    }

    fun dispatchCameraCapture() {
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

    // Validaciones para Alta y Edición
    val isNombresValid = formState.nombres.trim().length >= 2
    val isPaternoValid = formState.apellidoPaterno.trim().length >= 2
    val isMaternoValid = formState.apellidoMaterno.trim().length >= 2
    val isClienteValid = if (formState.esEdicion) formState.cliente.trim().length >= 4 else (isNombresValid && isPaternoValid && isMaternoValid)

    val isDocumentoValid = if (formState.esEdicion) true else formState.documentoIdentidad.trim().length >= 5
    val isExpedidoValid = if (formState.esEdicion) true else formState.expedido.isNotBlank()
    val isTipoDocumentoValid = if (formState.esEdicion) true else formState.tipoDocumento.isNotBlank()

    val isTipoNegocioValid = formState.tipoNegocio.isNotBlank()
    val hasContactoValido = formState.celular.trim().length >= 7

    val isDireccionValid = formState.direccion.trim().length >= 2
    val isReferenciaValid = if (formState.esEdicion) true else formState.referencia.trim().length >= 2

    val isFormValid = if (formState.esEdicion) {
        isClienteValid && isTipoNegocioValid && hasContactoValido && isDireccionValid
    } else {
        isNombresValid && isPaternoValid && isMaternoValid &&
                isDocumentoValid && isExpedidoValid && isTipoDocumentoValid &&
                isTipoNegocioValid && hasContactoValido && isDireccionValid && isReferenciaValid &&
                formState.photoCaptured && formState.gpsReady
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // TopBar Glass Sobrio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .glassBar()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { if (!formState.isSaving) onNavigateBack() }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Atrás",
                        tint = IosSystemBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cancelar", style = TextStyle(fontSize = 15.sp, color = IosSystemBlue))
                }

                Text(
                    text = if (formState.esEdicion) "Edición de Cliente" else "Alta Cliente",
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (formState.esEdicion) IosAmberBackground else IosGreenBackground)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (formState.esEdicion) "EDITAR #${formState.clienteId}" else "ALTA",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (formState.esEdicion) IosSystemAmber else IosSystemGreen
                        )
                    )
                }
            }

            // Formulario scrolleable con tarjetas estilo Glassmorphism
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // SECCIÓN 1: DATOS PERSONALES Y CLIENTE
                GlassSectionContainer(title = "DATOS DEL CLIENTE / TITULAR") {
                    // Nombres (OBLIGATORIO)
                    AppleProFieldContainer(
                        label = "Nombres",
                        isMandatory = true,
                        isValid = isNombresValid
                    ) {
                        BasicTextField(
                            value = formState.nombres,
                            onValueChange = { newNombres ->
                                viewModel.updateNombresYApellidos(newNombres, formState.apellidoPaterno, formState.apellidoMaterno)
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Apellido Paterno (OBLIGATORIO)
                    AppleProFieldContainer(
                        label = "Primer Apellido (Paterno)",
                        isMandatory = true,
                        isValid = isPaternoValid
                    ) {
                        BasicTextField(
                            value = formState.apellidoPaterno,
                            onValueChange = { newPaterno ->
                                viewModel.updateNombresYApellidos(formState.nombres, newPaterno, formState.apellidoMaterno)
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Apellido Materno (OBLIGATORIO)
                    AppleProFieldContainer(
                        label = "Segundo Apellido (Materno)",
                        isMandatory = true,
                        isValid = isMaternoValid
                    ) {
                        BasicTextField(
                            value = formState.apellidoMaterno,
                            onValueChange = { newMaterno ->
                                viewModel.updateNombresYApellidos(formState.nombres, formState.apellidoPaterno, newMaterno)
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Documento de Identidad y Expedido
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Documento / CI (OBLIGATORIO EN ALTA)
                        Box(modifier = Modifier.weight(1.5f)) {
                            AppleProFieldContainer(
                                label = "Documento / CI",
                                isMandatory = !formState.esEdicion,
                                isValid = isDocumentoValid
                            ) {
                                BasicTextField(
                                    value = formState.documentoIdentidad,
                                    onValueChange = { viewModel.updateField { copy(documentoIdentidad = it) } },
                                    singleLine = true,
                                    cursorBrush = SolidColor(IosSystemBlue),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Expedido (OBLIGATORIO EN ALTA - DROPDOWN)
                        Box(modifier = Modifier.weight(1f)) {
                            AppleProFieldContainer(
                                label = "Expedido",
                                isMandatory = !formState.esEdicion,
                                isValid = isExpedidoValid,
                                modifier = Modifier.clickable { dropdownExpedidoExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formState.expedido.ifEmpty { "Dep." },
                                        fontSize = 14.sp,
                                        color = if (formState.expedido.isEmpty()) IosLabelSecondary else IosLabelPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                                }

                                DropdownMenu(
                                    expanded = dropdownExpedidoExpanded,
                                    onDismissRequest = { dropdownExpedidoExpanded = false }
                                ) {
                                    formState.expedidosList.forEach { dep ->
                                        DropdownMenuItem(
                                            text = { Text(dep, fontSize = 14.sp) },
                                            onClick = {
                                                viewModel.updateField { copy(expedido = dep) }
                                                dropdownExpedidoExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tipo de Documento (OBLIGATORIO EN ALTA - DROPDOWN)
                    AppleProFieldContainer(
                        label = "Tipo de Documento",
                        isMandatory = !formState.esEdicion,
                        isValid = isTipoDocumentoValid,
                        modifier = Modifier.clickable { dropdownTipoDocExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formState.tipoDocumento.ifEmpty { "Seleccionar tipo..." },
                                fontSize = 14.sp,
                                color = if (formState.tipoDocumento.isEmpty()) IosLabelSecondary else IosLabelPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                        }

                        DropdownMenu(
                            expanded = dropdownTipoDocExpanded,
                            onDismissRequest = { dropdownTipoDocExpanded = false }
                        ) {
                            formState.tiposDocumentoList.forEach { td ->
                                DropdownMenuItem(
                                    text = { Text(td, fontSize = 14.sp) },
                                    onClick = {
                                        viewModel.updateField { copy(tipoDocumento = td) }
                                        dropdownTipoDocExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // SECCIÓN 2: DATOS COMERCIALES Y NEGOCIO
                GlassSectionContainer(title = "DATOS COMERCIALES Y NEGOCIO") {
                    // Tipo de Negocio (OBLIGATORIO - DROPDOWN DINÁMICO)
                    AppleProFieldContainer(
                        label = "Tipo de Negocio",
                        isMandatory = true,
                        isValid = isTipoNegocioValid,
                        modifier = Modifier.clickable { dropdownTipoNegocioExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formState.tipoNegocio.ifEmpty { "Seleccionar tipo de negocio..." },
                                fontSize = 15.sp,
                                color = if (formState.tipoNegocio.isEmpty()) IosLabelSecondary else IosLabelPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                        }

                        DropdownMenu(
                            expanded = dropdownTipoNegocioExpanded,
                            onDismissRequest = { dropdownTipoNegocioExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            formState.tiposNegocioList.forEach { tipo ->
                                DropdownMenuItem(
                                    text = { Text(tipo, fontSize = 14.sp) },
                                    onClick = {
                                        viewModel.updateField { copy(tipoNegocio = tipo) }
                                        dropdownTipoNegocioExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // SECCIÓN 3: COMUNICACIÓN Y UBICACIÓN
                GlassSectionContainer(title = "COMUNICACIÓN Y UBICACIÓN DE ENTREGA") {
                    // Celular (OBLIGATORIO)
                    AppleProFieldContainer(
                        label = "Celular de Contacto",
                        isMandatory = true,
                        isValid = hasContactoValido
                    ) {
                        BasicTextField(
                            value = formState.celular,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }
                                viewModel.updateField { copy(celular = filtered) }
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Dirección (OBLIGATORIA)
                    AppleProFieldContainer(
                        label = "Dirección Comercial (Calle, avenida, número)",
                        isMandatory = true,
                        isValid = isDireccionValid
                    ) {
                        BasicTextField(
                            value = formState.direccion,
                            onValueChange = { viewModel.updateField { copy(direccion = it) } },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Referencia (OBLIGATORIA EN ALTA)
                    AppleProFieldContainer(
                        label = "Referencia Visual (ej. frente a la plaza)",
                        isMandatory = !formState.esEdicion,
                        isValid = isReferenciaValid
                    ) {
                        BasicTextField(
                            value = formState.referencia,
                            onValueChange = { viewModel.updateField { copy(referencia = it) } },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (formState.esEdicion) {
                    // SECCIÓN 3.5: UBICACIÓN DE VISITA SEPARADA (SOLO EN EDICIÓN)
                    GlassSectionContainer(title = "UBICACIÓN DE VISITA SEPARADA") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosCardSurface)
                                .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "¿Ubicación de Visita Separada?",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosLabelPrimary
                                )
                                Text(
                                    text = "Activar si la dirección de visita difiere de la de entrega",
                                    fontSize = 11.sp,
                                    color = IosLabelSecondary
                                )
                            }

                            Switch(
                                checked = formState.tieneUbicacionVisitaDiferente,
                                onCheckedChange = { isChecked ->
                                    viewModel.toggleTieneUbicacionVisitaDiferente(isChecked)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IosSystemBlue)
                            )
                        }

                        if (formState.tieneUbicacionVisitaDiferente) {
                            // Dirección de Visita
                            AppleProFieldContainer(
                                label = "Dirección Específica de Visita",
                                isMandatory = false,
                                isValid = true
                            ) {
                                BasicTextField(
                                    value = formState.direccionVisita,
                                    onValueChange = { viewModel.updateField { copy(direccionVisita = it) } },
                                    singleLine = true,
                                    cursorBrush = SolidColor(IosSystemBlue),
                                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Referencia de Visita
                            AppleProFieldContainer(
                                label = "Referencia de Visita",
                                isMandatory = false,
                                isValid = true
                            ) {
                                BasicTextField(
                                    value = formState.referenciaVisita,
                                    onValueChange = { viewModel.updateField { copy(referenciaVisita = it) } },
                                    singleLine = true,
                                    cursorBrush = SolidColor(IosSystemBlue),
                                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Mapa de Ubicación de Visita / Preventa
                            val locVisitaLat = formState.latitudeVisita ?: viewModel.capturedLocation.collectAsState().value?.latitude
                            val locVisitaLon = formState.longitudeVisita ?: viewModel.capturedLocation.collectAsState().value?.longitude

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IosCardSurface)
                                    .border(1.dp, IosBorderSeparator, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("UBICACIÓN GPS DE VISITA / PREVENTA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosSystemPurple, letterSpacing = 0.5.sp)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(IosGreenBackground)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("VISITA SEPARADA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = IosSystemPurple)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Arrastre el mapa para fijar el punto de preventa / visita:", fontSize = 12.sp, color = IosLabelSecondary)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(280.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(10.dp))
                                    ) {
                                        if (locVisitaLat != null && locVisitaLon != null) {
                                            androidx.compose.ui.viewinterop.AndroidView(
                                                factory = { ctx ->
                                                    org.osmdroid.views.MapView(ctx).apply {
                                                        layoutParams = android.view.ViewGroup.LayoutParams(
                                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                                        )
                                                        clipToOutline = true
                                                        setMultiTouchControls(true)
                                                        zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                                                        isTilesScaledToDpi = true
                                                        controller.setZoom(19.5)
                                                        val startPoint = org.osmdroid.util.GeoPoint(locVisitaLat, locVisitaLon)
                                                        controller.setCenter(startPoint)
                                                        onResume()

                                                        val marker = org.osmdroid.views.overlay.Marker(this).apply {
                                                            position = startPoint
                                                            title = "Punto de Visita"
                                                            icon = getAmberPinMarkerDrawable(ctx)
                                                            setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
                                                        }
                                                        overlays.add(marker)

                                                        val mapEventsReceiver = object : org.osmdroid.events.MapEventsReceiver {
                                                            override fun singleTapConfirmedHelper(p: org.osmdroid.util.GeoPoint?): Boolean {
                                                                if (p != null) {
                                                                    marker.position = p
                                                                    viewModel.setUbicacionVisitaLocation(p.latitude, p.longitude)
                                                                    invalidate()
                                                                }
                                                                return true
                                                            }

                                                            override fun longPressHelper(p: org.osmdroid.util.GeoPoint?): Boolean {
                                                                if (p != null) {
                                                                    marker.position = p
                                                                    viewModel.setUbicacionVisitaLocation(p.latitude, p.longitude)
                                                                    invalidate()
                                                                }
                                                                return true
                                                            }
                                                        }
                                                        overlays.add(org.osmdroid.views.overlay.MapEventsOverlay(mapEventsReceiver))

                                                        addMapListener(object : org.osmdroid.events.MapListener {
                                                            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                                                val center = mapCenter as? org.osmdroid.util.GeoPoint
                                                                if (center != null) {
                                                                    marker.position = center
                                                                    viewModel.setUbicacionVisitaLocation(center.latitude, center.longitude)
                                                                }
                                                                return true
                                                            }

                                                            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean = false
                                                        })

                                                        setOnTouchListener { view, event ->
                                                            when (event.action) {
                                                                android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> {
                                                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                                                }
                                                                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                                                                    view.parent?.requestDisallowInterceptTouchEvent(false)
                                                                }
                                                            }
                                                            false
                                                        }
                                                    }
                                                },
                                                update = { mapView ->
                                                    val p = org.osmdroid.util.GeoPoint(locVisitaLat, locVisitaLon)
                                                    mapView.overlays.filterIsInstance<org.osmdroid.views.overlay.Marker>()
                                                        .lastOrNull()?.position = p
                                                    if (lastHandledVisitaTrigger != gpsVisitaTrigger && gpsVisitaTrigger > 0L) {
                                                        lastHandledVisitaTrigger = gpsVisitaTrigger
                                                        mapView.controller.setCenter(p)
                                                        mapView.controller.animateTo(p)
                                                    }
                                                    mapView.invalidate()
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    CircularProgressIndicator(color = IosSystemPurple, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Cargando mapa de visita...", fontSize = 12.sp, color = IosSystemPurple)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedButton(
                                        onClick = { viewModel.capturarGpsParaVisita() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemPurple, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Recalcular GPS de Visita", fontSize = 13.sp, color = IosSystemPurple, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECCIÓN 4: DATOS DE FACTURACIÓN (OPCIONALES / RECOMENDADOS)
                GlassSectionContainer(title = "DATOS DE FACTURACIÓN") {
                    // Tipo NIT (DROPDOWN)
                    AppleProFieldContainer(
                        label = "Tipo NIT / Registro",
                        isMandatory = false,
                        isValid = true,
                        modifier = Modifier.clickable { dropdownTipoNitExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formState.tipoNit.ifEmpty { "Seleccionar tipo NIT..." },
                                fontSize = 14.sp,
                                color = if (formState.tipoNit.isEmpty()) IosLabelSecondary else IosLabelPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = IosLabelSecondary)
                        }

                        DropdownMenu(
                            expanded = dropdownTipoNitExpanded,
                            onDismissRequest = { dropdownTipoNitExpanded = false }
                        ) {
                            formState.tiposNitList.forEach { tn ->
                                DropdownMenuItem(
                                    text = { Text(tn, fontSize = 14.sp) },
                                    onClick = {
                                        viewModel.updateField { copy(tipoNit = tn) }
                                        dropdownTipoNitExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Razón Social / Nombre Factura
                    AppleProFieldContainer(
                        label = "Razón Social / Nombre Factura",
                        isMandatory = false,
                        isValid = true
                    ) {
                        BasicTextField(
                            value = formState.nombreFactura,
                            onValueChange = { viewModel.updateField { copy(nombreFactura = it) } },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // NIT / CI Facturación
                    AppleProFieldContainer(
                        label = "Número de NIT / CI para Factura",
                        isMandatory = false,
                        isValid = true
                    ) {
                        BasicTextField(
                            value = formState.nit,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }
                                viewModel.updateField { copy(nit = filtered) }
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = IosLabelPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // SECCIÓN 5: GEOLOCALIZACIÓN Y EVIDENCIA
                GlassSectionContainer(title = "GEOLOCALIZACIÓN Y EVIDENCIA") {
                    // Tarjeta de Mini Mapa Visual Embebido
                    val loc by viewModel.capturedLocation.collectAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(IosCardSurface)
                            .border(1.dp, if (formState.gpsReady && loc != null) IosBorderSeparator else IosSystemAmber, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("UBICACIÓN EN EL MAPA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (formState.gpsReady && loc != null) IosGreenBackground else IosAmberBackground)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (formState.gpsReady && loc != null) "UBICACIÓN FIJADA" else "BUSCANDO GPS",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (formState.gpsReady && loc != null) IosSystemGreen else IosSystemAmber
                                    )
                                }
                            }

                            // Switch de Habilitar Corrección en Edición
                            if (formState.esEdicion) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "¿Habilitar Edición de Ubicación?",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IosLabelPrimary
                                        )
                                        Text(
                                            text = "Activar para reposicionar el pin del local",
                                            fontSize = 10.sp,
                                            color = IosLabelSecondary
                                        )
                                    }

                                    Switch(
                                        checked = isGpsEditingEnabled,
                                        onCheckedChange = { isGpsEditingEnabled = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IosSystemBlue)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Arrastre el mapa o toque un punto para colocar el pin:", fontSize = 12.sp, color = IosLabelSecondary)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Mini Mapa OSM Embebido en el Formulario (Alto Aumentado: 280.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.8.dp, IosBorderSeparator, RoundedCornerShape(10.dp))
                            ) {
                                if (loc != null) {
                                    androidx.compose.ui.viewinterop.AndroidView(
                                        factory = { ctx ->
                                            org.osmdroid.views.MapView(ctx).apply {
                                                layoutParams = android.view.ViewGroup.LayoutParams(
                                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                                clipToOutline = true
                                                setMultiTouchControls(true)
                                                zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                                                isTilesScaledToDpi = true
                                                controller.setZoom(19.5)
                                                val startPoint = org.osmdroid.util.GeoPoint(loc!!.latitude, loc!!.longitude)
                                                controller.setCenter(startPoint)
                                                onResume()

                                                // Marker 1: Ubicación Original de Referencia (Ámbar) en Modo Edición
                                                if (originalLoc != null) {
                                                    val origMarker = org.osmdroid.views.overlay.Marker(this).apply {
                                                        position = org.osmdroid.util.GeoPoint(originalLoc.latitude, originalLoc.longitude)
                                                        title = "Ubicación Original"
                                                        snippet = "Referencia"
                                                        icon = getAmberPinMarkerDrawable(ctx)
                                                        setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
                                                    }
                                                    overlays.add(origMarker)
                                                }

                                                // Marker 2: Nueva Ubicación Seleccionada (Azul)
                                                val marker = org.osmdroid.views.overlay.Marker(this).apply {
                                                    position = startPoint
                                                    title = "Nueva Ubicación"
                                                    icon = getBluePinMarkerDrawable(ctx)
                                                    setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
                                                }
                                                overlays.add(marker)

                                                val mapEventsReceiver = object : org.osmdroid.events.MapEventsReceiver {
                                                    override fun singleTapConfirmedHelper(p: org.osmdroid.util.GeoPoint?): Boolean {
                                                        if (p != null && isGpsEditingEnabled) {
                                                            marker.position = p
                                                            viewModel.setManualLocation(p.latitude, p.longitude)
                                                            invalidate()
                                                        }
                                                        return true
                                                    }

                                                    override fun longPressHelper(p: org.osmdroid.util.GeoPoint?): Boolean {
                                                        if (p != null && isGpsEditingEnabled) {
                                                            marker.position = p
                                                            viewModel.setManualLocation(p.latitude, p.longitude)
                                                            invalidate()
                                                        }
                                                        return true
                                                    }
                                                }
                                                overlays.add(org.osmdroid.views.overlay.MapEventsOverlay(mapEventsReceiver))

                                                addMapListener(object : org.osmdroid.events.MapListener {
                                                    override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                                        if (isGpsEditingEnabled) {
                                                            val center = mapCenter as? org.osmdroid.util.GeoPoint
                                                            if (center != null) {
                                                                marker.position = center
                                                                viewModel.setManualLocation(center.latitude, center.longitude)
                                                            }
                                                        }
                                                        return true
                                                    }

                                                    override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean = false
                                                })

                                                setOnTouchListener { view, event ->
                                                    when (event.action) {
                                                        android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> {
                                                            if (isGpsEditingEnabled) {
                                                                view.parent?.requestDisallowInterceptTouchEvent(true)
                                                            }
                                                        }
                                                        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                                                            view.parent?.requestDisallowInterceptTouchEvent(false)
                                                        }
                                                    }
                                                    false
                                                }
                                            }
                                        },
                                        update = { mapView ->
                                            loc?.let { l ->
                                                val p = org.osmdroid.util.GeoPoint(l.latitude, l.longitude)
                                                mapView.overlays.filterIsInstance<org.osmdroid.views.overlay.Marker>()
                                                    .lastOrNull()?.position = p
                                                if (lastHandledTrigger != gpsTrigger && gpsTrigger > 0L) {
                                                    lastHandledTrigger = gpsTrigger
                                                    mapView.controller.setCenter(p)
                                                    mapView.controller.animateTo(p)
                                                }
                                                mapView.invalidate()
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = IosSystemAmber, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Cargando señal GPS...", fontSize = 12.sp, color = IosSystemAmber)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { viewModel.capturarGpsParaAlta() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Place, contentDescription = null, tint = IosSystemBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Recalcular GPS", fontSize = 13.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    val isPhotoValid = formState.photoCaptured && viewModel.activePhotoFile != null

                    val borderModifier = if (isPhotoValid) {
                        Modifier.border(1.dp, IosBorderSeparator, RoundedCornerShape(8.dp))
                    } else {
                        Modifier.border(1.dp, IosSystemAmber, RoundedCornerShape(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isPhotoValid) IosCardSurface else IosAmberSurfaceTint)
                            .then(borderModifier)
                            .padding(12.dp)
                    ) {
                        if (isPhotoValid) {
                            val activeFile = viewModel.activePhotoFile
                            val bitmap = remember(activeFile, activeFile?.lastModified(), activeFile?.length()) {
                                if (activeFile != null && activeFile.exists() && activeFile.length() > 0) {
                                    BitmapFactory.decodeFile(activeFile.absolutePath)?.asImageBitmap()
                                } else null
                            }
                            if (bitmap != null) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Fotografía de Fachada", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(IosGreenBackground)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("VÁLIDO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = "Fachada",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = { dispatchCameraCapture() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Repetir Fotografía", color = IosSystemBlue, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dispatchCameraCapture() }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(IosAmberBackground),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = IosSystemAmber, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Tomar Foto de Fachada", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary)
                                        Text("Fotografía de la fachada comercial", fontSize = 11.sp, color = IosLabelSecondary)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (!formState.esEdicion) IosAmberBackground else IosFillQuaternary)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (!formState.esEdicion) "REQUERIDO" else "OPCIONAL",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!formState.esEdicion) IosSystemAmber else IosLabelSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Barra Fija Inferior Glass
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        if (!isFormValid || formState.isSaving) return@Button
                        viewModel.guardarRegistro {
                            Toast.makeText(context, "Registro procesado con éxito", Toast.LENGTH_SHORT).show()
                            onSavedSuccessfully()
                        }
                    },
                    enabled = isFormValid && !formState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (formState.esEdicion) IosSystemPurple else IosSystemGreen,
                        disabledContainerColor = IosFillQuaternary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    if (formState.isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(
                            text = if (formState.esEdicion) "Guardar Edición de Cliente" else "Registrar Alta Cliente",
                            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (isFormValid) Color.White else IosLabelSecondary)
                        )
                    }
                }
            }
        }
    }

    if (showCameraPreview) {
        val targetFile = remember(showCameraPreview) { viewModel.getOrCreatePrivatePhotoFile() }
        com.alvarosega.trackingventas.ui.camera.VisitaCameraPreview(
            targetFile = targetFile,
            onPhotoCaptured = {
                viewModel.processCapturedPhoto(sellerCode) {
                    showCameraPreview = false
                }
            },
            onClose = {
                showCameraPreview = false
            }
        )
    }
}

@Composable
private fun GlassSectionContainer(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(IosSystemBlue)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosSystemBlue,
                    letterSpacing = 0.6.sp
                )
            )
        }
        content()
    }
}

// From Uiverse.io by glisovic01 - https://uiverse.io/glisovic01/stale-chipmunk-33
// MIT License, Copyright (c) glisovic01 (Filip Glišović)
@Composable
private fun AppleProFieldContainer(
    label: String,
    isMandatory: Boolean,
    isValid: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val needsAttention = isMandatory && !isValid

    val borderModifier = if (needsAttention) {
        Modifier.border(1.dp, IosSystemRed.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    } else {
        Modifier.border(0.9.dp, Color(0x99FFFFFF), RoundedCornerShape(10.dp))
    }

    val backgroundColor = if (needsAttention) Color(0x28B9382C) else Color(0x4DFFFFFF)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .then(borderModifier)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMandatory) label.uppercase() else "${label.uppercase()} (OPCIONAL)",
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                color = if (needsAttention) IosSystemRed else IosSystemBlue,
                fontWeight = FontWeight.Bold
            )

            if (isMandatory) {
                if (!isValid) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(IosColors.SystemRedLight)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "REQUERIDO",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemRed
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(IosGreenBackground)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "VÁLIDO",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemGreen
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        content()
    }
}

private fun getBluePinMarkerDrawable(context: android.content.Context): android.graphics.drawable.Drawable {
    val width = 48
    val height = 60
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val pinColor = 0xFF007AFF.toInt()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = pinColor
        style = android.graphics.Paint.Style.FILL
    }

    val path = android.graphics.Path().apply {
        moveTo(width / 2f - 18f, 24f)
        lineTo(width / 2f + 18f, 24f)
        lineTo(width / 2f, height.toFloat())
        close()
    }

    canvas.drawCircle(width / 2f, 22f, 20f, paint)
    canvas.drawPath(path, paint)

    val centerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawCircle(width / 2f, 22f, 8f, centerPaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

private fun getAmberPinMarkerDrawable(context: android.content.Context): android.graphics.drawable.Drawable {
    val width = 48
    val height = 60
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val pinColor = 0xFFB25E00.toInt()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = pinColor
        style = android.graphics.Paint.Style.FILL
    }

    val path = android.graphics.Path().apply {
        moveTo(width / 2f - 18f, 24f)
        lineTo(width / 2f + 18f, 24f)
        lineTo(width / 2f, height.toFloat())
        close()
    }

    canvas.drawCircle(width / 2f, 22f, 20f, paint)
    canvas.drawPath(path, paint)

    val centerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawCircle(width / 2f, 22f, 8f, centerPaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}
