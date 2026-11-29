
package com.kaamigox.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

private val PMBackground = Color(0xFF0B1020)
private val PMCard = Color(0xFF151E32)
private val PMOrange = Color(0xFFFF8A32)
private val PMText = Color(0xFFF5F7FF)
private val PMMuted = Color(0xFF9AA8BD)
private val PMGreen = Color(0xFF35C98A)
private val PMRed = Color(0xFFFF626D)

private fun pmGetPdfName(context: Context, uri: Uri): String {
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

@Composable
fun PdfMergerTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFiles by remember {
        mutableStateOf<List<Uri>>(emptyList())
    }

    var status by remember {
        mutableStateOf("कम से कम 2 PDF फाइलें चुनें")
    }

    var isMerging by remember {
        mutableStateOf(false)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedFiles = uris
            status = "${uris.size} PDF फाइलें चुनी गईं"
        }
    }

    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isMerging = true
                status = "PDF फाइलें जोड़ी जा रही हैं..."

                try {
                    val filesToMerge = selectedFiles

                    val pdfBytes = withContext(Dispatchers.IO) {
                        PDFBoxResourceLoader.init(context)

                        val output = ByteArrayOutputStream()
                        val mergedDocument = PDDocument()

                        try {
                            filesToMerge.forEach { fileUri ->
                                context.contentResolver
                                    .openInputStream(fileUri)
                                    ?.use { input ->
                                        PDDocument.load(input).use { source ->
                                            for (i in 0 until source.numberOfPages) {
                                                mergedDocument.importPage(
                                                    source.getPage(i)
                                                )
                                            }
                                        }
                                    } ?: throw Exception(
                                        "PDF फाइल नहीं खुल सकी"
                                    )
                            }

                            if (mergedDocument.numberOfPages == 0) {
                                throw Exception("PDF में कोई पेज नहीं मिला")
                            }

                            mergedDocument.save(output)
                            output.toByteArray()
                        } finally {
                            mergedDocument.close()
                        }
                    }

                    withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openOutputStream(uri)
                            ?.use { stream ->
                                stream.write(pdfBytes)
                            } ?: throw Exception("फाइल सेव नहीं हो सकी")
                    }

                    status = "PDF सफलतापूर्वक मर्ज हो गई!"
                } catch (e: Exception) {
                    status = "त्रुटि: ${e.message ?: "PDF मर्ज नहीं हो सकी"}"
                } finally {
                    isMerging = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PMBackground)
            .padding(18.dp)
    ) {

        // HEADER
        Text(
            text = "PDF WORKSPACE",
            color = PMOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "PDF Merge Studio",
            color = PMText,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "अपनी PDF फाइलों को एक ही डॉक्यूमेंट में जोड़ें।",
            color = PMMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // SELECT FILE CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = PMCard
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
                            PMOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PDF",
                        color = PMOrange,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "अपनी PDF फाइलें चुनें",
                    color = PMText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "कम से कम 2 PDF फाइलें आवश्यक हैं",
                    color = PMMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(15.dp))

                Button(
                    onClick = {
                        picker.launch(arrayOf("application/pdf"))
                    },
                    enabled = !isMerging,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PMOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = "＋  PDF फाइलें चुनें",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // FILE LIST HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Selected Documents",
                color = PMText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${selectedFiles.size} FILES",
                color = PMOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // FILE LIST
        if (selectedFiles.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = PMCard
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
                        fontSize = 38.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "अभी कोई PDF नहीं चुनी गई",
                        color = PMText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "ऊपर दिए गए बटन से PDF जोड़ें",
                        color = PMMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                itemsIndexed(selectedFiles) { index, uri ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = PMCard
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
                                    .size(42.dp)
                                    .background(
                                        PMOrange.copy(alpha = 0.15f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "PDF",
                                    color = PMOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Spacer(modifier = Modifier.width(11.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = pmGetPdfName(context, uri),
                                    color = PMText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Document ${index + 1}",
                                    color = PMMuted,
                                    fontSize = 11.sp
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row {
                                    TextButton(
                                        onClick = {
                                            if (index > 0) {
                                                val updated = selectedFiles.toMutableList()
                                                val item = updated.removeAt(index)
                                                updated.add(index - 1, item)
                                                selectedFiles = updated
                                                status = "PDF का क्रम बदला गया"
                                            }
                                        },
                                        enabled = !isMerging && index > 0,
                                        contentPadding = PaddingValues(
                                            horizontal = 7.dp,
                                            vertical = 0.dp
                                        )
                                    ) {
                                        Text(
                                            "↑",
                                            color = PMText,
                                            fontSize = 19.sp
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            if (index < selectedFiles.lastIndex) {
                                                val updated = selectedFiles.toMutableList()
                                                val item = updated.removeAt(index)
                                                updated.add(index + 1, item)
                                                selectedFiles = updated
                                                status = "PDF का क्रम बदला गया"
                                            }
                                        },
                                        enabled = !isMerging &&
                                                index < selectedFiles.lastIndex,
                                        contentPadding = PaddingValues(
                                            horizontal = 7.dp,
                                            vertical = 0.dp
                                        )
                                    ) {
                                        Text(
                                            "↓",
                                            color = PMText,
                                            fontSize = 19.sp
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        selectedFiles = selectedFiles.filterIndexed {
                                                i, _ -> i != index
                                        }
                                        status = "PDF फाइल हटाई गई"
                                    },
                                    enabled = !isMerging,
                                    contentPadding = PaddingValues(
                                        horizontal = 5.dp,
                                        vertical = 0.dp
                                    )
                                ) {
                                    Text(
                                        "हटाएँ",
                                        color = PMRed,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // STATUS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = PMCard
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMerging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PMOrange,
                        strokeWidth = 2.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                if (status.contains("त्रुटि")) PMRed else PMGreen,
                                RoundedCornerShape(50)
                            )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = status,
                    color = PMMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // MERGE BUTTON
        Button(
            onClick = {
                if (selectedFiles.size < 2) {
                    status = "कृपया कम से कम 2 PDF चुनें"
                } else {
                    savePicker.launch("Merged_PDF.pdf")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            enabled = selectedFiles.size >= 2 && !isMerging,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PMOrange,
                contentColor = Color.Black,
                disabledContainerColor = PMCard,
                disabledContentColor = PMMuted
            )
        ) {
            Text(
                text = if (isMerging) {
                    "PDF मर्ज हो रही है..."
                } else {
                    "MERGE PDF  →"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "आपकी PDF फाइलें डिवाइस पर ही प्रोसेस होती हैं।",
            color = PMMuted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
