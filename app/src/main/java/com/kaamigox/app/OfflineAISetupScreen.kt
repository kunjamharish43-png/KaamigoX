
package com.kaamigox.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val OfflineBG = Color(0xFF070D1B)
private val OfflineCard = Color(0xFF141F35)
private val OfflineOrange = Color(0xFFFF8A24)
private val OfflineGreen = Color(0xFF20D995)
private val OfflineMuted = Color(0xFF9CAAC5)

@Composable
fun OfflineAISetupScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    var downloaded by remember {
        mutableStateOf(OfflineAIModelManager.isModelDownloaded(context))
    }

    var downloading by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(-1L) }

    var status by remember {
        mutableStateOf(
            if (downloaded) "मॉडल डाउनलोड हो चुका है"
            else "Offline AI मॉडल डाउनलोड करने के लिए तैयार"
        )
    }

    var modelFile by remember {
        mutableStateOf<File?>(null)
    }

    var aiReady by remember {
        mutableStateOf(OfflineAIEngine.isReady)
    }

    fun startDownload() {
        downloading = true
        progress = 0
        status = "डाउनलोड शुरू हो रहा है..."

        OfflineAIModelManager.downloadModel(
            context = context,
            onProgress = { current, total, percent ->
                downloadedBytes = current
                totalBytes = total
                if (percent >= 0) progress = percent
                status = "मॉडल डाउनलोड हो रहा है..."
            },
            onComplete = { file ->
                downloading = false
                downloaded = true
                modelFile = file
                progress = 100
                status = "मॉडल सफलतापूर्वक डाउनलोड हो गया!"
            },
            onError = { error ->
                downloading = false
                downloaded = OfflineAIModelManager.isModelDownloaded(context)
                status = error
            }
        )
    }

    fun loadOfflineAI() {
        val file = modelFile ?: OfflineAIModelManager.getModelFile(context)

        loading = true
        status = "Offline AI लोड हो रहा है..."

        OfflineAIEngine.loadModel(
            context = context,
            modelFile = file,
            onStatus = { message ->
                status = message
                loading = message.contains("जाँच") ||
                    message.contains("लोड")
                aiReady = OfflineAIEngine.isReady
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OfflineBG)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Text(
                "Offline AI Setup",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    OfflineCard,
                    RoundedCornerShape(24.dp)
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Memory,
                    contentDescription = null,
                    tint = OfflineOrange,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Kaamigo X Offline AI",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "AI Assistant without internet",
                    color = OfflineMuted,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(16.dp))

                Surface(
                    color = if (aiReady) OfflineGreen.copy(alpha = 0.15f)
                    else OfflineOrange.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        if (aiReady) "● AI Ready" else "● AI Not Loaded",
                        color = if (aiReady) OfflineGreen else OfflineOrange,
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Model Download",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(OfflineCard, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = OfflineOrange
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    "Qwen3 0.6B Offline Model",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                status,
                color = OfflineMuted,
                fontSize = 14.sp
            )

            if (downloading) {
                Spacer(Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = OfflineOrange,
                    trackColor = Color(0xFF293751)
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    if (totalBytes > 0L) {
                        "$progress%  •  ${downloadedBytes / (1024 * 1024)} MB / ${totalBytes / (1024 * 1024)} MB"
                    } else {
                        "${downloadedBytes / (1024 * 1024)} MB downloaded"
                    },
                    color = OfflineMuted,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            if (downloading) {
                Button(
                    onClick = {
                        OfflineAIModelManager.cancelDownload()
                        downloading = false
                        status = "डाउनलोड रोक दिया गया"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB93838)
                    )
                ) {
                    Text("Cancel Download")
                }
            } else {
                Button(
                    onClick = { startDownload() },
                    enabled = !downloaded && !loading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OfflineOrange
                    )
                ) {
                    Text(
                        if (downloaded) "Downloaded" else "Download AI Model",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (downloaded && !downloading) {
                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { loadOfflineAI() },
                    enabled = !loading && !aiReady,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OfflineGreen
                    )
                ) {
                    Text(
                        if (aiReady) "AI Loaded" else "Load Offline AI",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (loading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(
                    color = OfflineOrange
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Important",
            color = OfflineOrange,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "• मॉडल डाउनलोड करने के लिए इंटरनेट चाहिए।\n" +
            "• डाउनलोड के बाद मॉडल ऐप के निजी स्टोरेज में रहेगा।\n" +
            "• पहली बार मॉडल लोड होने में समय लग सकता है।\n" +
            "• Offline AI की क्षमता मॉडल पर निर्भर करेगी।",
            color = OfflineMuted,
            fontSize = 14.sp,
            lineHeight = 23.sp
        )

        Spacer(Modifier.height(24.dp))
    }
}
