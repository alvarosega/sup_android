package com.alvarosega.trackingventas.innovaciones.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassInputField
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassPillButton
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
import com.alvarosega.trackingventas.ui.theme.glassTintedButton
import com.alvarosega.trackingventas.ui.theme.tabular

private val IosSystemBlue get() = IosColors.SystemBlue
private val IosSystemAmber get() = IosColors.SystemAmber
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary

@Composable
fun InnovacionesScreen(
    viewModel: InnovacionesViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    val mesActual by viewModel.mesActual.collectAsState()
    val innovaciones by viewModel.innovaciones.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val marcas by viewModel.marcas.collectAsState()
    val selectedMarca by viewModel.selectedMarca.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val activeGalleryItem by viewModel.activeGalleryItem.collectAsState()
    val statusToast by viewModel.statusToast.collectAsState()

    LaunchedEffect(statusToast) {
        statusToast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // Galería carrusel horizontal con zoom táctil (1:N fotos)
    activeGalleryItem?.let { item ->
        InnovacionImageViewerDialog(
            item = item,
            onDismiss = { viewModel.closeGallery() }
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
        NexoTopBar(
            title = "Innovaciones",
            subtitle = mesActual?.takeIf { it.isNotBlank() }?.let { "Campaña $it" },
            onNavigateBack = onNavigateBack,
            actions = {
                NexoGlassCircleButton(
                    onClick = { viewModel.refresh() },
                    contentDescription = "Actualizar innovaciones",
                    icon = Icons.Default.Refresh,
                    tint = IosSystemBlue,
                    enabled = !isLoading,
                    isLoading = isRefreshing
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Buscador local instantáneo en memoria (0 bytes de red)
            if (totalCount > 2 || searchQuery.isNotEmpty()) {
                NexoGlassInputField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    placeholder = "Buscar producto, marca, categoría o código...",
                    leadingIcon = Icons.Default.Search,
                    trailingContent = if (searchQuery.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(IosColors.FillQuaternary)
                                    .clickable { viewModel.onSearchQueryChange("") },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpiar",
                                    tint = IosLabelSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    } else null
                )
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

            // Contenido principal
            when {
                isLoading && totalCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = IosSystemBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Cargando lanzamientos del mes...",
                                style = TextStyle(fontSize = 13.5.sp, color = IosLabelSecondary)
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
                                .glassCard(shape = RoundedCornerShape(24.dp))
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "No se pudieron cargar las innovaciones",
                                style = TextStyle(fontSize = 13.5.sp, color = IosLabelSecondary),
                                textAlign = TextAlign.Center
                            )
                            NexoGlassButton(
                                text = "Reintentar",
                                tintColor = IosSystemBlue,
                                onClick = { viewModel.refresh() }
                            )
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
                                .glassSubtleCard(shape = RoundedCornerShape(22.dp))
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
                                    fontWeight = FontWeight.SemiBold,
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
                                onCardClick = { viewModel.onOpenGallery(item) }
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
            .height(32.dp)
            .then(
                if (selected) {
                    Modifier.glassTintedButton(
                        accentStart = IosSystemBlue,
                        accentEnd = IosSystemBlue.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(50)
                    )
                } else {
                    Modifier.glassPillButton(shape = RoundedCornerShape(50))
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else IosLabelPrimary
            ).tabular(),
            maxLines = 1
        )
    }
}

@Composable
private fun InnovacionCard(
    item: InnovacionDto,
    onCardClick: () -> Unit
) {
    val context = LocalContext.current
    val firstFoto = remember(item.id, item.fotos) { item.orderedFotos.firstOrNull() }
    val photoCount = item.effectiveTotalFotos

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(22.dp))
            .clickable { onCardClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabecera visual: Primera foto del producto (Coil con caché en disco -> 0 bytes offline)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(IosColors.FillQuaternary)
        ) {
            if (firstFoto != null) {
                val cacheKey = "${firstFoto.photoUrl}_${item.updatedAt.orEmpty()}"
                val request = remember(cacheKey) {
                    ImageRequest.Builder(context)
                        .data(firstFoto.photoUrl)
                        .memoryCacheKey(cacheKey)
                        .diskCacheKey(cacheKey)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = firstFoto.caption?.takeIf { it.isNotBlank() } ?: item.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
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

            // Badge Destacado (arriba izquierda)
            if (item.destacado) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(IosSystemAmber)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Destacado",
                        style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                }
            }

            // Badge con total_fotos (arriba derecha)
            if (photoCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x990B1220))
                        .border(0.5.dp, Color(0x66FFFFFF), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (photoCount == 1) "1 foto" else "$photoCount fotos",
                        style = TextStyle(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        ).tabular()
                    )
                }
            }

            // Caption de la foto principal (abajo izquierda)
            firstFoto?.caption?.trim()?.takeIf { it.isNotEmpty() }?.let { cap ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x990B1220))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = cap,
                        style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Título, marca, categoría y código de barras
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
                    fontWeight = FontWeight.SemiBold,
                    color = IosLabelPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            item.codigoBarra?.trim()?.takeIf { it.isNotEmpty() }?.let { ean ->
                Text(
                    text = "EAN: $ean",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    ).tabular()
                )
            }

            if (!item.descripcion.isNullOrBlank()) {
                Text(
                    text = item.descripcion.trim(),
                    style = TextStyle(fontSize = 12.5.sp, color = IosLabelSecondary),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Precios Lista y Marcaje en vivo
        if (item.precioLista != null || item.precioMarcaje != null) {
            InnovacionPricesRow(
                precioLista = item.precioLista,
                precioMarcaje = item.precioMarcaje
            )
        }
    }
}
