
package com.kaamigox.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.Future

object OfflineAIModelManager {

    private const val MODEL_URL =
        "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/7c650468/qwen3_0_6b_mixed_int4.litertlm"

    private const val MODEL_FILE_NAME =
        "kaamigox-qwen3-0.6b.litertlm"

    private const val BUFFER_SIZE = 64 * 1024

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var downloadTask: Future<*>? = null

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    @Volatile
    var isDownloading = false
        private set

    fun getModelFile(context: Context): File {
        val directory = File(
            context.applicationContext.filesDir,
            "offline_ai"
        )

        if (!directory.exists()) {
            directory.mkdirs()
        }

        return File(directory, MODEL_FILE_NAME)
    }

    fun isModelDownloaded(context: Context): Boolean {
        val file = getModelFile(context)
        return file.exists() && file.length() > 0L
    }

    fun downloadModel(
        context: Context,
        onProgress: (downloaded: Long, total: Long, percent: Int) -> Unit,
        onComplete: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        if (isDownloading) {
            mainHandler.post {
                onError("डाउनलोड पहले से चल रहा है")
            }
            return
        }

        val modelFile = getModelFile(context)
        val tempFile = File(
            modelFile.parentFile,
            "$MODEL_FILE_NAME.part"
        )

        isDownloading = true

        downloadTask = executor.submit {
            var connection: HttpURLConnection? = null

            try {
                mainHandler.post {
                    onProgress(0L, -1L, 0)
                }

                connection = URL(MODEL_URL)
                    .openConnection() as HttpURLConnection

                activeConnection = connection

                connection.connectTimeout = 30000
                connection.readTimeout = 60000
                connection.requestMethod = "GET"
                connection.instanceFollowRedirects = true
                connection.setRequestProperty(
                    "User-Agent",
                    "KaamigoX-Android"
                )

                connection.connect()

                val responseCode = connection.responseCode

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException(
                        "Server Error: HTTP $responseCode"
                    )
                }

                val totalBytes = connection.contentLengthLong

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->

                        val buffer = ByteArray(BUFFER_SIZE)
                        var downloadedBytes = 0L
                        var lastReportedPercent = -1

                        while (true) {
                            if (Thread.currentThread().isInterrupted) {
                                throw IOException("डाउनलोड रद्द किया गया")
                            }

                            val count = input.read(buffer)

                            if (count == -1) break

                            output.write(buffer, 0, count)
                            downloadedBytes += count

                            val percent =
                                if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) /
                                        totalBytes).toInt()
                                } else {
                                    -1
                                }

                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent

                                mainHandler.post {
                                    onProgress(
                                        downloadedBytes,
                                        totalBytes,
                                        percent
                                    )
                                }
                            }
                        }

                        output.flush()

                        if (downloadedBytes == 0L) {
                            throw IOException("खाली मॉडल फाइल मिली")
                        }

                        if (
                            totalBytes > 0L &&
                            downloadedBytes != totalBytes
                        ) {
                            throw IOException(
                                "डाउनलोड अधूरा है। दोबारा कोशिश करें।"
                            )
                        }
                    }
                }

                if (modelFile.exists()) {
                    modelFile.delete()
                }

                if (!tempFile.renameTo(modelFile)) {
                    throw IOException(
                        "मॉडल फाइल सेव नहीं हो पाई"
                    )
                }

                mainHandler.post {
                    onProgress(100L, 100L, 100)
                    onComplete(modelFile)
                }

            } catch (e: Exception) {
                tempFile.delete()

                mainHandler.post {
                    onError(
                        e.message ?: "मॉडल डाउनलोड नहीं हो पाया"
                    )
                }

            } finally {
                connection?.disconnect()
                activeConnection = null
                isDownloading = false
            }
        }
    }

    fun cancelDownload() {
        activeConnection?.disconnect()
        downloadTask?.cancel(true)
        downloadTask = null
        isDownloading = false
    }
}
