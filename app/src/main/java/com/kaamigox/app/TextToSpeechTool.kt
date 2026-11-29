
package com.kaamigox.app

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import java.util.Locale

private val TTSBackground = Color(0xFF080D18)
private val TTSCard = Color(0xFF131D2E)
private val TTSCardLight = Color(0xFF1B2940)
private val TTSOrange = Color(0xFFFF8A32)
private val TTSWhite = Color(0xFFF4F7FC)
private val TTSMuted = Color(0xFF9AA9BD)
private val TTSSuccess = Color(0xFF42C99A)

@Composable
fun TextToSpeechTool() {

    val context = LocalContext.current

    var text by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("hi") }
    var speed by remember { mutableFloatStateOf(1f) }
    var pitch by remember { mutableFloatStateOf(1f) }
    var status by remember { mutableStateOf("अपना टेक्स्ट लिखें।") }
    var ready by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    var tts by remember {
        mutableStateOf<TextToSpeech?>(null)
    }

    DisposableEffect(Unit) {

        val engine = TextToSpeech(context) { result ->

            ready = result == TextToSpeech.SUCCESS

            status = if (ready) {
                "आवाज तैयार है।"
            } else {
                "Text to Speech इंजन उपलब्ध नहीं है।"
            }
        }

        tts = engine

        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {

                override fun onStart(utteranceId: String?) {
                    isSpeaking = true
                    status = "आवाज चलाई जा रही है..."
                }

                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                    status = "आवाज पूरी हो गई।"
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                    status = "आवाज चलाने में समस्या हुई।"
                }

                override fun onError(
                    utteranceId: String?,
                    errorCode: Int
                ) {
                    isSpeaking = false
                    status = "आवाज चलाने में समस्या हुई।"
                }
            }
        )

        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    fun speakText() {

        val engine = tts

        if (!ready || engine == null) {
            status = "आवाज अभी तैयार नहीं है।"
            return
        }

        if (text.isBlank()) {
            status = "पहले टेक्स्ट लिखें।"
            return
        }

        val locale = if (language == "hi") {
            Locale("hi", "IN")
        } else {
            Locale("en", "IN")
        }

        val languageResult = engine.setLanguage(locale)

        if (
            languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            status = "इस भाषा की आवाज उपलब्ध नहीं है। फोन में भाषा पैक डाउनलोड करें।"
            return
        }

        engine.setSpeechRate(speed)
        engine.setPitch(pitch)

        val result = engine.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "KAAMIGO_TTS"
        )

        if (result == TextToSpeech.ERROR) {
            isSpeaking = false
            status = "आवाज शुरू नहीं हो सकी।"
        } else {
            status = "आवाज शुरू हो रही है..."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TTSBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // HEADER

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                "VOICE SYNTHESIS STUDIO",
                color = TTSOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Text to Speech",
                color = TTSWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "अपने टेक्स्ट को प्राकृतिक आवाज़ में सुनें।",
                color = TTSMuted,
                fontSize = 14.sp
            )
        }

        // VOICE STATUS CARD

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = TTSCard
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
                            TTSCardLight,
                            RoundedCornerShape(50.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        if (isSpeaking) "🔊" else "🎧",
                        fontSize = 42.sp
                    )
                }

                Text(
                    if (isSpeaking) "Speaking..." else "Ready to Speak",
                    color = TTSWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (ready) TTSSuccess else TTSOrange,
                                RoundedCornerShape(50.dp)
                            )
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        if (ready) "Voice Engine Ready"
                        else "Initializing Voice Engine...",
                        color = TTSMuted,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = { speakText() },
                    enabled = ready && text.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TTSOrange,
                        contentColor = Color.Black
                    )
                ) {

                    Text(
                        "🔊  आवाज सुनें",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        tts?.stop()
                        isSpeaking = false
                        status = "आवाज बंद कर दी गई।"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {

                    Text(
                        "⏹  आवाज बंद करें",
                        color = TTSWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // LANGUAGE

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "VOICE LANGUAGE",
                color = TTSOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (language == "hi") {
                            TTSCardLight
                        } else {
                            TTSCard
                        }
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        RadioButton(
                            selected = language == "hi",
                            onClick = {
                                language = "hi"
                                tts?.stop()
                                isSpeaking = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = TTSOrange
                            )
                        )

                        Text(
                            "हिंदी",
                            color = TTSWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (language == "en") {
                            TTSCardLight
                        } else {
                            TTSCard
                        }
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        RadioButton(
                            selected = language == "en",
                            onClick = {
                                language = "en"
                                tts?.stop()
                                isSpeaking = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = TTSOrange
                            )
                        )

                        Text(
                            "English",
                            color = TTSWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // TEXT INPUT

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "YOUR TEXT",
                color = TTSOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp),
                label = {
                    Text("अपना टेक्स्ट लिखें")
                },
                placeholder = {
                    Text("यहाँ टेक्स्ट लिखें...")
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TTSOrange,
                    unfocusedBorderColor = TTSCardLight,
                    focusedTextColor = TTSWhite,
                    unfocusedTextColor = TTSWhite,
                    focusedLabelColor = TTSOrange,
                    unfocusedLabelColor = TTSMuted,
                    cursorColor = TTSOrange
                )
            )

            Text(
                "${text.length} Characters",
                color = TTSMuted,
                fontSize = 11.sp
            )
        }

        // VOICE SETTINGS

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "VOICE SETTINGS",
                color = TTSOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            // SPEED CARD

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = TTSCard
                )
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            "⚡  Speech Speed",
                            color = TTSWhite,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "${String.format(Locale.US, "%.1f", speed)}x",
                            color = TTSOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }

                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TTSOrange,
                            activeTrackColor = TTSOrange,
                            inactiveTrackColor = TTSCardLight
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        Text("Slow 0.5x", color = TTSMuted, fontSize = 11.sp)
                        Text("Fast 2.0x", color = TTSMuted, fontSize = 11.sp)
                    }
                }
            }

            // PITCH CARD

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = TTSCard
                )
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            "🎵  Voice Pitch",
                            color = TTSWhite,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            String.format(Locale.US, "%.1f", pitch),
                            color = TTSOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }

                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TTSOrange,
                            activeTrackColor = TTSOrange,
                            inactiveTrackColor = TTSCardLight
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        Text("Low 0.5", color = TTSMuted, fontSize = 11.sp)
                        Text("High 2.0", color = TTSMuted, fontSize = 11.sp)
                    }
                }
            }

            // RESET SETTINGS

            OutlinedButton(
                onClick = {
                    speed = 1f
                    pitch = 1f
                    status = "Voice settings रीसेट हो गईं।"
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp)
            ) {

                Text(
                    "↺  Reset Voice Settings",
                    color = TTSWhite
                )
            }
        }

        // STATUS

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = TTSCardLight
            )
        ) {

            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    "●",
                    color = if (ready) TTSSuccess else TTSOrange
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    status,
                    color = TTSWhite,
                    fontSize = 13.sp
                )
            }
        }

        // FOOTER

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = TTSCard
            )
        ) {

            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                Text(
                    "✦  VOICE TIP",
                    color = TTSOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "आवाज की गुणवत्ता आपके फोन के TTS इंजन और इंस्टॉल किए गए भाषा पैक पर निर्भर करती है।",
                    color = TTSMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
