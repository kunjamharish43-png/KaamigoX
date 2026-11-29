
package com.kaamigox.app

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

private val QRNavy = Color(0xFF0B1220)
private val QRCard = Color(0xFF172337)
private val QROrange = Color(0xFFFF8A32)
private val QRMuted = Color(0xFF9BAAC0)
private val QRWhite = Color(0xFFF5F7FA)

@Composable
fun QRCodeGeneratorTool() {
    val context = LocalContext.current

    var inputText by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    fun generateQR() {
        if (inputText.isBlank()) {
            message = "कृपया पहले Text या Website URL लिखें।"
            isError = true
            qrBitmap = null
            return
        }

        try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )

            val matrix = QRCodeWriter().encode(
                inputText,
                BarcodeFormat.QR_CODE,
                700,
                700,
                hints
            )

            val bitmap = Bitmap.createBitmap(
                matrix.width,
                matrix.height,
                Bitmap.Config.ARGB_8888
            )

            for (x in 0 until matrix.width) {
                for (y in 0 until matrix.height) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (matrix[x, y]) {
                            android.graphics.Color.BLACK
                        } else {
                            android.graphics.Color.WHITE
                        }
                    )
                }
            }

            qrBitmap = bitmap
            message = "आपका QR Code सफलतापूर्वक तैयार है!"
            isError = false

        } catch (e: Exception) {
            qrBitmap = null
            message = "QR Code नहीं बन पाया। कृपया छोटा Text या दूसरा Link आजमाएँ।"
            isError = true
        }
    }

    fun saveQR(bitmap: Bitmap) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            message = "Gallery Save के लिए Android 10 या नया संस्करण चाहिए।"
            isError = true
            return
        }

        try {
            val values = ContentValues().apply {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "KaamigoX_QR_${System.currentTimeMillis()}.png"
                )
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/KaamigoX"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            )

            if (uri == null) {
                message = "QR Code Save नहीं हो पाया।"
                isError = true
                return
            }

            val output = context.contentResolver.openOutputStream(uri)

            if (output == null) {
                context.contentResolver.delete(uri, null, null)
                message = "फाइल सेव नहीं हो पाई।"
                isError = true
                return
            }

            val savedSuccessfully = output.use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }

            if (!savedSuccessfully) {
                context.contentResolver.delete(uri, null, null)
                message = "PNG फाइल तैयार नहीं हो पाई।"
                isError = true
                return
            }

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)

            context.contentResolver.update(uri, values, null, null)

            message = "QR Code Gallery में Save हो गया!"
            isError = false

        } catch (e: Exception) {
            message = "Save करने में समस्या हुई। दोबारा कोशिश करें।"
            isError = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        QRNavy,
                        Color(0xFF101C30),
                        QRNavy
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            QROrange.copy(alpha = 0.15f),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "▦",
                        fontSize = 48.sp,
                        color = QROrange,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    "QR DESIGN STUDIO",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = QRWhite
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    "Create • Preview • Save",
                    fontSize = 14.sp,
                    color = QRMuted
                )
            }

            // Input Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = QRCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text(
                        "01  |  YOUR CONTENT",
                        color = QROrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "क्या बनाना चाहते हैं?",
                        color = QRWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "अपना Text, Message या Website Link नीचे लिखें।",
                        color = QRMuted,
                        fontSize = 13.sp
                    )

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            qrBitmap = null
                            message = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        placeholder = {
                            Text(
                                "उदाहरण:\nhttps://example.com",
                                color = QRMuted
                            )
                        },
                        label = {
                            Text("Text या Website URL")
                        },
                        minLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = QRWhite,
                            unfocusedTextColor = QRWhite,
                            focusedBorderColor = QROrange,
                            unfocusedBorderColor = QRMuted.copy(alpha = 0.5f),
                            focusedLabelColor = QROrange,
                            unfocusedLabelColor = QRMuted,
                            cursorColor = QROrange
                        )
                    )

                    Text(
                        "${inputText.length} Characters",
                        modifier = Modifier.fillMaxWidth(),
                        color = QRMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.End
                    )

                    Button(
                        onClick = { generateQR() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QROrange,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            "✦  Generate QR Code",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // QR Preview
            qrBitmap?.let { bitmap ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = QRCard
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        Text(
                            "02  |  QR PREVIEW",
                            modifier = Modifier.fillMaxWidth(),
                            color = QROrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Your QR Code is Ready!",
                            color = QRWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Scan करके अपना Content खोलें",
                            color = QRMuted,
                            fontSize = 13.sp
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Color.White,
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Generated QR Code",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .padding(4.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "✓  QR Code Generated",
                                color = Color(0xFF4ADE80),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = { saveQR(bitmap) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QROrange,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                "↓  Save QR to Gallery",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Message
            if (message.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isError) {
                            Color(0xFF3B2028)
                        } else {
                            Color(0xFF17372D)
                        }
                    )
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(15.dp),
                        color = if (isError) {
                            Color(0xFFFF8585)
                        } else {
                            Color(0xFF6EE7A0)
                        },
                        fontSize = 14.sp
                    )
                }
            }

            // Clear Button
            OutlinedButton(
                onClick = {
                    inputText = ""
                    qrBitmap = null
                    message = ""
                    isError = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = QRWhite
                )
            ) {
                Text(
                    "✕  Clear All",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = QRCard.copy(alpha = 0.75f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "⚡",
                        fontSize = 24.sp
                    )

                    Column {
                        Text(
                            "100% Offline Generation",
                            color = QRWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "QR Code आपके फोन पर ही बनाया जाता है।",
                            color = QRMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
