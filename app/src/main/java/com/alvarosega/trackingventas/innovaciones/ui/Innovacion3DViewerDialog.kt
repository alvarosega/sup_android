package com.alvarosega.trackingventas.innovaciones.ui

import android.annotation.SuppressLint
import android.view.Choreographer
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Skybox
import com.google.android.filament.utils.Manipulator
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale

private object FilamentInitializer {
    @Volatile
    private var initialized = false

    fun ensureInitialized() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    Utils.init()
                    initialized = true
                }
            }
        }
    }
}

private class FilamentViewerHolder(
    val modelViewer: ModelViewer,
    val manipulator: Manipulator,
    val indirectLight: IndirectLight,
    val skybox: Skybox,
    val fillLight: Int,
    val rimLight: Int
) {
    private var cleanedUp = false

    fun resetCamera() {
        runCatching {
            manipulator.jumpToBookmark(manipulator.homeBookmark)
            modelViewer.transformToUnitCube()
        }
    }

    fun cleanupExtraResources() {
        if (cleanedUp) return
        cleanedUp = true
        runCatching {
            val engine = modelViewer.engine
            modelViewer.scene.indirectLight = null
            modelViewer.scene.skybox = null
            modelViewer.scene.removeEntities(intArrayOf(fillLight, rimLight))
            engine.destroyIndirectLight(indirectLight)
            engine.destroySkybox(skybox)
            engine.destroyEntity(fillLight)
            engine.destroyEntity(rimLight)
            EntityManager.get().destroy(fillLight)
            EntityManager.get().destroy(rimLight)
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun Innovacion3DViewerDialog(
    item: InnovacionDto,
    modelFile: File,
    onDismiss: () -> Unit,
    onSwitchToImage: (() -> Unit)? = null
) {
    var modelBuffer by remember(modelFile.absolutePath) { mutableStateOf<ByteBuffer?>(null) }
    var loadError by remember(modelFile.absolutePath) { mutableStateOf<String?>(null) }
    var isModelReady by remember(modelFile.absolutePath) { mutableStateOf(false) }
    var holderRef by remember { mutableStateOf<FilamentViewerHolder?>(null) }
    var expandDetails by remember { mutableStateOf(false) }

    // Cargar bytes del .glb local en Dispatchers.IO (0 bytes de red)
    LaunchedEffect(modelFile.absolutePath) {
        isModelReady = false
        loadError = null
        modelBuffer = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = modelFile.readBytes()
                ByteBuffer.wrap(bytes).apply { rewind() }
            }
        }
        loaded.onSuccess { buf ->
            modelBuffer = buf
        }.onFailure { err ->
            loadError = "No se pudo leer el modelo 3D local (${err.localizedMessage ?: "error"})"
        }
    }

    // Inyectar ByteBuffer en ModelViewer en Main Thread cuando ambos estén listos
    LaunchedEffect(holderRef, modelBuffer) {
        val holder = holderRef ?: return@LaunchedEffect
        val buffer = modelBuffer ?: return@LaunchedEffect
        runCatching {
            buffer.rewind()
            holder.modelViewer.loadModelGlb(buffer)
            holder.modelViewer.transformToUnitCube()
            isModelReady = true
        }.onFailure { err ->
            loadError = "Error renderizando modelo 3D (${err.localizedMessage ?: "formato incompatible"})"
        }
    }

    // Loop de renderizado 60fps vinculado al Lifecycle de la pantalla
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(holderRef, lifecycleOwner) {
        val holder = holderRef
        val choreographer = Choreographer.getInstance()
        var running = false
        val startTimeNanos = System.nanoTime()

        val frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!running || holder == null) return
                choreographer.postFrameCallback(this)
                runCatching {
                    val mv = holder.modelViewer
                    mv.animator?.let { anim ->
                        if (anim.animationCount > 0) {
                            val elapsedSeconds = (frameTimeNanos - startTimeNanos) / 1_000_000_000.0f
                            anim.applyAnimation(0, elapsedSeconds)
                            anim.updateBoneMatrices()
                        }
                    }
                    mv.render(frameTimeNanos)
                }
            }
        }

        fun startLoop() {
            if (!running && holder != null) {
                running = true
                choreographer.postFrameCallback(frameCallback)
            }
        }

        fun stopLoop() {
            if (running) {
                running = false
                choreographer.removeFrameCallback(frameCallback)
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startLoop()
                Lifecycle.Event.ON_PAUSE -> stopLoop()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startLoop()
        }

        onDispose {
            stopLoop()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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
                .background(Color(0xFFEDF1F7))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Barra superior Glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .glassBar()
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
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosColors.LabelPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = listOfNotNull(
                        item.marca?.takeIf { it.isNotBlank() },
                        item.categoria?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = TextStyle(fontSize = 11.5.sp, color = IosColors.LabelSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSwitchToImage != null && item.hasImage) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosColors.SystemBlueLight)
                                .clickable { onSwitchToImage() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Foto",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosColors.SystemBlue
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = { holderRef?.resetCamera() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Centrar vista 3D",
                            tint = IosColors.SystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(IosColors.FillQuaternary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar visor 3D",
                            tint = IosColors.LabelPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Viewport 3D nativo (Filament sobre TextureView)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (loadError == null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FilamentInitializer.ensureInitialized()
                            val textureView = TextureView(ctx)
                            val manipulator = Manipulator.Builder()
                                .targetPosition(0.0f, 0.0f, -4.0f)
                                .viewport(textureView.width.coerceAtLeast(1), textureView.height.coerceAtLeast(1))
                                .build(Manipulator.Mode.ORBIT)
                            val mv = ModelViewer(
                                textureView = textureView,
                                manipulator = manipulator
                            )

                            textureView.setOnTouchListener { _, event ->
                                mv.onTouchEvent(event)
                                true
                            }

                            val engine = mv.engine
                            val skybox = Skybox.Builder()
                                .color(0.92f, 0.94f, 0.97f, 1.0f)
                                .build(engine)
                            mv.scene.skybox = skybox

                            // Iluminación ambiental PBR tipo estudio (3 bandas SH) para evitar sombras negras
                            val studioSh = floatArrayOf(
                                // L00: luz ambiente cálida-neutra
                                0.92f, 0.93f, 0.96f,
                                // L1-1, L10 (cenital fuerte), L11
                                0.05f, 0.05f, 0.05f,
                                0.28f, 0.29f, 0.31f,
                                0.08f, 0.08f, 0.09f,
                                // L2 bandas suaves de relleno
                                0.02f, 0.02f, 0.02f,
                                0.03f, 0.03f, 0.03f,
                                0.06f, 0.06f, 0.06f,
                                0.02f, 0.02f, 0.02f,
                                0.03f, 0.03f, 0.03f
                            )
                            val indirectLight = IndirectLight.Builder()
                                .irradiance(3, studioSh)
                                .intensity(38_000.0f)
                                .build(engine)
                            mv.scene.indirectLight = indirectLight

                            // Luz de relleno frontal-lateral
                            val fillLight = EntityManager.get().create()
                            LightManager.Builder(LightManager.Type.DIRECTIONAL)
                                .color(0.98f, 0.99f, 1.0f)
                                .intensity(55_000.0f)
                                .direction(0.55f, -0.35f, -0.75f)
                                .castShadows(false)
                                .build(engine, fillLight)
                            mv.scene.addEntity(fillLight)

                            // Luz de contorno trasera (rim light) para resaltar bordes y empaques
                            val rimLight = EntityManager.get().create()
                            LightManager.Builder(LightManager.Type.DIRECTIONAL)
                                .color(0.92f, 0.96f, 1.0f)
                                .intensity(45_000.0f)
                                .direction(-0.6f, -0.4f, 0.7f)
                                .castShadows(false)
                                .build(engine, rimLight)
                            mv.scene.addEntity(rimLight)

                            val created = FilamentViewerHolder(
                                modelViewer = mv,
                                manipulator = manipulator,
                                indirectLight = indirectLight,
                                skybox = skybox,
                                fillLight = fillLight,
                                rimLight = rimLight
                            )
                            holderRef = created
                            textureView
                        },
                        onRelease = {
                            holderRef?.cleanupExtraResources()
                            holderRef = null
                        }
                    )
                }

                // Indicador de carga mientras se decodifica el .glb
                if (!isModelReady && loadError == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCCEDF1F7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IosColors.SystemBlue)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Preparando modelo 3D...",
                                style = TextStyle(fontSize = 13.sp, color = IosColors.LabelSecondary)
                            )
                        }
                    }
                }

                // Error si el .glb estuviera corrupto o incompatible
                if (loadError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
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
                                text = loadError ?: "",
                                style = TextStyle(fontSize = 13.5.sp, color = IosColors.LabelSecondary)
                            )
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IosColors.SystemBlue)
                            ) {
                                Text("Cerrar", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Píldora sutil de instrucciones gestuales
                if (isModelReady && loadError == null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xB8FFFFFF))
                            .border(0.6.dp, Color(0x60FFFFFF), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "360° Arrastra para rotar · Pellizca para zoom",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = IosColors.LabelSecondary
                            )
                        )
                    }
                }
            }

            // Panel inferior con detalle comercial y precios
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InnovacionPricesRow(
                    precioLista = item.precioLista,
                    precioMarcaje = item.precioMarcaje
                )

                val hasDesc = !item.descripcion.isNullOrBlank()
                val vigencia = formatVigencia(item.fechaInicio, item.fechaFin, item.mesCampana)

                if (hasDesc || vigencia != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (expandDetails) 150.dp else 56.dp)
                            .verticalScroll(rememberScrollState())
                            .clickable { expandDetails = !expandDetails }
                    ) {
                        if (vigencia != null) {
                            Text(
                                text = vigencia,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosColors.SystemBlue
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        val descripcionText = item.descripcion?.trim().orEmpty()
                        if (descripcionText.isNotEmpty()) {
                            Text(
                                text = descripcionText,
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    color = IosColors.LabelSecondary
                                ),
                                maxLines = if (expandDetails) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
