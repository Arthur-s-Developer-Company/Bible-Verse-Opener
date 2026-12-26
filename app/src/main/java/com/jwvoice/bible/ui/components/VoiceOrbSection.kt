package com.jwvoice.bible.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun VoiceOrbSection(
    isListening: Boolean,
    isReady: Boolean,
    liveTranscript: String,
    statusMessage: String,
    onMicClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 850 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val outerWaveScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_wave"
    )
    val outerWaveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_alpha"
    )

    // M3 Expressive shape morphing: circle when idle -> soft squircle pill when listening
    val cornerRadius by animateDpAsState(
        targetValue = if (isListening) 42.dp else 72.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "orb_corner"
    )
    val orbScale by animateFloatAsState(
        targetValue = if (isListening) 1.08f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "orb_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(outerWaveScale)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = outerWaveAlpha))
                )
            }

            Box(
                modifier = Modifier
                    .size(152.dp)
                    .scale(pulseScale)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(
                            alpha = if (isListening) 0.7f else 0.45f
                        )
                    )
            )

            Surface(
                onClick = onMicClick,
                enabled = isReady,
                shape = RoundedCornerShape(cornerRadius),
                color = Color.Transparent,
                modifier = Modifier
                    .size(128.dp)
                    .scale(orbScale)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = if (isListening) {
                                    listOf(
                                        MaterialTheme.colorScheme.tertiary,
                                        MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                }
                            )
                        )
                ) {
                    AnimatedContent(
                        targetState = isListening,
                        transitionSpec = {
                            (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
                        },
                        label = "mic_icon"
                    ) { listening ->
                        Icon(
                            imageVector = if (listening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = if (listening) "Parar de ouvir" else "Falar texto bíblico",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }
            }
        }

        // Live speech transcript pill
        AnimatedContent(
            targetState = liveTranscript.ifBlank { statusMessage },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "transcript_text"
        ) { displayText ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isListening && liveTranscript.isNotBlank()) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
            ) {
                Text(
                    text = displayText.ifBlank { "Toque no microfone e diga um texto" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (liveTranscript.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        if (isListening) {
            AssistChip(
                onClick = onMicClick,
                label = { Text("Toque para parar") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}
