package com.dinsy.foodscan.ui.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.data.rememberDeviceOrientation
import com.dinsy.foodscan.data.remote.OpenFoodFacts
import com.dinsy.foodscan.domain.DeviceOrientation
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import com.dinsy.foodscan.ml.IngredientMatcher
import com.dinsy.foodscan.ml.OcrEngine
import com.dinsy.foodscan.ui.components.FoodScanButton
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.result.ResultScreen
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch

@Composable
fun ScanScreen(
    history: ScanHistory,
    profile: AllergyProfile,
    onImmersiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var askedOnce by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        granted = it
        askedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!granted) {
            askedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (granted) {
        ScanContent(history, profile, onImmersiveChange, modifier)
    } else {
        // Modern Custom Permission Screen (No Material default card / button)
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(FoodScanTheme.colors.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FoodScanCard(
                modifier = Modifier.fillMaxWidth(),
                shapeRadius = 24.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(FoodScanTheme.colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = FoodScanTheme.colors.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = "Izin Kamera Diperlukan",
                        style = MaterialTheme.typography.headlineLarge,
                        color = FoodScanTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "FoodScan membutuhkan akses kamera untuk memindai label bahan komposisi pada kemasan makanan Anda secara langsung.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = FoodScanTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    FoodScanButton(
                        text = "Izinkan Kamera",
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (askedOnce) {
                        FoodScanButton(
                            text = "Buka Pengaturan Aplikasi",
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    )
                                )
                            },
                            isSecondary = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun ScanContent(
    history: ScanHistory,
    profile: AllergyProfile,
    onImmersiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = FoodScanTheme.colors
    val scope = rememberCoroutineScope()
    var processing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var barcodeMode by remember { mutableStateOf(false) }
    var showBarcodeInput by remember { mutableStateOf(false) }
    var barcodeInput by remember { mutableStateOf("") }

    LaunchedEffect(result != null) {
        onImmersiveChange(result != null)
    }

    val barcodeHandler = rememberUpdatedState(newValue = { raw: String ->
        if (!processing) {
            barcodeMode = false
            processing = true
            error = null
            scope.launch {
                val product = OpenFoodFacts.fetch(raw)
                if (product == null) {
                    error = "Produk belum ada di database Open Food Facts. Arahkan kamera ke label lalu tekan tombol pindai."
                    processing = false
                } else {
                    val matcher = IngredientMatcher(profile.selected)
                    val matches = matcher.personalize(
                        (product.matches + matcher.match(product.ingredientsText)).distinctBy { it.id }
                    )
                    val scan = ScanResult(
                        rawText = product.ingredientsText,
                        matches = matches,
                        source = ScanSource.OPEN_FOOD_FACTS,
                        productName = product.name,
                        barcode = product.barcode,
                        nutriScore = product.nutriScore,
                        novaGroup = product.novaGroup,
                        hasIngredients = product.ingredientsText.isNotBlank(),
                    )
                    history.add(scan)
                    result = scan
                    processing = false
                }
            }
        }
    })

    val currentResult = result
    if (currentResult != null) {
        ResultScreen(
            result = currentResult,
            modifier = modifier,
            onBack = { result = null },
            onScanAgain = { result = null },
        )
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val barcodeEnabled = rememberUpdatedState(barcodeMode)
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                )
                .build()
        )
    }
    val barcodeAnalyzer = remember {
        ImageAnalysis.Analyzer { proxy ->
            val media = proxy.image
            if (!barcodeEnabled.value || media == null) {
                proxy.close()
            } else {
                barcodeScanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                    .addOnSuccessListener { codes ->
                        codes.firstOrNull()?.rawValue?.let { barcodeHandler.value(it) }
                    }
                    .addOnCompleteListener { proxy.close() }
            }
        }
    }
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        }
    }
    val orientation by rememberDeviceOrientation()

    LaunchedEffect(barcodeMode) {
        controller.setEnabledUseCases(
            CameraController.IMAGE_CAPTURE or
                (if (barcodeMode) CameraController.IMAGE_ANALYSIS else 0)
        )
    }

    DisposableEffect(lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        controller.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(context), barcodeAnalyzer)
        onDispose {
            controller.clearImageAnalysisAnalyzer()
            barcodeScanner.close()
            controller.unbind()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        // Camera Preview
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    this.controller = controller
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
        )

        // Custom Scanner Viewfinder with sleek Corner Brackets HUD
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 30.dp)
                .padding(top = 120.dp, bottom = 240.dp)
        ) {
            ScannerReticle(
                modifier = Modifier.fillMaxSize(),
                isLevel = orientation.isLevel
            )
        }

        // Top header overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Pindai",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                text = if (barcodeMode) "Arahkan kamera ke barcode produk" else "Pindai label komposisi bahan",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                barcodeMode -> colors.primaryLight
                                orientation.isLevel -> colors.primaryLight
                                else -> colors.additive
                            }
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        barcodeMode -> "Mode barcode"
                        orientation.isLevel -> "Kamera sejajar"
                        else -> "Sejajarkan kamera"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        // Bottom control sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.surface)
                .border(
                    1.dp,
                    colors.border,
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScanModePill(
                    text = "Label",
                    selected = !barcodeMode,
                    onClick = {
                        error = null
                        barcodeMode = false
                    },
                    modifier = Modifier.weight(1f)
                )
                ScanModePill(
                    text = "Barcode",
                    selected = barcodeMode,
                    onClick = {
                        error = null
                        barcodeMode = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = error != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                error?.let { err ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.allergenBg)
                            .border(1.dp, colors.allergenBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = colors.allergen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = err,
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Text(
                text = when {
                    barcodeMode -> "Posisikan barcode di dalam bingkai."
                    orientation.isLevel -> "Kamera sejajar. Tekan tombol untuk memindai."
                    else -> "Sejajarkan kamera agar teks label terbaca."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactSpiritLevel(orientation)

                ShutterButton(
                    enabled = !processing && !barcodeMode,
                    onClick = {
                        error = null
                        processing = true
                        controller.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bitmap = image.toBitmap()
                                    val rotation = image.imageInfo.rotationDegrees
                                    image.close()
                                    scope.launch {
                                        try {
                                            val text = OcrEngine.recognize(bitmap, rotation)
                                            if (text.isBlank()) {
                                                error = "Teks komposisi tidak terbaca. Dekatkan kamera ke teks label."
                                            } else {
                                                val scan = ScanResult(
                                                    rawText = text,
                                                    matches = IngredientMatcher(profile.selected).match(text),
                                                )
                                                history.add(scan)
                                                result = scan
                                            }
                                        } catch (t: Throwable) {
                                            error = "Gagal memproses gambar: ${t.message}"
                                        } finally {
                                            processing = false
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    processing = false
                                    error = "Kamera gagal: ${exception.message}"
                                }
                            },
                        )
                    }
                )

                FoodScanButton(
                    text = "Ketik",
                    enabled = !processing,
                    onClick = {
                        error = null
                        showBarcodeInput = true
                    },
                    isSecondary = true,
                )
            }
        }

        // Modern Processing Overlay
        if (processing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = colors.primaryLight,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Menganalisis...",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Membaca label & mencocokkan kamus bahan",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    if (showBarcodeInput) {
        AlertDialog(
            onDismissRequest = { showBarcodeInput = false },
            title = { Text("Masukkan Barcode") },
            text = {
                OutlinedTextField(
                    value = barcodeInput,
                    onValueChange = { barcodeInput = it.filter(Char::isDigit).take(14) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("Contoh: 8991234567890") },
                    label = { Text("Nomor barcode") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = barcodeInput.length >= 8,
                    onClick = {
                        val code = barcodeInput
                        showBarcodeInput = false
                        barcodeInput = ""
                        barcodeHandler.value(code)
                    }
                ) { Text("Cari") }
            },
            dismissButton = {
                TextButton(onClick = { showBarcodeInput = false }) { Text("Batal") }
            },
        )
    }
}

/**
 * Segmented control pill for label/barcode mode.
 */
@Composable
private fun ScanModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) colors.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.textPrimary else colors.textMuted,
        )
    }
}

/**
 * Modern corner reticle for the camera viewfinder.
 */
@Composable
private fun ScannerReticle(
    modifier: Modifier = Modifier,
    isLevel: Boolean,
) {
    val colors = FoodScanTheme.colors
    val reticleColor = if (isLevel) colors.primaryLight else Color.White.copy(alpha = 0.75f)

    Canvas(modifier = modifier) {
        val strokeWidth = 3.5.dp.toPx()
        val cornerLength = 32.dp.toPx()
        val radius = 16.dp.toPx()

        val w = size.width
        val h = size.height

        // Top-Left Corner
        drawLine(reticleColor, Offset(0f, cornerLength), Offset(0f, radius), strokeWidth, StrokeCap.Round)
        drawArc(reticleColor, 180f, 90f, false, Offset(0f, 0f), androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(strokeWidth))
        drawLine(reticleColor, Offset(radius, 0f), Offset(cornerLength, 0f), strokeWidth, StrokeCap.Round)

        // Top-Right Corner
        drawLine(reticleColor, Offset(w - cornerLength, 0f), Offset(w - radius, 0f), strokeWidth, StrokeCap.Round)
        drawArc(reticleColor, 270f, 90f, false, Offset(w - radius * 2, 0f), androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(strokeWidth))
        drawLine(reticleColor, Offset(w, radius), Offset(w, cornerLength), strokeWidth, StrokeCap.Round)

        // Bottom-Left Corner
        drawLine(reticleColor, Offset(0f, h - cornerLength), Offset(0f, h - radius), strokeWidth, StrokeCap.Round)
        drawArc(reticleColor, 90f, 90f, false, Offset(0f, h - radius * 2), androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(strokeWidth))
        drawLine(reticleColor, Offset(radius, h), Offset(cornerLength, h), strokeWidth, StrokeCap.Round)

        // Bottom-Right Corner
        drawLine(reticleColor, Offset(w - cornerLength, h), Offset(w - radius, h), strokeWidth, StrokeCap.Round)
        drawArc(reticleColor, 0f, 90f, false, Offset(w - radius * 2, h - radius * 2), androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(strokeWidth))
        drawLine(reticleColor, Offset(w, h - cornerLength), Offset(w, h - radius), strokeWidth, StrokeCap.Round)
    }
}

/**
 * Compact Gyroscope Spirit Level
 */
@Composable
private fun CompactSpiritLevel(orientation: DeviceOrientation) {
    val colors = FoodScanTheme.colors
    val levelColor = if (orientation.isLevel) colors.primary else colors.textMuted

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(46.dp)) {
            val centerPoint = Offset(size.width / 2, size.height / 2)
            val maxRadius = size.minDimension / 2 - 6.dp.toPx()

            // Center target ring
            drawCircle(
                color = levelColor.copy(alpha = 0.3f),
                radius = 7.dp.toPx(),
                center = centerPoint,
                style = Stroke(1.dp.toPx())
            )

            // Dynamic bubble point
            val bubbleOffset = Offset(
                x = centerPoint.x + (orientation.roll / 25f).coerceIn(-1f, 1f) * maxRadius,
                y = centerPoint.y + (orientation.pitch / 25f).coerceIn(-1f, 1f) * maxRadius,
            )

            drawCircle(
                color = levelColor,
                radius = 5.dp.toPx(),
                center = bubbleOffset
            )
        }
    }
}

/**
 * Custom Shutter / Scan Button with Camera Lens aesthetic
 */
@Composable
private fun ShutterButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FoodScanTheme.colors
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.primaryContainer else colors.surfaceVariant)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = if (enabled) {
                            listOf(colors.primaryLight, colors.primaryDark)
                        } else {
                            listOf(colors.textMuted, colors.textMuted)
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Pindai Label",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
