package com.jwvoice.bible.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jwvoice.bible.ui.components.AutoOpenToggle
import com.jwvoice.bible.ui.components.DetectedScriptureCard
import com.jwvoice.bible.ui.components.HistoryHeader
import com.jwvoice.bible.ui.components.HistoryItem
import com.jwvoice.bible.ui.components.ManualReferenceDialog
import com.jwvoice.bible.ui.components.ModelSetupCard
import com.jwvoice.bible.ui.components.VoiceOrbSection

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VoiceBibleApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showManualDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleListening()
        }
    }

    // Don't keep the microphone open in the background
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.cancelListening() }

    val onMicClick = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.toggleListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Texto por Voz",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "JW Library • Bíblia de Estudo (PT)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(onClick = { showManualDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = "Digitar texto bíblico"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Model setup / download banner if not ready
            if (state.modelStatus != ModelStatus.READY) {
                item(key = "model_setup") {
                    ModelSetupCard(
                        status = state.modelStatus,
                        progress = state.downloadProgress,
                        message = state.statusMessage,
                        onDownloadClick = { viewModel.downloadAndLoadModel() }
                    )
                }
            }

            // Expressive Voice Orb Hero
            item(key = "voice_orb") {
                VoiceOrbSection(
                    isListening = state.isListening,
                    isReady = state.modelStatus == ModelStatus.READY,
                    liveTranscript = state.liveTranscript,
                    statusMessage = state.statusMessage,
                    onMicClick = onMicClick
                )
            }

            // Auto-open toggle pill
            item(key = "auto_open_toggle") {
                AutoOpenToggle(
                    checked = state.autoOpenInJwLibrary,
                    onCheckedChange = { viewModel.setAutoOpen(it) }
                )
            }

            // Detected Scripture Card with spring animation
            item(key = "detected_card") {
                AnimatedVisibility(
                    visible = state.lastDetectedReference != null,
                    enter = scaleIn(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                    ) + fadeIn() + expandVertically(),
                    exit = scaleOut() + fadeOut() + shrinkVertically()
                ) {
                    state.lastDetectedReference?.let { ref ->
                        DetectedScriptureCard(
                            reference = ref,
                            onOpenClick = { viewModel.openReference(ref) }
                        )
                    }
                }
            }

            // History header
            if (state.history.isNotEmpty()) {
                item(key = "history_header") {
                    HistoryHeader()
                }

                items(
                    items = state.history,
                    key = { "${it.book.number}-${it.chapter}-${it.verseStart}-${it.verseEnd ?: 0}" }
                ) { ref ->
                    HistoryItem(reference = ref, onClick = { viewModel.openReference(ref) })
                }
            }
        }
    }

    if (showManualDialog) {
        ManualReferenceDialog(
            onDismiss = { showManualDialog = false },
            onSubmit = { query ->
                showManualDialog = false
                viewModel.submitManualQuery(query)
            }
        )
    }
}
