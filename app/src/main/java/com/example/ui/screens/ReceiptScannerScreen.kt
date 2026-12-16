package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.ReceiptRecord
import com.example.domain.FinanceCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume

@Composable
fun ReceiptScannerScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onUploadAndSave: (
        imageBytes: ByteArray,
        merchant: String,
        amount: Double,
        dateIso: String,
        category: ExpenseCategory,
        paymentMethod: PaymentMethod,
        rawOcrText: String
    ) -> Unit,
    onDeleteReceipt: (ReceiptRecord) -> Unit,
    onClearBanner: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalTrackStackColors.current
    val symbol = state.bundle?.profile?.currencySymbol ?: "₹"

    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var rawOcrText by remember { mutableStateOf("") }

    var merchant by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(FinanceCalculators.todayIso()) }
    var category by remember { mutableStateOf(ExpenseCategory.Food) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.UPI) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processImageUri(uri: Uri) {
        previewUri = uri
        isScanning = true
        ocrError = null
        scope.launch {
            val bytes = readCompressedJpeg(context, uri)
            imageBytes = bytes
            val recognized = runMlKitOcr(context, uri)
            isScanning = false
            if (recognized != null) {
                rawOcrText = recognized
                val parsed = FinanceCalculators.parseReceiptText(recognized)
                merchant = parsed.merchant
                if (parsed.amount != null) {
                    amountStr = if (parsed.amount % 1.0 == 0.0) parsed.amount.toInt().toString() else parsed.amount.toString()
                }
                dateIso = parsed.date
                category = parsed.category
            } else {
                ocrError = "Could not extract text automatically. You can enter the receipt details manually below."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processImageUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) processImageUri(uri)
    }

    fun launchCamera() {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else ocrError = "Camera permission denied. Use Upload Receipt to pick an image instead."
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Receipt Scanner", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.bannerMessage != null) {
                item {
                    StatusBanner(
                        message = state.bannerMessage,
                        isError = state.bannerIsError,
                        onDismiss = onClearBanner
                    )
                }
            }

            if (ocrError != null) {
                item {
                    StatusBanner(
                        message = ocrError.orEmpty(),
                        isError = true,
                        onDismiss = { ocrError = null }
                    )
                }
            }

            item {
                GlassCard(highlightGradient = true) {
                    Text("Scan or Upload Receipt", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "On-device ML Kit OCR extracts amount, merchant, and date. Images are stored in your private Supabase bucket.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientPrimaryButton(
                            text = "Camera",
                            icon = Icons.Rounded.CameraAlt,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCamera()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "receipt_camera_button"
                        )
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("receipt_upload_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                }
            }

            if (previewUri != null) {
                item {
                    GlassCard {
                        Text("Receipt Preview & Extracted Details", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        AsyncImage(
                            model = previewUri,
                            contentDescription = "Selected receipt preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        if (isScanning) {
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Running ML Kit OCR...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = merchant,
                            onValueChange = { merchant = it },
                            label = { Text("Merchant") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount ($symbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = dateIso,
                            onValueChange = { dateIso = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExpenseCategory.entries.forEach { cat ->
                                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        GradientPrimaryButton(
                            text = if (state.isActionBusy) "Uploading..." else "Save Receipt & Expense",
                            icon = Icons.Rounded.Check,
                            enabled = !state.isActionBusy && imageBytes != null,
                            onClick = {
                                val bytes = imageBytes ?: return@GradientPrimaryButton
                                val amt = amountStr.toDoubleOrNull() ?: 0.0
                                onUploadAndSave(bytes, merchant, amt, dateIso, category, paymentMethod, rawOcrText)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "receipt_save_button"
                        )
                    }
                }
            }

            item {
                Text("Saved Private Receipts", style = MaterialTheme.typography.titleMedium)
            }

            val savedReceipts = state.bundle?.receipts.orEmpty()
            if (savedReceipts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.DocumentScanner,
                        title = "No saved receipts yet",
                        subtitle = "Captured receipts are encrypted in Supabase private storage and loaded via signed URLs."
                    )
                }
            } else {
                items(savedReceipts, key = { it.receipt.id }) { item ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (item.signedUrl != null) {
                                AsyncImage(
                                    model = item.signedUrl,
                                    contentDescription = "Receipt thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ElectricBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = ElectricBlue)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.receipt.merchant ?: "Receipt", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = item.receipt.extractedDate ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText
                                )
                                item.receipt.extractedAmount?.let { amt ->
                                    MonoMetricText(text = formatCurrency(amt, symbol), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                            IconButton(onClick = { onDeleteReceipt(item.receipt) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete receipt", tint = CoralRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun readCompressedJpeg(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            out.toByteArray()
        }
    }.getOrNull()
}

private suspend fun runMlKitOcr(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        suspendCancellableCoroutine<String?> { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text.takeIf { it.isNotBlank() })
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }.getOrNull()
}
