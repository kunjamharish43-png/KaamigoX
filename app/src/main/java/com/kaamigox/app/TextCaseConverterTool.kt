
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val CaseNavy = Color(0xFF111827)
private val CaseCard = Color(0xFF1F2937)
private val CaseOrange = Color(0xFFFF8A32)
private val CaseMuted = Color(0xFF9CA3AF)

@Composable
fun TextCaseConverterTool() {
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("UPPERCASE") }
    var message by remember { mutableStateOf("") }

    val clipboard = LocalClipboardManager.current
    val locale = remember { Locale.getDefault() }

    val modes = listOf(
        "UPPERCASE",
        "lowercase",
        "Title Case",
        "Sentence case",
        "Capitalized",
        "camelCase",
        "snake_case",
        "kebab-case"
    )

    fun words(text: String): List<String> {
        return Regex("[\\p{L}\\p{N}]+")
            .findAll(text)
            .map { it.value }
            .toList()
    }

    fun convert(text: String, mode: String): String {
        val lower = text.lowercase(locale)

        return when (mode) {
            "UPPERCASE" -> text.uppercase(locale)

            "lowercase" -> lower

            "Title Case" -> lower.split(" ").joinToString(" ") { word ->
                if (word.isEmpty()) word
                else word.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(locale)
                    else it.toString()
                }
            }

            "Sentence case" -> {
                val result = StringBuilder()
                var capitalizeNext = true

                lower.forEach { char ->
                    if (capitalizeNext && char.isLetter()) {
                        result.append(char.titlecase(locale))
                        capitalizeNext = false
                    } else {
                        result.append(char)
                    }

                    if (char == '.' || char == '!' || char == '?') {
                        capitalizeNext = true
                    }
                }
                result.toString()
            }

            "Capitalized" -> {
                lower.split(Regex("(\\s+)"))
                    .joinToString("") { word ->
                        if (word.isBlank()) word
                        else word.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase(locale)
                            else it.toString()
                        }
                    }
            }

            "camelCase" -> {
                words(text).mapIndexed { index, word ->
                    if (index == 0) word.lowercase(locale)
                    else word.lowercase(locale).replaceFirstChar {
                        it.titlecase(locale)
                    }
                }.joinToString("")
            }

            "snake_case" -> words(text)
                .joinToString("_") { it.lowercase(locale) }

            "kebab-case" -> words(text)
                .joinToString("-") { it.lowercase(locale) }

            else -> text
        }
    }

    fun applyConversion(mode: String) {
        selectedMode = mode
        if (inputText.isEmpty()) {
            outputText = ""
            message = "पहले अपना Text लिखें"
        } else {
            outputText = convert(inputText, mode)
            message = "$mode में Convert हो गया!"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CaseNavy)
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
                    "TEXT TRANSFORMATION",
                    color = CaseOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.7.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    "Case Converter",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Transform your text in one tap",
                    color = CaseMuted,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        CaseOrange.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("Aa", color = CaseOrange, fontSize = 24.sp,
                    fontWeight = FontWeight.Bold)
            }
        }

        // Input Editor
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = CaseCard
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
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        "${inputText.length} characters",
                        color = CaseMuted,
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
                        .height(160.dp),
                    placeholder = {
                        Text(
                            "यहाँ अपना Text लिखें या Paste करें...",
                            color = CaseMuted
                        )
                    },
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = CaseOrange,
                        unfocusedBorderColor = Color(0xFF4B5563),
                        cursorColor = CaseOrange,
                        focusedContainerColor = CaseNavy,
                        unfocusedContainerColor = CaseNavy
                    )
                )
            }
        }

        // Conversion modes
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "CHOOSE CONVERSION",
                color = CaseOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Text(
                "Select a format to transform your text",
                color = CaseMuted,
                fontSize = 12.sp
            )

            modes.chunked(2).forEach { rowModes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowModes.forEach { mode ->
                        val selected = selectedMode == mode

                        Surface(
                            onClick = { applyConversion(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .height(53.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected)
                                CaseOrange else CaseCard,
                            contentColor = if (selected)
                                CaseNavy else Color.White
                        ) {
                            Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    mode,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (rowModes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Output
        if (outputText.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CaseCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "CONVERTED TEXT",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            selectedMode,
                            color = CaseOrange,
                            fontSize = 11.sp,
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
                            focusedBorderColor = CaseOrange,
                            unfocusedBorderColor = Color(0xFF4B5563),
                            focusedContainerColor = CaseNavy,
                            unfocusedContainerColor = CaseNavy,
                            cursorColor = CaseOrange
                        )
                    )

                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(outputText))
                            message = "Converted Text Copy हो गया!"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(49.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaseOrange,
                            contentColor = CaseNavy
                        )
                    ) {
                        Text("▢  Copy Converted Text",
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Clear
        OutlinedButton(
            onClick = {
                inputText = ""
                outputText = ""
                selectedMode = "UPPERCASE"
                message = "सभी Text Clear हो गए"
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

        if (message.isNotEmpty()) {
            Text(
                message,
                color = CaseOrange,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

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
                Text("✨", fontSize = 23.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Quick Tip",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Choose any conversion format. Your original text remains safe in the input box.",
                        color = Color(0xFFD1D5DB),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
