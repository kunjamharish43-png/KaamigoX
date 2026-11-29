
package com.kaamigox.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.roundToInt

private val ICXBackground = Color(0xFF0B1020)
private val ICXCard = Color(0xFF151E32)
private val ICXOrange = Color(0xFFFF8A35)
private val ICXWhite = Color(0xFFF5F7FC)
private val ICXMuted = Color(0xFF9BA9C0)
private val ICXGreen = Color(0xFF38D99A)

@Composable
fun ImageCompressorTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var targetSize by remember { mutableStateOf("200") }
    var sizeUnit by remember { mutableStateOf("KB") }

    var resultBytes by remember { mutableStateOf<ByteArray?>(null) }
    var originalSize by remember { mutableStateOf(0L) }
    var resultSize by remember { mutableStateOf(0L) }

    var message by remember { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }

    fun formatSize(bytes: Long): String {
        return if (bytes >= 1024 * 1024) {
            String.format(
                Locale.US,
                "%.2f MB",
                bytes / (1024.0 * 1024.0)
            )
        } else {
            String.format(
                Locale.US,
                "%.1f KB",
                bytes / 1024.0
            )
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImage = uri
            resultBytes = null
            resultBitmap = null
            previewBitmap = null
            originalSize = 0L
            resultSize = 0L
            message = "फोटो लोड हो रही है..."

            scope.launch {
                try {
                    val imageData = withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openInputStream(uri)?.use {
                                it.readBytes()
                            } ?: throw Exception("फोटो पढ़ी नहीं जा सकी।")
                    }

                    val bitmap = withContext(Dispatchers.Default) {
                        BitmapFactory.decodeByteArray(
                            imageData,
                            0,
                            imageData.size
                        )
                    }

                    if (bitmap == null) {
                        message = "यह फोटो खुल नहीं सकी।"
                    } else {
                        previewBitmap = bitmap
                        originalSize = imageData.size.toLong()
                        message = "फोटो सफलतापूर्वक चुन ली गई है।"
                    }
                } catch (e: Exception) {
                    message = "फोटो लोड नहीं हुई: ${e.message}"
                }
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val data = resultBytes

        if (uri != null && data != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openOutputStream(uri)?.use {
                                it.write(data)
                            } ?: throw Exception("फाइल सेव नहीं हो सकी।")
                    }
                    message = "Compressed फोटो सफलतापूर्वक सेव हो गई!"
                } catch (e: Exception) {
                    message = "सेव करने में समस्या: ${e.message}"
                }
            }
        }
    }

    fun compressImage() {
        val uri = selectedImage ?: return
        val enteredSize = targetSize.toDoubleOrNull()

        if (enteredSize == null || enteredSize <= 0) {
            message = "कृपया सही Target Size डालें।"
            return
        }

        val targetBytes = (
            enteredSize *
                if (sizeUnit == "MB") {
                    1024.0 * 1024.0
                } else {
                    1024.0
                }
            ).toLong()

        if (targetBytes <= 0) {
            message = "Target Size बहुत छोटा है।"
            return
        }

        isCompressing = true
        resultBytes = null
        resultBitmap = null
        message = "फोटो Compress हो रही है..."

        scope.launch {
            try {
                val compressed = withContext(Dispatchers.IO) {
                    val input = context.contentResolver
                        .openInputStream(uri)?.use {
                            it.readBytes()
                        } ?: throw Exception("फोटो पढ़ी नहीं जा सकी।")

                    val originalBitmap = BitmapFactory.decodeByteArray(
                        input,
                        0,
                        input.size
                    ) ?: throw Exception("यह फोटो सपोर्ट नहीं होती।")

                    var workingBitmap = originalBitmap

                    try {
                        var bestBytes: ByteArray? = null
                        var attempts = 0

                        while (attempts < 15) {
                            var low = 15
                            var high = 95
                            var found: ByteArray? = null

                            while (low <= high) {
                                val quality = (low + high) / 2
                                val stream = ByteArrayOutputStream()

                                workingBitmap.compress(
                                    Bitmap.CompressFormat.JPEG,
                                    quality,
                                    stream
                                )

                                val data = stream.toByteArray()

                                if (data.size <= targetBytes) {
                                    found = data
                                    low = quality + 1
                                } else {
                                    high = quality - 1
                                }
                            }

                            if (found != null) {
                                bestBytes = found
                                break
                            }

                            if (
                                workingBitmap.width <= 320 ||
                                workingBitmap.height <= 320
                            ) {
                                break
                            }

                            val newWidth =
                                (workingBitmap.width * 0.80)
                                    .roundToInt()
                                    .coerceAtLeast(1)

                            val newHeight =
                                (workingBitmap.height * 0.80)
                                    .roundToInt()
                                    .coerceAtLeast(1)

                            val smallerBitmap = Bitmap.createScaledBitmap(
                                workingBitmap,
                                newWidth,
                                newHeight,
                                true
                            )

                            workingBitmap.recycle()
                            workingBitmap = smallerBitmap
                            attempts++
                        }

                        if (bestBytes == null) {
                            val stream = ByteArrayOutputStream()

                            workingBitmap.compress(
                                Bitmap.CompressFormat.JPEG,
                                15,
                                stream
                            )

                            bestBytes = stream.toByteArray()
                        }

                        bestBytes
                    } finally {
                        if (!workingBitmap.isRecycled) {
                            workingBitmap.recycle()
                        }

                        if (
                            originalBitmap !== workingBitmap &&
                            !originalBitmap.isRecycled
                        ) {
                            originalBitmap.recycle()
                        }
                    }
                }

                val bitmap = withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(
                        compressed,
                        0,
                        compressed.size
                    )
                }

                resultBytes = compressed
                resultBitmap = bitmap
                resultSize = compressed.size.toLong()

                message = if (resultSize <= targetBytes) {
                    "Compression सफल! आपका Target Size मिल गया।"
                } else {
                    "फोटो छोटी हुई, लेकिन Target Size प्राप्त नहीं हुआ।"
                }

            } catch (e: Exception) {
                message = "Compression Error: ${e.message}"
            } finally {
                isCompressing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "IMAGE LAB",
                color = ICXOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Image Compressor",
                color = ICXWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "अपनी फोटो का साइज़ कम करें और स्टोरेज बचाएँ।",
                color = ICXMuted,
                fontSize = 14.sp
            )
        }

        // Image Selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = ICXCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "01  •  SELECT IMAGE",
                    color = ICXOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "Original image preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Text(
                        "Original Image",
                        color = ICXWhite,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "Original Size: ${formatSize(originalSize)}",
                        color = ICXMuted,
                        fontSize = 13.sp
                    )

                    OutlinedButton(
                        onClick = {
                            selectedImage = null
                            previewBitmap = null
                            resultBitmap = null
                            resultBytes = null
                            originalSize = 0L
                            resultSize = 0L
                            message = "फोटो हटा दी गई है।"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("फोटो हटाएँ")
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = ICXBackground
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("📷", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "अपनी फोटो चुनें",
                                color = ICXWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "JPG, PNG और अन्य समर्थित फोटो",
                                color = ICXMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ICXOrange,
                        contentColor = ICXBackground
                    )
                ) {
                    Text(
                        if (selectedImage == null) {
                            "फोटो चुनें"
                        } else {
                            "दूसरी फोटो चुनें"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Target Size
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = ICXCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "02  •  COMPRESSION SETTINGS",
                    color = ICXOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Target File Size",
                    color = ICXWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = targetSize,
                    onValueChange = {
                        if (
                            it.length <= 8 &&
                            it.count { c -> c == '.' } <= 1 &&
                            it.all { c -> c.isDigit() || c == '.' }
                        ) {
                            targetSize = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("अपना Target Size डालें") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ICXWhite,
                        unfocusedTextColor = ICXWhite,
                        focusedBorderColor = ICXOrange,
                        unfocusedBorderColor = ICXMuted,
                        focusedLabelColor = ICXOrange,
                        unfocusedLabelColor = ICXMuted,
                        cursorColor = ICXOrange
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = sizeUnit == "KB",
                        onClick = { sizeUnit = "KB" },
                        label = { Text("KB") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ICXOrange,
                            selectedLabelColor = ICXBackground,
                            labelColor = ICXWhite
                        )
                    )

                    FilterChip(
                        selected = sizeUnit == "MB",
                        onClick = { sizeUnit = "MB" },
                        label = { Text("MB") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ICXOrange,
                            selectedLabelColor = ICXBackground,
                            labelColor = ICXWhite
                        )
                    )
                }

                Text(
                    "उदाहरण: 100 KB • 200 KB • 500 KB • 1 MB",
                    color = ICXMuted,
                    fontSize = 12.sp
                )

                Button(
                    onClick = { compressImage() },
                    enabled = selectedImage != null && !isCompressing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ICXOrange,
                        contentColor = ICXBackground,
                        disabledContainerColor = Color(0xFF424B5D),
                        disabledContentColor = ICXMuted
                    )
                ) {
                    if (isCompressing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ICXBackground,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Compressing...")
                    } else {
                        Text(
                            "COMPRESS IMAGE",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Result
        if (resultBytes != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ICXCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "03  •  COMPRESSION RESULT",
                        color = ICXOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Your Compressed Image",
                        color = ICXWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    resultBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Compressed image preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = ICXBackground
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    "ORIGINAL",
                                    color = ICXMuted,
                                    fontSize = 10.sp
                                )
                                Text(
                                    formatSize(originalSize),
                                    color = ICXWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = ICXBackground
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    "COMPRESSED",
                                    color = ICXGreen,
                                    fontSize = 10.sp
                                )
                                Text(
                                    formatSize(resultSize),
                                    color = ICXGreen,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val savedPercent = if (originalSize > 0) {
                        (
                            (originalSize - resultSize) *
                                100.0 / originalSize
                            ).coerceIn(0.0, 100.0)
                    } else {
                        0.0
                    }

                    Text(
                        "Space Saved: ${String.format(Locale.US, "%.1f", savedPercent)}%",
                        color = ICXGreen,
                        fontWeight = FontWeight.Bold
                    )

                    Button(
                        onClick = {
                            saveLauncher.launch("KaamigoX_Compressed.jpg")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ICXGreen,
                            contentColor = ICXBackground
                        )
                    ) {
                        Text(
                            "SAVE COMPRESSED PHOTO",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Status
        if (message.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = ICXCard
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    message,
                    modifier = Modifier.padding(14.dp),
                    color = ICXWhite,
                    fontSize = 13.sp
                )
            }
        }

        Text(
            "ध्यान दें: फोटो JPEG फॉर्मेट में सेव होगी। कुछ फोटो में चुना हुआ Target Size प्राप्त करना संभव नहीं होता।",
            color = ICXMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}
