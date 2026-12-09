package com.dinsy.foodscan.ui.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.data.remote.OffLookup
import com.dinsy.foodscan.data.remote.OpenFoodFacts
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import com.dinsy.foodscan.ml.IngredientMatcher
import com.dinsy.foodscan.ml.OcrEngine
import com.dinsy.foodscan.ui.components.FoodScanButton
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.history.HistoryScreen
import com.dinsy.foodscan.ui.result.ResultScreen
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val density = LocalDensity.current
    var processing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var barcodeMode by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var previewBounds by remember { mutableStateOf<Rect?>(null) }
    var frameBounds by remember { mutableStateOf<Rect?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }
    var reviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropRect by remember { mutableStateOf(Rect(0f, 0f, 1f, 1f)) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && !processing) {
            error = null
            scope.launch {
                try {
                    val bitmap = decodeBitmapFromUri(context, uri)
                    reviewBitmap?.recycle()
                    reviewBitmap = bitmap
                    cropRect = Rect(0f, 0f, 1f, 1f)
                } catch (t: Throwable) {
                    error = "Gagal membuka gambar: ${t.message}"
                }
            }
        }
    }

    LaunchedEffect(result != null, showHistory) {
        onImmersiveChange(result != null || showHistory)
    }

    BackHandler(enabled = showHistory) { showHistory = false }
    BackHandler(enabled = result != null) { result = null }
    BackHandler(enabled = reviewBitmap != null) {
        reviewBitmap?.recycle()
        reviewBitmap = null
        cropRect = Rect(0f, 0f, 1f, 1f)
    }

    fun rotateReview() {
        val bitmap = reviewBitmap ?: return
        val rotated = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            Matrix().apply { postRotate(90f) },
            true,
        )
        bitmap.recycle()
        reviewBitmap = rotated
        cropRect = Rect(
            left = 1f - cropRect.bottom,
            top = cropRect.left,
            right = 1f - cropRect.top,
            bottom = cropRect.right,
        )
    }

    fun confirmReview() {
        val bitmap = reviewBitmap ?: return
        if (processing) return
        val crop = cropRect
        processing = true
        error = null
        scope.launch {
            var cropped: Bitmap? = null
            try {
                cropped = cropForOcr(bitmap, crop)
                val text = OcrEngine.recognize(cropped, 0)
                if (text.isBlank()) {
                    error = "Teks tidak terbaca di area itu. Perbesar area atau pilih teks yang lebih jelas."
                } else {
                    val scan = ScanResult(
                        rawText = text,
                        matches = IngredientMatcher(profile.selected).match(text),
                    )
                    history.add(scan)
                    reviewBitmap?.recycle()
                    reviewBitmap = null
                    cropRect = Rect(0f, 0f, 1f, 1f)
                    result = scan
                }
            } catch (t: Throwable) {
                error = "Gagal membaca gambar: ${t.message}"
            } finally {
                if (cropped != null && cropped !== bitmap) cropped.recycle()
                processing = false
            }
        }
    }

    val barcodeHandler = rememberUpdatedState(newValue = { raw: String ->
        if (!processing) {
            barcodeMode = false
            processing = true
            error = null
            scope.launch {
                val lookup = OpenFoodFacts.fetch(raw)
                when (lookup) {
                    is OffLookup.Found -> {
                        val product = lookup.product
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
                    }
                    OffLookup.NotFound -> error =
                        "Produk belum ada di database Open Food Facts. Arahkan kamera ke label lalu tekan tombol pindai."
                    OffLookup.NetworkError -> error =
                        "Tidak dapat terhubung ke Open Food Facts. Periksa internet, atau pindai label komposisi."
                    OffLookup.ServerError -> error =
                        "Server Open Food Facts sedang bermasalah. Coba lagi atau pindai label komposisi."
                }
                processing = false
            }
        }
    })

    if (showHistory) {
        HistoryScreen(
            history = history,
            profile = profile,
            onStartScan = { showHistory = false },
            onBack = { showHistory = false },
            onImmersiveChange = {},
            modifier = modifier,
        )
        return
    }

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
    LaunchedEffect(barcodeMode) {
        controller.setEnabledUseCases(
            CameraController.IMAGE_CAPTURE or
                (if (barcodeMode) CameraController.IMAGE_ANALYSIS else 0)
        )
    }

    LaunchedEffect(torchOn) {
        controller.cameraControl?.enableTorch(torchOn)
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(900)
            focusPoint = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        controller.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(context), barcodeAnalyzer)
        onDispose {
            controller.clearImageAnalysisAnalyzer()
            controller.cameraControl?.enableTorch(false)
            barcodeScanner.close()
            controller.unbind()
            reviewBitmap?.recycle()
        }
    }

    val topBarInset = with(density) { topBarHeightPx.toDp() }
    val baseSheetPx = if (sheetHeightPx > 0) sheetHeightPx else with(density) { 220.dp.roundToPx() }
    val cameraBottomInset = with(density) { baseSheetPx.toDp() }
    // The preview image is letterboxed vertically; extend the panel upward to
    // cover the bottom gap so the image meets the sheet with no black strip.
    val letterboxPx = previewBounds?.let { bounds ->
        max(0f, (bounds.height - bounds.width * 4f / 3f) / 2f)
    } ?: 0f

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        // Camera Preview
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = topBarInset,
                    bottom = cameraBottomInset,
                )
                .onGloballyPositioned { previewBounds = it.boundsInRoot() },
            factory = { ctx ->
                PreviewView(ctx).apply {
                    this.controller = controller
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                    setOnTouchListener { _, event ->
                        if (event.actionMasked == MotionEvent.ACTION_UP) {
                            val point = meteringPointFactory.createPoint(event.x, event.y)
                            runCatching {
                                controller.cameraControl?.startFocusAndMetering(
                                    FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                                    ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                                )
                            }
                            focusPoint = Offset(event.x, event.y)
                        }
                        true
                    }
                }
            },
        )

        // Tap-to-focus feedback ring
        focusPoint?.let { point ->
            val origin = previewBounds
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = 26.dp.toPx(),
                    center = Offset(
                        (origin?.left ?: 0f) + point.x,
                        (origin?.top ?: 0f) + point.y,
                    ),
                    style = Stroke(1.5.dp.toPx()),
                )
            }
        }

        // Scanner viewfinder centered on the actual (letterboxed) preview image.
        // ponytail: assumes the capture stream is 4:3 (camera default); read real
        // aspect from cameraInfo if a device ships another default.
        val preview = previewBounds
        val viewfinderRect = if (preview != null && preview.width > 0f && preview.height > 0f) {
            val image = fitRect(
                canvas = IntSize(preview.width.roundToInt(), preview.height.roundToInt()),
                bitmapWidth = 3,
                bitmapHeight = 4,
            )
            val frameWidth = image.width * 0.9f
            val frameHeight = image.height * 0.55f
            Rect(
                left = image.left + (image.width - frameWidth) / 2f,
                top = image.top + (image.height - frameHeight) / 2f,
                right = image.left + (image.width + frameWidth) / 2f,
                bottom = image.top + (image.height + frameHeight) / 2f,
            )
        } else {
            null
        }
        if (viewfinderRect != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((preview?.left ?: 0f) + viewfinderRect.left).roundToInt(),
                            ((preview?.top ?: 0f) + viewfinderRect.top).roundToInt(),
                        )
                    }
                    .size(
                        width = with(density) { viewfinderRect.width.toDp() },
                        height = with(density) { viewfinderRect.height.toDp() },
                    )
                    .onGloballyPositioned { frameBounds = it.boundsInRoot() },
            ) {
                if (barcodeMode) {
                    BarcodeViewfinder(modifier = Modifier.fillMaxSize())
                } else {
                    ScannerReticle(modifier = Modifier.fillMaxSize())
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 30.dp)
                    .padding(top = 88.dp, bottom = 220.dp)
                    .onGloballyPositioned { frameBounds = it.boundsInRoot() },
            ) {
                if (barcodeMode) {
                    BarcodeViewfinder(modifier = Modifier.fillMaxSize())
                } else {
                    ScannerReticle(modifier = Modifier.fillMaxSize())
                }
            }
        }

        // Minimal top bar: only history access, no duplicate titles.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onGloballyPositioned { topBarHeightPx = it.size.height }
                .background(colors.surface)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (torchOn) colors.primaryContainer else colors.surfaceVariant)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable { torchOn = !torchOn },
                contentAlignment = Alignment.Center,
            ) {
                FlashIcon(
                    filled = torchOn,
                    tint = if (torchOn) colors.primary else colors.textPrimary,
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable { showHistory = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "Riwayat pindai",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Bottom sheet. Surface extends upward over the preview's bottom letterbox.
        val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(with(density) { (baseSheetPx + letterboxPx).toDp() })
                .clip(sheetShape)
                .background(colors.surface)
                .border(1.dp, colors.border, sheetShape),
        ) {
            if (reviewBitmap != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    error?.let { message ->
                        Text(
                            text = message,
                            color = colors.allergen,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        text = "Seret sudut untuk memilih area teks",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FoodScanButton(
                            text = "Batal",
                            onClick = {
                                reviewBitmap?.recycle()
                                reviewBitmap = null
                                cropRect = Rect(0f, 0f, 1f, 1f)
                            },
                            isSecondary = true,
                            modifier = Modifier.weight(1f),
                        )
                        FoodScanButton(
                            text = "Baca area",
                            onClick = { confirmReview() },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onGloballyPositioned { if (reviewBitmap == null) sheetHeightPx = it.size.height }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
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
                        manualInput = ""
                        barcodeMode = false
                    },
                    modifier = Modifier.weight(1f)
                )
                ScanModePill(
                    text = "Barcode",
                    selected = barcodeMode,
                    onClick = {
                        error = null
                        manualInput = ""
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
                    else -> "Isi bingkai dengan teks komposisi. Ketuk layar untuk fokus."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CaptureIconButton(
                    modifier = Modifier.align(Alignment.CenterStart),
                    enabled = !processing,
                    contentDescription = "Unggah foto komposisi",
                    onClick = {
                        error = null
                        galleryLauncher.launch("image/*")
                    },
                ) {
                    GalleryIcon(tint = colors.textPrimary)
                }

                ShutterButton(
                    enabled = !processing && !barcodeMode,
                    onClick = {
                        error = null
                        controller.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val source = image.toBitmap()
                                    val rotation = image.imageInfo.rotationDegrees
                                    val frame = frameBounds
                                    val preview = previewBounds
                                    image.close()
                                    try {
                                        val prepared = rotateAndScale(source, rotation)
                                        reviewBitmap?.recycle()
                                        reviewBitmap = prepared
                                        cropRect = normalizedFrameRect(prepared, frame, preview)
                                    } catch (t: Throwable) {
                                        source.recycle()
                                        error = "Gagal memproses gambar: ${t.message}"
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

                CaptureIconButton(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enabled = !processing,
                    contentDescription = "Ketik komposisi",
                    onClick = {
                        error = null
                        showManualInput = true
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                }
            }
            }
        }

        // Capture review with manual crop, drawn in exactly the same area as the preview
        val currentReview = reviewBitmap
        if (currentReview != null) {
            CropReviewStage(
                bitmap = currentReview,
                crop = cropRect,
                onCropChange = {
                    cropRect = it
                    error = null
                },
                onRotate = { rotateReview() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topBarInset, bottom = cameraBottomInset),
            )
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

    if (showManualInput) {
        val isBarcode = barcodeMode
        AlertDialog(
            onDismissRequest = { showManualInput = false },
            title = { Text(if (isBarcode) "Masukkan Barcode" else "Ketik Komposisi") },
            text = {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = {
                        manualInput = if (isBarcode) {
                            it.filter(Char::isDigit).take(14)
                        } else {
                            it.take(5000)
                        }
                    },
                    singleLine = isBarcode,
                    minLines = if (isBarcode) 1 else 5,
                    maxLines = if (isBarcode) 1 else 8,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isBarcode) KeyboardType.Number else KeyboardType.Text
                    ),
                    placeholder = {
                        Text(if (isBarcode) "Contoh: 8991234567890" else "Contoh: Tepung terigu, gula, susu bubuk...")
                    },
                    label = { Text(if (isBarcode) "Nomor barcode" else "Teks komposisi") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = if (isBarcode) manualInput.length >= 8 else manualInput.trim().length >= 3,
                    onClick = {
                        val value = manualInput.trim()
                        showManualInput = false
                        manualInput = ""
                        if (isBarcode) {
                            barcodeHandler.value(value)
                        } else {
                            val scan = ScanResult(
                                rawText = value,
                                matches = IngredientMatcher(profile.selected).match(value),
                            )
                            history.add(scan)
                            result = scan
                        }
                    }
                ) { Text(if (isBarcode) "Cari" else "Analisis") }
            },
            dismissButton = {
                TextButton(onClick = { showManualInput = false }) { Text("Batal") }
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
 * Modern corner reticle for the camera viewfinder (label/OCR mode).
 */
@Composable
private fun ScannerReticle(
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val reticleColor = colors.primaryLight.copy(alpha = 0.9f)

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
 * Barcode viewfinder: horizontal scan band with an animated scan line.
 */
@Composable
private fun BarcodeViewfinder(modifier: Modifier = Modifier) {
    val colors = FoodScanTheme.colors
    val transition = rememberInfiniteTransition(label = "barcode-scan")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan-line",
    )

    Canvas(modifier = modifier) {
        val stroke = 2.5.dp.toPx()
        val pad = 10.dp.toPx()
        val corner = 28.dp.toPx()
        val bandHeight = 120.dp.toPx()
        val bandTop = (size.height - bandHeight) / 2f
        val left = pad
        val right = size.width - pad
        val bottom = bandTop + bandHeight
        val accent = colors.primaryLight

        // Subtle band fill instead of blacking out the rest of the preview.
        drawRect(
            color = accent.copy(alpha = 0.06f),
            topLeft = Offset(left, bandTop),
            size = Size(right - left, bandHeight),
        )

        // Corner brackets around the scan band
        drawLine(accent, Offset(left, bandTop), Offset(left + corner, bandTop), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, bandTop), Offset(left, bandTop + corner), stroke, StrokeCap.Round)
        drawLine(accent, Offset(right - corner, bandTop), Offset(right, bandTop), stroke, StrokeCap.Round)
        drawLine(accent, Offset(right, bandTop), Offset(right, bandTop + corner), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom - corner), Offset(left, bottom), stroke, StrokeCap.Round)
        drawLine(accent, Offset(right - corner, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
        drawLine(accent, Offset(right, bottom - corner), Offset(right, bottom), stroke, StrokeCap.Round)

        // Animated scan line inside the band
        val lineY = bandTop + bandHeight * progress
        drawLine(
            color = accent,
            start = Offset(left + 6.dp.toPx(), lineY),
            end = Offset(right - 6.dp.toPx(), lineY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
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
            .size(72.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.primaryContainer else colors.surfaceVariant)
            .border(2.dp, if (enabled) colors.primary else colors.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (enabled) colors.primary else colors.textMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Pindai label",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun CaptureIconButton(
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = FoodScanTheme.colors
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun FlashIcon(filled: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 1.6.dp.toPx()
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.6f, 0f)
            lineTo(w * 0.22f, h * 0.56f)
            lineTo(w * 0.48f, h * 0.56f)
            lineTo(w * 0.4f, h)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(
            path = bolt,
            color = tint,
            style = if (filled) Fill else Stroke(stroke, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun GalleryIcon(tint: Color) {    Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 1.6.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.1f, h * 0.16f),
            size = Size(w * 0.8f, h * 0.68f),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Stroke(stroke),
        )
        drawCircle(
            color = tint,
            radius = w * 0.07f,
            center = Offset(w * 0.33f, h * 0.37f),
        )
        val mountains = Path().apply {
            moveTo(w * 0.16f, h * 0.74f)
            lineTo(w * 0.42f, h * 0.47f)
            lineTo(w * 0.6f, h * 0.64f)
            lineTo(w * 0.72f, h * 0.52f)
            lineTo(w * 0.84f, h * 0.74f)
        }
        drawPath(
            path = mountains,
            color = tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Crop stage shown after capture, drawn in the camera viewport so the photo does
 * not shift between preview and review.
 */
@Composable
private fun CropReviewStage(
    bitmap: Bitmap,
    crop: Rect,
    onCropChange: (Rect) -> Unit,
    onRotate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val density = LocalDensity.current
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dragHandle by remember { mutableStateOf<CropHandle?>(null) }
    val latestCrop = rememberUpdatedState(crop)
    val latestOnCropChange = rememberUpdatedState(onCropChange)

    val imageRect = remember(canvasSize, bitmap) { fitRect(canvasSize, bitmap.width, bitmap.height) }
    val minWidth = if (imageRect.width > 0f) with(density) { 64.dp.toPx() } / imageRect.width else 0.1f
    val minHeight = if (imageRect.height > 0f) with(density) { 64.dp.toPx() } / imageRect.height else 0.1f
    val touchRadius = with(density) { 28.dp.toPx() }

    Box(modifier = modifier.background(Color.Black)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(bitmap, imageRect) {
                    detectDragGestures(
                        onDragStart = { position ->
                            dragHandle = hitCropHandle(position, latestCrop.value, imageRect, touchRadius)
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            val handle = dragHandle ?: return@detectDragGestures
                            if (imageRect.width <= 0f || imageRect.height <= 0f) return@detectDragGestures
                            latestOnCropChange.value(
                                dragCrop(
                                    crop = latestCrop.value,
                                    handle = handle,
                                    dx = delta.x / imageRect.width,
                                    dy = delta.y / imageRect.height,
                                    minWidth = minWidth,
                                    minHeight = minHeight,
                                )
                            )
                        },
                        onDragEnd = { dragHandle = null },
                        onDragCancel = { dragHandle = null },
                    )
                }
        ) {
            if (imageRect.width <= 0f || imageRect.height <= 0f) return@Canvas
            drawImage(
                image = image,
                dstOffset = IntOffset(imageRect.left.roundToInt(), imageRect.top.roundToInt()),
                dstSize = IntSize(imageRect.width.roundToInt(), imageRect.height.roundToInt()),
            )
            val box = crop.toScreen(imageRect)
            val shade = Color.Black.copy(alpha = 0.62f)
            drawRect(shade, Offset(0f, 0f), Size(size.width, box.top))
            drawRect(shade, Offset(0f, box.bottom), Size(size.width, size.height - box.bottom))
            drawRect(shade, Offset(0f, box.top), Size(box.left, box.height))
            drawRect(shade, Offset(box.right, box.top), Size(size.width - box.right, box.height))
            drawRect(colors.primaryLight, box.topLeft, box.size, style = Stroke(2.dp.toPx()))
            listOf(
                box.topLeft,
                Offset(box.right, box.top),
                Offset(box.left, box.bottom),
                box.bottomRight,
            ).forEach { point ->
                drawCircle(Color.White, radius = 8.dp.toPx(), center = point)
                drawCircle(colors.primaryLight, radius = 5.dp.toPx(), center = point)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 20.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, CircleShape)
                .clickable(onClick = onRotate),
            contentAlignment = Alignment.Center,
        ) {
            RotateIcon(tint = colors.textPrimary)
        }
    }
}

private enum class CropHandle { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE }

private fun fitRect(canvas: IntSize, bitmapWidth: Int, bitmapHeight: Int): Rect {
    if (canvas.width <= 0 || canvas.height <= 0 || bitmapWidth <= 0 || bitmapHeight <= 0) {
        return Rect.Zero
    }
    val scale = min(canvas.width.toFloat() / bitmapWidth, canvas.height.toFloat() / bitmapHeight)
    val width = bitmapWidth * scale
    val height = bitmapHeight * scale
    val left = (canvas.width - width) / 2f
    val top = (canvas.height - height) / 2f
    return Rect(left, top, left + width, top + height)
}

private fun Rect.toScreen(imageRect: Rect): Rect = Rect(
    imageRect.left + left * imageRect.width,
    imageRect.top + top * imageRect.height,
    imageRect.left + right * imageRect.width,
    imageRect.top + bottom * imageRect.height,
)

private fun hitCropHandle(
    touch: Offset,
    crop: Rect,
    imageRect: Rect,
    threshold: Float,
): CropHandle? {
    if (imageRect.width <= 0f || imageRect.height <= 0f) return null
    val box = crop.toScreen(imageRect)
    val corners = listOf(
        CropHandle.TOP_LEFT to Offset(box.left, box.top),
        CropHandle.TOP_RIGHT to Offset(box.right, box.top),
        CropHandle.BOTTOM_LEFT to Offset(box.left, box.bottom),
        CropHandle.BOTTOM_RIGHT to Offset(box.right, box.bottom),
    )
    corners.minByOrNull { (_, point) -> (point - touch).getDistance() }
        ?.takeIf { (_, point) -> (point - touch).getDistance() <= threshold }
        ?.let { return it.first }
    return if (touch.x in box.left..box.right && touch.y in box.top..box.bottom) {
        CropHandle.MOVE
    } else {
        null
    }
}

private fun dragCrop(
    crop: Rect,
    handle: CropHandle,
    dx: Float,
    dy: Float,
    minWidth: Float,
    minHeight: Float,
): Rect {
    val minW = minWidth.coerceIn(0.02f, 0.95f)
    val minH = minHeight.coerceIn(0.02f, 0.95f)
    return when (handle) {
        CropHandle.MOVE -> {
            val left = (crop.left + dx).coerceIn(0f, 1f - crop.width)
            val top = (crop.top + dy).coerceIn(0f, 1f - crop.height)
            Rect(left, top, left + crop.width, top + crop.height)
        }
        CropHandle.TOP_LEFT -> Rect(
            (crop.left + dx).coerceIn(0f, crop.right - minW),
            (crop.top + dy).coerceIn(0f, crop.bottom - minH),
            crop.right,
            crop.bottom,
        )
        CropHandle.TOP_RIGHT -> Rect(
            crop.left,
            (crop.top + dy).coerceIn(0f, crop.bottom - minH),
            (crop.right + dx).coerceIn(crop.left + minW, 1f),
            crop.bottom,
        )
        CropHandle.BOTTOM_LEFT -> Rect(
            (crop.left + dx).coerceIn(0f, crop.right - minW),
            crop.top,
            crop.right,
            (crop.bottom + dy).coerceIn(crop.top + minH, 1f),
        )
        CropHandle.BOTTOM_RIGHT -> Rect(
            crop.left,
            crop.top,
            (crop.right + dx).coerceIn(crop.left + minW, 1f),
            (crop.bottom + dy).coerceIn(crop.top + minH, 1f),
        )
    }
}

@Composable
private fun RotateIcon(tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 1.8.dp.toPx()
        val radius = size.minDimension * 0.32f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawArc(
            color = tint,
            startAngle = -70f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        val angle = Math.toRadians(-70.0)
        val tip = Offset(
            center.x + radius * cos(angle).toFloat(),
            center.y + radius * sin(angle).toFloat(),
        )
        drawLine(tint, tip, tip + Offset(-7.dp.toPx(), -1.dp.toPx()), stroke, StrokeCap.Round)
        drawLine(tint, tip, tip + Offset(-1.dp.toPx(), -7.dp.toPx()), stroke, StrokeCap.Round)
    }
}

/**
 * Rotates (if needed) and downscales a bitmap to a 2000px ceiling for the review step.
 * Recycles its input when it produces a new bitmap.
 */
private fun rotateAndScale(source: Bitmap, rotationDegrees: Int): Bitmap {
    var current = source
    val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
    if (normalizedRotation != 0) {
        val rotated = Bitmap.createBitmap(
            current,
            0,
            0,
            current.width,
            current.height,
            Matrix().apply { postRotate(normalizedRotation.toFloat()) },
            true,
        )
        if (rotated !== current) {
            current.recycle()
            current = rotated
        }
    }
    val largest = max(current.width, current.height)
    if (largest > 2000) {
        val scale = 2000f / largest
        val scaled = Bitmap.createScaledBitmap(
            current,
            (current.width * scale).toInt().coerceAtLeast(1),
            (current.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== current) {
            current.recycle()
            current = scaled
        }
    }
    return current
}

/**
 * Maps the on-screen viewfinder into normalized (0..1) coordinates of the captured bitmap.
 */
private fun normalizedFrameRect(bitmap: Bitmap, frame: Rect?, preview: Rect?): Rect {
    if (frame == null || preview == null || preview.width <= 0f || preview.height <= 0f) {
        return Rect(0f, 0f, 1f, 1f)
    }
    val scale = min(preview.width / bitmap.width, preview.height / bitmap.height)
    val offsetX = (preview.width - bitmap.width * scale) / 2f
    val offsetY = (preview.height - bitmap.height * scale) / 2f
    fun nx(x: Float) = ((x - preview.left - offsetX) / scale / bitmap.width).coerceIn(0f, 1f)
    fun ny(y: Float) = ((y - preview.top - offsetY) / scale / bitmap.height).coerceIn(0f, 1f)

    val left = nx(frame.left)
    val top = ny(frame.top)
    val right = max(nx(frame.right), left + 0.05f).coerceAtMost(1f)
    val bottom = max(ny(frame.bottom), top + 0.05f).coerceAtMost(1f)
    return Rect(left, top, right, bottom)
}

private fun cropForOcr(bitmap: Bitmap, crop: Rect): Bitmap {
    val left = (crop.left * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
    val top = (crop.top * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
    val right = (crop.right * bitmap.width).toInt().coerceIn(left + 1, bitmap.width)
    val bottom = (crop.bottom * bitmap.height).toInt().coerceIn(top + 1, bitmap.height)
    if (left == 0 && top == 0 && right == bitmap.width && bottom == bitmap.height) {
        return bitmap
    }
    return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
}

/**
 * Decodes a gallery image, honouring EXIF rotation and keeping it under 2000px.
 */
private suspend fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val rotation = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }
    val bitmap = run {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 2000 || bounds.outHeight / sample > 2000) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalStateException("Gambar tidak dapat dibuka")
    }
    rotateAndScale(bitmap, rotation)
}
