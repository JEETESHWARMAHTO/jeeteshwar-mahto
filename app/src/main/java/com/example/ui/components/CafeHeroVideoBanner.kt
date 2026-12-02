package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.rememberReducedMotion

@Composable
fun CafeHeroVideoBanner(
    cafeName: String,
    menuItemCount: Int,
    bannerHeight: Dp,
    isVisibleInViewport: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extendedColors = CafeTheme.extended
    val reducedMotion = rememberReducedMotion()

    // Respect reduced-motion preference: start paused on crisp WebP poster unless user taps Play
    var isPlaying by remember(reducedMotion) { mutableStateOf(!reducedMotion) }
    var isMuted by remember { mutableStateOf(true) }
    var isVideoReady by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    val shouldPlayNow = isPlaying && isVisibleInViewport
    val latestShouldPlay by rememberUpdatedState(shouldPlayNow)
    val latestIsMuted by rememberUpdatedState(isMuted)

    // Synchronize mute state with MediaPlayer
    LaunchedEffect(isMuted, mediaPlayerRef) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    // Auto-pause when scrolled off-screen or paused by user to keep 60fps grid scrolling effortless
    LaunchedEffect(shouldPlayNow, mediaPlayerRef, isVideoReady) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isVideoReady) return@LaunchedEffect
        runCatching {
            if (shouldPlayNow && !mp.isPlaying) {
                mp.start()
            } else if (!shouldPlayNow && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    // Lifecycle pause/resume handling
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = mediaPlayerRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching {
                    if (mp.isPlaying) mp.pause()
                }
                Lifecycle.Event.ON_RESUME -> runCatching {
                    if (latestShouldPlay && isVideoReady && !mp.isPlaying) mp.start()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mediaPlayerRef?.stop()
                mediaPlayerRef?.release()
            }
            mediaPlayerRef = null
        }
    }

    val bannerShape = remember { RoundedCornerShape(22.dp) }
    val scrimBrush = remember(extendedColors) {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.25f),
            0.45f to extendedColors.heroScrimMid.copy(alpha = 0.35f),
            1.0f to extendedColors.heroScrimBottom
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(bannerShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = bannerShape
            )
            .testTag("cafe_hero_video_banner")
    ) {
        // 1. Instant WebP poster frame (zero black flash, zero layout shift)
        Image(
            painter = painterResource(id = R.drawable.img_cafe_hero_poster),
            contentDescription = stringResource(R.string.cd_hero_poster),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Native TextureView video surface (loaded via fast raw AssetFileDescriptor, opaque for zero GPU alpha overdraw)
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (isVideoReady) 1f else 0f },
            factory = { ctx ->
                TextureView(ctx).apply {
                    val textureView = this
                    isOpaque = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var activeSurface: Surface? = null

                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            runCatching {
                                val surface = Surface(surfaceTexture)
                                activeSurface = surface
                                val player = MediaPlayer().apply {
                                    ctx.resources.openRawResourceFd(R.raw.jeeteshwar_cafe_hero).use { afd ->
                                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                    }
                                    setSurface(surface)
                                    isLooping = true
                                    setVolume(if (latestIsMuted) 0f else 1f, if (latestIsMuted) 0f else 1f)
                                    setOnVideoSizeChangedListener { _, videoW, videoH ->
                                        applyCenterCropTransform(textureView, width, height, videoW, videoH)
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isVideoReady = false
                                        true
                                    }
                                    setOnPreparedListener { preparedPlayer ->
                                        applyCenterCropTransform(
                                            textureView,
                                            width,
                                            height,
                                            preparedPlayer.videoWidth,
                                            preparedPlayer.videoHeight
                                        )
                                        isVideoReady = true
                                        if (latestShouldPlay) {
                                            preparedPlayer.start()
                                        }
                                    }
                                    prepareAsync()
                                }
                                mediaPlayerRef = player
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            val mp = mediaPlayerRef ?: return
                            runCatching {
                                applyCenterCropTransform(textureView, width, height, mp.videoWidth, mp.videoHeight)
                            }
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            isVideoReady = false
                            runCatching {
                                mediaPlayerRef?.setSurface(null)
                                mediaPlayerRef?.release()
                            }
                            mediaPlayerRef = null
                            activeSurface?.release()
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                }
            }
        )

        // 3. Warm golden-hour dark-timber bottom gradient scrim for legible overlay typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )

        // 4. Top row: Live status badge + Play/Mute controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = extendedColors.heroBadgeBg,
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(extendedColors.heroGoldAccent)
                    )
                    Text(
                        text = stringResource(R.string.hero_badge_open),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = extendedColors.heroBadgeBg,
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("hero_video_play_toggle")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_toggle_video_play),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    color = extendedColors.heroBadgeBg,
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("hero_video_mute_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(R.string.cd_toggle_video_mute),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 5. Bottom editorial cafe title, brand logo medallion & tagline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_jeeteshwar_logo),
                    contentDescription = stringResource(R.string.cd_cafe_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = 1.5.dp,
                            color = extendedColors.heroGoldAccent.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("hero_brand_logo")
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cafeName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.cafe_tagline),
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.heroGoldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.cafe_sub_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalCafe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$menuItemCount Items",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int
) {
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()

    var scaleX = 1f
    var scaleY = 1f
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
    } else {
        scaleY = viewRatio / videoRatio
    }

    val pivotX = viewWidth / 2f
    val pivotY = viewHeight / 2f
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, pivotX, pivotY)
    }
    textureView.post { textureView.setTransform(matrix) }
}
