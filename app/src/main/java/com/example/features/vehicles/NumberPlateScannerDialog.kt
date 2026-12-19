package com.example.features.vehicles

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreVehicle
import com.example.data.models.OcrPlateCandidate
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehicleOcrMatcher
import com.example.data.models.VehiclePlateNormalizer
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceMuted
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumberPlateScannerDialog(
    existingVehicles: List<FirestoreVehicle>,
    onDismiss: () -> Unit,
    onConfirmPlate: (normalizedPlate: String, matchedVehicle: FirestoreVehicle?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraDeniedMessage by remember { mutableStateOf<String?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    var isScanning by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var rawOcrText by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<OcrPlateCandidate>>(emptyList()) }
    var manualPlate by remember { mutableStateOf("") }

    val matchingVehicles = remember(manualPlate, existingVehicles) {
        VehicleAnalyticsCalculator.findByRegistration(existingVehicles, manualPlate)
    }
    val plateValid = remember(manualPlate) { VehiclePlateNormalizer.isValid(manualPlate, allowInternational = true) }

    fun runOcrOnBitmap(bitmap: Bitmap) {
        isScanning = true
        ocrError = null
        // Crop central horizontal band to focus on the number plate area
        val cropTop = (bitmap.height * 0.25f).toInt().coerceIn(0, bitmap.height - 1)
        val cropHeight = (bitmap.height * 0.50f).toInt().coerceAtLeast(1).coerceAtMost(bitmap.height - cropTop)
        val cropped = runCatching { Bitmap.createBitmap(bitmap, 0, cropTop, bitmap.width, cropHeight) }.getOrDefault(bitmap)
        val inputImage = InputImage.fromBitmap(cropped, 0)

        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val text = visionText.text
                rawOcrText = text
                val extracted = VehicleOcrMatcher.extractCandidates(text)
                candidates = extracted
                if (extracted.isNotEmpty() && manualPlate.isBlank()) {
                    manualPlate = extracted.first().normalizedPlate
                } else if (extracted.isEmpty()) {
                    // Try full frame fallback if centered band missed the plate
                    val fullImage = InputImage.fromBitmap(bitmap, 0)
                    recognizer.process(fullImage)
                        .addOnSuccessListener { fullVision ->
                            rawOcrText = fullVision.text
                            val fullExtracted = VehicleOcrMatcher.extractCandidates(fullVision.text)
                            candidates = fullExtracted
                            if (fullExtracted.isNotEmpty()) {
                                manualPlate = fullExtracted.first().normalizedPlate
                            } else {
                                ocrError = "No plate format detected. Please enter registration manually or retake in brighter light."
                            }
                            isScanning = false
                        }
                        .addOnFailureListener { e ->
                            ocrError = "OCR failed: ${e.localizedMessage ?: "Unable to read text"}"
                            isScanning = false
                        }
                    return@addOnSuccessListener
                }
                isScanning = false
            }
            .addOnFailureListener { e ->
                ocrError = "OCR failed: ${e.localizedMessage ?: "Unable to read text"}"
                isScanning = false
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        cameraDeniedMessage = if (!granted) "Camera permission denied. Use Photo Picker or enter the plate manually." else null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = VehiclePhotoStorageHelper.decodeBitmapFromUri(context, uri)
            if (bmp != null) runOcrOnBitmap(bmp)
            else ocrError = "Could not load selected image."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            recognizer.close()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text("Number Plate Scanner", style = MaterialTheme.typography.titleLarge, color = PrimaryNavy)
                Text(
                    "On-device ML Kit OCR • Always confirm before saving",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(GarageFlowRadius.md))
                            .background(Color(0xFF0F172A))
                    ) {
                        AndroidView(
                            modifier = Modifier.matchParentSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder()
                                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                        .build()
                                    imageCaptureRef = capture
                                    runCatching {
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                        // Plate focus guide box
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.78f)
                                .height(64.dp)
                                .border(2.dp, ElectricBlue, RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "Align number plate inside frame",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .background(Color(0x99000000), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        if (isScanning) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color(0x66000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrimaryButton(
                            text = "Capture & Scan",
                            leadingIcon = Icons.Outlined.CameraAlt,
                            enabled = !isScanning,
                            onClick = {
                                val capture = imageCaptureRef ?: run {
                                    ocrError = "Camera initializing. Please try again or pick a photo."
                                    return@PrimaryButton
                                }
                                isScanning = true
                                ocrError = null
                                capture.takePicture(
                                    cameraExecutor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToBitmap(image)
                                            image.close()
                                            ContextCompat.getMainExecutor(context).execute {
                                                if (bmp != null) runOcrOnBitmap(bmp)
                                                else {
                                                    ocrError = "Could not decode camera frame."
                                                    isScanning = false
                                                }
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            ContextCompat.getMainExecutor(context).execute {
                                                ocrError = "Capture failed: ${exception.localizedMessage ?: "Retry"}"
                                                isScanning = false
                                            }
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("ocr_capture_button")
                        )
                        SecondaryButton(
                            text = "Photo",
                            leadingIcon = Icons.Outlined.PhotoLibrary,
                            enabled = !isScanning,
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("ocr_pick_photo_button")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.md))
                            .background(SurfaceMuted)
                            .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.md))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            cameraDeniedMessage ?: "Enable camera access to scan plates live, or pick an existing photo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PrimaryButton(
                                text = "Enable Camera",
                                leadingIcon = Icons.Outlined.CameraAlt,
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.weight(1f).testTag("ocr_request_camera_button")
                            )
                            SecondaryButton(
                                text = "Pick Photo",
                                leadingIcon = Icons.Outlined.PhotoLibrary,
                                onClick = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).testTag("ocr_pick_photo_fallback_button")
                            )
                        }
                    }
                }

                if (ocrError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusWarningBg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                        Text(ocrError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }

                if (candidates.isNotEmpty()) {
                    Text("Detected OCR Suggestions (tap to select):", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        candidates.forEach { c ->
                            val selected = VehiclePlateNormalizer.normalize(manualPlate) == c.normalizedPlate
                            SelectablePillChip(
                                label = "${VehiclePlateNormalizer.formatDisplay(c.normalizedPlate)} (${c.confidenceHint})",
                                selected = selected,
                                onClick = { manualPlate = c.normalizedPlate }
                            )
                        }
                    }
                }

                if (rawOcrText.isNotBlank()) {
                    Text(
                        "Raw OCR: ${rawOcrText.replace("\n", " • ").take(120)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }

                ModernTextField(
                    value = manualPlate,
                    onValueChange = { manualPlate = it.uppercase() },
                    label = "Confirm / Correct Registration *",
                    placeholder = "e.g. KA01AB1234",
                    leadingIcon = Icons.Outlined.Search,
                    errorText = if (manualPlate.isNotBlank() && !plateValid) "Check Indian (KA01AB1234 / 22BH1234AA) or international format." else null,
                    helperText = when {
                        manualPlate.isBlank() -> "Manual fallback always available"
                        !plateValid -> null
                        VehiclePlateNormalizer.isValidIndian(manualPlate) -> "Normalized: ${VehiclePlateNormalizer.formatDisplay(manualPlate)} (Indian format)"
                        else -> "Normalized: ${VehiclePlateNormalizer.normalize(manualPlate)} (International)"
                    },
                    modifier = Modifier.testTag("ocr_plate_input")
                )

                if (matchingVehicles.isNotEmpty()) {
                    val match = matchingVehicles.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusSuccessBg)
                            .border(0.75.dp, Color(0xFFBBF7D0), RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF15803D))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Existing Vehicle Found", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text("${match.regNumber} • ${match.effectiveDisplayModel}", style = MaterialTheme.typography.bodySmall, color = MainText)
                            if (match.customerName.isNotBlank()) {
                                Text("Recorded customer: ${match.customerName} (confirm manually)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                        StatusBadge("Match", BadgeTone.SUCCESS, showDot = false)
                    }
                } else if (plateValid) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(ElectricBlueSoft)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Not yet registered in this garage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryNavy
                        )
                        StatusBadge("New Plate", BadgeTone.INFO, showDot = false)
                    }
                }

                Text(
                    "Note: On-device OCR extracts visible plate text only. It cannot verify legal ownership or retrieve mobile numbers.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (matchingVehicles.isNotEmpty()) "Use Match" else "Confirm Plate",
                enabled = plateValid && !isScanning,
                onClick = {
                    onConfirmPlate(
                        VehiclePlateNormalizer.normalize(manualPlate),
                        matchingVehicles.firstOrNull()
                    )
                },
                modifier = Modifier.testTag("ocr_confirm_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SecondaryText)
            }
        }
    )
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? = runCatching {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val base = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees.toFloat()
    if (rotation == 0f) base
    else Bitmap.createBitmap(base, 0, 0, base.width, base.height, Matrix().apply { postRotate(rotation) }, true)
}.getOrNull()
