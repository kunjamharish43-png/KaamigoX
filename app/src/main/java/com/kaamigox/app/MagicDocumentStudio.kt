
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MDSBackground = Color(0xFF0B1220)
private val MDSCard = Color(0xFF151F30)
private val MDSCardLight = Color(0xFF1D2A3E)
private val MDSOrange = Color(0xFFFF8A32)
private val MDSWhite = Color(0xFFF5F7FB)
private val MDSMuted = Color(0xFF9AA9BC)
private val MDSGreen = Color(0xFF35C991)

@Composable
fun MagicDocumentStudio(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedPage by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var isPreviewLoading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val pageCount = pageUris.size
    val selectedPreviewUri = pageUris.getOrNull(selectedPage)

    LaunchedEffect(selectedPreviewUri) {
        val uri = selectedPreviewUri

        if (uri == null) {
            previewBitmap = null
            isPreviewLoading = false
            return@LaunchedEffect
        }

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
    }

    val savePdfLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/pdf")
        ) { destinationUri ->

            val sourceUri = pdfUri

            if (destinationUri != null && sourceUri != null) {
                scope.launch {
                    isSaving = true

                    val saved = withContext(Dispatchers.IO) {
                        try {
                            val input = context.contentResolver
                                .openInputStream(sourceUri)

                            val output = context.contentResolver
                                .openOutputStream(destinationUri)

                            if (input == null || output == null) {
                                false
                            } else {
                                input.use { source ->
                                    output.use { destination ->
                                        source.copyTo(destination)
                                        destination.flush()
                                    }
                                }
                                true
                            }
                        } catch (e: Exception) {
                            false
                        }
                    }

                    isSaving = false

                    Toast.makeText(
                        context,
                        if (saved) {
                            "PDF सफलतापूर्वक सेव हुआ"
                        } else {
                            "PDF सेव नहीं हो पाया"
                        },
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
                try {
                    val scanResult =
                        GmsDocumentScanningResult.fromActivityResultIntent(
                            result.data
                        )

                    if (scanResult != null) {
                        pdfUri = scanResult.pdf?.uri

                        pageUris = scanResult.pages
                            ?.map { it.imageUri }
                            ?: emptyList()

                        selectedPage = 0
                        errorMessage = ""

                        if (pdfUri == null) {
                            errorMessage =
                                "PDF तैयार नहीं हो पाया। दोबारा स्कैन करें।"
                        } else if (pageUris.isEmpty()) {
                            errorMessage =
                                "पेज का Preview उपलब्ध नहीं है। PDF सेव कर सकते हैं।"
                        }
                    } else {
                        errorMessage = "स्कैन रिजल्ट प्राप्त नहीं हुआ।"
                    }
                } catch (e: Exception) {
                    errorMessage = "Scan Result Error: ${e.message}"
                }
            } else {
                errorMessage = ""
            }
        }

    fun clearScan() {
        pdfUri = null
        pageUris = emptyList()
        selectedPage = 0
        previewBitmap = null
        errorMessage = ""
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
                try {
                    scannerLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build()
                    )
                } catch (e: Exception) {
                    isLoading = false
                    errorMessage = "Scanner शुरू नहीं हो पाया: ${e.message}"
                }
            }
            .addOnFailureListener { exception ->
                isLoading = false
                errorMessage = "Scanner Error: ${exception.message}"
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MDSBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                color = MDSCard,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "←",
                        color = MDSWhite,
                        fontSize = 24.sp
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "MAGIC DOCUMENT",
                    color = MDSMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    "Document Studio",
                    color = MDSWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = CircleShape,
                color = MDSGreen.copy(alpha = 0.13f)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 7.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(MDSGreen, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "READY",
                        color = MDSGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Hero Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = MDSCard
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = MDSOrange.copy(alpha = 0.15f)
                ) {
                    Text(
                        "📄",
                        modifier = Modifier.padding(13.dp),
                        fontSize = 32.sp
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    "Your Documents.\nDigitally Perfect.",
                    color = MDSWhite,
                    fontSize = 27.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "किसी भी कागज को साफ और प्रोफेशनल " +
                            "डिजिटल डॉक्यूमेंट में बदलें।",
                    color = MDSMuted,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MDSFeatureChip("AUTO CROP", Modifier.weight(1f))
                    MDSFeatureChip("MULTI PAGE", Modifier.weight(1f))
                    MDSFeatureChip("PDF", Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Scan Button
        Button(
            onClick = { startScanning() },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            enabled = !isLoading && !isSaving,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MDSOrange,
                contentColor = Color(0xFF171717),
                disabledContainerColor = MDSOrange.copy(alpha = 0.5f)
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(23.dp),
                    color = Color.Black,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "Scanner शुरू हो रहा है...",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text("📷", fontSize = 21.sp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Scan New Document",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "कैमरा से स्कैन करें या Gallery से डॉक्यूमेंट चुनें।",
            modifier = Modifier.fillMaxWidth(),
            color = MDSMuted,
            textAlign = TextAlign.Center,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(24.dp))

        // Feature Details
        Text(
            "SCANNING FEATURES",
            color = MDSMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(12.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            MDSInfoRow("✦", "Automatic Capture", "डॉक्यूमेंट की पहचान और कैप्चर")
            MDSInfoRow("⌗", "Smart Edge Detection", "बॉर्डर डिटेक्शन और Auto Crop")
            MDSInfoRow("◇", "Perspective Correction", "टेढ़े डॉक्यूमेंट को सही करना")
            MDSInfoRow("▤", "Multi-page Scanning", "एक PDF में कई पेज")
        }

        if (errorMessage.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF48252B)
                )
            ) {
                Text(
                    errorMessage,
                    modifier = Modifier.padding(15.dp),
                    color = Color(0xFFFFB8B8),
                    fontSize = 13.sp
                )
            }
        }

        // Document Preview
        if (pdfUri != null) {
            Spacer(Modifier.height(28.dp))

            HorizontalDivider(color = Color(0xFF29364A))

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Document Preview",
                        color = MDSWhite,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "सेव करने से पहले पेज देखें",
                        color = MDSMuted,
                        fontSize = 12.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MDSOrange.copy(alpha = 0.14f)
                ) {
                    Text(
                        "$pageCount PAGES",
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 9.dp
                        ),
                        color = MDSOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Page Preview
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE9EDF3)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 300.dp, max = 460.dp)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isPreviewLoading -> {
                            CircularProgressIndicator(
                                color = MDSOrange
                            )
                        }

                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Scanned Page Preview",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        else -> {
                            Text(
                                "इस पेज का Preview उपलब्ध नहीं है",
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Page Navigation
            if (pageCount > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selectedPage > 0) {
                                selectedPage--
                            }
                        },
                        enabled = selectedPage > 0 && !isPreviewLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MDSWhite
                        )
                    ) {
                        Text("← Previous")
                    }

                    Text(
                        "${selectedPage + 1} / $pageCount",
                        color = MDSOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    OutlinedButton(
                        onClick = {
                            if (selectedPage < pageCount - 1) {
                                selectedPage++
                            }
                        },
                        enabled = selectedPage < pageCount - 1 &&
                                !isPreviewLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MDSWhite
                        )
                    ) {
                        Text("Next →")
                    }
                }
            } else {
                Text(
                    "Page 1 Preview",
                    modifier = Modifier.fillMaxWidth(),
                    color = MDSMuted,
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            // Save PDF
            Button(
                onClick = {
                    savePdfLauncher.launch("KaamigoX_Scan.pdf")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                enabled = !isPreviewLoading && !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MDSOrange,
                    contentColor = Color.Black
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(21.dp),
                        color = Color.Black,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("PDF सेव हो रहा है...")
                } else {
                    Text(
                        "💾  Save Complete PDF",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Scan Again
            OutlinedButton(
                onClick = {
                    clearScan()
                    startScanning()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isLoading && !isSaving,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MDSWhite
                )
            ) {
                Text("↻  Scan Again")
            }

            Spacer(Modifier.height(10.dp))

            // Remove Scan
            OutlinedButton(
                onClick = {
                    clearScan()
                    Toast.makeText(
                        context,
                        "स्कैन हटाया गया",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isSaving,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFFF8C8C)
                )
            ) {
                Text("🗑  Remove Scan")
            }
        }

        Spacer(Modifier.height(24.dp))

        // Footer Note
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MDSCard
            )
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "ⓘ  IMPORTANT NOTE",
                    color = MDSOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "पहली बार Scanner इस्तेमाल करते समय Google Play " +
                            "Services से Scanner component डाउनलोड हो सकता है। " +
                            "इसके लिए इंटरनेट और Google Play Services की जरूरत पड़ सकती है।",
                    color = MDSMuted,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }

        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun MDSFeatureChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MDSOrange.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Text(
            label,
            modifier = Modifier.padding(
                horizontal = 5.dp,
                vertical = 9.dp
            ),
            color = MDSOrange,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MDSInfoRow(
    symbol: String,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MDSCard)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MDSOrange.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                symbol,
                color = MDSOrange,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                title,
                color = MDSWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                description,
                color = MDSMuted,
                fontSize = 11.sp
            )
        }
    }
}
