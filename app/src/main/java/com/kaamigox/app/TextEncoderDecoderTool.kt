
package com.kaamigox.app

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val EncoderNavy = Color(0xFF111827)
private val EncoderCard = Color(0xFF1F2937)
private val EncoderOrange = Color(0xFFFF8A32)
private val EncoderMuted = Color(0xFF9CA3AF)
private val EncoderGreen = Color(0xFF4ADE80)
private val EncoderRed = Color(0xFFF87171)

@Composable
fun TextEncoderDecoderTool() {
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("Base64") }

    val clipboard = LocalClipboardManager.current

    fun convert(action: String) {
        if (inputText.isEmpty()) {
            outputText = ""
            message = "पहले अपना Text लिखें"
            isError = true
            return
        }

        try {
            outputText = when (action) {
                "Base64 Encode" -> {
                    Base64.encodeToString(
                        inputText.toByteArray(StandardCharsets.UTF_8),
                        Base64.NO_WRAP
                    )
                }

                "Base64 Decode" -> {
                    String(
                        Base64.decode(inputText, Base64.DEFAULT),
                        StandardCharsets.UTF_8
                    )
                }

                "URL Encode" -> {
                    URLEncoder.encode(
                        inputText,
                        StandardCharsets.UTF_8.name()
                    )
                }

                "URL Decode" -> {
                    URLDecoder.decode(
                        inputText,
                        StandardCharsets.UTF_8.name()
                    )
                }

                else -> ""
            }

            message = "Conversion सफल हुआ!"
            isError = false
        } catch (e: Exception) {
            outputText = ""
            message = "गलत Input! कृपया Text जाँचें।"
            isError = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EncoderNavy)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "TEXT SECURITY",
                    color = EncoderOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    "Encoder / Decoder",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Convert text formats instantly",
                    color = EncoderMuted,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        EncoderOrange.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("🔐", fontSize = 26.sp)
            }
        }

        // Input Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = EncoderCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "INPUT TEXT",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        "${inputText.length} Characters",
                        color = EncoderMuted,
                        fontSize = 11.sp
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        outputText = ""
                        message = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp),
                    placeholder = {
                        Text(
                            "यहाँ अपना Text लिखें या Paste करें...",
                            color = EncoderMuted
                        )
                    },
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EncoderOrange,
                        unfocusedBorderColor = Color(0xFF4B5563),
                        cursorColor = EncoderOrange,
                        focusedContainerColor = EncoderNavy,
                        unfocusedContainerColor = EncoderNavy
                    )
                )
            }
        }

        // Mode Selector
        Text(
            "SELECT CONVERSION TYPE",
            color = EncoderOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    EncoderCard,
                    RoundedCornerShape(13.dp)
                )
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("Base64", "URL").forEach { mode ->
                val selected = selectedMode == mode

                Surface(
                    onClick = {
                        selectedMode = mode
                        outputText = ""
                        message = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(43.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected)
                        EncoderOrange else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            mode,
                            color = if (selected)
                                EncoderNavy else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Action Buttons
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = EncoderCard
            )
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(
                    "CHOOSE ACTION",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = {
                        convert("$selectedMode Encode")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EncoderOrange,
                        contentColor = EncoderNavy
                    )
                ) {
                    Text(
                        "↗  ${selectedMode} Encode",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        convert("$selectedMode Decode")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        EncoderOrange
                    )
                ) {
                    Text(
                        "↙  ${selectedMode} Decode",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Output Panel
        if (outputText.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = EncoderCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "OUTPUT RESULT",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            "SUCCESS",
                            color = EncoderGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = outputText,
                        onValueChange = { outputText = it },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = EncoderOrange,
                            unfocusedBorderColor = Color(0xFF4B5563),
                            cursorColor = EncoderOrange,
                            focusedContainerColor = EncoderNavy,
                            unfocusedContainerColor = EncoderNavy
                        )
                    )

                    Text(
                        "${outputText.length} Characters",
                        color = EncoderMuted,
                        fontSize = 11.sp
                    )

                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(outputText))
                            message = "Output Copy हो गया!"
                            isError = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(49.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EncoderOrange,
                            contentColor = EncoderNavy
                        )
                    ) {
                        Text(
                            "▢  Copy Output",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Status
        if (message.isNotEmpty()) {
            Text(
                message,
                color = if (isError) EncoderRed else EncoderGreen,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        // Clear Button
        OutlinedButton(
            onClick = {
                inputText = ""
                outputText = ""
                message = ""
                isError = false
                selectedMode = "Base64"
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(49.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            )
        ) {
            Text("✕  Clear All")
        }

        // Security Warning
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF35251D)
            )
        ) {
            Row(
                modifier = Modifier.padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚠️", fontSize = 22.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Security Notice",
                        color = EncoderOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Base64 और URL Encoding encryption नहीं हैं। ये आपके Password या Private Data को सुरक्षित नहीं करते।",
                        color = Color(0xFFE5E7EB),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
