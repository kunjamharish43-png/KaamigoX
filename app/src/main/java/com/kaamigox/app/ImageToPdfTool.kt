
package com.kaamigox.app

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream

private val PDFNavy = Color(0xFF0B1220)
private val PDFCard = Color(0xFF172337)
private val PDFOrange = Color(0xFFFF8A32)
private val PDFWhite = Color(0xFFF5F7FA)
private val PDFMuted = Color(0xFF9BAAC0)

@Composable
fun ImageToPdfTool() {
    val context = LocalContext.current

    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var imageNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var message by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }

    fun getImageName(uri: Uri, index: Int): String {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                    )
                    if (nameIndex >= 0) {
                        cursor.getString(nameIndex) ?: "Image ${index + 1}"
                    } else {
                        "Image ${index + 1}"
                    }
                } else {
                    "Image ${index + 1}"
                }
            } ?: "Image ${index + 1}"
        } catch (e: Exception) {
            "Image ${index + 1}"
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImages = uris
            imageNames = uris.mapIndexed { index, uri ->
                getImageName(uri, index)
            }
            pdfBytes = null
            message = "${uris.size} फोटो चुनी गईं।"
            isError = false
        } else {
            message = "कोई नई फोटो नहीं चुनी गई।"
            isError = false
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && pdfBytes != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                if (output != null) {
                    output.use {
                        it.write(pdfBytes!!)
                    }
                    message = "PDF सफलतापूर्वक सेव हो गई!"
                    isError = false
                } else {
                    message = "PDF सेव नहीं हो पाई।"
                    isError = true
                }
            } catch (e: Exception) {
                message = "PDF सेव नहीं हो पाई। दोबारा कोशिश करें।"
                isError = true
            }
        } else if (uri == null) {
            message = "PDF सेव करना रद्द किया गया।"
            isError = false
        }
    }

    fun removeImage(index: Int) {
        selectedImages = selectedImages.filterIndexed { i, _ -> i != index }
        imageNames = imageNames.filterIndexed { i, _ -> i != index }
        pdfBytes = null
        message = "फोटो हटा दी गई।"
        isError = false
    }

    fun generatePdf() {
        if (selectedImages.isEmpty()) {
            message = "पहले कम से कम एक फोटो चुनें।"
            isError = true
            return
        }

        isGenerating = true
        pdfBytes = null

        var document: PdfDocument? = null

        try {
            document = PdfDocument()
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            var pageNumber = 0

            for (uri in selectedImages) {
                val bitmap = try {
                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { BitmapFactory.decodeStream(it) }
                } catch (e: Exception) {
                    null
                }

                if (bitmap != null) {
                    try {
                        pageNumber++

                        val pageInfo = PdfDocument.PageInfo.Builder(
                            595, 842, pageNumber
                        ).create()

                        val page = document.startPage(pageInfo)

                        val margin = 24f

                        val scale = minOf(
                            (595f - margin * 2) / bitmap.width,
                            (842f - margin * 2) / bitmap.height
                        )

                        val width = bitmap.width * scale
                        val height = bitmap.height * scale

                        val left = (595f - width) / 2f
                        val top = (842f - height) / 2f

                        val destination = RectF(
                            left,
                            top,
                            left + width,
                            top + height
                        )

                        page.canvas.drawBitmap(
                            bitmap,
                            null,
                            destination,
                            paint
                        )

                        document.finishPage(page)
                    } finally {
                        bitmap.recycle()
                    }
                }
            }

            if (pageNumber == 0) {
                message = "फोटो पढ़ी नहीं जा सकीं। दूसरी फोटो चुनें।"
                isError = true
            } else {
                val output = ByteArrayOutputStream()
                document.writeTo(output)
                pdfBytes = output.toByteArray()

                message = if (pageNumber == selectedImages.size) {
                    "$pageNumber पेज की PDF तैयार है!"
                } else {
                    "$pageNumber पेज तैयार हुए। कुछ फोटो पढ़ी नहीं जा सकीं।"
                }
                isError = false
            }

        } catch (e: Exception) {
            pdfBytes = null
            message = "PDF बनाने में समस्या हुई। दोबारा कोशिश करें।"
            isError = true
        } finally {
            document?.close()
            isGenerating = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        PDFNavy,
                        Color(0xFF101C30),
                        PDFNavy
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            PDFOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "PDF",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PDFOrange
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    "PDF CREATION STUDIO",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PDFWhite
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    "Images to PDF • Simple • Fast • Offline",
                    fontSize = 13.sp,
                    color = PDFMuted
                )
            }

            // Select Images Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PDFCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text(
                        "01  |  SELECT PHOTOS",
                        color = PDFOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "अपनी फोटो चुनें",
                        color = PDFWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "एक या कई फोटो चुनकर एक PDF डॉक्यूमेंट बनाएँ।",
                        color = PDFMuted,
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = {
                            imagePicker.launch("image/*")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PDFOrange,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            "＋  Select Images",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Selected Images
            if (selectedImages.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PDFCard
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Text(
                            "02  |  SELECTED PHOTOS",
                            color = PDFOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "आपकी फोटो",
                                color = PDFWhite,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                color = PDFOrange.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    "${selectedImages.size} Photos",
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 7.dp
                                    ),
                                    color = PDFOrange,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        imageNames.forEachIndexed { index, name ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF202F44)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                PDFOrange.copy(alpha = 0.15f),
                                                RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            color = PDFOrange,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(11.dp))

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            name,
                                            color = PDFWhite,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            "PDF Page ${index + 1}",
                                            color = PDFMuted,
                                            fontSize = 11.sp
                                        )
                                    }

                                    TextButton(
                                        onClick = { removeImage(index) },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = Color(0xFFFF7777)
                                        )
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                selectedImages = emptyList()
                                imageNames = emptyList()
                                pdfBytes = null
                                message = "सभी फोटो हटा दी गईं।"
                                isError = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFF8585)
                            )
                        ) {
                            Text("✕  Remove All Photos")
                        }
                    }
                }
            }

            // Create PDF
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PDFCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "03  |  CREATE DOCUMENT",
                        color = PDFOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "आपकी PDF तैयार करें",
                        color = PDFWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "हर चुनी गई फोटो PDF के एक अलग पेज पर आएगी।",
                        color = PDFMuted,
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = { generatePdf() },
                        enabled = selectedImages.isNotEmpty() && !isGenerating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PDFOrange,
                            contentColor = Color.Black,
                            disabledContainerColor = PDFMuted.copy(alpha = 0.3f)
                        )
                    ) {
                        Text(
                            if (isGenerating) "Creating PDF..."
                            else "✦  Create PDF",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isGenerating) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = PDFOrange,
                            trackColor = PDFMuted.copy(alpha = 0.2f)
                        )
                    }
                }
            }

            // PDF Ready
            if (pdfBytes != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF17372D)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "✓  PDF READY",
                            color = Color(0xFF6EE7A0),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "आपका डॉक्यूमेंट तैयार है!",
                            color = PDFWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "अब इसे अपने फोन में सेव कर सकते हैं।",
                            color = Color(0xFFB8D8C5),
                            fontSize = 13.sp
                        )

                        Button(
                            onClick = {
                                savePdfLauncher.launch("KaamigoX_Document.pdf")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4ADE80),
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                "↓  Save PDF to Phone",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Message
            if (message.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isError) {
                            Color(0xFF3B2028)
                        } else {
                            Color(0xFF17372D)
                        }
                    )
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(15.dp),
                        color = if (isError) {
                            Color(0xFFFF8585)
                        } else {
                            Color(0xFF6EE7A0)
                        },
                        fontSize = 14.sp
                    )
                }
            }

            // Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PDFCard.copy(alpha = 0.8f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "⚡",
                        fontSize = 24.sp
                    )

                    Column {
                        Text(
                            "Offline PDF Creation",
                            color = PDFWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "फोटो आपके फोन पर ही PDF में बदली जाती हैं।",
                            color = PDFMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
