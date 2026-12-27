package com.alvarosega.trackingventas.ui.precios

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.data.remote.dto.ProductoPrecioItem
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.glassSubtleCard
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
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Barra Superior Glass con botón Actualizar (ETag / 304)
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

            Text(
                text = "Precio Productos",
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
            )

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
                            contentDescription = "Actualizar catálogo",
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
            // Búsqueda instantánea en memoria (nombre, categoría o código de barras)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .glassCard(shape = RoundedCornerShape(14.dp), elevation = 3.dp)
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
                            text = "Nombre, categoría o código de barras...",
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
                        keyboardActions = KeyboardActions(
                            onSearch = { keyboardController?.hide() }
                        ),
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
                            contentDescription = "Limpiar búsqueda",
                            tint = IosLabelSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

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
                        )
                    )
                }
            }

            // Aviso no bloqueante si falla un refresh manual teniendo catálogo en memoria
            if (errorMessage != null && totalCatalogo > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IosColors.SystemOrangeLight)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = TextStyle(fontSize = 12.sp, color = IosColors.SystemOrange, fontWeight = FontWeight.Medium),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Reintentar",
                        style = TextStyle(fontSize = 12.sp, color = IosSystemBlue, fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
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
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IosSystemBlue)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Descargando catálogo de precios...",
                                style = TextStyle(fontSize = 13.sp, color = IosLabelSecondary)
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
                                .glassCard(shape = RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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

                productos.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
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

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) {
                    Modifier.background(IosSystemBlue)
                } else {
                    Modifier.glassSubtleCard(shape = RoundedCornerShape(12.dp))
                }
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
            .glassCard(shape = RoundedCornerShape(16.dp), elevation = 3.dp)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    text = metaParts.joinToString(" • "),
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosLabelSecondary
                    ),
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
                    .clip(RoundedCornerShape(10.dp))
                    .background(IosFillQuaternary)
                    .border(0.5.dp, IosColors.BorderSubtle.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                    )
                )
            }

            // Precio Marcaje (PVP)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (item.precioMarcaje != null) IosSystemBlue.copy(alpha = 0.10f)
                        else IosFillQuaternary
                    )
                    .border(
                        0.5.dp,
                        if (item.precioMarcaje != null) IosSystemBlue.copy(alpha = 0.25f)
                        else IosColors.BorderSubtle.copy(alpha = 0.35f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                    )
                )
            }
        }
    }
}
