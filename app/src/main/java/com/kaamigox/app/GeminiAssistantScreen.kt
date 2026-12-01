
package com.kaamigox.app

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch

private val AI_BG = Color(0xFF070D1B)
private val AI_CARD = Color(0xFF141F35)
private val AI_ORANGE = Color(0xFFFF8A24)
private val AI_WHITE = Color(0xFFF5F7FF)
private val AI_MUTED = Color(0xFF9CAAC5)

private data class AIChatMessage(
    val text: String,
    val isUser: Boolean
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GeminiAssistantScreen() {

    val messages = remember {
        mutableStateListOf<AIChatMessage>()
    }

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val model = remember {
        Firebase.ai(
            backend = GenerativeBackend.googleAI(),
            useLimitedUseAppCheckTokens = true
        ).generativeModel("gemini-4-hydrogen")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AI_BG)
            .imePadding()
    ) {

        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AI_CARD)
                .padding(18.dp)
        ) {

            Text(
                "🤖 Kaamigo AI",
                color = AI_WHITE,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "Your Smart AI Assistant",
                color = AI_MUTED,
                fontSize = 12.sp
            )
        }

        // Chat Messages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 55.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "✨",
                            fontSize = 55.sp
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Hello! I'm Kaamigo AI",
                            color = AI_WHITE,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Ask me anything in Hindi or English.",
                            color = AI_MUTED,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            items(messages) { message ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.isUser) {
                        Arrangement.End
                    } else {
                        Arrangement.Start
                    }
                ) {

                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .background(
                                if (message.isUser) AI_ORANGE else AI_CARD,
                                RoundedCornerShape(17.dp)
                            )
                            .padding(14.dp)
                    ) {

                        SelectionContainer {
                            Text(
                                text = message.text,
                                modifier = Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        if (message.text.isNotBlank()) {
                                            clipboardManager.setText(
                                                AnnotatedString(message.text)
                                            )

                                            Toast.makeText(
                                                context,
                                                "Copied!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                ),
                                color = if (message.isUser) {
                                    Color.Black
                                } else {
                                    AI_WHITE
                                },
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }
            }

            if (isLoading && messages.lastOrNull()?.let {
                    !it.isUser && it.text.isEmpty()
                } != false) {

                item {
                    Text(
                        "Kaamigo AI is thinking...",
                        color = AI_MUTED,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Input Area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AI_CARD)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "Ask anything...",
                        color = AI_MUTED
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AI_WHITE,
                    unfocusedTextColor = AI_WHITE,
                    focusedBorderColor = AI_ORANGE,
                    unfocusedBorderColor = Color(0xFF34425E),
                    cursorColor = AI_ORANGE,
                    focusedContainerColor = AI_BG,
                    unfocusedContainerColor = AI_BG
                ),
                maxLines = 4
            )

            Spacer(Modifier.width(8.dp))

            IconButton(
                onClick = {
                    val question = input.trim()

                    if (question.isNotEmpty() && !isLoading) {

                        input = ""
                        isLoading = true

                        messages.add(
                            AIChatMessage(question, true)
                        )

                        messages.add(
                            AIChatMessage("", false)
                        )

                        scope.launch {
                            try {
                                val history = messages
                                    .dropLast(1)
                                    .takeLast(12)
                                    .joinToString("\n") {
                                        if (it.isUser) {
                                            "User: ${it.text}"
                                        } else {
                                            "Assistant: ${it.text}"
                                        }
                                    }

                                val prompt = """
                                    You are Kaamigo AI, a helpful and friendly
                                    assistant inside the Kaamigo X Android app.

                                    Reply in the same language as the user.
                                    Support Hindi, Hinglish and English.
                                    Give clear, useful and accurate answers.
                                    Keep simple answers concise.
                                    Never claim that you performed an action
                                    unless you actually did it.

                                    Conversation:
                                    $history

                                    Assistant:
                                """.trimIndent()

                                model.generateContentStream(prompt)
                                    .collect { chunk ->

                                        val current =
                                            messages.lastOrNull()

                                        if (current != null &&
                                            !current.isUser
                                        ) {
                                            messages[messages.lastIndex] =
                                                current.copy(
                                                    text = current.text +
                                                        (chunk.text ?: "")
                                                )
                                        }
                                    }

                                if (messages.lastOrNull()?.text.isNullOrBlank()) {
                                    messages[messages.lastIndex] =
                                        AIChatMessage(
                                            "I couldn't generate a response. Please try again.",
                                            false
                                        )
                                }

                            } catch (e: Exception) {

                                messages[messages.lastIndex] =
                                    AIChatMessage(
                                        "AI connection error: " +
                                            (e.localizedMessage
                                                ?: "Please check your internet connection."),
                                        false
                                    )

                            } finally {
                                isLoading = false
                            }
                        }
                    }
                },
                enabled = input.isNotBlank() && !isLoading,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        AI_ORANGE,
                        RoundedCornerShape(15.dp)
                    )
            ) {

                Icon(
                    Icons.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.Black
                )
            }
        }
    }
}
