package com.example.ui.website

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WebsiteTopNavBar(
    isWideScreen: Boolean,
    listState: LazyListState,
    scrollLayoutMap: WebsiteScrollLayoutMap,
    onNavigateSection: (WebsiteSection) -> Unit,
    onOpenMobileDrawer: () -> Unit,
    onOpenStaffPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val isScrolled by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 28
        }
    }
    val activeSection by remember(listState, scrollLayoutMap) {
        derivedStateOf {
            scrollLayoutMap.sectionForIndex(listState.firstVisibleItemIndex)
        }
    }

    val navBgColor by animateColorAsState(
        targetValue = CharcoalCanvas.copy(alpha = if (isScrolled) 0.98f else 0.88f),
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "nav_bg_color"
    )
    val navElevation by animateDpAsState(
        targetValue = if (isScrolled) 6.dp else 0.dp,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "nav_elevation"
    )

    Surface(
        color = navBgColor,
        shadowElevation = navElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_top_nav_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1240.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Logo + Name (weight prevents 320dp narrow overflow)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(onClick = { onNavigateSection(WebsiteSection.HOME) })
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                        .testTag("nav_brand_home")
                ) {
                    JeeteshwarMascotLogo(size = 40.dp)
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = stringResource(R.string.web_brand_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            ),
                            color = CreamWhiteInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Restaurant & Coffee House",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmStoneSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isWideScreen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val navItems = remember {
                            listOf(
                                WebsiteSection.HOME,
                                WebsiteSection.ABOUT,
                                WebsiteSection.MENU,
                                WebsiteSection.GALLERY,
                                WebsiteSection.CONTACT
                            )
                        }
                        navItems.forEach { section ->
                            val isActive = section == activeSection
                            TextButton(
                                onClick = { onNavigateSection(section) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nav_link_${section.name.lowercase()}")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = section.navLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isActive) GoldenOrangeAccent else CreamWhiteInk
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (isActive) 20.dp else 0.dp)
                                            .height(2.dp)
                                            .background(GoldenOrangeAccent, CircleShape)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        OutlinedButton(
                            onClick = onOpenStaffPos,
                            border = BorderStroke(1.dp, WarmWoodBorder),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("nav_staff_pos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PointOfSale,
                                contentDescription = null,
                                tint = WarmStoneSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.web_nav_staff_pos),
                                style = MaterialTheme.typography.labelMedium,
                                color = CreamWhiteInk
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Button(
                            onClick = { onNavigateSection(WebsiteSection.RESERVE) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldenOrangeAccent,
                                contentColor = CharcoalCanvas
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("nav_reserve_cta")
                        ) {
                            Text(
                                text = stringResource(R.string.web_btn_reserve_table),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onNavigateSection(WebsiteSection.RESERVE) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldenOrangeAccent,
                                contentColor = CharcoalCanvas
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("nav_mobile_reserve_cta")
                        ) {
                            Text(
                                text = "Reserve",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        IconButton(
                            onClick = onOpenMobileDrawer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("nav_mobile_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.cd_open_nav_menu),
                                tint = CreamWhiteInk
                            )
                        }
                    }
                }
            }

            // Draw-phase-only scroll progress hairline: ZERO recomposition & ZERO relayout on scroll!
            val dividerBaseColor = WarmWoodBorder.copy(alpha = 0.7f)
            val progressAccentColor = GoldenOrangeAccent.copy(alpha = 0.85f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .drawBehind {
                        drawRect(
                            color = dividerBaseColor,
                            topLeft = Offset.Zero,
                            size = Size(size.width, 1.dp.toPx())
                        )
                        val totalItems = scrollLayoutMap.totalItemCount.coerceAtLeast(2)
                        val firstIdx = listState.firstVisibleItemIndex
                        val firstItemSize = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull()?.size?.coerceAtLeast(1) ?: 1
                        val fractionInItem = (listState.firstVisibleItemScrollOffset.toFloat() / firstItemSize)
                            .coerceIn(0f, 1f)
                        val progress = ((firstIdx + fractionInItem) / (totalItems - 1))
                            .coerceIn(0f, 1f)
                        if (progress > 0.005f) {
                            drawRect(
                                color = progressAccentColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width * progress, size.height)
                            )
                        }
                    }
            )
        }
    }
}

/**
 * Pure-Compose editorial Hero Section (ZERO embedded AndroidView/TextureView inside the LazyColumn).
 * Guarantees 100% unobstructed vertical touch-drag, fling, and mouse-wheel scrolling from the very
 * first pixel of the page while keeping the cinematic cafe tour video accessible on demand.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsiteHeroSection(
    isWide: Boolean,
    isSplashVisible: Boolean = false,
    onExploreMenu: () -> Unit,
    onReserveTable: () -> Unit,
    onScrollToAbout: () -> Unit,
    onWatchCafeTour: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val heroReveal = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(isSplashVisible, reducedMotion) {
        if (reducedMotion) {
            heroReveal.snapTo(1f)
        } else if (!isSplashVisible && heroReveal.value < 1f) {
            heroReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = LuxuryEaseOut)
            )
        }
    }

    val slidePx = with(LocalDensity.current) { 12.dp.toPx() }
    val heroHeight = if (isWide) 560.dp else 480.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .testTag("website_hero_section")
    ) {
        // 1. Async-decoded realistic exterior-to-interior WebP poster frame (zero pointer interception)
        RestaurantPhotoView(
            source = DishPhotoSource.Drawable(R.drawable.img_cafe_hero_poster),
            contentDescription = stringResource(R.string.cd_hero_poster),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // 2. Subtle dark architectural overlay for crisp editorial legibility
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to CharcoalCanvas.copy(alpha = 0.34f),
                        0.45f to CharcoalCanvas.copy(alpha = 0.56f),
                        1.0f to CharcoalCanvas.copy(alpha = 0.96f)
                    )
                )
        )

        // 3. On-demand Cafe Tour video trigger (opens isolated modal player, keeping page scroll 100% native)
        if (!reducedMotion) {
            Surface(
                onClick = onWatchCafeTour,
                color = CharcoalCanvas.copy(alpha = 0.68f),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(1.dp, CreamWhiteInk.copy(alpha = 0.28f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("hero_watch_video_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Cafe Tour",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamWhiteInk
                    )
                }
            }
        }

        // 4. Editorial Hero Copy & CTAs with smooth fade-up reveal
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
                .padding(
                    horizontal = if (isWide) 48.dp else 22.dp,
                    vertical = if (isWide) 36.dp else 24.dp
                )
                .graphicsLayer {
                    val p = heroReveal.value
                    alpha = p
                    translationY = (1f - p) * slidePx
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JeeteshwarMascotLogo(size = 52.dp)
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(1.5.dp)
                        .background(GoldenOrangeAccent)
                )
                Text(
                    text = "DINING & COFFEE HOUSE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = GoldenOrangeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.web_brand_title),
                style = if (isWide) {
                    MaterialTheme.typography.displayMedium
                } else {
                    MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 36.sp)
                },
                color = CreamWhiteInk,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.web_hero_quote),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Normal
                ),
                color = GoldenOrangeAccent
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.web_hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = CreamWhiteInk.copy(alpha = 0.90f),
                modifier = Modifier.widthIn(max = 560.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExploreMenu,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldenOrangeAccent,
                        contentColor = CharcoalCanvas
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hero_explore_menu_button")
                ) {
                    Text(
                        text = stringResource(R.string.web_btn_explore_menu),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onReserveTable,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CharcoalCanvas.copy(alpha = 0.55f),
                        contentColor = CreamWhiteInk
                    ),
                    border = BorderStroke(1.2.dp, CreamWhiteInk.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hero_reserve_table_button")
                ) {
                    Text(
                        text = stringResource(R.string.web_btn_reserve_table),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle scroll cue confirming vertical exploration below the fold
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onScrollToAbout)
                    .minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("hero_scroll_cue_button")
            ) {
                Text(
                    text = "Scroll to explore",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmStoneSubtext
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Scroll down to explore",
                    tint = GoldenOrangeAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Isolated full-screen modal video player for the JEETESHWAR CAFE architectural entrance tour.
 * Keeps AndroidView/TextureView completely outside the LazyColumn so main-page touch scrolling
 * is never intercepted or slowed by native surface views.
 */
@Composable
fun HeroCafeTourVideoDialog(
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(true) }
    var isVideoReady by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestIsMuted by rememberUpdatedState(isMuted)

    LaunchedEffect(isMuted, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        val vol = if (isMuted) 0f else 1f
        withContext(Dispatchers.Default) {
            runCatching { mp.setVolume(vol, vol) }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayerRef, isVideoReady) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isVideoReady) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            runCatching {
                if (isPlaying && !mp.isPlaying) {
                    mp.start()
                } else if (!isPlaying && mp.isPlaying) {
                    mp.pause()
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = mediaPlayerRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { if (mp.isPlaying) mp.pause() }
                Lifecycle.Event.ON_RESUME -> runCatching {
                    if (latestIsPlaying && isVideoReady && !mp.isPlaying) mp.start()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val mp = mediaPlayerRef
            mediaPlayerRef = null
            runCatching {
                mp?.stop()
                mp?.release()
            }
        }
    }

    val videoFadeAlpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "modal_video_fade"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalCanvas.copy(alpha = 0.96f))
                .padding(16.dp)
                .testTag("hero_video_tour_dialog")
        ) {
            // Top bar: Title & Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "JEETESHWAR CAFE • Cafe Tour",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldenOrangeAccent
                )
                Surface(
                    color = WarmWoodSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_video_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                            tint = CreamWhiteInk
                        )
                    }
                }
            }

            // Center 16:9 video frame with WebP poster fallback
            Surface(
                color = WarmWoodSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WarmWoodBorder),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
                    .aspectRatio(16f / 9f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RestaurantPhotoView(
                        source = DishPhotoSource.Drawable(R.drawable.img_cafe_hero_poster),
                        contentDescription = stringResource(R.string.cd_hero_poster),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = videoFadeAlpha },
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                val textureView = this
                                isOpaque = true
                                isClickable = false
                                isFocusable = false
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
                                                val vol = if (latestIsMuted) 0f else 1f
                                                setVolume(vol, vol)
                                                setOnVideoSizeChangedListener { _, vw, vh ->
                                                    applyHeroCenterCrop(textureView, width, height, vw, vh)
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    isVideoReady = false
                                                    true
                                                }
                                                setOnPreparedListener { prepared ->
                                                    applyHeroCenterCrop(
                                                        textureView,
                                                        width,
                                                        height,
                                                        prepared.videoWidth,
                                                        prepared.videoHeight
                                                    )
                                                    isVideoReady = true
                                                    if (latestIsPlaying) prepared.start()
                                                }
                                                prepareAsync()
                                            }
                                            mediaPlayerRef = player
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(
                                        surfaceTexture: SurfaceTexture,
                                        width: Int,
                                        height: Int
                                    ) {
                                        val mp = mediaPlayerRef ?: return
                                        runCatching {
                                            applyHeroCenterCrop(textureView, width, height, mp.videoWidth, mp.videoHeight)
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
                }
            }

            // Bottom Play/Pause & Mute controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = WarmWoodSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_toggle_video_play),
                            tint = CreamWhiteInk
                        )
                    }
                }
                Surface(
                    color = WarmWoodSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(R.string.cd_toggle_video_mute),
                            tint = CreamWhiteInk
                        )
                    }
                }
            }
        }
    }
}

private fun applyHeroCenterCrop(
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
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    }
    textureView.post { textureView.setTransform(matrix) }
}
