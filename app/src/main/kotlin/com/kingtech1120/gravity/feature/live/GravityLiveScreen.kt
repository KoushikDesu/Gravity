package com.kingtech1120.gravity.feature.live

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.VoiceSessionState
import com.kingtech1120.gravity.core.model.VoiceSessionStatus

@Composable
fun GravityLiveScreen(
    voiceState: VoiceSessionState,
    isAgentProcessing: Boolean,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleMute: () -> Unit,
    onInterruptAndStop: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = GravityTheme.colors
    val context = LocalContext.current
    val reducedMotion = GravityTheme.reducedMotion

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartListening()
    }

    val effectiveStatus = if (isAgentProcessing) VoiceSessionStatus.PROCESSING else voiceState.status
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulse",
    )
    val scale = if (!reducedMotion && (effectiveStatus == VoiceSessionStatus.LISTENING || effectiveStatus == VoiceSessionStatus.SPEAKING)) {
        pulse
    } else {
        1.0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.absoluteBlack)
            .safeDrawingPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GravityKsBrandMark(size = 34.dp, isAccentActive = true)
                Column {
                    Text("Gravity Live", style = GravityTypography.labelLarge, color = Color.White)
                    Text(
                        text = effectiveStatus.displayName,
                        style = GravityTypography.monoSmall,
                        color = colors.electricBlue,
                    )
                }
            }
            GravityBadge(
                text = if (voiceState.recognitionIsOnDevice) "On-Device" else "System Speech",
            )
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerRadius = (size.minDimension * 0.45f) * scale
                val innerRadius = (size.minDimension * 0.32f) * scale
                val ringColor = when (effectiveStatus) {
                    VoiceSessionStatus.ERROR -> colors.error
                    VoiceSessionStatus.SPEAKING -> colors.success
                    else -> colors.electricBlue
                }
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = outerRadius,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.65f),
                    radius = innerRadius,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Text(
                text = effectiveStatus.displayName,
                style = GravityTypography.monoMedium,
                color = Color.White,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                VoiceSessionStatus.LISTENING,
                VoiceSessionStatus.TRANSCRIBING,
                VoiceSessionStatus.PROCESSING,
                VoiceSessionStatus.SPEAKING,
            ).forEach { st ->
                GravityBadge(
                    text = st.displayName,
                    color = if (effectiveStatus == st) colors.electricBlue else colors.textMuted,
                )
            }
        }

        GravityCard(containerColor = colors.surfaceElevated) {
            val displayText = when {
                !voiceState.errorMessage.isNullOrBlank() && effectiveStatus == VoiceSessionStatus.ERROR -> voiceState.errorMessage!!
                voiceState.partialTranscript.isNotBlank() -> voiceState.partialTranscript
                voiceState.lastSpokenSummary.isNotBlank() -> voiceState.lastSpokenSummary
                else -> "Tap the microphone to start a voice turn. Raw audio is never persisted."
            }
            Text(
                text = displayText,
                style = GravityTypography.bodyMedium,
                color = if (effectiveStatus == VoiceSessionStatus.ERROR) colors.error else colors.onSurface,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            GravityIconButton(
                icon = if (voiceState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = if (voiceState.isMuted) "Unmute" else "Mute",
                onClick = onToggleMute,
            )

            if (effectiveStatus == VoiceSessionStatus.LISTENING || effectiveStatus == VoiceSessionStatus.TRANSCRIBING) {
                GravityButton(
                    text = "Stop listening",
                    icon = Icons.Default.Stop,
                    onClick = onStopListening,
                )
            } else {
                GravityButton(
                    text = "Speak",
                    icon = Icons.Default.Mic,
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) onStartListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                )
            }

            GravityIconButton(
                icon = Icons.Default.CallEnd,
                contentDescription = "End Gravity Live",
                tint = Color.White,
                containerColor = colors.error,
                borderColor = colors.error,
                onClick = {
                    onInterruptAndStop()
                    onBack()
                },
            )
        }
    }
}
