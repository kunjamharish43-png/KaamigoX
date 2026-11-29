
package com.kaamigox.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.core.content.ContextCompat

private val STTBackground = Color(0xFF080D18)
private val STTCard = Color(0xFF131D2E)
private val STTCardLight = Color(0xFF1B2940)
private val STTOrange = Color(0xFFFF8A32)
private val STTWhite = Color(0xFFF4F7FC)
private val STTMuted = Color(0xFF9AA9BD)
private val STTGreen = Color(0xFF42C99A)

@Composable
fun SpeechToTextTool() {

    val context = LocalContext.current

    var language by remember { mutableStateOf("hi-IN") }
    var offlineMode by remember { mutableStateOf(true) }
    var recognizedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    var speechRecognizer by remember {
        mutableStateOf<SpeechRecognizer?>(null)
    }

    val currentRecognizer by rememberUpdatedState(speechRecognizer)

    fun startListening() {

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            status = "इस फोन में Speech Recognition उपलब्ध नहीं है।"
            return
        }

        val recognizer = if (offlineMode) {

            if (
                Build.VERSION.SDK_INT >= 31 &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            ) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                status = "Offline Speech Recognition उपलब्ध नहीं है। भाषा पैक डाउनलोड करें या Online मोड चुनें।"
                return
            }

        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }

        speechRecognizer?.destroy()
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                status = "अब बोलना शुरू करें..."
                isListening = true
            }

            override fun onBeginningOfSpeech() {
                status = "आपकी आवाज सुनी जा रही है..."
            }

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                status = "आवाज प्रोसेस हो रही है..."
            }

            override fun onError(error: Int) {

                isListening = false

                status = when (error) {
                    SpeechRecognizer.ERROR_AUDIO ->
                        "माइक्रोफोन में समस्या।"

                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "नेटवर्क की समस्या। इंटरनेट जाँचें।"

                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "आवाज से टेक्स्ट नहीं मिला। दोबारा कोशिश करें।"

                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "कोई आवाज नहीं मिली। दोबारा बोलें।"

                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "माइक्रोफोन की अनुमति नहीं मिली।"

                    else ->
                        "Speech Recognition में समस्या। फिर कोशिश करें।"
                }

                speechRecognizer = null
            }

            override fun onResults(results: Bundle?) {

                val matches = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val result = matches?.firstOrNull().orEmpty()

                if (result.isNotBlank()) {

                    recognizedText = if (recognizedText.isBlank()) {
                        result
                    } else {
                        recognizedText.trimEnd() + "\n" + result
                    }

                    status = "टेक्स्ट सफलतापूर्वक पहचान लिया गया।"

                } else {
                    status = "कोई टेक्स्ट नहीं मिला।"
                }

                isListening = false
                speechRecognizer = null
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                language
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                language
            )

            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true
            )

            putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS,
                3
            )

            if (offlineMode) {
                putExtra(
                    RecognizerIntent.EXTRA_PREFER_OFFLINE,
                    true
                )
            }
        }

        try {

            isListening = true
            status = "Speech Recognition शुरू हो रहा है..."

            recognizer.startListening(intent)

        } catch (e: Exception) {

            isListening = false
            status = "शुरू नहीं हो सका: ${e.message}"

            speechRecognizer = null
            recognizer.destroy()
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startListening()
            } else {
                status = "माइक्रोफोन की अनुमति जरूरी है।"
            }
        }

    val saveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/plain")
        ) { uri: Uri? ->

            if (uri != null) {

                try {

                    val output = context.contentResolver.openOutputStream(uri)
                        ?: throw Exception("फाइल नहीं खुल सकी")

                    output.use {
                        it.write(
                            recognizedText.toByteArray(Charsets.UTF_8)
                        )
                    }

                    status = "TXT फाइल सफलतापूर्वक सेव हो गई।"

                } catch (e: Exception) {
                    status = "फाइल सेव नहीं हुई: ${e.message}"
                }
            }
        }

    DisposableEffect(Unit) {
        onDispose {
            currentRecognizer?.destroy()
        }
    }

    val wordCount = recognizedText
        .trim()
        .split(Regex("\\s+"))
        .count { it.isNotBlank() }

    val characterCount = recognizedText.length

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(STTBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // HEADER

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                "VOICE STUDIO",
                color = STTOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Speech to Text",
                color = STTWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "आपकी आवाज़ को टेक्स्ट में बदलें।",
                color = STTMuted,
                fontSize = 14.sp
            )
        }

        // RECORDING CARD

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = STTCard
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Box(
                    modifier = Modifier
                        .size(94.dp)
                        .background(
                            if (isListening) {
                                Color(0xFF3A2028)
                            } else {
                                STTCardLight
                            },
                            RoundedCornerShape(50.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        if (isListening) "🎙️" else "🎤",
                        fontSize = 42.sp
                    )
                }

                Text(
                    if (isListening) {
                        "Listening..."
                    } else {
                        "Ready to Listen"
                    },
                    color = STTWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (isListening) {
                        "आपकी आवाज़ रिकॉर्ड की जा रही है।"
                    } else {
                        "माइक बटन दबाएँ और बोलना शुरू करें।"
                    },
                    color = STTMuted,
                    fontSize = 13.sp
                )

                if (isListening) {

                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp),
                        color = STTOrange,
                        trackColor = STTCardLight
                    )
                }

                Button(
                    onClick = {

                        if (isListening) {

                            speechRecognizer?.stopListening()
                            status = "आवाज प्रोसेस हो रही है..."

                        } else {

                            val permissionGranted =
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED

                            if (permissionGranted) {
                                startListening()
                            } else {
                                permissionLauncher.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) {
                            Color(0xFFE05252)
                        } else {
                            STTOrange
                        },
                        contentColor = Color.Black
                    )
                ) {

                    Text(
                        if (isListening) {
                            "■  सुनना बंद करें"
                        } else {
                            "🎤  बोलना शुरू करें"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // LANGUAGE SELECTION

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "LANGUAGE",
                color = STTOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            enabled = !isListening
                        ) {
                            language = "hi-IN"
                        },
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (language == "hi-IN") {
                            STTCardLight
                        } else {
                            STTCard
                        }
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        RadioButton(
                            selected = language == "hi-IN",
                            onClick = {
                                if (!isListening) language = "hi-IN"
                            },
                            enabled = !isListening,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = STTOrange
                            )
                        )

                        Text(
                            "हिंदी",
                            color = STTWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            enabled = !isListening
                        ) {
                            language = "en-IN"
                        },
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (language == "en-IN") {
                            STTCardLight
                        } else {
                            STTCard
                        }
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        RadioButton(
                            selected = language == "en-IN",
                            onClick = {
                                if (!isListening) language = "en-IN"
                            },
                            enabled = !isListening,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = STTOrange
                            )
                        )

                        Text(
                            "English",
                            color = STTWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // RECOGNITION MODE

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "RECOGNITION MODE",
                color = STTOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            enabled = !isListening
                        ) {
                            offlineMode = true
                        },
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (offlineMode) {
                            STTCardLight
                        } else {
                            STTCard
                        }
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            RadioButton(
                                selected = offlineMode,
                                onClick = {
                                    if (!isListening) offlineMode = true
                                },
                                enabled = !isListening,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = STTOrange
                                )
                            )

                            Text(
                                "Offline",
                                color = STTWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            "बिना इंटरनेट",
                            color = STTMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            enabled = !isListening
                        ) {
                            offlineMode = false
                        },
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!offlineMode) {
                            STTCardLight
                        } else {
                            STTCard
                        }
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            RadioButton(
                                selected = !offlineMode,
                                onClick = {
                                    if (!isListening) offlineMode = false
                                },
                                enabled = !isListening,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = STTOrange
                                )
                            )

                            Text(
                                "Online",
                                color = STTWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            "इंटरनेट आवश्यक",
                            color = STTMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Text(
                "Offline मोड के लिए फोन में संबंधित भाषा का Speech Pack उपलब्ध होना चाहिए।",
                color = STTMuted,
                fontSize = 11.sp
            )
        }

        // STATUS

        if (status.isNotBlank()) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = STTCardLight
                )
            ) {

                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "●",
                        color = if (isListening) {
                            STTOrange
                        } else {
                            STTGreen
                        }
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        status,
                        color = STTWhite,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // TRANSCRIPTION OUTPUT

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "TRANSCRIPTION",
                color = STTOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Text(
                "आपका टेक्स्ट",
                color = STTWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = recognizedText,
                onValueChange = {
                    recognizedText = it
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp),
                label = {
                    Text("यहाँ आपका टेक्स्ट आएगा")
                },
                placeholder = {
                    Text("बोलना शुरू करें...")
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = STTOrange,
                    unfocusedBorderColor = STTCardLight,
                    focusedTextColor = STTWhite,
                    unfocusedTextColor = STTWhite,
                    focusedLabelColor = STTOrange,
                    unfocusedLabelColor = STTMuted,
                    cursorColor = STTOrange
                )
            )
        }

        // TEXT STATISTICS

        if (recognizedText.isNotBlank()) {

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = STTCard
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {

                        Text(
                            "WORDS",
                            color = STTMuted,
                            fontSize = 10.sp
                        )

                        Text(
                            "$wordCount",
                            color = STTWhite,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = STTCard
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {

                        Text(
                            "CHARACTERS",
                            color = STTMuted,
                            fontSize = 10.sp
                        )

                        Text(
                            "$characterCount",
                            color = STTWhite,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // COPY BUTTON

            Button(
                onClick = {

                    val clipboard = context.getSystemService(
                        Context.CLIPBOARD_SERVICE
                    ) as ClipboardManager

                    clipboard.setPrimaryClip(
                        ClipData.newPlainText(
                            "Speech Text",
                            recognizedText
                        )
                    )

                    status = "टेक्स्ट कॉपी हो गया।"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = STTOrange,
                    contentColor = Color.Black
                )
            ) {

                Text(
                    "▣  टेक्स्ट कॉपी करें",
                    fontWeight = FontWeight.Bold
                )
            }

            // SAVE BUTTON

            OutlinedButton(
                onClick = {
                    saveLauncher.launch("Speech_Text.txt")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(13.dp)
            ) {

                Text(
                    "↓  TXT फाइल में सेव करें",
                    color = STTWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // CLEAR BUTTON

            OutlinedButton(
                onClick = {
                    recognizedText = ""
                    status = "टेक्स्ट साफ हो गया।"
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp)
            ) {

                Text(
                    "टेक्स्ट साफ करें",
                    color = STTMuted
                )
            }
        }

        // FOOTER TIP

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = STTCard
            )
        ) {

            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                Text(
                    "✦  VOICE TIP",
                    color = STTOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "बेहतर परिणाम के लिए शांत जगह पर स्पष्ट और सामान्य गति से बोलें।",
                    color = STTMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
