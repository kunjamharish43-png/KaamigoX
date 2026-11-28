
package com.kaamigox.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import kotlin.math.*

private val CalcOrange = Color(0xFFFF7A18)
private val CalcDark = Color(0xFF20232B)

@Composable
fun CalculatorTool() {

    var mode by remember { mutableStateOf("Basic") }

    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }
    var firstNumber by remember { mutableDoubleStateOf(0.0) }
    var operator by remember { mutableStateOf("") }
    var newNumber by remember { mutableStateOf(false) }

    var amount by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("18") }

    var discountAmount by remember { mutableStateOf("") }
    var discountRate by remember { mutableStateOf("10") }

    var gstIncluded by remember { mutableStateOf(false) }

    fun formatNumber(value: Double): String {
        if (!value.isFinite()) return "Error"
        if (value == 0.0) return "0"
        return if (value % 1.0 == 0.0 &&
            abs(value) < 1e15
        ) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.8f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    fun press(value: String) {
        when (value) {

            "C" -> {
                display = "0"
                expression = ""
                firstNumber = 0.0
                operator = ""
                newNumber = false
            }

            "⌫" -> {
                if (display != "Error") {
                    display = if (display.length > 1) {
                        display.dropLast(1)
                    } else "0"

                    if (display == "-") display = "0"
                }
            }

            "+", "-", "×", "÷" -> {
                firstNumber = display.toDoubleOrNull() ?: 0.0
                operator = value
                expression = "$display $value"
                newNumber = true
            }

            "%" -> {
                val number = display.toDoubleOrNull() ?: 0.0
                display = formatNumber(number / 100.0)
                expression = "$number %"
                newNumber = true
            }

            "+/-" -> {
                val number = display.toDoubleOrNull() ?: 0.0
                display = formatNumber(-number)
            }

            "=" -> {
                val second = display.toDoubleOrNull() ?: 0.0

                val result = when (operator) {
                    "+" -> firstNumber + second
                    "-" -> firstNumber - second
                    "×" -> firstNumber * second
                    "÷" -> if (second != 0.0) {
                        firstNumber / second
                    } else null
                    else -> second
                }

                expression = if (operator.isNotEmpty()) {
                    "$firstNumber $operator $second ="
                } else {
                    "$second ="
                }

                display = result?.let { formatNumber(it) } ?: "Error"
                operator = ""
                newNumber = true
            }

            "." -> {
                if (newNumber || display == "Error") {
                    display = "0."
                    newNumber = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }

            else -> {
                if (display == "Error" || newNumber || display == "0") {
                    display = value
                    newNumber = false
                } else {
                    display += value
                }
            }
        }
    }

    fun scientific(action: String) {
        val number = display.toDoubleOrNull() ?: return

        val result = when (action) {
            "sin" -> sin(Math.toRadians(number))
            "cos" -> cos(Math.toRadians(number))
            "tan" -> tan(Math.toRadians(number))
            "√" -> if (number >= 0) sqrt(number) else Double.NaN
            "x²" -> number * number
            "1/x" -> if (number != 0.0) 1.0 / number else Double.NaN
            "log" -> if (number > 0) log10(number) else Double.NaN
            "ln" -> if (number > 0) ln(number) else Double.NaN
            "π" -> Math.PI
            "e" -> Math.E
            else -> number
        }

        expression = "$action($display)"
        display = formatNumber(result)
        newNumber = true
    }

    val modes = listOf(
        "Basic",
        "Scientific",
        "Discount",
        "GST"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header

        Column {
            Text(
                "KAAMIGO X",
                color = CalcOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Smart Calculator",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                "All-in-One Calculation Studio",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }

        // Mode Selector

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { item ->
                val selected = mode == item

                Button(
                    onClick = {
                        mode = item
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) {
                            CalcOrange
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (selected) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(item, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (mode) {

            "Basic" -> {

                // Display

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CalcDark
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            "BASIC CALCULATOR",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(24.dp))

                        Text(
                            expression,
                            color = Color.LightGray,
                            fontSize = 17.sp,
                            textAlign = TextAlign.End
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            display,
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                    }
                }

                val rows = listOf(
                    listOf("C", "⌫", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("+/-", "0", ".", "=")
                )

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        row.forEach { key ->

                            val special = key in listOf(
                                "C", "⌫", "%", "÷",
                                "×", "-", "+", "="
                            )

                            Button(
                                onClick = { press(key) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        key == "=" -> CalcOrange
                                        special -> Color(0xFF343945)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (
                                        special || key == "="
                                    ) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text(
                                    key,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            "Scientific" -> {

                Text(
                    "SCIENTIFIC CALCULATOR",
                    color = CalcOrange,
                    fontWeight = FontWeight.Bold
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CalcDark
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            expression,
                            color = Color.LightGray,
                            fontSize = 16.sp
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            display,
                            color = Color.White,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val scientificRows = listOf(
                    listOf("sin", "cos", "tan"),
                    listOf("√", "x²", "1/x"),
                    listOf("log", "ln", "π"),
                    listOf("e", "+/-", "%"),
                    listOf("7", "8", "9"),
                    listOf("4", "5", "6"),
                    listOf("1", "2", "3"),
                    listOf("C", "0", "=")
                )

                scientificRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            Button(
                                onClick = {
                                    if (key in listOf(
                                            "sin", "cos", "tan",
                                            "√", "x²", "1/x",
                                            "log", "ln", "π", "e"
                                        )
                                    ) {
                                        scientific(key)
                                    } else {
                                        press(key)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (
                                        key in listOf(
                                            "sin", "cos", "tan",
                                            "√", "x²", "1/x",
                                            "log", "ln", "π", "e"
                                        )
                                    ) {
                                        Color(0xFF343945)
                                    } else if (key == "=") {
                                        CalcOrange
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (
                                        key in listOf(
                                            "sin", "cos", "tan",
                                            "√", "x²", "1/x",
                                            "log", "ln", "π", "e", "="
                                        )
                                    ) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text(key, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            "Discount" -> {

                Text(
                    "DISCOUNT CALCULATOR",
                    color = CalcOrange,
                    fontWeight = FontWeight.Bold
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF263C35)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Text(
                            "अपनी छूट की गणना करें",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(18.dp))

                        Text(
                            "Original Price (₹)",
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = discountAmount,
                            onValueChange = { discountAmount = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("जैसे 2000") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            singleLine = true
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "Discount (%)",
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = discountRate,
                            onValueChange = { discountRate = it },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            singleLine = true
                        )

                        val price = discountAmount.toDoubleOrNull()
                        val percent = discountRate.toDoubleOrNull()

                        Spacer(Modifier.height(18.dp))

                        if (price != null && percent != null &&
                            price >= 0 && percent in 0.0..100.0
                        ) {
                            val saved = price * percent / 100
                            val finalPrice = price - saved

                            ResultLine("Original Price", "₹${formatNumber(price)}")
                            ResultLine("Discount", "₹${formatNumber(saved)}")
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = Color.LightGray
                            )
                            Text(
                                "FINAL PRICE",
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                            Text(
                                "₹${formatNumber(finalPrice)}",
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                "सही Price और 0–100% Discount डालें।",
                                color = Color.White
                            )
                        }
                    }
                }
            }

            "GST" -> {

                Text(
                    "GST CALCULATOR",
                    color = CalcOrange,
                    fontWeight = FontWeight.Bold
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF29364C)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Text(
                            "GST की गणना करें",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "Amount (₹)",
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Amount डालें") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            singleLine = true
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "GST Rate (%)",
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = rate,
                            onValueChange = { rate = it },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            singleLine = true
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "Calculation Type",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !gstIncluded,
                                onClick = { gstIncluded = false },
                                label = { Text("Add GST") }
                            )

                            FilterChip(
                                selected = gstIncluded,
                                onClick = { gstIncluded = true },
                                label = { Text("Remove GST") }
                            )
                        }

                        val value = amount.toDoubleOrNull()
                        val gst = rate.toDoubleOrNull()

                        Spacer(Modifier.height(18.dp))

                        if (value != null && gst != null &&
                            value >= 0 && gst >= 0 && gst <= 100
                        ) {
                            val base: Double
                            val gstValue: Double
                            val total: Double

                            if (gstIncluded) {
                                base = value * 100 / (100 + gst)
                                gstValue = value - base
                                total = value
                            } else {
                                base = value
                                gstValue = value * gst / 100
                                total = value + gstValue
                            }

                            ResultLine("Base Amount", "₹${formatNumber(base)}")
                            ResultLine("GST Amount", "₹${formatNumber(gstValue)}")

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = Color.LightGray
                            )

                            Text(
                                "TOTAL AMOUNT",
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )

                            Text(
                                "₹${formatNumber(total)}",
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                "सही Amount और GST Rate डालें।",
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Text(
            "Kaamigo X • Smart Calculation Experience",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ResultLine(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 14.sp
        )

        Text(
            value,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
