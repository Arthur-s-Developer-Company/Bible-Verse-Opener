package com.jwvoice.bible

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

class VoskVoiceRecognizer(
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit
) : RecognitionListener {

    private var model: Model? = null
    private var speechService: SpeechService? = null

    // Spoken Portuguese numbers and their values
    private val numbers: Map<String, Int> = mapOf(
        "um" to 1, "uma" to 1, "primeiro" to 1, "primeira" to 1,
        "dois" to 2, "duas" to 2, "segundo" to 2, "segunda" to 2,
        "três" to 3, "terceiro" to 3, "terceira" to 3,
        "quatro" to 4, "cinco" to 5, "seis" to 6, "sete" to 7, "oito" to 8, "nove" to 9,
        "dez" to 10, "onze" to 11, "doze" to 12, "treze" to 13, "quatorze" to 14,
        "catorze" to 14, "quinze" to 15, "dezesseis" to 16, "dezessete" to 17,
        "dezoito" to 18, "dezenove" to 19, "vinte" to 20, "trinta" to 30,
        "quarenta" to 40, "cinquenta" to 50, "sessenta" to 60, "setenta" to 70,
        "oitenta" to 80, "noventa" to 90, "cem" to 100, "cento" to 100
    )

    // The only words Vosk is allowed to recognize. "[unk]" absorbs everything else.
    private val grammar: String = JSONArray(
        listOf(
            "gênesis", "êxodo", "levítico", "números", "deuteronômio", "josué", "juízes",
            "rute", "samuel", "reis", "crônicas", "esdras", "neemias", "ester", "jó",
            "salmo", "salmos", "provérbios", "eclesiastes", "cântico de salomão", "cânticos",
            "isaías", "jeremias", "lamentações", "ezequiel", "daniel", "oseias", "oséias",
            "joel", "amós", "obadias", "jonas", "miqueias", "miquéias", "naum", "habacuque",
            "sofonias", "ageu", "zacarias", "malaquias", "mateus", "marcos", "lucas", "joão",
            "atos", "romanos", "coríntios", "gálatas", "efésios", "filipenses",
            "colossenses", "tessalonicenses", "timóteo", "tito", "filêmon", "hebreus",
            "tiago", "pedro", "judas", "apocalipse",
            "capítulo", "versículo", "e", "[unk]"
        ) + numbers.keys
    ).toString()

    val isModelLoaded: Boolean
        get() = model != null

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
        stopListening()
        return try {
            val recognizer = Recognizer(loadedModel, 16000.0f, grammar)
            val service = SpeechService(recognizer, 16000.0f)
            speechService = service
            service.startListening(this)
            true
        } catch (e: Exception) {
            onError(e.message ?: "Erro ao iniciar microfone")
            false
        }
    }

    fun stopListening() {
        try {
            speechService?.stop()
            speechService?.shutdown()
        } catch (_: Exception) {
        } finally {
            speechService = null
        }
    }

    fun release() {
        stopListening()
        try {
            model?.close()
        } catch (_: Exception) {
        } finally {
            model = null
        }
    }

    override fun onPartialResult(hypothesis: String?) {
        val text = extractField(hypothesis, "partial")
        if (wordsToDigits(text).isNotBlank()) {
            onPartialResult.invoke(wordsToDigits(text))
        }
    }

    override fun onResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (wordsToDigits(text).isNotBlank()) {
            onFinalResult.invoke(wordsToDigits(text))
        }
    }

    override fun onFinalResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (wordsToDigits(text).isNotBlank()) {
            onFinalResult.invoke(wordsToDigits(text))
        }
    }

    override fun onError(exception: Exception?) {
        onError(exception?.message ?: "Erro no reconhecimento de voz")
    }

    override fun onTimeout() {
        stopListening()
    }

    // "joão três dezesseis" -> "joão 3 16", "salmo cento e dezenove" -> "salmo 119"
    private fun wordsToDigits(text: String): String {
        val words = text.split(" ").filter { it.isNotEmpty() && it != "[unk]" }
        val out = mutableListOf<String>()
        var i = 0
        while (i < words.size) {
            val word = words[i++]
            var total = numbers[word]
            if (total == null) {
                out.add(word)
                continue
            }
            // Consumes "e <number>" if the number fits in the range
            fun take(range: IntRange): Int {
                if (i + 1 >= words.size || words[i] != "e") return 0
                val value = numbers[words[i + 1]] ?: return 0
                if (value !in range) return 0
                i += 2
                return value
            }
            if (word == "cento") {
                val rest = take(1..99)
                total += rest
                if (rest >= 20 && rest % 10 == 0) total += take(1..9)
            } else if (total in 20..90) {
                total += take(1..9)
            }
            out.add(total.toString())
        }
        return out.joinToString(" ")
    }

    private fun extractField(jsonString: String?, field: String): String {
        if (jsonString.isNullOrBlank()) return ""
        return try {
            JSONObject(jsonString).optString(field, "").trim()
        } catch (_: Exception) {
            ""
        }
    }
}