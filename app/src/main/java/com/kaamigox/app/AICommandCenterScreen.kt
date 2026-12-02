
package com.kaamigox.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch

private data class CommandMessage(
    val text: String,
    val isUser: Boolean
)

@Composable
fun AICommandCenterScreen() {

    val messages = remember {
        mutableStateListOf(
            CommandMessage(
                "नमस्ते! मैं Kaamigo X AI Command Center हूँ। " +
                    "मुझे बताओ, आज मैं तुम्हारी क्या मदद कर सकता हूँ?",
                false
            )
        )
    }

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val bg = Color(0xFF070D1B)
    val card = Color(0xFF141F35)
    val white = Color(0xFFF5F7FF)
    val muted = Color(0xFF9CAAC5)
    val orange = Color(0xFFFF8A24)
    val purple = Color(0xFF873CFF)

    fun sendCommand() {
        val command = input.trim()

        if (command.isEmpty() || isLoading) return

        val previousMessages = messages.takeLast(12)

        messages.add(CommandMessage(command, true))
        messages.add(CommandMessage("...", false))

        input = ""
        isLoading = true

        val assistantIndex = messages.lastIndex

        val prompt = buildString {
            append(
                "You are Kaamigo X Personal AI Command Center. " +
                    "Help users with practical tasks, ideas and productivity. " +
                    "Reply in the same language as the user, supporting Hindi, " +
                    "Hinglish and English. Be clear, accurate and concise. " +
                    "Never claim that you performed an action on the device " +
                    "unless you actually have that capability.\n\n"
            )

            previousMessages.forEach {
                append(
                    if (it.isUser) "User: " else "Assistant: "
                )
                append(it.text)
                append("\n")
            }

            append("User: ")
            append(command)
            append("\nAssistant:")
        }

        scope.launch {
            try {
                val model = Firebase.ai(
                    backend = GenerativeBackend.googleAI(),
                    useLimitedUseAppCheckTokens = true
                ).generativeModel("gemini-4-hydrogen")

                var responseText = ""

                model.generateContentStream(prompt).collect { chunk ->
                    val part = chunk.text.orEmpty()

                    if (part.isNotEmpty()) {
                        responseText += part

                        messages[assistantIndex] =
                            CommandMessage(responseText, false)
                    }
                }

                if (responseText.isBlank()) {
                    messages[assistantIndex] = CommandMessage(
                        "मुझे जवाब नहीं मिला। कृपया दोबारा कोशिश करें।",
                        false
                    )
                }

            } catch (e: Exception) {
                messages[assistantIndex] = CommandMessage(
                    "अभी AI से कनेक्शन नहीं हो पाया। इंटरनेट चेक करके " +
                        "दोबारा कोशिश करें।\n\nविवरण: " +
                        (e.localizedMessage ?: "Unknown error"),
                    false
                )
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(15.dp)
    ) {

        // Command Center Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF21134A),
                            Color(0xFF102B50),
                            Color(0xFF32163F)
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = orange,
                modifier = Modifier.size(34.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "AI COMMAND CENTER",
                    color = Color(0xFFB9B5FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    "Your Personal AI",
                    color = white,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    "Ask. Create. Get Things Done.",
                    color = muted,
                    fontSize = 11.sp
                )
            }

            Surface(
                color = Color(0xFF12382F),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    "● AI",
                    color = Color(0xFF20D995),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 7.dp
                    )
                )
            }
        }

        Spacer(Modifier.height(15.dp))

        Text(
            "YOUR AI CONVERSATION",
            color = Color(0xFFB9B5FF),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        )

        Spacer(Modifier.height(10.dp))

        // Conversation
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            itemsIndexed(messages) { _, message ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.isUser) {
                        Arrangement.End
                    } else {
                        Arrangement.Start
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .background(
                                if (message.isUser) {
                                    Brush.linearGradient(
                                        listOf(orange, Color(0xFFFF5C83))
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(card, Color(0xFF1D2B46))
                                    )
                                },
                                RoundedCornerShape(
                                    topStart = 17.dp,
                                    topEnd = 17.dp,
                                    bottomStart = if (message.isUser) 17.dp else 4.dp,
                                    bottomEnd = if (message.isUser) 4.dp else 17.dp
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            if (message.isUser) "YOU" else "✦ KAAMIGO AI",
                            color = if (message.isUser) {
                                Color(0xFF351B19)
                            } else {
                                Color(0xFFB9B5FF)
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            message.text,
                            color = if (message.isUser) {
                                Color(0xFF241923)
                            } else {
                                white
                            },
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        // Loading indicator
        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = orange,
                    strokeWidth = 2.dp
                )

                Spacer(Modifier.width(9.dp))

                Text(
                    "Kaamigo AI is thinking...",
                    color = muted,
                    fontSize = 11.sp
                )
            }
        }

        // Input area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    card,
                    RoundedCornerShape(18.dp)
                )
                .padding(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "Type your command...",
                        color = muted,
                        fontSize = 13.sp
                    )
                },
                enabled = !isLoading,
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { sendCommand() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = white,
                    unfocusedTextColor = white,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = orange,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.width(5.dp))

            IconButton(
                onClick = { sendCommand() },
                enabled = input.isNotBlank() && !isLoading,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (input.isNotBlank() && !isLoading) {
                            Brush.linearGradient(
                                listOf(orange, purple)
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(Color(0xFF45516A), Color(0xFF45516A))
                            )
                        },
                        RoundedCornerShape(14.dp)
                    )
            ) {
                Icon(
                    Icons.Filled.Send,
                    contentDescription = "Send command",
                    tint = Color.White
                )
            }
        }

        Spacer(Modifier.height(7.dp))

        Text(
            "Powered by Kaamigo X Intelligence",
            color = muted,
            fontSize = 9.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
