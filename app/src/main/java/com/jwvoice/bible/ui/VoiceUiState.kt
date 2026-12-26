package com.jwvoice.bible.ui

import com.jwvoice.bible.reference.BibleReference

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
