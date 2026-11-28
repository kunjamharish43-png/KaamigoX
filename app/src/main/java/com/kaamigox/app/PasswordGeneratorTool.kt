
package com.kaamigox.app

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
import java.security.SecureRandom
import kotlin.math.roundToInt

private val SecurityNavy = Color(0xFF111827)
private val SecurityCard = Color(0xFF1F2937)
private val SecurityOrange = Color(0xFFFF8A32)
private val SecurityMuted = Color(0xFF9CA3AF)

@Composable
fun PasswordGeneratorTool() {
    val clipboard = LocalClipboardManager.current
    val random = remember { SecureRandom() }

    var length by remember { mutableFloatStateOf(16f) }
    var uppercase by remember { mutableStateOf(true) }
    var lowercase by remember { mutableStateOf(true) }
    var numbers by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val upperChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    val lowerChars = "abcdefghijklmnopqrstuvwxyz"
    val numberChars = "0123456789"
    val symbolChars = "!@#$%^&*()-_=+[]{}?"

    val selectedPools = buildList {
        if (uppercase) add(upperChars)
        if (lowercase) add(lowerChars)
        if (numbers) add(numberChars)
        if (symbols) add(symbolChars)
    }

    fun generatePassword() {
        if (selectedPools.isEmpty()) {
            password = ""
            message = "कम से कम एक विकल्प चुनें"
            return
        }

        val allChars = selectedPools.joinToString("")
        val result = mutableListOf<Char>()

        selectedPools.forEach { pool ->
            result.add(pool[random.nextInt(pool.length)])
        }

        while (result.size < length.roundToInt()) {
            result.add(allChars[random.nextInt(allChars.length)])
        }

        for (i in result.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val temp = result[i]
            result[i] = result[j]
            result[j] = temp
        }

        password = result.joinToString("")
        message = "नया Password सफलतापूर्वक तैयार है"
    }

    val strength = when {
        password.isEmpty() -> "Not Generated"
        password.length >= 20 && selectedPools.size >= 3 -> "VERY STRONG"
        password.length >= 14 && selectedPools.size >= 2 -> "STRONG"
        password.length >= 10 -> "MEDIUM"
        else -> "WEAK"
    }

    val strengthColor = when (strength) {
        "VERY STRONG" -> Color(0xFF22C55E)
        "STRONG" -> Color(0xFF4ADE80)
        "MEDIUM" -> Color(0xFFFBBF24)
        "WEAK" -> Color(0xFFEF4444)
        else -> SecurityMuted
    }

    val strengthProgress = when (strength) {
        "VERY STRONG" -> 1f
        "STRONG" -> 0.75f
        "MEDIUM" -> 0.5f
        "WEAK" -> 0.25f
        else -> 0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SecurityNavy)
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
                    "SECURITY STUDIO",
                    color = SecurityOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    "Password Generator",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Create strong passwords instantly",
                    color = SecurityMuted,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        SecurityOrange.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("🔐", fontSize = 27.sp)
            }
        }

        // Password Display
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = SecurityCard
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "YOUR PASSWORD",
                        color = SecurityMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${password.length} CHARACTERS",
                        color = SecurityOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            SecurityNavy,
                            RoundedCornerShape(14.dp)
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (password.isEmpty())
                            "Your password will appear here"
                        else password,
                        color = if (password.isEmpty())
                            SecurityMuted else Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    "PASSWORD STRENGTH",
                    color = SecurityMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .background(
                                    if (index < strengthProgress * 4)
                                        strengthColor
                                    else Color(0xFF374151),
                                    RoundedCornerShape(10.dp)
                                )
                        )
                    }
                }

                Text(
                    strength,
                    color = strengthColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { generatePassword() },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecurityOrange,
                            contentColor = SecurityNavy
                        )
                    ) {
                        Text(
                            "↻  Generate",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (password.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(password))
                                message = "Password Copy हो गया!"
                            } else {
                                message = "पहले Password Generate करें"
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            SecurityOrange
                        )
                    ) {
                        Text("▢  Copy", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Length Setting
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = SecurityCard
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "PASSWORD LENGTH",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${length.roundToInt()}",
                        color = SecurityOrange,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Characters", color = SecurityMuted)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("8 – 64", color = SecurityMuted, fontSize = 12.sp)
                }

                Slider(
                    value = length,
                    onValueChange = {
                        length = it.roundToInt().toFloat()
                    },
                    valueRange = 8f..64f,
                    steps = 55,
                    colors = SliderDefaults.colors(
                        thumbColor = SecurityOrange,
                        activeTrackColor = SecurityOrange,
                        inactiveTrackColor = Color(0xFF4B5563)
                    )
                )
            }
        }

        // Character Options
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = SecurityCard
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "CHARACTER OPTIONS",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Choose what your password contains",
                    color = SecurityMuted,
                    fontSize = 12.sp
                )

                SecurityOption(
                    title = "Uppercase Letters",
                    subtitle = "A B C D ... Z",
                    symbol = "Aa",
                    checked = uppercase,
                    onCheckedChange = { uppercase = it }
                )

                SecurityOption(
                    title = "Lowercase Letters",
                    subtitle = "a b c d ... z",
                    symbol = "ab",
                    checked = lowercase,
                    onCheckedChange = { lowercase = it }
                )

                SecurityOption(
                    title = "Numbers",
                    subtitle = "0 1 2 3 ... 9",
                    symbol = "123",
                    checked = numbers,
                    onCheckedChange = { numbers = it }
                )

                SecurityOption(
                    title = "Special Symbols",
                    subtitle = "! @ # $ % & ...",
                    symbol = "#!",
                    checked = symbols,
                    onCheckedChange = { symbols = it }
                )
            }
        }

        // Security Note
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF172B28)
            )
        ) {
            Row(
                modifier = Modifier.padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🛡️", fontSize = 23.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Security Tip",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Use a unique password for every account. Never share your password with anyone.",
                        color = Color(0xFFD1D5DB),
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (message.isNotEmpty()) {
            Text(
                message,
                color = SecurityOrange,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SecurityOption(
    title: String,
    subtitle: String,
    symbol: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SecurityNavy,
                RoundedCornerShape(13.dp)
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    SecurityOrange.copy(alpha = 0.13f),
                    RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                symbol,
                color = SecurityOrange,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                subtitle,
                color = SecurityMuted,
                fontSize = 11.sp
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SecurityOrange,
                uncheckedThumbColor = SecurityMuted,
                uncheckedTrackColor = Color(0xFF4B5563)
            )
        )
    }
}
