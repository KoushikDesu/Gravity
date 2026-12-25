package com.kingtech1120.gravity.feature.splash

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.R
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import kotlinx.coroutines.delay

@Composable
fun KingTechSplashScreen(
    onFinished: (onboardingCompleted: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    val reducedMotion = GravityTheme.reducedMotion
    val context = LocalContext.current

    var videoCompleted by remember { mutableStateOf(false) }
    var videoFailed by remember { mutableStateOf(false) }
    var showSkip by remember { mutableStateOf(false) }
    var navigated by remember { mutableStateOf(false) }

    fun proceed() {
        if (!navigated && uiState.isLoaded) {
            navigated = true
            onFinished(uiState.onboardingCompleted)
        }
    }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            delay(1500)
            showSkip = true
        }
    }

    // Parallel initialization: wait until both preferences/bootstrap are loaded AND intro finishes (or reducedMotion/error)
    LaunchedEffect(uiState.isLoaded, videoCompleted, videoFailed, reducedMotion) {
        if (!uiState.isLoaded) return@LaunchedEffect
        if (reducedMotion) {
            delay(500)
            proceed()
        } else if (videoCompleted || videoFailed) {
            proceed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.absoluteBlack),
        contentAlignment = Alignment.Center,
    ) {
        if (!reducedMotion && !videoFailed) {
            val mediaPlayerHolder = remember { mutableListOf<MediaPlayer>() }

            DisposableEffect(Unit) {
                onDispose {
                    mediaPlayerHolder.forEach { mp ->
                        runCatching {
                            if (mp.isPlaying) mp.stop()
                            mp.release()
                        }
                    }
                    mediaPlayerHolder.clear()
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/${R.raw.gravity_intro}"))
                                        setSurface(Surface(st))
                                        isLooping = false
                                        val vol = if (uiState.startupSoundEnabled) 1f else 0f
                                        setVolume(vol, vol)
                                        setOnVideoSizeChangedListener { _, vw, vh ->
                                            if (vw > 0 && vh > 0 && width > 0 && height > 0) {
                                                val matrix = Matrix()
                                                val sx = width.toFloat() / vw.toFloat()
                                                val sy = height.toFloat() / vh.toFloat()
                                                val scale = maxOf(sx, sy)
                                                val scaledW = vw * scale
                                                val scaledH = vh * scale
                                                matrix.setScale(scaledW / width, scaledH / height, width / 2f, height / 2f)
                                                setTransform(matrix)
                                            }
                                        }
                                        setOnPreparedListener { it.start() }
                                        setOnCompletionListener { videoCompleted = true }
                                        setOnErrorListener { _, _, _ ->
                                            videoFailed = true
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayerHolder.add(mp)
                                }.onFailure {
                                    videoFailed = true
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                },
            )

            if (showSkip && uiState.isLoaded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 24.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { proceed() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "Skip",
                        style = GravityTypography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        } else {
            // Reduced motion or fallback static KING TECH 1120 + Gravity reveal
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_gravity_logo),
                    contentDescription = "Gravity Logo",
                    modifier = Modifier.size(112.dp),
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "KING TECH 1120",
                    style = GravityTypography.labelMedium.copy(
                        letterSpacing = 3.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "GRAVITY",
                    style = GravityTypography.displayLarge.copy(
                        letterSpacing = 5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
            }
        }
    }
}
