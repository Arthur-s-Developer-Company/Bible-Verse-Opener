package com.jwvoice.bible.speech

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

// The callback names must differ from the RecognitionListener method names
class VoskVoiceRecognizer(
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onFailure: (String) -> Unit
) : RecognitionListener {

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null

    suspend fun loadModel(modelDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (model == null) {
                model = Model(modelDir.absolutePath)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun startListening(): Boolean {
        val loadedModel = model ?: return false
        cancel()
        return try {
            val newRecognizer = Recognizer(loadedModel, SAMPLE_RATE, SpeechGrammar.json)
            recognizer = newRecognizer
            speechService = SpeechService(newRecognizer, SAMPLE_RATE).also {
                it.startListening(this)
            }
            true
        } catch (e: Exception) {
            cancel()
            onFailure(e.message ?: "Erro ao iniciar microfone")
            false
        }
    }

    /** Stops the microphone and still delivers what was heard so far. */
    fun stop() = endSession { it.stop() }

    /** Stops the microphone and discards anything not yet delivered. */
    fun cancel() = endSession { it.cancel() }

    fun release() {
        cancel()
        model?.close()
        model = null
    }

    private fun endSession(end: (SpeechService) -> Unit) {
        try {
            speechService?.let {
                end(it)
                it.shutdown()
            }
        } finally {
            speechService = null
            // Frees native memory; the service thread has already finished
            recognizer?.close()
            recognizer = null
        }
    }

    override fun onPartialResult(hypothesis: String?) = deliver(hypothesis, "partial", onPartialText)

    override fun onResult(hypothesis: String?) = deliver(hypothesis, "text", onFinalText)

    override fun onFinalResult(hypothesis: String?) = deliver(hypothesis, "text", onFinalText)

    override fun onError(exception: Exception?) {
        cancel()
        onFailure(exception?.message ?: "Erro no reconhecimento de voz")
    }

    override fun onTimeout() = stop()

    private fun deliver(json: String?, field: String, callback: (String) -> Unit) {
        if (json.isNullOrBlank()) return
        val text = try {
            JSONObject(json).optString(field, "").replace("[unk]", "").trim()
        } catch (_: Exception) {
            ""
        }
        if (text.isNotEmpty()) callback(text)
    }

    private companion object {
        const val SAMPLE_RATE = 16000.0f
    }
}
