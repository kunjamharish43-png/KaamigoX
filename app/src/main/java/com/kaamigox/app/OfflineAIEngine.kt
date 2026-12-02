
package com.kaamigox.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.Executors

object OfflineAIEngine {

    private const val TAG = "KaamigoOfflineAI"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    @Volatile
    var isReady = false
        private set

    @Volatile
    var isBusy = false
        private set

    fun loadModel(
        context: Context,
        modelFile: File,
        onStatus: (String) -> Unit
    ) {
        executor.execute {
            try {
                if (isReady) {
                    mainHandler.post {
                        onStatus("Offline AI तैयार है")
                    }
                    return@execute
                }

                mainHandler.post {
                    onStatus("मॉडल जाँच रहा है...")
                }

                if (!modelFile.exists() || modelFile.length() == 0L) {
                    mainHandler.post {
                        onStatus("AI मॉडल अभी डाउनलोड नहीं हुआ है")
                    }
                    return@execute
                }

                val config = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = Backend.CPU(),
                    cacheDir = context.applicationContext.cacheDir.absolutePath
                )

                val newEngine = Engine(config)

                newEngine.initialize()

                val newConversation =
                    newEngine.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(
                                """
                                You are Kaamigo X AI.
                                You are a helpful personal assistant.
                                Understand Hindi and English.
                                Reply in the same language as the user.
                                Give clear and useful answers.
                                Never claim an action was completed
                                unless the app actually completed it.
                                Ask permission before sensitive actions.
                                """.trimIndent()
                            )
                        )
                    )

                engine = newEngine
                conversation = newConversation
                isReady = true

                mainHandler.post {
                    onStatus("Offline AI तैयार है!")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Model loading failed", e)

                try {
                    conversation?.close()
                    engine?.close()
                } catch (_: Exception) {
                }

                conversation = null
                engine = null
                isReady = false

                mainHandler.post {
                    onStatus(
                        "Offline AI Error: ${e.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun sendMessage(
        prompt: String,
        onChunk: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (prompt.isBlank()) return

        executor.execute {
            val activeConversation = conversation

            if (!isReady || activeConversation == null) {
                mainHandler.post {
                    onError("पहले Offline AI मॉडल डाउनलोड और लोड करें")
                }
                return@execute
            }

            if (isBusy) {
                mainHandler.post {
                    onError("AI अभी व्यस्त है")
                }
                return@execute
            }

            isBusy = true

            try {
                runBlocking {
                    activeConversation
                        .sendMessageAsync(prompt)
                        .collect { message ->
                            val answer = message.toString()

                            if (answer.isNotEmpty()) {
                                mainHandler.post {
                                    onChunk(answer)
                                }
                            }
                        }
                }

                mainHandler.post {
                    onComplete()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Message generation failed", e)

                mainHandler.post {
                    onError(
                        e.message ?: "जवाब तैयार नहीं हो पाया"
                    )
                }

            } finally {
                isBusy = false
            }
        }
    }

    fun close() {
        executor.execute {
            try {
                isReady = false

                conversation?.close()
                conversation = null

                engine?.close()
                engine = null

            } catch (e: Exception) {
                Log.e(TAG, "Engine close failed", e)
            }
        }
    }
}
