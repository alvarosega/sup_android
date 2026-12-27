package com.alvarosega.trackingventas.ui.camera

import android.util.Log
import android.util.Size
import android.view.ViewGroup
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.util.Locale

private val CameraGlassFill = Brush.verticalGradient(
    colors = listOf(Color(0x6E0B1324), Color(0x5209101E))
)
private val CameraGlassBorder = Brush.linearGradient(
    colors = listOf(Color(0x70FFFFFF), Color(0x26FFFFFF))
)
private val CameraFlashActiveColor = Color(0xFFFFD36E)

@Composable
fun VisitaCameraPreview(
    targetFile: File,
    title: String = "CÁMARA DE EVIDENCIA",
    onPhotoCaptured: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var boundCamera: Camera? by remember { mutableStateOf(null) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isFlashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                boundCamera?.cameraControl?.enableTorch(false)
                val cameraProvider = ProcessCameraProvider.getInstance(context).get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                Log.e("CameraX", "Error liberando cámara en onDispose", e)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1280, 960),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setResolutionSelector(resolutionSelector)
                        .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                        .setJpegQuality(80)
                        .build()

                    imageCapture = capture

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            capture
                        )
                        boundCamera = camera
                        hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                    } catch (e: Exception) {
                        Log.e("CameraX", "Fallo al vincular cámara", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Barra superior Liquid Glass: Cerrar · Etiqueta de evidencia · Flash
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CameraGlassFill)
                    .border(0.6.dp, CameraGlassBorder, CircleShape)
                    .clickable(enabled = !isCapturing) {
                        boundCamera?.cameraControl?.enableTorch(false)
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar cámara",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CameraGlassFill)
                    .border(0.6.dp, CameraGlassBorder, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.trim().ifBlank { "CÁMARA DE EVIDENCIA" }.uppercase(Locale.getDefault()),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (hasFlashUnit) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFlashEnabled) {
                                Brush.verticalGradient(
                                    listOf(
                                        CameraFlashActiveColor.copy(alpha = 0.30f),
                                        CameraFlashActiveColor.copy(alpha = 0.16f)
                                    )
                                )
                            } else {
                                CameraGlassFill
                            }
                        )
                        .border(
                            width = 0.6.dp,
                            brush = if (isFlashEnabled) {
                                Brush.linearGradient(
                                    listOf(
                                        CameraFlashActiveColor.copy(alpha = 0.85f),
                                        CameraFlashActiveColor.copy(alpha = 0.35f)
                                    )
                                )
                            } else {
                                CameraGlassBorder
                            },
                            shape = CircleShape
                        )
                        .clickable(enabled = !isCapturing) {
                            val next = !isFlashEnabled
                            isFlashEnabled = next
                            imageCapture?.flashMode = if (next) {
                                ImageCapture.FLASH_MODE_ON
                            } else {
                                ImageCapture.FLASH_MODE_OFF
                            }
                            runCatching { boundCamera?.cameraControl?.enableTorch(next) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    FlashToggleGlyph(
                        enabled = isFlashEnabled,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }
        }

        // Disparador Liquid Glass inferior
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
                .align(Alignment.BottomCenter)
        ) {
            if (isCapturing) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(CameraGlassFill)
                        .border(1.dp, CameraGlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(CameraGlassFill)
                        .border(1.5.dp, Color.White.copy(alpha = 0.88f), CircleShape)
                        .padding(6.dp)
                        .clickable {
                            val capture = imageCapture ?: return@clickable
                            isCapturing = true

                            val outputOptions = ImageCapture.OutputFileOptions
                                .Builder(targetFile)
                                .build()

                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                                        onPhotoCaptured()
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isCapturing = false
                                        Log.e("CameraX", "Error al capturar foto", exception)
                                        Toast.makeText(
                                            context,
                                            "Error al tomar foto: ${exception.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashToggleGlyph(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.24f, h * 0.54f)
            lineTo(w * 0.49f, h * 0.54f)
            lineTo(w * 0.41f, h * 0.92f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.51f, h * 0.44f)
            close()
        }
        val tint = if (enabled) CameraFlashActiveColor else Color.White.copy(alpha = 0.88f)
        drawPath(
            path = bolt,
            color = tint,
            style = if (enabled) Fill else Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        if (!enabled) {
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(w * 0.16f, h * 0.16f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
