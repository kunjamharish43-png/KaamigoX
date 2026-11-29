
package com.kaamigox.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val PSBackground = Color(0xFF0B1020)
private val PSCard = Color(0xFF151E32)
private val PSOrange = Color(0xFFFF8A32)
private val PSText = Color(0xFFF5F7FF)
private val PSMuted = Color(0xFF9AA8BD)
private val PSGreen = Color(0xFF35C98A)
private val PSRed = Color(0xFFFF626D)

private fun psGetPdfName(context: Context, uri: Uri): String {
    var name = "PDF File"

    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            name = cursor.getString(0) ?: name
        }
    }

    return name
}

private fun psCreatePdfPages(
    context: Context,
    uri: Uri,
    startPage: Int,
    endPage: Int
): ByteArray {
    PDFBoxResourceLoader.init(context)

    val output = ByteArrayOutputStream()

    context.contentResolver.openInputStream(uri)?.use { input ->
        PDDocument.load(input).use { source ->
            val result = PDDocument()

            try {
                for (page in startPage..endPage) {
                    result.importPage(source.getPage(page))
                }

                result.save(output)
            } finally {
                result.close()
            }
        }
    } ?: throw Exception("PDF फाइल नहीं खुल सकी")

    return output.toByteArray()
}

private fun psCreatePdfZip(
    context: Context,
    uri: Uri,
    pageCount: Int
): ByteArray {
    PDFBoxResourceLoader.init(context)

    val output = ByteArrayOutputStream()

    ZipOutputStream(output).use { zip ->
        context.contentResolver.openInputStream(uri)?.use { input ->
            PDDocument.load(input).use { source ->

                for (page in 0 until pageCount) {
                    val pageDocument = PDDocument()

                    try {
                        pageDocument.importPage(source.getPage(page))

                        val pageOutput = ByteArrayOutputStream()
                        pageDocument.save(pageOutput)

                        zip.putNextEntry(
                            ZipEntry(
                                "page_${(page + 1).toString().padStart(3, '0')}.pdf"
                            )
                        )

                        zip.write(pageOutput.toByteArray())
                        zip.closeEntry()
                    } finally {
                        pageDocument.close()
                    }
                }
            }
        } ?: throw Exception("PDF फाइल नहीं खुल सकी")
    }

    return output.toByteArray()
}

@Composable
fun PdfSplitterTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdf by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }

    var startPage by remember { mutableStateOf("1") }
    var endPage by remember { mutableStateOf("1") }

    var status by remember {
        mutableStateOf("पहले अपनी PDF फाइल चुनें")
    }

    var isProcessing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                status = "PDF की जानकारी पढ़ी जा रही है..."

                try {
                    val count = withContext(Dispatchers.IO) {
                        PDFBoxResourceLoader.init(context)

                        context.contentResolver.openInputStream(uri)?.use {
                            PDDocument.load(it).use { document ->
                                document.numberOfPages
                            }
                        } ?: throw Exception("PDF नहीं खुल सकी")
                    }

                    if (count <= 0) {
                        throw Exception("PDF में कोई पेज नहीं मिला")
                    }

                    selectedPdf = uri
                    pdfName = psGetPdfName(context, uri)
                    pageCount = count
                    startPage = "1"
                    endPage = count.toString()

                    status = "PDF तैयार है। कुल पेज: $count"
                } catch (e: Exception) {
                    selectedPdf = null
                    pdfName = ""
                    pageCount = 0
                    status = "त्रुटि: ${e.message ?: "PDF नहीं खुल सकी"}"
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    val pdfSavePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { saveUri ->

        val sourceUri = selectedPdf
        val first = startPage.toIntOrNull()
        val last = endPage.toIntOrNull()

        if (saveUri != null && sourceUri != null &&
            first != null && last != null &&
            first >= 1 && last <= pageCount && first <= last
        ) {
            scope.launch {
                isProcessing = true
                status = "चुने हुए पेज तैयार हो रहे हैं..."

                try {
                    val bytes = withContext(Dispatchers.IO) {
                        psCreatePdfPages(
                            context,
                            sourceUri,
                            first - 1,
                            last - 1
                        )
                    }

                    withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openOutputStream(saveUri)
                            ?.use { it.write(bytes) }
                            ?: throw Exception("फाइल सेव नहीं हुई")
                    }

                    status = "अलग PDF सफलतापूर्वक सेव हो गई!"
                } catch (e: Exception) {
                    status = "त्रुटि: ${e.message ?: "PDF सेव नहीं हुई"}"
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    val zipSavePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { saveUri ->

        val sourceUri = selectedPdf
        val totalPages = pageCount

        if (saveUri != null && sourceUri != null && totalPages > 0) {
            scope.launch {
                isProcessing = true
                status = "सभी पेज अलग किए जा रहे हैं..."

                try {
                    val bytes = withContext(Dispatchers.IO) {
                        psCreatePdfZip(
                            context,
                            sourceUri,
                            totalPages
                        )
                    }

                    withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openOutputStream(saveUri)
                            ?.use { it.write(bytes) }
                            ?: throw Exception("ZIP सेव नहीं हुई")
                    }

                    status = "सभी पेज ZIP में सफलतापूर्वक सेव हो गए!"
                } catch (e: Exception) {
                    status = "त्रुटि: ${e.message ?: "ZIP सेव नहीं हुई"}"
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PSBackground)
            .padding(18.dp)
    ) {

        // HEADER
        Text(
            text = "PDF WORKSPACE",
            color = PSOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "PDF Split Studio",
            color = PSText,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "अपने PDF डॉक्यूमेंट के पेज अलग-अलग निकालें।",
            color = PSMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // PDF SELECT CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = PSCard
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(
                            PSOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PDF",
                        color = PSOrange,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "अपनी PDF चुनें",
                    color = PSText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "पेज की जानकारी अपने आप पढ़ी जाएगी",
                    color = PSMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(15.dp))

                Button(
                    onClick = {
                        picker.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PSOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = "＋  PDF फाइल चुनें",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (selectedPdf != null) {

            // DOCUMENT INFORMATION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PSCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "SELECTED DOCUMENT",
                        color = PSOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = pdfName,
                        color = PSText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL PAGES",
                                color = PSMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = pageCount.toString(),
                                color = PSOrange,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                selectedPdf = null
                                pdfName = ""
                                pageCount = 0
                                startPage = "1"
                                endPage = "1"
                                status = "PDF हटा दी गई। दूसरी PDF चुनें।"
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "हटाएँ",
                                color = PSRed
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // PAGE RANGE SECTION
            Text(
                text = "Page Range",
                color = PSText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "जितने पेज चाहिए उनका शुरुआती और आखिरी नंबर डालें।",
                color = PSMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = startPage,
                    onValueChange = {
                        startPage = it.filter { char -> char.isDigit() }
                    },
                    label = { Text("शुरुआती पेज") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !isProcessing,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PSText,
                        unfocusedTextColor = PSText,
                        focusedBorderColor = PSOrange,
                        unfocusedBorderColor = PSMuted,
                        focusedLabelColor = PSOrange,
                        unfocusedLabelColor = PSMuted,
                        cursorColor = PSOrange
                    )
                )

                OutlinedTextField(
                    value = endPage,
                    onValueChange = {
                        endPage = it.filter { char -> char.isDigit() }
                    },
                    label = { Text("आखिरी पेज") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !isProcessing,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PSText,
                        unfocusedTextColor = PSText,
                        focusedBorderColor = PSOrange,
                        unfocusedBorderColor = PSMuted,
                        focusedLabelColor = PSOrange,
                        unfocusedLabelColor = PSMuted,
                        cursorColor = PSOrange
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val first = startPage.toIntOrNull()
            val last = endPage.toIntOrNull()

            val validRange = first != null &&
                    last != null &&
                    first >= 1 &&
                    last <= pageCount &&
                    first <= last

            if (validRange) {
                Text(
                    text = "${last!! - first!! + 1} पेज चुने गए",
                    color = PSGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = "पेज नंबर 1 से $pageCount के बीच होने चाहिए",
                    color = PSRed,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SAVE SELECTED PAGES
            Button(
                onClick = {
                    if (!validRange) {
                        status = "कृपया सही पेज नंबर डालें"
                    } else {
                        pdfSavePicker.launch("Selected_Pages.pdf")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = validRange && !isProcessing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PSOrange,
                    contentColor = Color.Black,
                    disabledContainerColor = PSCard,
                    disabledContentColor = PSMuted
                )
            ) {
                Text(
                    text = "चुने हुए पेज PDF में सेव करें",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ZIP OPTION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PSCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Separate Every Page",
                        color = PSText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "हर पेज की अलग PDF बनाकर एक ZIP फाइल में सेव करें।",
                        color = PSMuted,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            zipSavePicker.launch("Separate_PDF_Pages.zip")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isProcessing && pageCount > 0,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "सभी पेज ZIP में निकालें",
                            color = PSOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // EMPTY STATE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PSCard
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "📂",
                        fontSize = 40.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "कोई PDF चुनी नहीं गई",
                        color = PSText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "शुरू करने के लिए ऊपर PDF चुनें",
                        color = PSMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // STATUS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = PSCard
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PSOrange,
                        strokeWidth = 2.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                if (status.contains("त्रुटि")) PSRed else PSGreen,
                                RoundedCornerShape(50)
                            )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = status,
                    color = PSMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "PDF प्रोसेसिंग आपके डिवाइस पर होती है।",
            color = PSMuted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
