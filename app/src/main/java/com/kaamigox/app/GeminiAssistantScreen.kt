
package com.kaamigox.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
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
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch

private val AI_BG = Color(0xFF070D1B)
private val AI_CARD = Color(0xFF141F35)
private val AI_ORANGE = Color(0xFFFF8A24)
private val AI_WHITE = Color(0xFFF5F7FF)
private val AI_MUTED = Color(0xFF9CAAC5)
private val AI_GREEN = Color(0xFF20D995)
private val AI_BLUE = Color(0xFF268DFF)

private data class AIChatMessage(
    val text: String,
    val isUser: Boolean
)

private enum class AIChatMode {
    OFFLINE,
    ONLINE
}

private val AI_MODELS = listOf(
    "gemini-4-hydrogen",
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite"
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GeminiAssistantScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    val messages = remember {
        mutableStateListOf<AIChatMessage>()
    }

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    // Offline AI is selected by default.
    var selectedMode by remember {
        mutableStateOf(AIChatMode.OFFLINE)
    }

    var offlineInitializing by remember {
        mutableStateOf(false)
    }

    var offlineStatus by remember {
        mutableStateOf("")
    }

    // Automatically load downloaded model when chat opens.
    LaunchedEffect(Unit) {

        if (OfflineAIEngine.isReady) {
            offlineStatus = "Offline AI तैयार है!"
        } else if (OfflineAIModelManager.isModelDownloaded(context)) {

            offlineInitializing = true
            offlineStatus = "Offline AI लोड हो रहा है..."

            OfflineAIEngine.loadModel(
                context = context,
                modelFile = OfflineAIModelManager.getModelFile(context),
                onStatus = { status ->

                    offlineStatus = status

                    offlineInitializing =
                        !OfflineAIEngine.isReady &&
                        (
                            status.contains("जाँच") ||
                            status.contains("लोड हो रहा")
                        )
                }
            )

        } else {
            offlineStatus = "पहले Offline AI मॉडल डाउनलोड करें"
        }
    }

    fun buildConversationPrompt(question: String): String {

        val history = messages
            .takeLast(12)
            .joinToString("\n") {
                if (it.isUser) {
                    "User: ${it.text}"
                } else {
                    "Assistant: ${it.text}"
                }
            }

        return """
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

            User: $question

            Assistant:
        """.trimIndent()
    }

    fun sendMessage() {

        val question = input.trim()

        if (question.isEmpty() || isLoading) return

        if (selectedMode == AIChatMode.OFFLINE) {

            if (!OfflineAIEngine.isReady) {
                Toast.makeText(
                    context,
                    "Offline AI अभी तैयार नहीं है। मॉडल लोड होने दें।",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        input = ""
        isLoading = true

        messages.add(
            AIChatMessage(question, true)
        )

        messages.add(
            AIChatMessage("", false)
        )

        val assistantIndex = messages.lastIndex
        val prompt = buildConversationPrompt(question)

        if (selectedMode == AIChatMode.OFFLINE) {

            // OFFLINE AI
            OfflineAIEngine.sendMessage(
                prompt = prompt,

                onChunk = { chunk ->

                    if (assistantIndex < messages.size) {
                        val oldMessage = messages[assistantIndex]

                        messages[assistantIndex] =
                            AIChatMessage(
                                oldMessage.text + chunk,
                                false
                            )
                    }
                },

                onComplete = {
                    isLoading = false

                    if (
                        assistantIndex < messages.size &&
                        messages[assistantIndex].text.isBlank()
                    ) {
                        messages[assistantIndex] =
                            AIChatMessage(
                                "जवाब तैयार नहीं हो पाया। दोबारा कोशिश करें।",
                                false
                            )
                    }
                },

                onError = { error ->

                    if (assistantIndex < messages.size) {
                        messages[assistantIndex] =
                            AIChatMessage(
                                "Offline AI Error: $error",
                                false
                            )
                    }

                    isLoading = false
                }
            )

        } else {

            // ONLINE GEMINI AI
            scope.launch {

                var success = false

                for (modelName in AI_MODELS) {

                    try {

                        val model = Firebase.ai(
                            backend = GenerativeBackend.googleAI(),
                            useLimitedUseAppCheckTokens = true
                        ).generativeModel(modelName)

                        val responseBuilder = StringBuilder()

                        model.generateContentStream(prompt)
                            .collect { chunk ->

                                responseBuilder.append(
                                    chunk.text ?: ""
                                )

                                if (assistantIndex < messages.size) {
                                    messages[assistantIndex] =
                                        AIChatMessage(
                                            responseBuilder.toString(),
                                            false
                                        )
                                }
                            }

                        if (responseBuilder.isNotBlank()) {
                            success = true
                            break
                        }

                    } catch (e: Exception) {

                        if (assistantIndex < messages.size) {
                            messages[assistantIndex] =
                                AIChatMessage("", false)
                        }
                    }
                }

                if (!success) {

                    if (assistantIndex < messages.size) {
                        messages[assistantIndex] =
                            AIChatMessage(
                                "माफ़ कीजिए, अभी Gemini से जवाब नहीं मिला। कृपया दोबारा कोशिश करें।",
                                false
                            )
                    }
                }

                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AI_BG)
            .imePadding()
    ) {

        // HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AI_CARD)
                .padding(16.dp)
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

            Spacer(Modifier.height(15.dp))

            // AI MODE SELECTOR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // OFFLINE BUTTON
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (selectedMode == AIChatMode.OFFLINE)
                                Color(0xFF123C38)
                            else
                                AI_BG,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isLoading) {
                            selectedMode = AIChatMode.OFFLINE
                        }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        Icons.Filled.Memory,
                        contentDescription = "Offline AI",
                        tint = AI_GREEN,
                        modifier = Modifier.size(27.dp)
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        "Offline AI",
                        color = AI_WHITE,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Text(
                        "On Device",
                        color = AI_GREEN,
                        fontSize = 10.sp
                    )

                    if (selectedMode == AIChatMode.OFFLINE) {
                        Text(
                            "✓ Selected",
                            color = AI_GREEN,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // ONLINE BUTTON
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (selectedMode == AIChatMode.ONLINE)
                                Color(0xFF142D49)
                            else
                                AI_BG,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isLoading) {
                            selectedMode = AIChatMode.ONLINE
                        }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        Icons.Filled.Cloud,
                        contentDescription = "Online AI",
                        tint = AI_BLUE,
                        modifier = Modifier.size(27.dp)
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        "Online AI",
                        color = AI_WHITE,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Text(
                        "Gemini",
                        color = AI_BLUE,
                        fontSize = 10.sp
                    )

                    if (selectedMode == AIChatMode.ONLINE) {
                        Text(
                            "✓ Selected",
                            color = AI_BLUE,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // STATUS
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            if (selectedMode == AIChatMode.OFFLINE) {
                                if (OfflineAIEngine.isReady)
                                    AI_GREEN
                                else
                                    AI_ORANGE
                            } else {
                                AI_BLUE
                            },
                            RoundedCornerShape(50)
                        )
                )

                Spacer(Modifier.width(7.dp))

                Text(
                    text = if (selectedMode == AIChatMode.OFFLINE) {
                        if (offlineStatus.isNotBlank())
                            offlineStatus
                        else
                            "Offline AI"
                    } else {
                        "Gemini Online AI Selected"
                    },
                    color = AI_MUTED,
                    fontSize = 11.sp
                )
            }

            if (
                selectedMode == AIChatMode.OFFLINE &&
                offlineInitializing
            ) {
                Spacer(Modifier.height(9.dp))

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AI_GREEN,
                    trackColor = Color(0xFF293751)
                )
            }
        }

        // CHAT MESSAGES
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

                        Text("✨", fontSize = 55.sp)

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

                        Spacer(Modifier.height(10.dp))

                        Text(
                            if (selectedMode == AIChatMode.OFFLINE)
                                "You are using Offline AI"
                            else
                                "You are using Gemini Online AI",
                            color = if (
                                selectedMode == AIChatMode.OFFLINE
                            ) AI_GREEN else AI_BLUE,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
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
                                if (message.isUser)
                                    AI_ORANGE
                                else
                                    AI_CARD,
                                RoundedCornerShape(17.dp)
                            )
                            .padding(14.dp)
                    ) {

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
                            color = if (message.isUser)
                                Color.Black
                            else
                                AI_WHITE,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Text(
                        if (selectedMode == AIChatMode.OFFLINE)
                            "Offline AI is preparing your answer..."
                        else
                            "Gemini is preparing your answer...",
                        color = AI_MUTED,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // INPUT AREA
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
                onClick = { sendMessage() },
                enabled = input.isNotBlank() &&
                    !isLoading &&
                    !offlineInitializing,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (
                            input.isNotBlank() &&
                            !isLoading &&
                            !offlineInitializing
                        ) AI_ORANGE else Color(0xFF34425E),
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
