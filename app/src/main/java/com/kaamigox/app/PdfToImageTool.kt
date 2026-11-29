
package com.kaamigox.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val P2INavy = Color(0xFF0B1220)
private val P2ICard = Color(0xFF172337)
private val P2IOrange = Color(0xFFFF8A32)
private val P2IWhite = Color(0xFFF5F7FA)
private val P2IMuted = Color(0xFF9BAAC0)

@Composable
fun PdfToImageTool() {
    val context = LocalContext.current

    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageNumber by remember { mutableStateOf("1") }
    var message by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }

    var singleImageBytes by remember {
        mutableStateOf<ByteArray?>(null)
    }

    var allImagesZip by remember {
        mutableStateOf<ByteArray?>(null)
    }

    val previewBitmap = remember(singleImageBytes) {
        singleImageBytes?.let {
            BitmapFactory.decodeByteArray(it, 0, it.size)
        }
    }

    fun getPdfName(uri: Uri): String {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                    )
                    if (index >= 0) {
                        cursor.getString(index) ?: "Document.pdf"
                    } else {
                        "Document.pdf"
                    }
                } else {
                    "Document.pdf"
                }
            } ?: "Document.pdf"
        } catch (e: Exception) {
            "Document.pdf"
        }
    }

    fun getPageCount(uri: Uri): Int {
        val descriptor = context.contentResolver
            .openFileDescriptor(uri, "r") ?: return 0

        descriptor.use {
            PdfRenderer(it).use { renderer ->
                return renderer.pageCount
            }
        }
    }

    fun renderPage(uri: Uri, index: Int): ByteArray? {
        val descriptor = context.contentResolver
            .openFileDescriptor(uri, "r") ?: return null

        descriptor.use {
            PdfRenderer(it).use { renderer ->
                if (index !in 0 until renderer.pageCount) {
                    return null
                }

                renderer.openPage(index).use { page ->
                    val scale = minOf(
                        2f,
                        2000f / maxOf(page.width, page.height)
                    )

                    val width = (page.width * scale).toInt()
                    val height = (page.height * scale).toInt()

                    val bitmap = Bitmap.createBitmap(
                        width,
                        height,
                        Bitmap.Config.ARGB_8888
                    )

                    try {
                        bitmap.eraseColor(android.graphics.Color.WHITE)

                        page.render(
                            bitmap,
                            null,
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )

                        val output = ByteArrayOutputStream()

                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            95,
                            output
                        )

                        return output.toByteArray()
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val count = getPageCount(uri)

                if (count > 0) {
                    pdfUri = uri
                    pdfName = getPdfName(uri)
                    pageCount = count
                    pageNumber = "1"
                    singleImageBytes = null
                    allImagesZip = null
                    message = "PDF सफलतापूर्वक चुनी गई।"
                    isError = false
                } else {
                    message = "PDF में कोई पेज नहीं मिला।"
                    isError = true
                }
            } catch (e: Exception) {
                message = "PDF खोलने में समस्या हुई।"
                isError = true
            }
        }
    }

    val singleSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null && singleImageBytes != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)

                if (output != null) {
                    output.use {
                        it.write(singleImageBytes!!)
                    }
                    message = "JPG इमेज सफलतापूर्वक सेव हो गई!"
                    isError = false
                } else {
                    message = "JPG सेव नहीं हो पाई।"
                    isError = true
                }
            } catch (e: Exception) {
                message = "JPG सेव नहीं हो पाई।"
                isError = true
            }
        }
    }

    val zipSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && allImagesZip != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)

                if (output != null) {
                    output.use {
                        it.write(allImagesZip!!)
                    }
                    message = "सभी पेज की JPG ZIP में सेव हो गई!"
                    isError = false
                } else {
                    message = "ZIP फाइल सेव नहीं हो पाई।"
                    isError = true
                }
            } catch (e: Exception) {
                message = "ZIP फाइल सेव नहीं हो पाई।"
                isError = true
            }
        }
    }

    fun createSingleImage() {
        val uri = pdfUri ?: return
        val page = pageNumber.toIntOrNull()

        if (page == null || page !in 1..pageCount) {
            message = "कृपया सही पेज नंबर डालें।"
            isError = true
            return
        }

        isProcessing = true
        singleImageBytes = null
        allImagesZip = null

        try {
            singleImageBytes = renderPage(uri, page - 1)

            if (singleImageBytes != null) {
                message = "पेज $page की JPG तैयार है।"
                isError = false
            } else {
                message = "इमेज नहीं बन पाई।"
                isError = true
            }
        } catch (e: Exception) {
            singleImageBytes = null
            message = "JPG बनाने में समस्या हुई।"
            isError = true
        } finally {
            isProcessing = false
        }
    }

    fun createAllImages() {
        val uri = pdfUri ?: return

        isProcessing = true
        singleImageBytes = null
        allImagesZip = null

        try {
            val output = ByteArrayOutputStream()

            ZipOutputStream(output).use { zip ->
                for (index in 0 until pageCount) {
                    val imageBytes = renderPage(uri, index)
                        ?: throw Exception("Page conversion failed")

                    val fileName = "page_${(index + 1).toString().padStart(3, '0')}.jpg"

                    zip.putNextEntry(ZipEntry(fileName))
                    zip.write(imageBytes)
                    zip.closeEntry()
                }
            }

            allImagesZip = output.toByteArray()
            message = "$pageCount पेज की JPG तैयार हैं!"
            isError = false

        } catch (e: Exception) {
            allImagesZip = null
            message = "सभी पेज बदलने में समस्या हुई।"
            isError = true
        } finally {
            isProcessing = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        P2INavy,
                        Color(0xFF101C30),
                        P2INavy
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
                            P2IOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "JPG",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = P2IOrange
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    "PDF IMAGE STUDIO",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = P2IWhite
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    "PDF to JPG • Preview • Export",
                    fontSize = 13.sp,
                    color = P2IMuted
                )
            }

            // Select PDF
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = P2ICard
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text(
                        "01  |  SELECT PDF",
                        color = P2IOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "अपनी PDF चुनें",
                        color = P2IWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "PDF के पेज को High Quality JPG इमेज में बदलें।",
                        color = P2IMuted,
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = {
                            pdfPicker.launch(arrayOf("application/pdf"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = P2IOrange,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            "＋  Select PDF File",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Selected PDF Details
            if (pdfUri != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = P2ICard
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "02  |  SELECTED DOCUMENT",
                            color = P2IOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            pdfName,
                            color = P2IWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF202F44)
                                ),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(13.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "$pageCount",
                                        color = P2IOrange,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Total Pages",
                                        color = P2IMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF202F44)
                                ),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(13.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "JPG",
                                        color = P2IOrange,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Output Format",
                                        color = P2IMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Single Page Conversion
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = P2ICard
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Text(
                            "03  |  SINGLE PAGE",
                            color = P2IOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "एक पेज को JPG बनाएँ",
                            color = P2IWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "जिस पेज को बदलना है उसका नंबर लिखें।",
                            color = P2IMuted,
                            fontSize = 13.sp
                        )

                        OutlinedTextField(
                            value = pageNumber,
                            onValueChange = {
                                pageNumber = it.filter { char ->
                                    char.isDigit()
                                }
                                singleImageBytes = null
                                message = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text("Page Number (1 to $pageCount)")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = P2IWhite,
                                unfocusedTextColor = P2IWhite,
                                focusedBorderColor = P2IOrange,
                                unfocusedBorderColor = P2IMuted.copy(alpha = 0.5f),
                                focusedLabelColor = P2IOrange,
                                unfocusedLabelColor = P2IMuted,
                                cursorColor = P2IOrange
                            )
                        )

                        Button(
                            onClick = { createSingleImage() },
                            enabled = !isProcessing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = P2IOrange,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                "✦  Convert Selected Page",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Preview
                if (previewBitmap != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = P2ICard
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            Text(
                                "04  |  IMAGE PREVIEW",
                                modifier = Modifier.fillMaxWidth(),
                                color = P2IOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "आपकी JPG तैयार है!",
                                color = P2IWhite,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color.White,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Converted PDF page preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 420.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    val page = pageNumber.toIntOrNull() ?: 1
                                    singleSaveLauncher.launch(
                                        "KaamigoX_Page_$page.jpg"
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(53.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = P2IOrange,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(
                                    "↓  Save Single JPG",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // All Pages Conversion
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = P2ICard
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Text(
                            "05  |  ALL PAGES",
                            color = P2IOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "सभी पेज JPG में बदलें",
                            color = P2IWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "PDF के सभी पेज अलग-अलग JPG बनेंगे और एक ZIP फाइल में सेव होंगे।",
                            color = P2IMuted,
                            fontSize = 13.sp
                        )

                        Button(
                            onClick = { createAllImages() },
                            enabled = !isProcessing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(53.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF263B57),
                                contentColor = P2IWhite
                            )
                        ) {
                            Text(
                                "▣  Convert All Pages",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (allImagesZip != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF17372D)
                                ),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "✓  All JPG Images Ready",
                                        color = Color(0xFF6EE7A0),
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "$pageCount पेज ZIP फाइल में तैयार हैं।",
                                        color = P2IMuted,
                                        fontSize = 13.sp
                                    )

                                    Button(
                                        onClick = {
                                            zipSaveLauncher.launch(
                                                "KaamigoX_All_Pages.zip"
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4ADE80),
                                            contentColor = Color.Black
                                        )
                                    ) {
                                        Text(
                                            "↓  Save All JPG Images (ZIP)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Processing
            if (isProcessing) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = P2ICard.copy(alpha = 0.8f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = P2IOrange
                        )

                        Text(
                            "कृपया प्रतीक्षा करें...",
                            color = P2IWhite,
                            fontWeight = FontWeight.SemiBold
                        )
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

            // Clear
            OutlinedButton(
                onClick = {
                    pdfUri = null
                    pdfName = ""
                    pageCount = 0
                    pageNumber = "1"
                    singleImageBytes = null
                    allImagesZip = null
                    message = ""
                    isError = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = P2IWhite
                )
            ) {
                Text(
                    "✕  Clear All",
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = P2ICard.copy(alpha = 0.8f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("⚡", fontSize = 24.sp)

                    Column {
                        Text(
                            "Offline PDF Conversion",
                            color = P2IWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "PDF आपके फोन पर ही JPG में बदली जाती है।",
                            color = P2IMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
