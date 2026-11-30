
package com.kaamigox.app

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import java.io.ByteArrayOutputStream

private val TPDFBackground = Color(0xFF0B1220)
private val TPDFCard = Color(0xFF151F30)
private val TPDFOrange = Color(0xFFFF8A32)
private val TPDFWhite = Color(0xFFF5F7FB)
private val TPDFMuted = Color(0xFF9AA9BD)
private val TPDFGreen = Color(0xFF45C98A)

@Composable
fun TextToPdfTool() {
    val context = LocalContext.current

    var title by remember { mutableStateOf("My Document") }
    var text by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf("अपना टेक्स्ट लिखें और PDF बनाएँ।")
    }
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }
    var generating by remember { mutableStateOf(false) }

    val wordCount = remember(text) {
        text.trim().split(Regex("\\s+")).count {
            it.isNotBlank()
        }.let {
            if (text.isBlank()) 0 else it
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pdfData = pendingPdf

        if (uri != null && pdfData != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)

                if (output != null) {
                    output.use {
                        it.write(pdfData)
                    }
                    status = "PDF सफलतापूर्वक सेव हो गई।"
                } else {
                    status = "PDF फाइल सेव करने के लिए नहीं खुली।"
                }
            } catch (e: Exception) {
                status = "PDF सेव नहीं हुई: ${e.localizedMessage}"
            }
        } else {
            status = "PDF सेव करना रद्द किया गया।"
        }

        pendingPdf = null
    }

    fun createPdf() {
        if (text.isBlank()) {
            status = "पहले कुछ टेक्स्ट लिखें।"
            return
        }

        generating = true

        try {
            val document = PdfDocument()
            val output = ByteArrayOutputStream()

            val pageWidth = 595
            val pageHeight = 842
            val margin = 48f
            val contentWidth = (pageWidth - margin * 2).toInt()
            val contentTop = 112f
            val contentBottom = 770f
            val contentHeight = contentBottom - contentTop

            val titlePaint = Paint().apply {
                color = android.graphics.Color.rgb(35, 45, 65)
                textSize = 23f
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.BOLD
                )
                isAntiAlias = true
            }

            val bodyPaint = TextPaint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                color = android.graphics.Color.BLACK
                textSize = 15f
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.NORMAL
                )
            }

            val bodyLayout = StaticLayout(
                text,
                bodyPaint,
                contentWidth,
                Layout.Alignment.ALIGN_NORMAL,
                1.35f,
                7f,
                true
            )

            val totalPages = maxOf(
                1,
                kotlin.math.ceil(
                    bodyLayout.height / contentHeight
                ).toInt()
            )

            for (pageNumber in 1..totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageWidth,
                    pageHeight,
                    pageNumber
                ).create()

                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                // White page background
                canvas.drawColor(
                    android.graphics.Color.WHITE
                )

                // Document title on first page
                if (pageNumber == 1) {
                    val safeTitle = title.trim().ifBlank {
                        "My Document"
                    }

                    canvas.drawText(
                        safeTitle.take(55),
                        margin,
                        65f,
                        titlePaint
                    )

                    val linePaint = Paint().apply {
                        color = android.graphics.Color.rgb(
                            255,
                            138,
                            50
                        )
                        strokeWidth = 2f
                    }

                    canvas.drawLine(
                        margin,
                        82f,
                        pageWidth - margin,
                        82f,
                        linePaint
                    )
                }

                // Draw the correct section of the text on each page
                val pageOffset = (pageNumber - 1) * contentHeight

                canvas.save()

                canvas.clipRect(
                    margin,
                    contentTop,
                    pageWidth - margin,
                    contentBottom
                )

                canvas.translate(
                    margin,
                    contentTop - pageOffset
                )

                bodyLayout.draw(canvas)

                canvas.restore()

                // Footer line
                val footerPaint = Paint().apply {
                    color = android.graphics.Color.LTGRAY
                    strokeWidth = 1f
                }

                canvas.drawLine(
                    margin,
                    800f,
                    pageWidth - margin,
                    800f,
                    footerPaint
                )

                val footerTextPaint = Paint().apply {
                    color = android.graphics.Color.DKGRAY
                    textSize = 10f
                    isAntiAlias = true
                }

                canvas.drawText(
                    "Created with Kaamigo X",
                    margin,
                    820f,
                    footerTextPaint
                )

                val pageLabel = "Page $pageNumber of $totalPages"
                val labelWidth = footerTextPaint.measureText(pageLabel)

                canvas.drawText(
                    pageLabel,
                    pageWidth - margin - labelWidth,
                    820f,
                    footerTextPaint
                )

                document.finishPage(page)
            }

            document.writeTo(output)
            document.close()

            pendingPdf = output.toByteArray()
            generating = false
            status = "PDF तैयार है। अब अपनी फाइल सेव करें।"

            val fileName = title.trim()
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(35)
                .ifBlank { "Kaamigo-Document" }

            saveLauncher.launch("$fileName.pdf")

        } catch (e: Exception) {
            generating = false
            status = "PDF बनाने में समस्या: ${e.localizedMessage}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TPDFBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "DOCUMENT CREATOR",
                color = TPDFOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Text to PDF",
                color = TPDFWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "अपने टेक्स्ट को प्रोफेशनल PDF डॉक्यूमेंट में बदलें।",
                color = TPDFMuted,
                fontSize = 14.sp
            )
        }

        // Document details
        Card(
            colors = CardDefaults.cardColors(
                containerColor = TPDFCard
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
                        "01",
                        color = TPDFOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        "Document Details",
                        color = TPDFWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    "DOCUMENT TITLE",
                    color = TPDFMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("Enter document title")
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TPDFWhite,
                        unfocusedTextColor = TPDFWhite,
                        focusedBorderColor = TPDFOrange,
                        unfocusedBorderColor = Color(0xFF354258),
                        focusedLabelColor = TPDFOrange,
                        cursorColor = TPDFOrange
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Editor
        Card(
            colors = CardDefaults.cardColors(
                containerColor = TPDFCard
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
                        color = TPDFOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        "Write Your Content",
                        color = TPDFWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    "अपना टेक्स्ट यहाँ लिखें",
                    color = TPDFMuted,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 250.dp),
                    placeholder = {
                        Text(
                            "यहाँ हिंदी या English में अपना डॉक्यूमेंट लिखें...",
                            color = TPDFMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TPDFWhite,
                        unfocusedTextColor = TPDFWhite,
                        focusedBorderColor = TPDFOrange,
                        unfocusedBorderColor = Color(0xFF354258),
                        cursorColor = TPDFOrange
                    ),
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Words: $wordCount",
                        color = TPDFMuted,
                        fontSize = 12.sp
                    )

                    Text(
                        "Characters: ${text.length}",
                        color = TPDFMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Document summary
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF202D41)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "PDF DOCUMENT",
                        color = TPDFOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Text(
                        "A4 • Multi-page",
                        color = TPDFWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "Hindi & English text support",
                        color = TPDFMuted,
                        fontSize = 11.sp
                    )
                }

                Text(
                    "📄",
                    fontSize = 35.sp
                )
            }
        }

        // Create PDF button
        Button(
            onClick = { createPdf() },
            enabled = text.isNotBlank() && !generating,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TPDFOrange,
                contentColor = Color.Black,
                disabledContainerColor = Color(0xFF465064),
                disabledContentColor = TPDFMuted
            ),
            shape = RoundedCornerShape(15.dp)
        ) {
            if (generating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.Black,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Creating PDF...")
            } else {
                Text(
                    "✦  Create & Save PDF",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        OutlinedButton(
            onClick = {
                if (!generating) {
                    title = "My Document"
                    text = ""
                    status = "टेक्स्ट साफ कर दिया गया।"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TPDFWhite
            )
        ) {
            Text("Clear Document")
        }

        // Status
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF202D41)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    "STATUS",
                    color = TPDFOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    status,
                    color = if (status.contains("सफलतापूर्वक")) {
                        TPDFGreen
                    } else {
                        TPDFWhite
                    },
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}
