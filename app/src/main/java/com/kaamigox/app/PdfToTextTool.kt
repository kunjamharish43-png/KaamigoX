
package com.kaamigox.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.util.concurrent.Executors

private val PTTBackground = Color(0xFF0B1220)
private val PTTCard = Color(0xFF151F30)
private val PTTOrange = Color(0xFFFF8A32)
private val PTTWhite = Color(0xFFF5F7FB)
private val PTTMuted = Color(0xFF9AA9BD)
private val PTTGreen = Color(0xFF45C98A)

@Composable
fun PdfToTextTool() {
    val context = LocalContext.current

    var selectedPdf by remember { mutableStateOf(false) }
    var extractedText by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf("PDF चुनें और उसका टेक्स्ट निकालें।")
    }
    var loading by remember { mutableStateOf(false) }
    var pdfName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }

    val executor = remember {
        Executors.newSingleThreadExecutor()
    }

    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    val wordCount = remember(extractedText) {
        if (extractedText.isBlank()) {
            0
        } else {
            extractedText.trim().split(Regex("\\s+")).count {
                it.isNotBlank()
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)

                if (output != null) {
                    output.use {
                        it.write(
                            extractedText.toByteArray(Charsets.UTF_8)
                        )
                    }
                    status = "टेक्स्ट TXT फाइल में सेव हो गया।"
                } else {
                    status = "TXT फाइल सेव करने के लिए नहीं खुली।"
                }
            } catch (e: Exception) {
                status = "फाइल सेव नहीं हुई: ${e.localizedMessage}"
            }
        } else {
            status = "सेव करना रद्द किया गया।"
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedPdf = true
            extractedText = ""
            pageCount = 0
            loading = true
            status = "PDF से टेक्स्ट निकाला जा रहा है..."

            pdfName = uri.lastPathSegment ?: "Selected PDF"

            executor.execute {
                var document: PDDocument? = null

                try {
                    PDFBoxResourceLoader.init(context)

                    val inputStream =
                        context.contentResolver.openInputStream(uri)
                            ?: throw Exception("PDF फाइल नहीं खुली।")

                    document = inputStream.use {
                        PDDocument.load(it)
                    }

                    val totalPages = document.numberOfPages
                    val stripper = PDFTextStripper()
                    val result = stripper.getText(document)

                    mainHandler.post {
                        extractedText = result
                        pageCount = totalPages
                        loading = false

                        status = if (result.isBlank()) {
                            "PDF में टेक्स्ट नहीं मिला। संभव है यह स्कैन की हुई PDF हो।"
                        } else {
                            "$totalPages पेजों से टेक्स्ट सफलतापूर्वक निकाला गया।"
                        }
                    }

                } catch (e: Exception) {
                    mainHandler.post {
                        loading = false
                        status = "PDF पढ़ने में समस्या: ${e.localizedMessage}"
                    }
                } finally {
                    try {
                        document?.close()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    fun copyExtractedText() {
        val clipboard = context.getSystemService(
            Context.CLIPBOARD_SERVICE
        ) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText(
                "PDF Text",
                extractedText
            )
        )

        status = "टेक्स्ट कॉपी हो गया।"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PTTBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "PDF EXTRACTION",
                color = PTTOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "PDF to Text",
                color = PTTWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "PDF के पेजों से टेक्स्ट निकालें, एडिट करें और सेव करें।",
                color = PTTMuted,
                fontSize = 14.sp
            )
        }

        // PDF selection
        Card(
            colors = CardDefaults.cardColors(
                containerColor = PTTCard
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "01",
                        color = PTTOrange,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        "Select PDF Document",
                        color = PTTWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!selectedPdf) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .background(
                                Color(0xFF202D41),
                                RoundedCornerShape(15.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("📄", fontSize = 38.sp)

                            Text(
                                "Choose a PDF file",
                                color = PTTWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )

                            Text(
                                "Select a document from your device",
                                color = PTTMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFF202D41),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📕", fontSize = 30.sp)

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "Selected Document",
                                    color = PTTMuted,
                                    fontSize = 10.sp
                                )

                                Text(
                                    pdfName,
                                    color = PTTWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )

                                if (pageCount > 0) {
                                    Text(
                                        "$pageCount Pages",
                                        color = PTTGreen,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Text(
                                "✓",
                                color = PTTGreen,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        pdfLauncher.launch(
                            arrayOf("application/pdf")
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PTTOrange,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(
                        if (selectedPdf) {
                            "Choose Another PDF"
                        } else {
                            "📂  Browse PDF Files"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (selectedPdf) {
                    OutlinedButton(
                        onClick = {
                            if (!loading) {
                                selectedPdf = false
                                extractedText = ""
                                pdfName = ""
                                pageCount = 0
                                status = "दूसरी PDF चुनें।"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !loading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFFF7777)
                        )
                    ) {
                        Text("Remove Selected PDF")
                    }
                }
            }
        }

        // Extraction action
        if (loading) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PTTCard
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = PTTOrange,
                            strokeWidth = 2.dp
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            "Extracting PDF Text...",
                            color = PTTWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PTTOrange,
                        trackColor = Color(0xFF354258)
                    )

                    Text(
                        "कृपया प्रक्रिया पूरी होने तक प्रतीक्षा करें।",
                        color = PTTMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Status panel
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF202D41)
            ),
            shape = RoundedCornerShape(15.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    "PROCESSING STATUS",
                    color = PTTOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    status,
                    color = if (
                        status.contains("सफलतापूर्वक") ||
                        status.contains("सेव हो गया") ||
                        status.contains("कॉपी हो गया")
                    ) {
                        PTTGreen
                    } else {
                        PTTWhite
                    },
                    fontSize = 13.sp
                )
            }
        }

        // Extracted text section
        if (extractedText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = PTTCard
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "02",
                            color = PTTOrange,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.width(10.dp))

                        Column {
                            Text(
                                "Extracted Text",
                                color = PTTWhite,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "आप इस टेक्स्ट को एडिट भी कर सकते हैं।",
                                color = PTTMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Text statistics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            label = "WORDS",
                            value = wordCount.toString(),
                            modifier = Modifier.weight(1f)
                        )

                        StatCard(
                            label = "CHARACTERS",
                            value = extractedText.length.toString(),
                            modifier = Modifier.weight(1f)
                        )

                        StatCard(
                            label = "PAGES",
                            value = pageCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = extractedText,
                        onValueChange = {
                            extractedText = it
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp),
                        label = {
                            Text("Extracted document text")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PTTWhite,
                            unfocusedTextColor = PTTWhite,
                            focusedBorderColor = PTTOrange,
                            unfocusedBorderColor = Color(0xFF354258),
                            focusedLabelColor = PTTOrange,
                            cursorColor = PTTOrange
                        ),
                        shape = RoundedCornerShape(13.dp)
                    )

                    Button(
                        onClick = {
                            copyExtractedText()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PTTOrange,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "▣  Copy Extracted Text",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            saveLauncher.launch(
                                "Kaamigo-PDF-Text.txt"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = PTTWhite
                        )
                    ) {
                        Text("💾  Save as TXT File")
                    }

                    OutlinedButton(
                        onClick = {
                            extractedText = ""
                            status = "टेक्स्ट साफ कर दिया गया।"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFFF7777)
                        )
                    ) {
                        Text("Clear Extracted Text")
                    }
                }
            }
        }

        // Information tip
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF17283A)
            ),
            shape = RoundedCornerShape(15.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "💡 Extraction Tip",
                    color = PTTOrange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "यह टूल PDF में मौजूद selectable text निकालता है। केवल scanned image वाली PDF में टेक्स्ट निकालने के लिए OCR की जरूरत होगी।",
                    color = PTTMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF202D41)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                value,
                color = TPTValueColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                label,
                color = PTTMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private val TPTValueColor = Color(0xFFFF8A32)
