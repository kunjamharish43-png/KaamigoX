
package com.kaamigox.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions

private val ITBackground = Color(0xFF0B1220)
private val ITCard = Color(0xFF151F30)
private val ITOrange = Color(0xFFFF8A32)
private val ITMuted = Color(0xFF9AA9BD)
private val ITWhite = Color(0xFFF5F7FB)
private val ITGreen = Color(0xFF45C98A)

@Composable
fun ImageTranslatorTool() {
    val context = LocalContext.current

    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourceLanguage by remember { mutableStateOf("en") }
    var extractedText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf("अपनी फोटो चुनें और अनुवाद शुरू करें।")
    }
    var loading by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap = context.contentResolver
                    .openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }

                if (bitmap != null) {
                    imageBitmap = bitmap
                    extractedText = ""
                    translatedText = ""
                    status = "फोटो तैयार है। अब अनुवाद करें।"
                } else {
                    status = "फोटो खोल नहीं पाए।"
                }
            } catch (e: Exception) {
                status = "फोटो खोलने में समस्या हुई।"
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            imageBitmap = bitmap
            extractedText = ""
            translatedText = ""
            status = "कैमरा फोटो तैयार है। अब अनुवाद करें।"
        }
    }

    fun copyText(text: String, label: String) {
        val clipboard = context.getSystemService(
            Context.CLIPBOARD_SERVICE
        ) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText(label, text)
        )

        status = "$label कॉपी हो गया।"
    }

    fun translateImage() {
        val bitmap = imageBitmap

        if (bitmap == null) {
            status = "पहले फोटो चुनें या कैमरे से फोटो लें।"
            return
        }

        loading = true
        extractedText = ""
        translatedText = ""
        status = "फोटो से टेक्स्ट पहचाना जा रहा है..."

        val recognizer = if (sourceLanguage == "hi") {
            TextRecognition.getClient(
                DevanagariTextRecognizerOptions.Builder().build()
            )
        } else {
            TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
            )
        }

        val inputImage = InputImage.fromBitmap(bitmap, 0)

        recognizer.process(inputImage)
            .addOnSuccessListener { result ->
                extractedText = result.text

                if (result.text.isBlank()) {
                    loading = false
                    status = "फोटो में कोई टेक्स्ट नहीं मिला।"
                    recognizer.close()
                } else {
                    status = "टेक्स्ट मिल गया। अनुवाद तैयार हो रहा है..."

                    val source = if (sourceLanguage == "hi") {
                        TranslateLanguage.HINDI
                    } else {
                        TranslateLanguage.ENGLISH
                    }

                    val target = if (sourceLanguage == "hi") {
                        TranslateLanguage.ENGLISH
                    } else {
                        TranslateLanguage.HINDI
                    }

                    val options = TranslatorOptions.Builder()
                        .setSourceLanguage(source)
                        .setTargetLanguage(target)
                        .build()

                    val translator = Translation.getClient(options)

                    translator.downloadModelIfNeeded(
                        DownloadConditions.Builder().build()
                    ).addOnSuccessListener {
                        translator.translate(result.text)
                            .addOnSuccessListener { translation ->
                                translatedText = translation
                                status = "अनुवाद सफलतापूर्वक पूरा हुआ।"
                                loading = false
                                translator.close()
                                recognizer.close()
                            }
                            .addOnFailureListener { error ->
                                status = "अनुवाद नहीं हुआ: ${error.localizedMessage ?: "अज्ञात समस्या"}"
                                loading = false
                                translator.close()
                                recognizer.close()
                            }
                    }.addOnFailureListener { error ->
                        status = "भाषा मॉडल डाउनलोड नहीं हुआ: ${error.localizedMessage ?: "नेटवर्क जाँचें"}"
                        loading = false
                        translator.close()
                        recognizer.close()
                    }
                }
            }
            .addOnFailureListener { error ->
                status = "टेक्स्ट पहचानने में समस्या: ${error.localizedMessage ?: "अज्ञात समस्या"}"
                loading = false
                recognizer.close()
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ITBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "IMAGE TRANSLATOR",
                color = ITOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Translation Studio",
                color = ITWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "फोटो में लिखे टेक्स्ट को आसानी से हिंदी या English में बदलें।",
                color = ITMuted,
                fontSize = 14.sp
            )
        }

        // Language selection
        Card(
            colors = CardDefaults.cardColors(
                containerColor = ITCard
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "TRANSLATION LANGUAGE",
                    color = ITMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageOption(
                        title = "English",
                        subtitle = "EN",
                        selected = sourceLanguage == "en",
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!loading) {
                            sourceLanguage = "en"
                            extractedText = ""
                            translatedText = ""
                            status = "Source language English चुनी गई।"
                        }
                    }

                    Text(
                        "→",
                        color = ITOrange,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    LanguageOption(
                        title = "हिंदी",
                        subtitle = "HI",
                        selected = sourceLanguage == "hi",
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!loading) {
                            sourceLanguage = "hi"
                            extractedText = ""
                            translatedText = ""
                            status = "Source language हिंदी चुनी गई।"
                        }
                    }
                }

                Text(
                    if (sourceLanguage == "en") {
                        "English से हिंदी में अनुवाद होगा"
                    } else {
                        "हिंदी से English में अनुवाद होगा"
                    },
                    color = ITOrange,
                    fontSize = 12.sp
                )
            }
        }

        // Image selection
        Card(
            colors = CardDefaults.cardColors(
                containerColor = ITCard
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
                        color = ITOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        "Choose Your Image",
                        color = ITWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (imageBitmap == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                            .background(
                                Color(0xFF202D41),
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("🖼️", fontSize = 35.sp)
                            Text(
                                "Select an image to translate",
                                color = ITMuted,
                                fontSize = 13.sp
                            )
                            Text(
                                "JPG • PNG",
                                color = ITMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Image(
                        bitmap = imageBitmap!!.asImageBitmap(),
                        contentDescription = "Selected image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        contentScale = ContentScale.Fit
                    )

                    Text(
                        "Image ready for translation",
                        color = ITGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (!loading) {
                                galleryLauncher.launch("image/*")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ITOrange,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "🖼 Gallery",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!loading) cameraLauncher.launch(null)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ITWhite
                        )
                    ) {
                        Text("📷 Camera")
                    }
                }

                if (imageBitmap != null) {
                    OutlinedButton(
                        onClick = {
                            if (!loading) {
                                imageBitmap = null
                                extractedText = ""
                                translatedText = ""
                                status = "फोटो हटा दी गई।"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFFF7777)
                        )
                    ) {
                        Text("Remove Image")
                    }
                }
            }
        }

        // Translate action
        Button(
            onClick = { translateImage() },
            enabled = imageBitmap != null && !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ITOrange,
                contentColor = Color.Black,
                disabledContainerColor = Color(0xFF465064),
                disabledContentColor = ITMuted
            ),
            shape = RoundedCornerShape(15.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.Black,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Processing...")
            } else {
                Text(
                    "✦  Translate Image",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Status panel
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "PROCESSING STATUS",
                    color = ITOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    status,
                    color = ITWhite,
                    fontSize = 13.sp
                )

                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ITOrange,
                        trackColor = Color(0xFF39465A)
                    )
                }
            }
        }

        // Extracted text
        if (extractedText.isNotBlank()) {
            ResultPanel(
                number = "02",
                title = "Extracted Text",
                subtitle = "फोटो से पहचाना गया मूल टेक्स्ट",
                text = extractedText,
                buttonText = "Copy Original Text",
                onCopy = {
                    copyText(extractedText, "Original text")
                }
            )
        }

        // Translation result
        if (translatedText.isNotBlank()) {
            ResultPanel(
                number = "03",
                title = "Translation Result",
                subtitle = if (sourceLanguage == "en") {
                    "हिंदी अनुवाद"
                } else {
                    "English Translation"
                },
                text = translatedText,
                buttonText = "Copy Translation",
                onCopy = {
                    copyText(translatedText, "Translation")
                },
                highlighted = true
            )
        }

        // Footer tip
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF17283A)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "💡 Translation Tip",
                    color = ITOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "बेहतर परिणाम के लिए साफ, रोशनी वाली और सीधे कोण से ली गई फोटो इस्तेमाल करें। भाषा मॉडल पहली बार डाउनलोड हो सकता है।",
                    color = ITMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LanguageOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(66.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) {
            Color(0xFF49301F)
        } else {
            Color(0xFF202D41)
        },
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ITOrange else Color(0xFF354258)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                subtitle,
                color = ITOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(8.dp))

            Text(
                title,
                color = ITWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ResultPanel(
    number: String,
    title: String,
    subtitle: String,
    text: String,
    buttonText: String,
    onCopy: () -> Unit,
    highlighted: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = ITCard
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    number,
                    color = ITOrange,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.width(10.dp))

                Column {
                    Text(
                        title,
                        color = ITWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        subtitle,
                        color = ITMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.weight(1f))

                if (highlighted) {
                    Text(
                        "✓",
                        color = ITGreen,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                color = if (highlighted) {
                    Color(0xFF1B352F)
                } else {
                    Color(0xFF202D41)
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    color = ITWhite,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }

            OutlinedButton(
                onClick = onCopy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ITOrange
                )
            ) {
                Text(
                    "▣  $buttonText",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
