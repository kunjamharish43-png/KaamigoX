
package com.kaamigox.app

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions

private val ITOBackground = Color(0xFF080D18)
private val ITOCard = Color(0xFF131D2E)
private val ITOCardLight = Color(0xFF1B2940)
private val ITOOrange = Color(0xFFFF8A32)
private val ITOMuted = Color(0xFF9AA9BD)
private val ITOWhite = Color(0xFFF4F7FC)
private val ITOSuccess = Color(0xFF42C99A)

@Composable
fun ImageToTextTool() {

    val context = LocalContext.current

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            try {
                extractedText = ""
                status = "फोटो लोड हो रही है..."

                bitmap = if (Build.VERSION.SDK_INT >= 28) {
                    val source = ImageDecoder.createSource(
                        context.contentResolver,
                        uri
                    )
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(
                        context.contentResolver,
                        uri
                    )
                }

                status = "फोटो सफलतापूर्वक लोड हो गई।"

            } catch (e: Exception) {
                bitmap = null
                status = "फोटो खोलने में समस्या: ${e.message}"
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->

        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw Exception("फाइल नहीं खुल सकी")

                output.use {
                    it.write(extractedText.toByteArray(Charsets.UTF_8))
                }

                status = "TXT फाइल सफलतापूर्वक सेव हो गई।"

            } catch (e: Exception) {
                status = "फाइल सेव नहीं हुई: ${e.message}"
            }
        }
    }

    fun recognizeText() {

        val selectedBitmap = bitmap ?: return

        if (isProcessing) return

        isProcessing = true
        extractedText = ""
        status = "हिंदी और English टेक्स्ट पहचाना जा रहा है..."

        val image = InputImage.fromBitmap(selectedBitmap, 0)

        val latinRecognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )

        val devanagariRecognizer = TextRecognition.getClient(
            DevanagariTextRecognizerOptions.Builder().build()
        )

        latinRecognizer.process(image)
            .addOnSuccessListener { latinResult ->

                devanagariRecognizer.process(image)
                    .addOnSuccessListener { hindiResult ->

                        val englishText = latinResult.text
                        val hindiText = hindiResult.text

                        extractedText = listOf(
                            hindiText,
                            englishText
                        )
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString("\n\n")

                        status = if (extractedText.isBlank()) {
                            "कोई टेक्स्ट नहीं मिला। साफ फोटो चुनकर दोबारा कोशिश करें।"
                        } else {
                            "टेक्स्ट सफलतापूर्वक पहचान लिया गया।"
                        }

                        isProcessing = false

                        latinRecognizer.close()
                        devanagariRecognizer.close()
                    }
                    .addOnFailureListener { error ->

                        extractedText = latinResult.text

                        status = "हिंदी पहचान में समस्या: ${error.message}"

                        isProcessing = false

                        latinRecognizer.close()
                        devanagariRecognizer.close()
                    }
            }
            .addOnFailureListener { error ->

                status = "टेक्स्ट पहचान में समस्या: ${error.message}"

                isProcessing = false

                latinRecognizer.close()
                devanagariRecognizer.close()
            }
    }

    val wordCount = extractedText
        .trim()
        .split(Regex("\\s+"))
        .count { it.isNotBlank() }

    val characterCount = extractedText.length

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ITOBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // HEADER

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                text = "OCR STUDIO",
                color = ITOOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                text = "Image to Text",
                color = ITOWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "फोटो से हिंदी और English टेक्स्ट निकालें।",
                color = ITOMuted,
                fontSize = 14.sp
            )
        }

        // FEATURE CARD

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = ITOCard
            )
        ) {

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "✦",
                        color = ITOOrange,
                        fontSize = 24.sp
                    )

                    Spacer(Modifier.width(10.dp))

                    Column {
                        Text(
                            "Smart Text Recognition",
                            color = ITOWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Hindi + English • On-device OCR",
                            color = ITOMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = "अपनी इमेज चुनें और उसमें मौजूद टेक्स्ट को डिजिटल टेक्स्ट में बदलें।",
                    color = ITOMuted,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )

                Button(
                    onClick = {
                        picker.launch("image/*")
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ITOOrange,
                        contentColor = Color.Black
                    )
                ) {

                    Text(
                        if (bitmap == null) "📷  फोटो चुनें"
                        else "📷  दूसरी फोटो चुनें",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // IMAGE PREVIEW

        bitmap?.let { selectedBitmap ->

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ITOCard
                )
            ) {

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            "IMAGE PREVIEW",
                            color = ITOOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            "${selectedBitmap.width} × ${selectedBitmap.height}",
                            color = ITOMuted,
                            fontSize = 11.sp
                        )
                    }

                    Image(
                        bitmap = selectedBitmap.asImageBitmap(),
                        contentDescription = "Selected image preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            bitmap = null
                            extractedText = ""
                            status = "फोटो हटा दी गई।"
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "✕  फोटो हटाएँ",
                            color = ITOWhite
                        )
                    }
                }
            }

            // RECOGNIZE BUTTON

            Button(
                onClick = {
                    recognizeText()
                },
                enabled = !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ITOOrange,
                    contentColor = Color.Black
                )
            ) {

                Text(
                    if (isProcessing) "टेक्स्ट पहचाना जा रहा है..."
                    else "✦  टेक्स्ट निकालें",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // PROCESSING

        if (isProcessing) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ITOCard
                )
            ) {

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    CircularProgressIndicator(
                        color = ITOOrange
                    )

                    Text(
                        "आपकी फोटो स्कैन हो रही है...",
                        color = ITOWhite,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "कृपया कुछ सेकंड इंतजार करें।",
                        color = ITOMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // STATUS

        if (status.isNotBlank()) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ITOCardLight
                )
            ) {

                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "●",
                        color = if (
                            extractedText.isNotBlank()
                        ) ITOSuccess else ITOOrange
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        status,
                        color = ITOWhite,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // EXTRACTED TEXT

        if (extractedText.isNotBlank()) {

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    "EXTRACTED TEXT",
                    color = ITOOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    "आपका टेक्स्ट तैयार है",
                    color = ITOWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                // STATISTICS

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = ITOCard
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {

                            Text(
                                "WORDS",
                                color = ITOMuted,
                                fontSize = 10.sp
                            )

                            Text(
                                "$wordCount",
                                color = ITOWhite,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = ITOCard
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {

                            Text(
                                "CHARACTERS",
                                color = ITOMuted,
                                fontSize = 10.sp
                            )

                            Text(
                                "$characterCount",
                                color = ITOWhite,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // EDITABLE TEXT

                OutlinedTextField(
                    value = extractedText,
                    onValueChange = {
                        extractedText = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp),
                    label = {
                        Text("निकाला गया टेक्स्ट")
                    },
                    placeholder = {
                        Text("यहाँ टेक्स्ट दिखाई देगा...")
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ITOOrange,
                        unfocusedBorderColor = ITOCardLight,
                        focusedTextColor = ITOWhite,
                        unfocusedTextColor = ITOWhite,
                        focusedLabelColor = ITOOrange,
                        unfocusedLabelColor = ITOMuted,
                        cursorColor = ITOOrange
                    )
                )

                // COPY

                Button(
                    onClick = {

                        val clipboard = context.getSystemService(
                            Context.CLIPBOARD_SERVICE
                        ) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                "OCR Text",
                                extractedText
                            )
                        )

                        status = "टेक्स्ट कॉपी हो गया।"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ITOOrange,
                        contentColor = Color.Black
                    )
                ) {

                    Text(
                        "▣  टेक्स्ट कॉपी करें",
                        fontWeight = FontWeight.Bold
                    )
                }

                // SAVE TXT

                OutlinedButton(
                    onClick = {
                        saveLauncher.launch("OCR_Text.txt")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {

                    Text(
                        "↓  TXT फाइल में सेव करें",
                        color = ITOWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // CLEAR TEXT

                OutlinedButton(
                    onClick = {
                        extractedText = ""
                        status = "निकाला गया टेक्स्ट साफ कर दिया गया।"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp)
                ) {

                    Text(
                        "टेक्स्ट साफ करें",
                        color = ITOMuted
                    )
                }
            }
        }

        // FOOTER

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = ITOCard
            )
        ) {

            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                Text(
                    "✦  OCR TIP",
                    color = ITOOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "बेहतर परिणाम के लिए साफ, सीधी और अच्छी रोशनी वाली फोटो चुनें।",
                    color = ITOMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
