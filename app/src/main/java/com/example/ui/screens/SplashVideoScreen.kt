package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.AquaPrimary
import kotlinx.coroutines.delay

private const val SPLASH_FALLBACK_TIMEOUT_MS = 4000L
private const val FIRST_FRAME_REVEAL_FALLBACK_MS = 250L

/**
 * Full-screen edge-to-edge muted video splash screen bundled offline at res/raw/splash_video.mp4.
 * Plays once on cold launch with an aqua-blue (#0284C7) backdrop to avoid any black/white flash,
 * skips immediately on tap anywhere, and enforces a 4-second safe fallback timeout.
 */
@Composable
fun SplashVideoScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestOnFinished by rememberUpdatedState(onSplashFinished)

    var hasFinished by remember { mutableStateOf(false) }
    var isVideoPrepared by remember { mutableStateOf(false) }
    var isFirstFrameRendered by remember { mutableStateOf(false) }
    var videoViewRef by remember { mutableStateOf<CenterCropVideoView?>(null) }

    val triggerFinish = remember {
        {
            if (!hasFinished) {
                hasFinished = true
                latestOnFinished()
            }
        }
    }

    // Safe fallback timeout in case playback stalls or fails to invoke completion
    LaunchedEffect(Unit) {
        delay(SPLASH_FALLBACK_TIMEOUT_MS)
        triggerFinish()
    }

    // Fallback in case a device/emulator does not emit MEDIA_INFO_VIDEO_RENDERING_START
    LaunchedEffect(isVideoPrepared) {
        if (isVideoPrepared && !isFirstFrameRendered) {
            delay(FIRST_FRAME_REVEAL_FALLBACK_MS)
            isFirstFrameRendered = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                videoViewRef?.stopPlayback()
            }
            videoViewRef = null
        }
    }

    val curtainAlpha by animateFloatAsState(
        targetValue = if (isFirstFrameRendered) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "SplashCurtainAlpha"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AquaPrimary)
            .clipToBounds()
            .testTag("splash_video_overlay")
            .semantics { contentDescription = "Aman Cooling splash animation. Tap to skip." }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = triggerFinish
            )
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val container = FrameLayout(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#0284C7"))
                }
                val videoView = CenterCropVideoView(ctx).apply {
                    setMediaController(null)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
                    }
                    setZOrderOnTop(false)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        mp.setVolume(0f, 0f)
                        runCatching {
                            mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                        }
                        setVideoDimensions(mp.videoWidth, mp.videoHeight)
                        mp.setOnInfoListener { _, what, _ ->
                            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                                post { isFirstFrameRendered = true }
                                true
                            } else {
                                false
                            }
                        }
                        isVideoPrepared = true
                        start()
                    }
                    setOnCompletionListener {
                        triggerFinish()
                    }
                    setOnErrorListener { _, _, _ ->
                        triggerFinish()
                        true
                    }
                    setVideoURI(
                        Uri.parse("android.resource://${context.packageName}/${R.raw.splash_video}")
                    )
                }
                val params = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER
                )
                container.addView(videoView, params)
                videoViewRef = videoView
                container
            }
        )

        // Aqua veil covers the SurfaceView until the first video frame renders to eliminate black flash
        if (curtainAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(curtainAlpha)
                    .background(AquaPrimary)
            )
        }
    }
}

/**
 * VideoView subclass that measures itself to center-crop (aspect-fill) inside its parent container
 * across arbitrary phone aspect ratios without stretching or letterboxing.
 */
private class CenterCropVideoView(context: Context) : VideoView(context) {
    private var videoW: Int = 0
    private var videoH: Int = 0

    fun setVideoDimensions(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            videoW = width
            videoH = height
            requestLayout()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parentWidth = MeasureSpec.getSize(widthMeasureSpec)
        val parentHeight = MeasureSpec.getSize(heightMeasureSpec)
        if (videoW <= 0 || videoH <= 0 || parentWidth <= 0 || parentHeight <= 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val widthRatio = parentWidth.toFloat() / videoW.toFloat()
        val heightRatio = parentHeight.toFloat() / videoH.toFloat()
        val scale = maxOf(widthRatio, heightRatio)
        val measuredWidth = (videoW * scale).toInt().coerceAtLeast(parentWidth)
        val measuredHeight = (videoH * scale).toInt().coerceAtLeast(parentHeight)
        setMeasuredDimension(measuredWidth, measuredHeight)
    }
}
