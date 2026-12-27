package com.alvarosega.trackingventas.innovaciones.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionFotoDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.glassBar
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Galería carrusel horizontal (`HorizontalPager`) con zoom táctil (pinch-to-zoom, arrastre
 * y doble toque) para las múltiples fotografías (1:N) de una innovación.
 *
 * Usa Coil con caché en disco habilitado (`CachePolicy.ENABLED`) para que, una vez vistas,
 * todas las fotos carguen 100% offline al instante (0 bytes de red).
 */
@Composable
fun InnovacionImageViewerDialog(
    item: InnovacionDto,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fotos = remember(item.id, item.fotos, item.updatedAt) { item.orderedFotos }
    val pageCount = fotos.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    var currentScale by remember { mutableFloatStateOf(1f) }
    var currentOffset by remember { mutableStateOf(Offset.Zero) }

    // Restablecer zoom al deslizar a otra fotografía
    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
        currentOffset = Offset.Zero
    }

    val currentFoto: InnovacionFotoDto? = fotos.getOrNull(pagerState.currentPage)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E131B))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Barra superior con título, marca/categoría y contador de fotos (ej. 1 / 3)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .background(Color(0xCC121822))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = item.titulo,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = listOfNotNull(
                        item.marca?.trim()?.takeIf { it.isNotEmpty() },
                        item.categoria?.trim()?.takeIf { it.isNotEmpty() }
                    ).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = TextStyle(fontSize = 11.5.sp, color = Color(0xFFB8C4D4)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (fotos.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x33FFFFFF))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${fotos.size}",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar galería",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Área principal del carrusel horizontal con soporte de zoom táctil
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                if (fotos.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = currentScale <= 1.02f,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val foto = fotos[page]
                        val isCurrentPage = page == pagerState.currentPage
                        val pageScale = if (isCurrentPage) currentScale else 1f
                        val pageOffset = if (isCurrentPage) currentOffset else Offset.Zero

                        val cacheKey = "${foto.photoUrl}_${item.updatedAt.orEmpty()}"
                        val request = remember(cacheKey) {
                            ImageRequest.Builder(context)
                                .data(foto.photoUrl)
                                .memoryCacheKey(cacheKey)
                                .diskCacheKey(cacheKey)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .crossfade(true)
                                .build()
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(page) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (currentScale > 1.05f) {
                                                currentScale = 1f
                                                currentOffset = Offset.Zero
                                            } else {
                                                currentScale = 2.5f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(page) {
                                    // Pinch-to-zoom con 2 dedos siempre activo; pan con 1 dedo solo si hay zoom > 1x
                                    // para que HorizontalPager deslice libremente entre fotos sin interferencias.
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val pointerCount = event.changes.count { it.pressed }
                                            if (pointerCount >= 2) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                                if (zoomChange != 1f || centroidSize > 0f) {
                                                    val newScale = (currentScale * zoomChange).coerceIn(1f, 4f)
                                                    currentScale = newScale
                                                    if (newScale <= 1.02f) {
                                                        currentOffset = Offset.Zero
                                                    } else {
                                                        val maxOffset = (newScale - 1f) * 520f
                                                        currentOffset = Offset(
                                                            x = (currentOffset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                                            y = (currentOffset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                                        )
                                                    }
                                                    event.changes.forEach { change ->
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            } else if (currentScale > 1.02f) {
                                                val panChange = event.calculatePan()
                                                if (panChange != Offset.Zero) {
                                                    val maxOffset = (currentScale - 1f) * 520f
                                                    currentOffset = Offset(
                                                        x = (currentOffset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                                        y = (currentOffset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                                    )
                                                    event.changes.forEach { change ->
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = request,
                                contentDescription = foto.caption?.takeIf { it.isNotBlank() } ?: item.titulo,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = pageScale,
                                        scaleY = pageScale,
                                        translationX = pageOffset.x,
                                        translationY = pageOffset.y
                                    )
                            )
                        }
                    }

                    // Píldora superior de ayuda táctil
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x88000000))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        val hintText = when {
                            currentScale > 1.05f -> "Doble toque para restablecer zoom"
                            fotos.size > 1 -> "Desliza para ver más fotos · Pellizca o doble toque para zoom"
                            else -> "Pellizca o toca dos veces para ampliar"
                        }
                        Text(
                            text = hintText,
                            style = TextStyle(fontSize = 11.sp, color = Color(0xFFE0E6EE))
                        )
                    }

                    // Caption de la fotografía activa + tira de miniaturas cuando hay múltiples fotos
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val caption = currentFoto?.caption?.trim()?.takeIf { it.isNotEmpty() }
                        if (caption != null) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xB3000000))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = caption,
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (fotos.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                itemsIndexed(
                                    items = fotos,
                                    key = { idx, foto -> "thumb_${foto.id}_$idx" }
                                ) { idx, foto ->
                                    val isSelected = idx == pagerState.currentPage
                                    val thumbCacheKey = "${foto.photoUrl}_${item.updatedAt.orEmpty()}"
                                    val thumbReq = remember(thumbCacheKey) {
                                        ImageRequest.Builder(context)
                                            .data(foto.photoUrl)
                                            .memoryCacheKey(thumbCacheKey)
                                            .diskCacheKey(thumbCacheKey)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .build()
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 0.8.dp,
                                                color = if (isSelected) IosColors.SystemBlue else Color(0x66FFFFFF),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                scope.launch {
                                                    pagerState.animateScrollToPage(idx)
                                                }
                                            }
                                    ) {
                                        AsyncImage(
                                            model = thumbReq,
                                            contentDescription = foto.caption ?: "Foto ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Sin fotografías disponibles",
                        style = TextStyle(fontSize = 14.sp, color = Color(0xFFB8C4D4))
                    )
                }
            }

            // Panel inferior con precios en vivo, código de barras, vigencia y descripción
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InnovacionPricesRow(
                    precioLista = item.precioLista,
                    precioMarcaje = item.precioMarcaje
                )

                val metaLine = listOfNotNull(
                    item.codigoBarra?.trim()?.takeIf { it.isNotEmpty() }?.let { "EAN: $it" },
                    formatVigencia(item.fechaInicio, item.fechaFin, item.mesCampana)
                ).joinToString("  ·  ")

                if (metaLine.isNotEmpty()) {
                    Text(
                        text = metaLine,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.SystemBlue
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!item.descripcion.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = item.descripcion.trim(),
                            style = TextStyle(fontSize = 13.sp, color = IosColors.LabelSecondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InnovacionPricesRow(
    precioLista: Double?,
    precioMarcaje: Double?
) {
    val listaText = precioLista?.let { "Bs. ${String.format(Locale.US, "%.2f", it)}" } ?: "-"
    val marcajeText = precioMarcaje?.let { "Bs. ${String.format(Locale.US, "%.2f", it)}" } ?: "-"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(IosColors.FillQuaternary)
                .border(0.5.dp, IosColors.BorderSubtle.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lista",
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = IosColors.LabelSecondary)
            )
            Text(
                text = listaText,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (precioLista != null) IosColors.LabelPrimary else IosColors.LabelSecondary
                )
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (precioMarcaje != null) IosColors.SystemBlue.copy(alpha = 0.10f) else IosColors.FillQuaternary)
                .border(
                    0.5.dp,
                    if (precioMarcaje != null) IosColors.SystemBlue.copy(alpha = 0.25f) else IosColors.BorderSubtle.copy(alpha = 0.35f),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Marcaje",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (precioMarcaje != null) IosColors.SystemBlue else IosColors.LabelSecondary
                )
            )
            Text(
                text = marcajeText,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (precioMarcaje != null) IosColors.SystemBlue else IosColors.LabelSecondary
                )
            )
        }
    }
}

internal fun formatVigencia(
    fechaInicio: String?,
    fechaFin: String?,
    mesCampana: String?
): String? {
    val start = fechaInicio?.trim()?.takeIf { it.isNotEmpty() }
    val end = fechaFin?.trim()?.takeIf { it.isNotEmpty() }
    val mes = mesCampana?.trim()?.takeIf { it.isNotEmpty() }
    return when {
        start != null && end != null -> "Vigencia: $start al $end"
        mes != null -> "Campaña: $mes"
        else -> null
    }
}
