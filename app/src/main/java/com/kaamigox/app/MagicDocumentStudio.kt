
package com.kaamigox.app

import android.app.Activity
import android.app.Activity.RESULT_OK
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MagicDocumentStudio(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isPreviewLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(previewUri) {
        val uri = previewUri

        if (uri != null) {
            isPreviewLoading = true

            previewBitmap = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }
                } catch (e: Exception) {
                    null
                }
            }

            isPreviewLoading = false
        } else {
            previewBitmap = null
        }
    }

    val savePdfLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/pdf")
        ) { destinationUri ->

            val sourceUri = pdfUri

            if (destinationUri != null && sourceUri != null) {
                try {
                    val input = context.contentResolver
                        .openInputStream(sourceUri)

                    val output = context.contentResolver
                        .openOutputStream(destinationUri)

                    if (input != null && output != null) {
                        input.use { source ->
                            output.use { destination ->
                                source.copyTo(destination)
                            }
                        }

                        Toast.makeText(
                            context,
                            "PDF सफलतापूर्वक सेव हुआ",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            "PDF सेव नहीं हो पाया",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Save Error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

    val scannerLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->

            isLoading = false

            if (result.resultCode == RESULT_OK) {

                val scanResult =
                    GmsDocumentScanningResult
                        .fromActivityResultIntent(result.data)

                if (scanResult != null) {

                    pdfUri = scanResult.pdf?.uri

                    val pages = scanResult.pages

                    previewUri = pages?.firstOrNull()?.imageUri

                    pageCount = scanResult.pdf?.pageCount
                        ?: pages?.size
                        ?: 0

                    if (pdfUri == null) {
                        errorMessage =
                            "PDF तैयार नहीं हो पाया। दोबारा स्कैन करें।"
                    } else {
                        errorMessage = ""
                    }

                } else {
                    errorMessage = "स्कैन रिजल्ट प्राप्त नहीं हुआ।"
                }

            } else {
                errorMessage = ""
            }
        }

    fun startScanning() {

        if (activity == null) {
            errorMessage = "Activity उपलब्ध नहीं है।"
            return
        }

        isLoading = true
        errorMessage = ""

        val options =
            GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(50)
                .setResultFormats(
                    GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                    GmsDocumentScannerOptions.RESULT_FORMAT_PDF
                )
                .setScannerMode(
                    GmsDocumentScannerOptions.SCANNER_MODE_FULL
                )
                .build()

        val scanner = GmsDocumentScanning.getClient(options)

        scanner.getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->

                scannerLauncher.launch(
                    IntentSenderRequest.Builder(intentSender).build()
                )
            }
            .addOnFailureListener { exception ->

                isLoading = false
                errorMessage =
                    "Scanner Error: ${exception.message}"
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← वापस")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Magic Document Studio",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "📄",
                    fontSize = 42.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Professional Document Scanner",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "कागज को साफ और प्रोफेशनल PDF में बदलें।",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { startScanning() },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(10.dp))
                Text("Scanner शुरू हो रहा है...")
            } else {
                Text(
                    "📷  Scan Document",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "AUTO CAPTURE  •  AUTO CROP  •  PDF",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "• Automatic document capture\n" +
                    "• Border detection और crop\n" +
                    "• Perspective correction\n" +
                    "• Filters और shadow cleaning\n" +
                    "• Multi-page PDF scanning",
            style = MaterialTheme.typography.bodyMedium
        )

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (pdfUri != null) {

            Spacer(modifier = Modifier.height(26.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Document Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "सेव करने से पहले अपना डॉक्यूमेंट देखें",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "$pageCount Pages",
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp, max = 480.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {

                    when {
                        isPreviewLoading -> {
                            CircularProgressIndicator()
                        }

                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Scanned Document Preview",
                                modifier = Modifier.fillMaxWidth(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        else -> {
                            Text(
                                text = "Preview उपलब्ध नहीं है",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "आपका स्कैन किया हुआ डॉक्यूमेंट ऊपर दिखाई दे रहा है।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    savePdfLauncher.launch("KaamigoX_Scan.pdf")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isPreviewLoading
            ) {
                Text(
                    "💾  Save PDF",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    pdfUri = null
                    previewUri = null
                    previewBitmap = null
                    pageCount = 0
                    errorMessage = ""

                    Toast.makeText(
                        context,
                        "स्कैन हटाया गया",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("🗑  Remove Scan")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    pdfUri = null
                    previewUri = null
                    previewBitmap = null
                    pageCount = 0
                    startScanning()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("🔄  Scan Again")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "नोट: पहली बार Scanner इस्तेमाल करते समय " +
                    "Google Play Services से Scanner डाउनलोड हो सकता है।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
