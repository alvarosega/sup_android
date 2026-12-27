package com.alvarosega.trackingventas.innovaciones.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard

private val IosSystemBlue = IosColors.SystemBlue
private val IosSystemGreen = IosColors.SystemGreen
private val IosSystemAmber = IosColors.SystemAmber
private val IosLabelPrimary = IosColors.LabelPrimary
private val IosLabelSecondary = IosColors.LabelSecondary

@Composable
fun InnovacionesScreen(
    viewModel: InnovacionesViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val mesActual by viewModel.mesActual.collectAsState()
    val innovaciones by viewModel.innovaciones.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val marcas by viewModel.marcas.collectAsState()
    val selectedMarca by viewModel.selectedMarca.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val cachedModelIds by viewModel.cachedModelIds.collectAsState()
    val downloadingModels by viewModel.downloadingModels.collectAsState()
    val uncached3dCount by viewModel.uncached3dCount.collectAsState()
    val isBatchPrefetching by viewModel.isBatchPrefetching.collectAsState()
    val batchPrefetchStatus by viewModel.batchPrefetchStatus.collectAsState()
    val active3dViewer by viewModel.active3dViewer.collectAsState()
    val activeImageViewer by viewModel.activeImageViewer.collectAsState()
    val imageViewerWifiNotice by viewModel.imageViewerWifiNotice.collectAsState()
    val statusToast by viewModel.statusToast.collectAsState()

    LaunchedEffect(statusToast) {
        statusToast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // Diálogo de Visor 3D interactivo (Filament local 0 bytes de red)
    active3dViewer?.let { (item, file) ->
        Innovacion3DViewerDialog(
            item = item,
            modelFile = file,
            onDismiss = { viewModel.close3dViewer() },
            onSwitchToImage = if (item.hasImage) {
                { viewModel.onOpenImageDetail(item) }
            } else {
                null
            }
        )
    }

    // Diálogo de Visor de Imagen ampliable + detalle comercial
    activeImageViewer?.let { item ->
        InnovacionImageViewerDialog(
            item = item,
            is3dCached = cachedModelIds.contains(item.id),
            wifiNotice = imageViewerWifiNotice,
            onDismiss = { viewModel.closeImageViewer() },
            onOpen3d = if (item.hasValid3dModel) {
                {
                    viewModel.closeImageViewer()
                    viewModel.onOpen3dModel(item)
                }
            } else {
                null
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Barra Superior Glass
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .glassBar()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateBack() }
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
                    text = "Inicio",
                    style = TextStyle(fontSize = 15.sp, color = IosSystemBlue)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Innovaciones",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                )
                mesActual?.takeIf { it.isNotBlank() }?.let { mes ->
                    Text(
                        text = "Campaña $mes",
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = IosSystemBlue)
                    )
                }
            }

            Box(
                modifier = Modifier.width(56.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        color = IosSystemBlue,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = !isLoading,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar innovaciones",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Buscador local instantáneo (0 bytes de red)
            if (totalCount > 2 || searchQuery.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .glassCard(shape = RoundedCornerShape(14.dp), elevation = 2.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = IosSystemBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar lanzamiento, marca o categoría...",
                                style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = IosLabelPrimary
                            ),
                            cursorBrush = SolidColor(IosSystemBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.onSearchQueryChange("") },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Limpiar",
                                tint = IosLabelSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Chips de filtro rápido por Marca (local en memoria)
            if (marcas.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "marca_all") {
                        BrandFilterPill(
                            label = "Todas ($totalCount)",
                            selected = selectedMarca == null,
                            onClick = { viewModel.selectMarca(null) }
                        )
                    }
                    items(items = marcas, key = { "marca_$it" }) { marca ->
                        BrandFilterPill(
                            label = marca,
                            selected = selectedMarca == marca,
                            onClick = { viewModel.selectMarca(marca) }
                        )
                    }
                }
            }

            // Botón dedicado para descargar modelos 3D pendientes SOLO con WiFi
            if (uncached3dCount > 0 || isBatchPrefetching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(IosColors.SystemBlueLight)
                        .border(0.8.dp, IosSystemBlue.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBatchPrefetching) { viewModel.downloadAll3dOnWifi() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBatchPrefetching) {
                                batchPrefetchStatus ?: "Descargando modelos 3D con WiFi..."
                            } else {
                                "Descargar modelos 3D con WiFi ($uncached3dCount)"
                            },
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosSystemBlue
                            )
                        )
                        Text(
                            text = "Nunca usa datos móviles · Quedan disponibles 100% offline",
                            style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary)
                        )
                    }
                    if (isBatchPrefetching) {
                        CircularProgressIndicator(
                            color = IosSystemBlue,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosSystemBlue)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Solo WiFi",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Contenido principal
            when {
                isLoading && totalCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IosSystemBlue)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Cargando lanzamientos del mes...",
                                style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary)
                            )
                        }
                    }
                }

                errorMessage != null && totalCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "No se pudieron cargar las innovaciones",
                                style = TextStyle(fontSize = 13.5.sp, color = IosLabelSecondary),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { viewModel.refresh() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue)
                            ) {
                                Text("Reintentar", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                innovaciones.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSubtleCard(shape = RoundedCornerShape(18.dp))
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (totalCount == 0) {
                                    "Sin innovaciones vigentes"
                                } else {
                                    "Sin coincidencias para tu búsqueda"
                                },
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosLabelPrimary
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (totalCount == 0) {
                                    "Cuando se publiquen lanzamientos o productos foco del mes aparecerán aquí."
                                } else {
                                    "Prueba limpiando el filtro o cambiando el término de búsqueda."
                                },
                                style = TextStyle(fontSize = 12.5.sp, color = IosLabelSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        items(
                            items = innovaciones,
                            key = { "innov_${it.id}" }
                        ) { item ->
                            InnovacionCard(
                                item = item,
                                is3dCached = cachedModelIds.contains(item.id),
                                downloadProgress = downloadingModels[item.id],
                                onCardClick = {
                                    if (item.hasImage) {
                                        viewModel.onOpenImageDetail(item)
                                    } else if (item.hasValid3dModel) {
                                        viewModel.onOpen3dModel(item)
                                    } else {
                                        viewModel.onOpenImageDetail(item)
                                    }
                                },
                                onOpen3dClick = { viewModel.onOpen3dModel(item) },
                                onCancelDownload = { viewModel.cancelModelDownload(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) Modifier.background(IosSystemBlue)
                else Modifier.glassSubtleCard(shape = RoundedCornerShape(12.dp))
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else IosLabelPrimary
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun InnovacionCard(
    item: InnovacionDto,
    is3dCached: Boolean,
    downloadProgress: Float?,
    onCardClick: () -> Unit,
    onOpen3dClick: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val context = LocalContext.current
    val sizeText = remember(item.modelo3dSizeBytes) {
        InnovacionModelCacheManager.formatBytes(item.modelo3dSizeBytes)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
            .clickable { onCardClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabecera visual: Fotografía (Coil con caché en disco) o placeholder limpio "Modelo 3D"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFEAF0F8))
        ) {
            if (item.hasImage) {
                val cacheKey = "${item.imagenUrl}_${item.updatedAt.orEmpty()}"
                val request = remember(cacheKey) {
                    ImageRequest.Builder(context)
                        .data(item.imagenUrl)
                        .memoryCacheKey(cacheKey)
                        .diskCacheKey(cacheKey)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = item.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (item.tieneModelo3d) {
                // Placeholder limpio de "Modelo 3D" cuando imagen_url == null
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFDDE9FA), Color(0xFFEFF4FC), Color(0xFFD6E4F8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(IosSystemBlue.copy(alpha = 0.14f))
                                .border(1.2.dp, IosSystemBlue.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "3D",
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IosSystemBlue,
                                    letterSpacing = 1.sp
                                )
                            )
                        }
                        Text(
                            text = "Modelo 3D interactivo",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosSystemBlue
                            )
                        )
                        if (sizeText.isNotEmpty() && !is3dCached) {
                            Text(
                                text = "Descarga bajo demanda · $sizeText",
                                style = TextStyle(fontSize = 11.sp, color = IosLabelSecondary)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.marca?.takeIf { it.isNotBlank() } ?: "Innovación",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = IosLabelSecondary)
                    )
                }
            }

            // Badges superiores (Destacado + 3D)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (item.destacado) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(IosSystemAmber)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Destacado",
                            style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                }
            }

            if (item.tieneModelo3d) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (is3dCached) IosSystemGreen else IosSystemBlue)
                        .border(0.6.dp, Color(0x80FFFFFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (is3dCached) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = if (is3dCached) "3D Offline" else "3D",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.4.sp
                        )
                    )
                }
            }
        }

        // Título, marca y categoría
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val brandAndCategory = listOfNotNull(
                item.marca?.trim()?.takeIf { it.isNotEmpty() },
                item.categoria?.trim()?.takeIf { it.isNotEmpty() }
            ).joinToString(" · ")

            if (brandAndCategory.isNotEmpty()) {
                Text(
                    text = brandAndCategory.uppercase(),
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosSystemBlue,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = item.titulo,
                style = TextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosLabelPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!item.descripcion.isNullOrBlank()) {
                Text(
                    text = item.descripcion.trim(),
                    style = TextStyle(fontSize = 12.5.sp, color = IosLabelSecondary),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Precios Lista y Marcaje
        if (item.precioLista != null || item.precioMarcaje != null) {
            InnovacionPricesRow(
                precioLista = item.precioLista,
                precioMarcaje = item.precioMarcaje
            )
        }

        // Acción 3D bajo demanda (con barra de progreso durante descarga)
        if (item.hasValid3dModel) {
            if (downloadProgress != null) {
                val pct = (downloadProgress * 100f).toInt().coerceIn(0, 100)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IosColors.SystemBlueLight)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeSuffix = if (sizeText.isNotEmpty()) " ($sizeText)" else ""
                        Text(
                            text = "Descargando modelo 3D$sizeSuffix · $pct%",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosSystemBlue
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Cancelar",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosColors.SystemRed
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onCancelDownload() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = IosSystemBlue,
                        trackColor = Color.White.copy(alpha = 0.7f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpen3dClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (is3dCached) IosSystemGreen else IosSystemBlue
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        val buttonText = when {
                            is3dCached -> "Ver en 3D (Offline)"
                            sizeText.isNotEmpty() -> "Ver en 3D (WiFi · $sizeText)"
                            else -> "Ver en 3D (Solo WiFi)"
                        }
                        Text(
                            text = buttonText,
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }

                    if (item.hasImage) {
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosColors.FillQuaternary)
                                .clickable { onCardClick() }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Ver Foto",
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosLabelPrimary
                                )
                            )
                        }
                    }
                }
            }
        } else if (item.hasImage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Tocar para ampliar foto y detalle ›",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosSystemBlue
                    )
                )
            }
        }
    }
}
