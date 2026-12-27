package com.alvarosega.trackingventas.ui.precios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.data.remote.dto.ProductoPrecioItem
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
import java.util.Locale

private val IosSystemBlue get() = IosColors.SystemBlue
private val IosLabelPrimary get() = IosColors.LabelPrimary
private val IosLabelSecondary get() = IosColors.LabelSecondary
private val IosFillQuaternary get() = IosColors.FillQuaternary

@Composable
fun PrecioProductosScreen(
    viewModel: PrecioProductosViewModel,
    onNavigateBack: () -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategoria by viewModel.selectedCategoria.collectAsState()
    val categorias by viewModel.categorias.collectAsState()
    val soloConPrecio by viewModel.soloConPrecio.collectAsState()
    val productos by viewModel.productos.collectAsState()
    val totalCatalogo by viewModel.totalCatalogo.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        NexoTopBar(
            title = "Precios",
            onNavigateBack = onNavigateBack,
            actions = {
                NexoGlassCircleButton(
                    onClick = { viewModel.refresh() },
                    contentDescription = "Actualizar catálogo",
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
            // Búsqueda instantánea en memoria (nombre, categoría o código de barras)
            NexoGlassInputField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                placeholder = "Nombre, categoría o código de barras...",
                leadingIcon = Icons.Default.Search,
                trailingContent = if (searchQuery.isNotEmpty()) {
                    {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(IosFillQuaternary)
                                .clickable { viewModel.onSearchQueryChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = IosLabelSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                } else null
            )

            // Chips de categorías (filtrado local instantáneo)
            if (categorias.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "cat_all") {
                        FilterPill(
                            label = "Todas",
                            selected = selectedCategoria == null,
                            onClick = { viewModel.selectCategoria(null) }
                        )
                    }
                    items(items = categorias, key = { "cat_$it" }) { categoria ->
                        FilterPill(
                            label = categoria,
                            selected = selectedCategoria == categoria,
                            onClick = { viewModel.selectCategoria(categoria) }
                        )
                    }
                }
            }

            // Filtro opcional: Solo con precio + contador local
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterPill(
                    label = "Solo con precio",
                    selected = soloConPrecio,
                    onClick = { viewModel.toggleSoloConPrecio() }
                )

                if (totalCatalogo > 0 && !isLoading) {
                    val countText = if (productos.size == totalCatalogo) {
                        "$totalCatalogo producto${if (totalCatalogo == 1) "" else "s"}"
                    } else {
                        "${productos.size} de $totalCatalogo"
                    }
                    Text(
                        text = countText,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosLabelSecondary
                        ).tabular()
                    )
                }
            }

            // Aviso no bloqueante si falla un refresh manual teniendo catálogo en memoria
            if (errorMessage != null && totalCatalogo > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSubtleCard(
                            shape = RoundedCornerShape(14.dp),
                            borderColor = IosColors.SystemOrange.copy(alpha = 0.45f)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = IosColors.SystemOrange,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Reintentar",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = IosSystemBlue,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.refresh() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Contenido principal
            when {
                isLoading && totalCatalogo == 0 -> {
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
                                text = "Descargando catálogo de precios...",
                                style = TextStyle(fontSize = 13.5.sp, color = IosLabelSecondary)
                            )
                        }
                    }
                }

                errorMessage != null && totalCatalogo == 0 -> {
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
                                text = errorMessage ?: "No se pudo cargar el catálogo",
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IosLabelSecondary
                                ),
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

                productos.isEmpty() -> {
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
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "No se encontraron productos para \"${searchQuery.trim()}\""
                                } else {
                                    "No hay productos que coincidan con los filtros seleccionados"
                                },
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IosLabelSecondary
                                ),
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        itemsIndexed(
                            items = productos,
                            key = { index, item -> "${index}_${item.codigoBarra.orEmpty()}_${item.producto}" }
                        ) { _, item ->
                            ProductoPrecioRowCard(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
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
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ProductoPrecioRowCard(item: ProductoPrecioItem) {
    val precioListaText = item.precioLista?.let {
        "Bs. ${String.format(Locale.US, "%.2f", it)}"
    } ?: "-"
    val precioMarcajeText = item.precioMarcaje?.let {
        "Bs. ${String.format(Locale.US, "%.2f", it)}"
    } ?: "-"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.producto,
                style = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IosLabelPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val metaParts = buildList {
                if (item.categoria.isNotBlank()) add(item.categoria)
                item.codigoBarra?.trim()?.takeIf { it.isNotEmpty() }?.let { add("Cód: $it") }
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    ).tabular(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Precio Lista
            Row(
                modifier = Modifier
                    .weight(1f)
                    .glassSubtleCard(shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lista",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    )
                )
                Text(
                    text = precioListaText,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.precioLista != null) IosLabelPrimary else IosLabelSecondary
                    ).tabular()
                )
            }

            // Precio Marcaje (PVP)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .glassSubtleCard(
                        shape = RoundedCornerShape(12.dp),
                        borderColor = if (item.precioMarcaje != null) {
                            IosSystemBlue.copy(alpha = 0.40f)
                        } else null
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
                        color = if (item.precioMarcaje != null) IosSystemBlue else IosLabelSecondary
                    )
                )
                Text(
                    text = precioMarcajeText,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.precioMarcaje != null) IosSystemBlue else IosLabelSecondary
                    ).tabular()
                )
            }
        }
    }
}
