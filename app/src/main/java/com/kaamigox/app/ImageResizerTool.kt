
package com.kaamigox.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.io.ByteArrayOutputStream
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

private val IRXBackground = Color(0xFF0B1020)
private val IRXCard = Color(0xFF151E32)
private val IRXOrange = Color(0xFFFF8A35)
private val IRXWhite = Color(0xFFF5F7FC)
private val IRXMuted = Color(0xFF9BA9C0)
private val IRXGreen = Color(0xFF38D99A)

@Composable
fun ImageResizerTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var widthText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }

    var keepRatio by remember { mutableStateOf(true) }
    var imageFormat by remember { mutableStateOf("JPG") }

    var resultBytes by remember { mutableStateOf<ByteArray?>(null) }
    var resultWidth by remember { mutableStateOf(0) }
    var resultHeight by remember { mutableStateOf(0) }

    var message by remember { mutableStateOf("") }
    var isResizing by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            previewBitmap = null
            resultBitmap = null
            resultBytes = null
            resultWidth = 0
            resultHeight = 0
            isLoading = true
            message = "फोटो लोड हो रही है..."

            scope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openInputStream(uri)?.use {
                                BitmapFactory.decodeStream(it)
                            } ?: throw Exception("फोटो पढ़ी नहीं जा सकी।")
                    }

                    if (bitmap == null) {
                        selectedUri = null
                        message = "यह फोटो खुल नहीं सकी।"
                    } else {
                        previewBitmap = bitmap
                        widthText = bitmap.width.toString()
                        heightText = bitmap.height.toString()
                        message = "फोटो सफलतापूर्वक चुन ली गई है।"
                    }
                } catch (e: Exception) {
                    selectedUri = null
                    message = "फोटो लोड नहीं हुई: ${e.message}"
                } finally {
                    isLoading = false
                }
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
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
                    message = "फोटो सफलतापूर्वक सेव हो गई!"
                } catch (e: Exception) {
                    message = "सेव करने में समस्या: ${e.message}"
                }
            }
        }
    }

    fun resizeImage() {
        val bitmap = previewBitmap ?: return

        val newWidth = widthText.toIntOrNull()
        val newHeight = heightText.toIntOrNull()

        if (
            newWidth == null ||
            newHeight == null ||
            newWidth !in 1..10000 ||
            newHeight !in 1..10000
        ) {
            message = "Width और Height 1 से 10000 के बीच डालें।"
            return
        }

        if (newWidth.toLong() * newHeight.toLong() > 40_000_000L) {
            message = "यह साइज़ बहुत बड़ा है। कृपया 40 मेगापिक्सल से कम रखें।"
            return
        }

        isResizing = true
        resultBytes = null
        resultBitmap = null
        message = "फोटो Resize हो रही है..."

        scope.launch {
            try {
                val output = withContext(Dispatchers.Default) {
                    val resized = Bitmap.createScaledBitmap(
                        bitmap,
                        newWidth,
                        newHeight,
                        true
                    )

                    try {
                        val stream = ByteArrayOutputStream()

                        val format = if (imageFormat == "PNG") {
                            Bitmap.CompressFormat.PNG
                        } else {
                            Bitmap.CompressFormat.JPEG
                        }

                        val success = resized.compress(
                            format,
                            90,
                            stream
                        )

                        if (!success) {
                            throw Exception("फोटो Resize नहीं हो सकी।")
                        }

                        val bytes = stream.toByteArray()

                        val resultPreview = BitmapFactory.decodeByteArray(
                            bytes,
                            0,
                            bytes.size
                        )

                        Pair(bytes, resultPreview)
                    } finally {
                        if (resized !== bitmap && !resized.isRecycled) {
                            resized.recycle()
                        }
                    }
                }

                resultBytes = output.first
                resultBitmap = output.second
                resultWidth = newWidth
                resultHeight = newHeight

                message = "Resize सफल! नया साइज़: $newWidth × $newHeight Pixels"

            } catch (e: Exception) {
                message = "Resize Error: ${e.message}"
            } finally {
                isResizing = false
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
                color = IRXOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "Image Resizer",
                color = IRXWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "फोटो के Dimensions अपनी पसंद से बदलें।",
                color = IRXMuted,
                fontSize = 14.sp
            )
        }

        // Original Image
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = IRXCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "01  •  ORIGINAL IMAGE",
                    color = IRXOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "Original image preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 270.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Text(
                        "Original Dimensions",
                        color = IRXMuted,
                        fontSize = 12.sp
                    )

                    Text(
                        "${previewBitmap!!.width} × ${previewBitmap!!.height} Pixels",
                        color = IRXWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = {
                            selectedUri = null
                            previewBitmap = null
                            resultBitmap = null
                            resultBytes = null
                            widthText = ""
                            heightText = ""
                            resultWidth = 0
                            resultHeight = 0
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
                        color = IRXBackground,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("🖼️", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "अपनी फोटो चुनें",
                                color = IRXWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "JPG, PNG और अन्य समर्थित फोटो",
                                color = IRXMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = { picker.launch("image/*") },
                    enabled = !isLoading && !isResizing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IRXOrange,
                        contentColor = IRXBackground
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(19.dp),
                            color = IRXBackground,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Text(
                        if (selectedUri == null) {
                            "SELECT IMAGE"
                        } else {
                            "CHANGE IMAGE"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Dimensions Settings
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = IRXCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Text(
                    "02  •  RESIZE SETTINGS",
                    color = IRXOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Image Dimensions",
                    color = IRXWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = widthText,
                    onValueChange = { value ->
                        if (
                            value.length <= 5 &&
                            value.all { it.isDigit() }
                        ) {
                            widthText = value
                            resultBytes = null
                            resultBitmap = null

                            val bitmap = previewBitmap
                            val width = value.toIntOrNull()

                            if (
                                keepRatio &&
                                bitmap != null &&
                                width != null &&
                                width > 0
                            ) {
                                heightText = (
                                    width.toDouble() *
                                        bitmap.height / bitmap.width
                                    ).roundToInt().toString()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Width (Pixels)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = IRXWhite,
                        unfocusedTextColor = IRXWhite,
                        focusedBorderColor = IRXOrange,
                        unfocusedBorderColor = IRXMuted,
                        focusedLabelColor = IRXOrange,
                        unfocusedLabelColor = IRXMuted,
                        cursorColor = IRXOrange
                    )
                )

                OutlinedTextField(
                    value = heightText,
                    onValueChange = { value ->
                        if (
                            value.length <= 5 &&
                            value.all { it.isDigit() }
                        ) {
                            heightText = value
                            resultBytes = null
                            resultBitmap = null

                            val bitmap = previewBitmap
                            val height = value.toIntOrNull()

                            if (
                                keepRatio &&
                                bitmap != null &&
                                height != null &&
                                height > 0
                            ) {
                                widthText = (
                                    height.toDouble() *
                                        bitmap.width / bitmap.height
                                    ).roundToInt().toString()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Height (Pixels)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = IRXWhite,
                        unfocusedTextColor = IRXWhite,
                        focusedBorderColor = IRXOrange,
                        unfocusedBorderColor = IRXMuted,
                        focusedLabelColor = IRXOrange,
                        unfocusedLabelColor = IRXMuted,
                        cursorColor = IRXOrange
                    )
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = IRXBackground
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "Lock Aspect Ratio",
                                color = IRXWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Original फोटो का अनुपात बनाए रखें",
                                color = IRXMuted,
                                fontSize = 11.sp
                            )
                        }

                        Switch(
                            checked = keepRatio,
                            onCheckedChange = { keepRatio = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = IRXBackground,
                                checkedTrackColor = IRXOrange
                            )
                        )
                    }
                }

                Text(
                    "03  •  OUTPUT FORMAT",
                    color = IRXOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = imageFormat == "JPG",
                        onClick = {
                            imageFormat = "JPG"
                            resultBytes = null
                            resultBitmap = null
                        },
                        label = { Text("JPG") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IRXOrange,
                            selectedLabelColor = IRXBackground,
                            labelColor = IRXWhite
                        )
                    )

                    FilterChip(
                        selected = imageFormat == "PNG",
                        onClick = {
                            imageFormat = "PNG"
                            resultBytes = null
                            resultBitmap = null
                        },
                        label = { Text("PNG") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IRXOrange,
                            selectedLabelColor = IRXBackground,
                            labelColor = IRXWhite
                        )
                    )
                }

                Text(
                    "अधिकतम Dimensions: 10000 × 10000 Pixels (40 MP तक)",
                    color = IRXMuted,
                    fontSize = 11.sp
                )

                Button(
                    onClick = { resizeImage() },
                    enabled = previewBitmap != null &&
                        !isResizing &&
                        !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IRXOrange,
                        contentColor = IRXBackground,
                        disabledContainerColor = Color(0xFF424B5D),
                        disabledContentColor = IRXMuted
                    )
                ) {
                    if (isResizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = IRXBackground,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Resizing...")
                    } else {
                        Text(
                            "RESIZE IMAGE",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Result Preview
        if (resultBytes != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = IRXCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "04  •  RESIZE RESULT",
                        color = IRXOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Your Resized Image",
                        color = IRXWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    resultBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Resized image preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 270.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }

                    Text(
                        "$resultWidth × $resultHeight Pixels",
                        color = IRXGreen,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "File Size: %.1f KB".format(
                            resultBytes!!.size / 1024.0
                        ),
                        color = IRXMuted,
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = {
                            val extension =
                                if (imageFormat == "PNG") "png" else "jpg"

                            saveLauncher.launch(
                                "KaamigoX_Resized.$extension"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IRXGreen,
                            contentColor = IRXBackground
                        )
                    ) {
                        Text(
                            "SAVE RESIZED IMAGE",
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
                    containerColor = IRXCard
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    message,
                    modifier = Modifier.padding(14.dp),
                    color = IRXWhite,
                    fontSize = 13.sp
                )
            }
        }

        Text(
            "नोट: बहुत बड़े Dimensions चुनने पर अधिक RAM इस्तेमाल हो सकती है।",
            color = IRXMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}
