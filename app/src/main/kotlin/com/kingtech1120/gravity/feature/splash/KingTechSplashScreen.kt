package com.kingtech1120.gravity.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KingTechSplashScreen(
    onFinished: (onboardingCompleted: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    val reducedMotion = GravityTheme.reducedMotion

    val progress = remember { Animatable(0f) }

    LaunchedEffect(uiState.isLoaded, reducedMotion) {
        if (!uiState.isLoaded) return@LaunchedEffect
        if (uiState.startupSoundEnabled) {
            StartupSynthChime.playAsync()
        }
        if (reducedMotion) {
            progress.snapTo(1f)
            delay(350)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            )
            delay(180)
        }
        onFinished(uiState.onboardingCompleted)
    }

    val p = progress.value
    val kingTechAlpha = ((p - 0.25f) / 0.30f).coerceIn(0f, 1f)
    val gravityAlpha = ((p - 0.58f) / 0.32f).coerceIn(0f, 1f)
    val particleConvergence = (p / 0.45f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.absoluteBlack),
        contentAlignment = Alignment.Center,
    ) {
        if (!reducedMotion && p < 0.75f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val count = 18
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (Math.PI * 2.0)
                    val maxDist = size.minDimension * 0.42f
                    val currentDist = maxDist * (1f - particleConvergence)
                    val pos = Offset(
                        x = center.x + (cos(angle) * currentDist).toFloat(),
                        y = center.y + (sin(angle) * currentDist).toFloat(),
                    )
                    val alpha = (1f - particleConvergence * 0.7f).coerceIn(0f, 0.9f)
                    val particleColor = if (i % 5 == 0) colors.electricBlue else Color.White
                    drawCircle(
                        color = particleColor.copy(alpha = alpha),
                        radius = (3.5f - particleConvergence * 1.5f).coerceAtLeast(1.5f),
                        center = pos,
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.graphicsLayer { alpha = gravityAlpha },
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.65f)),
                )
                GravityKsBrandMark(size = 56.dp, isAccentActive = true)
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.65f)),
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "KING TECH 1120",
                style = GravityTypography.labelMedium.copy(
                    letterSpacing = 3.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White,
                modifier = Modifier.graphicsLayer { alpha = kingTechAlpha },
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width((108f * kingTechAlpha).dp)
                    .height(1.dp)
                    .background(colors.electricBlue),
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "GRAVITY",
                style = GravityTypography.displayLarge.copy(
                    letterSpacing = 5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                modifier = Modifier.graphicsLayer { alpha = gravityAlpha },
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Build anything. Anywhere.",
                style = GravityTypography.bodyMedium,
                color = Color(0xFFA1A1AA),
                modifier = Modifier.graphicsLayer { alpha = gravityAlpha },
            )
        }
    }
}
