
package com.kaamigox.app

import android.app.Activity
import android.app.Activity.RESULT_OK
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

@Composable
fun MagicDocumentStudio(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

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
                    pageCount = scanResult.pdf?.pageCount
                        ?: scanResult.pages?.size
                        ?: 0

                    if (pdfUri == null) {
                        errorMessage = "PDF तैयार नहीं हो पाया। दोबारा स्कैन करें।"
                    } else {
                        errorMessage = ""
                    }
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

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "📄",
                    style = MaterialTheme.typography.displayMedium
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Professional Document Scanner",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "अपने कागज को साफ PDF में बदलें। " +
                            "Auto Capture, Auto Crop और " +
                            "Document Enhancement का उपयोग करें।",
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

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "• Automatic document capture\n" +
                    "• Automatic border detection और crop\n" +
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

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "स्कैन पूरा हुआ! ✓",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "कुल पेज: $pageCount",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    savePdfLauncher.launch("KaamigoX_Scan.pdf")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("💾  Save PDF")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    pdfUri = null
                    pageCount = 0
                    errorMessage = ""

                    Toast.makeText(
                        context,
                        "स्कैन हटाया गया",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🗑  Remove Scan")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    startScanning()
                },
                modifier = Modifier.fillMaxWidth()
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
