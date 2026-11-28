
package com.kaamigox.app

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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WritingNavy = Color(0xFF111827)
private val WritingCard = Color(0xFF1F2937)
private val WritingOrange = Color(0xFFFF8A32)
private val WritingMuted = Color(0xFF9CA3AF)

@Composable
fun WordCounterTool() {
    var text by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val clipboard = LocalClipboardManager.current

    val words = text.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .size

    val characters = text.length

    val charactersWithoutSpaces = text.count {
        !it.isWhitespace()
    }

    val sentences = text.split(Regex("[.!?]+"))
        .count { it.isNotBlank() }

    val paragraphs = text.lines()
        .count { it.isNotBlank() }

    val readingMinutes = if (words == 0) 0 else
        (words + 199) / 200

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WritingNavy)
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
                    "WRITING STUDIO",
                    color = WritingOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    "Word Counter",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Analyze your text in real time",
                    color = WritingMuted,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        WritingOrange.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("📝", fontSize = 27.sp)
            }
        }

        // Main word count card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = WritingCard
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "TOTAL WORDS",
                    color = WritingMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    "$words",
                    color = WritingOrange,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Words counted automatically",
                    color = WritingMuted,
                    fontSize = 12.sp
                )

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.1f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat("Characters", characters.toString())
                    MiniStat("Sentences", sentences.toString())
                    MiniStat("Paragraphs", paragraphs.toString())
                }
            }
        }

        // Editor
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "YOUR TEXT",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    "$characters characters",
                    color = WritingMuted,
                    fontSize = 11.sp
                )
            }

            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    message = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                placeholder = {
                    Text(
                        "यहाँ अपना Text लिखें या Paste करें...",
                        color = WritingMuted
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = WritingOrange,
                    unfocusedBorderColor = Color(0xFF4B5563),
                    cursorColor = WritingOrange,
                    focusedContainerColor = WritingCard,
                    unfocusedContainerColor = WritingCard
                ),
                shape = RoundedCornerShape(17.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (text.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(text))
                            message = "Text Copy हो गया!"
                        } else {
                            message = "पहले कुछ Text लिखें"
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WritingOrange,
                        contentColor = WritingNavy
                    )
                ) {
                    Text("▢  Copy Text", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        text = ""
                        message = "Text Clear हो गया"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text("✕  Clear")
                }
            }

            if (message.isNotEmpty()) {
                Text(
                    message,
                    color = WritingOrange,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Detailed statistics
        Text(
            "TEXT ANALYTICS",
            color = WritingOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCard(
                title = "Words",
                value = words.toString(),
                icon = "W",
                modifier = Modifier.weight(1f)
            )

            AnalyticsCard(
                title = "Characters",
                value = characters.toString(),
                icon = "C",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCard(
                title = "Without Spaces",
                value = charactersWithoutSpaces.toString(),
                icon = "A",
                modifier = Modifier.weight(1f)
            )

            AnalyticsCard(
                title = "Sentences",
                value = sentences.toString(),
                icon = "S",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCard(
                title = "Paragraphs",
                value = paragraphs.toString(),
                icon = "P",
                modifier = Modifier.weight(1f)
            )

            AnalyticsCard(
                title = "Reading Time",
                value = if (readingMinutes == 0)
                    "<1 min" else "$readingMinutes min",
                icon = "T",
                modifier = Modifier.weight(1f)
            )
        }

        // Footer
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF172B28)
            )
        ) {
            Row(
                modifier = Modifier.padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💡", fontSize = 23.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Writing Insight",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Your statistics update automatically as you type or paste text.",
                        color = Color(0xFFD1D5DB),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun MiniStat(
    title: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            title,
            color = WritingMuted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    value: String,
    icon: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = WritingCard
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        WritingOrange.copy(alpha = 0.15f),
                        RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    icon,
                    color = WritingOrange,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                value,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                title,
                color = WritingMuted,
                fontSize = 11.sp
            )
        }
    }
}
