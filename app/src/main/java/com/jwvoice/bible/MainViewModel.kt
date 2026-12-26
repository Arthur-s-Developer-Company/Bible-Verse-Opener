package com.jwvoice.bible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jwvoice.bible.jwIntegration.BibleReference
import com.jwvoice.bible.jwIntegration.BibleReferenceParser
import com.jwvoice.bible.jwIntegration.JwLibraryLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ModelStatus {
    CHECKING,
    NEEDS_DOWNLOAD,
    DOWNLOADING,
    LOADING,
    READY,
    ERROR
}

data class VoiceUiState(
    val modelStatus: ModelStatus = ModelStatus.CHECKING,
    val downloadProgress: Float = 0f,
    val isListening: Boolean = false,
    val autoOpenInJwLibrary: Boolean = true,
    val liveTranscript: String = "",
    val lastDetectedReference: BibleReference? = null,
    val history: List<BibleReference> = emptyList(),
    val statusMessage: String = "",
    val isJwLibraryInstalled: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private val recognizer = VoskVoiceRecognizer(
        onPartialResult = { partial ->
            _uiState.update { it.copy(liveTranscript = partial) }
        },
        onFinalResult = { finalText ->
            handleRecognizedText(finalText)
        },
        onError = { message ->
            _uiState.update {
                it.copy(
                    isListening = false,
                    statusMessage = message
                )
            }
        }
    )

    init {
        refreshInstallationStatus()
        initializeModelIfPresent()
    }

    fun refreshInstallationStatus() {
        val installed = JwLibraryLauncher.isJwLibraryInstalled(getApplication())
        _uiState.update { it.copy(isJwLibraryInstalled = installed) }
    }

    private fun initializeModelIfPresent() {
        val context = getApplication<Application>()
        if (VoskModelManager.isModelReady(context)) {
            loadModelFromDisk()
        } else {
            _uiState.update {
                it.copy(
                    modelStatus = ModelStatus.NEEDS_DOWNLOAD,
                    statusMessage = "Baixe o modelo de voz em português (31 MB) para usar 100% offline."
                )
            }
        }
    }

    fun downloadAndLoadModel() {
        val context = getApplication<Application>()
        if (_uiState.value.modelStatus == ModelStatus.DOWNLOADING ||
            _uiState.value.modelStatus == ModelStatus.LOADING
        ) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    modelStatus = ModelStatus.DOWNLOADING,
                    downloadProgress = 0f,
                    statusMessage = "Baixando modelo offline (vosk-model-small-pt-0.3)..."
                )
            }
            val downloadResult = VoskModelManager.ensureModelDownloaded(context) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
            downloadResult.fold(
                onSuccess = { loadModelFromDisk() },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            modelStatus = ModelStatus.ERROR,
                            statusMessage = error.localizedMessage ?: "Falha ao baixar modelo de voz."
                        )
                    }
                }
            )
        }
    }

    private fun loadModelFromDisk() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    modelStatus = ModelStatus.LOADING,
                    statusMessage = "Preparando reconhecimento offline..."
                )
            }
            val result = recognizer.loadModel(VoskModelManager.getModelDir(context))
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            modelStatus = ModelStatus.READY,
                            statusMessage = "Pronto! Toque no microfone e diga o texto bíblico."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            modelStatus = ModelStatus.ERROR,
                            statusMessage = error.localizedMessage ?: "Erro ao carregar modelo."
                        )
                    }
                }
            )
        }
    }

    fun toggleListening() {
        if (_uiState.value.modelStatus != ModelStatus.READY) return
        if (_uiState.value.isListening) {
            stopListening()
        } else {
            val started = recognizer.startListening()
            if (started) {
                _uiState.update {
                    it.copy(
                        isListening = true,
                        liveTranscript = "",
                        statusMessage = "Ouvindo... Diga por exemplo: \"João 3:16\""
                    )
                }
            }
        }
    }

    fun stopListening() {
        recognizer.stopListening()
        _uiState.update {
            it.copy(
                isListening = false,
                statusMessage = "Toque no microfone para falar outro texto."
            )
        }
    }

    fun setAutoOpen(enabled: Boolean) {
        _uiState.update { it.copy(autoOpenInJwLibrary = enabled) }
    }

    fun submitManualQuery(text: String) {
        handleRecognizedText(text, forceOpen = true)
    }

    fun openReference(reference: BibleReference) {
        val outcome = JwLibraryLauncher.openScripture(getApplication(), reference)
        val msg = when (outcome) {
            JwLibraryLauncher.LaunchOutcome.OPENED_JW_LIBRARY ->
                "Abrindo ${reference.displayTitle} na Tradução do Novo Mundo (Edição de Estudo)..."
            JwLibraryLauncher.LaunchOutcome.OPENED_BROWSER_FALLBACK ->
                "JW Library não encontrado — abrindo ${reference.displayTitle} no navegador."
            JwLibraryLauncher.LaunchOutcome.FAILED ->
                "Não foi possível abrir o link do texto bíblico."
        }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun handleRecognizedText(text: String, forceOpen: Boolean = false) {
        val parsed = BibleReferenceParser.parse(text)
        if (parsed != null) {
            val shouldOpen = forceOpen || _uiState.value.autoOpenInJwLibrary
            if (_uiState.value.isListening && shouldOpen) {
                recognizer.stopListening()
            }
            _uiState.update { state ->
                val updatedHistory = (listOf(parsed) + state.history.filterNot {
                    it.book.number == parsed.book.number &&
                        it.chapter == parsed.chapter &&
                        it.verseStart == parsed.verseStart &&
                        it.verseEnd == parsed.verseEnd
                }).take(10)
                state.copy(
                    isListening = if (shouldOpen) false else state.isListening,
                    liveTranscript = text,
                    lastDetectedReference = parsed,
                    history = updatedHistory,
                    statusMessage = "Encontrado: ${parsed.displayTitle}"
                )
            }
            if (shouldOpen) {
                openReference(parsed)
            }
        } else {
            _uiState.update {
                it.copy(
                    liveTranscript = text,
                    statusMessage = "Não reconheci um texto bíblico em \"$text\". Tente novamente."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.release()
    }
}
