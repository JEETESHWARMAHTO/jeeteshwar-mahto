package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private val PureBlack = Color(0xFF000000)
private val FlameDeepRed = Color(0xFFD9260B)
private val EmberOrange = Color(0xFFFF6A13)
private val EmberGold = Color(0xFFF6C85F)
private val ChampagneSpark = Color(0xFFFFE9B0)
private val VolumetricSmokeWarm = Color(0xFF3A2315)
private val VolumetricSmokeDark = Color(0xFF211C19)

private const val INTRO_DURATION_SEC = 6.95f
private const val INTRO_HOLD_EXIT_MS = 6950L

// Exact normalized vertical boundaries on the 1080x1920 (9:16) corrected 3D logo artwork
private const val CHEF_BAND_BOTTOM = 0.608f
private const val JEETESHWAR_TOP = 0.604f
private const val JEETESHWAR_BOTTOM = 0.668f
private const val CAFE_TOP = 0.666f
private const val CAFE_BOTTOM = 0.825f

private data class EmberParticle(
    val startXFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val isGold: Boolean
)

private data class SmokePlume(
    val baseXFraction: Float,
    val startYOffset: Float,
    val riseSpeed: Float,
    val radiusFraction: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val isAmberLit: Boolean
)

/**
 * Full-screen vertical 9:16 (1080x1920) ultra-realistic 3D animated logo reveal for JEETESHWAR CAFE:
 * - Scene 1 (0.00s..1.10s): Pure black background, drifting volumetric smoke, rising golden embers & sparks
 * - Scene 2 (0.75s..2.95s): Anatomically perfected 3D chef mascot rises smoothly from bottom to center
 * - Scene 3 (1.35s..3.90s): Realistic red, orange & golden firelight and embers ignite behind the chef
 * - Scene 4 (3.05s..4.95s): Staggered 3D metallic reveal of JEETESHWAR followed by CAFE underneath
 * - Scene 5 (4.95s..6.95s): Complete centered logo holds cleanly (>1.5s) with gentle living firelight,
 *   subtle front-facing cinematic push-in, diagonal champagne-gold sweep across the brand name,
 *   then dissolves smoothly into golden particles as the live app appears
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val latestOnFinished by rememberUpdatedState(onFinished)

    var isTransitioningOut by remember { mutableStateOf(false) }
    var hasCompleted by remember { mutableStateOf(false) }

    fun triggerSmoothExit() {
        if (isTransitioningOut || hasCompleted) return
        isTransitioningOut = true
    }

    // Complete exit cleanly after final golden ember dissolve
    LaunchedEffect(isTransitioningOut) {
        if (!isTransitioningOut || hasCompleted) return@LaunchedEffect
        delay(if (reducedMotion) 180L else 580L)
        if (!hasCompleted) {
            hasCompleted = true
            latestOnFinished()
        }
    }

    // 6.95s full cinematic sequence (4.95s staged reveal + 2.0s crisp centered logo hold), or 1.1s for reduced motion
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(1100L)
            triggerSmoothExit()
        } else {
            delay(INTRO_HOLD_EXIT_MS)
            triggerSmoothExit()
        }
    }

    // Continuous 60fps frame clock driving all 5 cinematic scenes seamlessly
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var startNanos = 0L
        while (true) {
            withFrameNanos { frameTime ->
                if (startNanos == 0L) startNanos = frameTime
                animTimeSec = (frameTime - startNanos) / 1_000_000_000f
            }
        }
    }

    val exitDissolveProgress by animateFloatAsState(
        targetValue = if (isTransitioningOut) 1f else 0f,
        animationSpec = tween(durationMillis = 540, easing = LinearEasing),
        label = "ember_dissolve_intensity"
    )

    val stageFadeAlpha by animateFloatAsState(
        targetValue = if (isTransitioningOut) 0f else 1f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "splash_stage_alpha"
    )

    // --- Choreographed Scene Curves (0..1) ---
    // Scene 2: Chef rises smoothly vertically from below the bottom edge to center (0.75s..2.95s)
    val chefRiseRaw = ((animTimeSec - 0.75f) / 2.20f).coerceIn(0f, 1f)
    val chefRiseEased = 1f - (1f - chefRiseRaw).pow(3)
    val chefAlpha = ((animTimeSec - 0.70f) / 0.55f).coerceIn(0f, 1f)

    // Scene 3: Realistic red/orange/gold firelight intensifies behind the chef (1.25s..3.20s)
    val fireIgnition = smoothStep((animTimeSec - 1.25f) / 1.95f)
    val fireBreath = 0.88f +
        0.07f * sin((animTimeSec * 5.2f).toDouble()).toFloat() +
        0.05f * sin((animTimeSec * 9.7f + 1.1f).toDouble()).toFloat()

    // Scene 4a: "JEETESHWAR" 3D metallic reveal (3.05s..4.00s)
    val jeeteshwarRaw = ((animTimeSec - 3.05f) / 0.95f).coerceIn(0f, 1f)
    val jeeteshwarEased = 1f - (1f - jeeteshwarRaw).pow(3)

    // Scene 4b: "CAFE" 3D metallic reveal directly below (3.92s..4.88s)
    val cafeRaw = ((animTimeSec - 3.92f) / 0.96f).coerceIn(0f, 1f)
    val cafeEased = 1f - (1f - cafeRaw).pow(3)

    // Scene 5: Seamless switch to unclipped full 1080x1920 artwork once all bands settle (4.88s+)
    val unifiedLogoBlend = smoothStep((animTimeSec - 4.78f) / 0.28f)

    // Stable front-facing subtle cinematic push-in across the 7s sequence (zero rotation, zero shake)
    val cinematicPushInScale = if (reducedMotion) {
        1f
    } else {
        val progress = (animTimeSec / INTRO_DURATION_SEC).coerceIn(0f, 1f)
        0.985f + smoothStep(progress) * 0.053f + exitDissolveProgress * 0.014f
    }

    // Deterministic volumetric smoke plumes (zero allocations during draw)
    val smokePlumes = remember {
        List(8) { idx ->
            SmokePlume(
                baseXFraction = 0.12f + idx * 0.11f,
                startYOffset = (idx * 0.17f) % 1f,
                riseSpeed = 0.052f + (idx % 3) * 0.016f,
                radiusFraction = 0.27f + (idx % 3) * 0.09f,
                driftAmplitude = 16f + (idx % 4) * 7f,
                phase = idx * 0.85f,
                isAmberLit = idx % 2 == 0
            )
        }
    }

    // Deterministic glowing golden embers & tiny orange sparks
    val embers = remember {
        List(48) { idx ->
            val seed = (idx * 37 + 13) % 100
            EmberParticle(
                startXFraction = ((idx * 29 + 7) % 94 + 3) / 100f,
                startYOffset = seed / 100f,
                speed = 0.11f + (idx % 7) * 0.028f,
                radiusDp = 1.3f + (idx % 4) * 0.9f,
                driftAmplitude = 9f + (idx % 5) * 5.2f,
                phase = idx * 0.62f,
                isGold = idx % 3 != 0
            )
        }
    }

    val logoPainter = painterResource(id = R.drawable.img_chef_intro_poster)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .testTag("opening_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val useHeightFirst = maxHeight > 0.dp && (maxWidth / maxHeight) > (9f / 16f)

        // 1. Subtle warm horizon ambient under-glow on pure black
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to PureBlack,
                        0.70f to PureBlack,
                        1.0f to EmberOrange.copy(
                            alpha = (0.08f + fireIgnition * 0.12f) * (1f - exitDissolveProgress * 0.8f)
                        )
                    )
                )
        )

        // 2. Scene 1 & ongoing volumetric smoke atmosphere drifting upward behind the 9:16 stage
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val densityPx = density
                val smokeFade = (1f - exitDissolveProgress).coerceIn(0f, 1f)
                val introLift = smoothStep(animTimeSec / 0.75f)

                smokePlumes.forEach { plume ->
                    val p = (plume.startYOffset + animTimeSec * plume.riseSpeed) % 1f
                    val y = h * (1.08f - p * 1.18f)
                    val drift = sin((animTimeSec * 0.85f + plume.phase).toDouble()).toFloat() * plume.driftAmplitude * densityPx
                    val x = w * plume.baseXFraction + drift
                    val radius = w * plume.radiusFraction
                    val env = sin((p * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                    val smokeColor = if (plume.isAmberLit) VolumetricSmokeWarm else VolumetricSmokeDark
                    val alpha = (env * (0.18f + fireIgnition * 0.12f) * introLift * smokeFade).coerceIn(0f, 1f)

                    if (alpha > 0.005f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    smokeColor.copy(alpha = alpha),
                                    Color.Transparent
                                ),
                                center = Offset(x, y),
                                radius = radius
                            ),
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }

        // 3. True 9:16 (1080x1920) Corrected 3D Chef + Realistic Flames + JEETESHWAR CAFE Stage
        val portraitStageModifier = if (useHeightFirst) {
            Modifier
                .fillMaxSize()
                .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
        }

        if (reducedMotion) {
            Image(
                painter = logoPainter,
                contentDescription = stringResource(R.string.cd_cafe_logo),
                contentScale = ContentScale.Fit,
                modifier = portraitStageModifier
                    .graphicsLayer { alpha = stageFadeAlpha }
                    .testTag("splash_brand_logo")
            )
        } else {
            BoxWithConstraints(
                modifier = portraitStageModifier
                    .graphicsLayer {
                        alpha = stageFadeAlpha
                        scaleX = cinematicPushInScale
                        scaleY = cinematicPushInScale
                    }
                    .testTag("splash_brand_logo"),
                contentAlignment = Alignment.Center
            ) {
                val stageHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                // Scene 3: Dynamic layered red/orange/golden firelight aura igniting behind the rising chef
                if (fireIgnition > 0.005f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.49f
                        val flameIntensity = fireIgnition * fireBreath * (1f - exitDissolveProgress)

                        // Deep crimson-orange outer furnace glow
                        val outerRadius = size.width * (0.58f + 0.04f * sin((animTimeSec * 4.1f).toDouble()).toFloat())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    EmberOrange.copy(alpha = (0.34f * flameIntensity).coerceIn(0f, 1f)),
                                    FlameDeepRed.copy(alpha = (0.20f * flameIntensity).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = outerRadius
                            ),
                            radius = outerRadius,
                            center = Offset(cx, cy),
                            blendMode = BlendMode.Screen
                        )

                        // Flickering warm golden flame tongues peaking symmetrically behind left & right shoulders
                        val leftFlameOffset = Offset(
                            size.width * (0.30f + 0.015f * sin((animTimeSec * 6.3f).toDouble()).toFloat()),
                            size.height * (0.47f - 0.015f * sin((animTimeSec * 5.7f + 0.7f).toDouble()).toFloat())
                        )
                        val rightFlameOffset = Offset(
                            size.width * (0.70f - 0.015f * sin((animTimeSec * 5.9f + 1.3f).toDouble()).toFloat()),
                            size.height * (0.48f - 0.015f * sin((animTimeSec * 6.5f + 2.1f).toDouble()).toFloat())
                        )
                        val tongueRadius = size.width * 0.34f

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    EmberGold.copy(alpha = (0.22f * flameIntensity).coerceIn(0f, 1f)),
                                    EmberOrange.copy(alpha = (0.12f * flameIntensity).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                center = leftFlameOffset,
                                radius = tongueRadius
                            ),
                            radius = tongueRadius,
                            center = leftFlameOffset,
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    EmberGold.copy(alpha = (0.22f * flameIntensity).coerceIn(0f, 1f)),
                                    EmberOrange.copy(alpha = (0.12f * flameIntensity).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                center = rightFlameOffset,
                                radius = tongueRadius
                            ),
                            radius = tongueRadius,
                            center = rightFlameOffset,
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                // Staged layers visible during Scenes 2..4 (crossfade seamlessly into the unified unclipped image at t = 4.78s..5.06s)
                val stagedLayerVisibility = 1f - unifiedLogoBlend

                if (stagedLayerVisibility > 0.005f) {
                    // Scene 2: Corrected 3D Chef + Upper Flames rising smoothly from bottom edge into center
                    if (chefAlpha > 0.005f) {
                        val chefOffsetY = (1f - chefRiseEased) * stageHeightPx * 0.56f
                        Image(
                            painter = logoPainter,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    translationY = chefOffsetY
                                    alpha = chefAlpha * stagedLayerVisibility
                                }
                                .drawWithContent {
                                    drawContent()
                                    // Smoothly feather the lower waist boundary into pure transparency so no hard line appears while rising
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.White,
                                            0.555f to Color.White,
                                            CHEF_BAND_BOTTOM to Color.Transparent,
                                            1.0f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        )
                    }

                    // Scene 4a: "JEETESHWAR" 3D metallic typography band emerging cleanly beneath the chef
                    if (jeeteshwarRaw > 0.005f) {
                        val jeetOffsetY = (1f - jeeteshwarEased) * stageHeightPx * 0.032f
                        val jeetScale = 0.94f + 0.06f * jeeteshwarEased
                        Image(
                            painter = logoPainter,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    translationY = jeetOffsetY
                                    scaleX = jeetScale
                                    scaleY = jeetScale
                                    alpha = jeeteshwarEased * stagedLayerVisibility
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            (JEETESHWAR_TOP - 0.008f) to Color.Transparent,
                                            JEETESHWAR_TOP to Color.White,
                                            JEETESHWAR_BOTTOM to Color.White,
                                            (JEETESHWAR_BOTTOM + 0.008f) to Color.Transparent,
                                            1.0f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        )
                    }

                    // Scene 4b: "CAFE" 3D metallic typography + base flames settling underneath JEETESHWAR
                    if (cafeRaw > 0.005f) {
                        val cafeOffsetY = (1f - cafeEased) * stageHeightPx * 0.038f
                        val cafeScale = 1.055f - 0.055f * cafeEased
                        Image(
                            painter = logoPainter,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    translationY = cafeOffsetY
                                    scaleX = cafeScale
                                    scaleY = cafeScale
                                    alpha = cafeEased * stagedLayerVisibility
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            (CAFE_TOP - 0.007f) to Color.Transparent,
                                            CAFE_TOP to Color.White,
                                            CAFE_BOTTOM to Color.White,
                                            1.0f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        )
                    }
                }

                // Scene 5: Single unified unclipped 1080x1920 logo for razor-sharp final hold
                if (unifiedLogoBlend > 0.005f) {
                    Image(
                        painter = logoPainter,
                        contentDescription = stringResource(R.string.cd_cafe_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = unifiedLogoBlend }
                    )
                }

                // Scene 4 Ignition Gleam across JEETESHWAR (3.15s..4.05s) and CAFE (4.00s..4.95s)
                if (animTimeSec in 3.10f..4.98f && !isTransitioningOut) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (animTimeSec in 3.10f..4.10f) {
                            val t = ((animTimeSec - 3.10f) / 0.95f).coerceIn(0f, 1f)
                            val env = sin((t * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                            val cx = size.width * (0.10f + t * 0.80f)
                            val cy = size.height * 0.636f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ChampagneSpark.copy(alpha = 0.28f * env),
                                        EmberGold.copy(alpha = 0.14f * env),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = size.width * 0.24f
                                ),
                                radius = size.width * 0.24f,
                                center = Offset(cx, cy),
                                blendMode = BlendMode.Screen
                            )
                        }
                        if (animTimeSec in 3.98f..4.98f) {
                            val t = ((animTimeSec - 3.98f) / 0.95f).coerceIn(0f, 1f)
                            val env = sin((t * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                            val cx = size.width * (0.12f + t * 0.76f)
                            val cy = size.height * 0.715f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ChampagneSpark.copy(alpha = 0.30f * env),
                                        EmberOrange.copy(alpha = 0.16f * env),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = size.width * 0.28f
                                ),
                                radius = size.width * 0.28f,
                                center = Offset(cx, cy),
                                blendMode = BlendMode.Screen
                            )
                        }
                    }
                }

                // Scene 5: Diagonal champagne-gold specular light sweep across JEETESHWAR CAFE (5.20s..6.40s)
                if (animTimeSec in 5.20f..6.45f && !isTransitioningOut) {
                    val sweepT = ((animTimeSec - 5.20f) / 1.20f).coerceIn(0f, 1f)
                    val sweepEnvelope = sin((sweepT * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bandTop = size.height * 0.595f
                        val bandHeight = size.height * 0.165f
                        val sweepCenterX = size.width * (-0.22f + sweepT * 1.44f)
                        val sweepWidth = size.width * 0.36f

                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    EmberGold.copy(alpha = 0.18f * sweepEnvelope),
                                    ChampagneSpark.copy(alpha = 0.34f * sweepEnvelope),
                                    EmberGold.copy(alpha = 0.16f * sweepEnvelope),
                                    Color.Transparent
                                ),
                                start = Offset(sweepCenterX - sweepWidth / 2f, bandTop),
                                end = Offset(sweepCenterX + sweepWidth / 2f, bandTop + bandHeight)
                            ),
                            topLeft = Offset(0f, bandTop),
                            size = Size(size.width, bandHeight),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }
        }

        // 4. Full-screen GPU Canvas: Glowing golden embers & tiny orange sparks floating upward
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val densityPx = density
                val introEmberBoost = 0.72f + fireIgnition * 0.28f
                val speedBoost = 1f + fireIgnition * 0.22f + exitDissolveProgress * 1.45f

                embers.forEach { p ->
                    val progress = (p.startYOffset + animTimeSec * p.speed * speedBoost) % 1f
                    val y = h * (1.03f - progress * 1.12f)
                    val drift = sin((animTimeSec * 2.0f + p.phase).toDouble()).toFloat() * p.driftAmplitude * densityPx
                    val x = (w * p.startXFraction + drift).coerceIn(0f, w)

                    val envelope = sin((progress * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                    val baseAlpha = if (exitDissolveProgress > 0.05f) {
                        envelope * (0.44f + exitDissolveProgress * 0.46f) * (1f - exitDissolveProgress * 0.45f)
                    } else {
                        envelope * 0.56f * introEmberBoost
                    }
                    val color = when {
                        exitDissolveProgress > 0.2f -> if (p.isGold) ChampagneSpark else EmberGold
                        p.isGold -> EmberGold
                        else -> EmberOrange
                    }
                    val radius = p.radiusDp * densityPx * (1f + exitDissolveProgress * 0.38f)

                    drawCircle(
                        color = color.copy(alpha = (baseAlpha * 0.30f).coerceIn(0f, 1f)),
                        radius = radius * 2.4f,
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = color.copy(alpha = baseAlpha.coerceIn(0f, 1f)),
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // 5. Discreet top-right Skip button (48dp touch target)
        Surface(
            onClick = { triggerSmoothExit() },
            color = Color.White.copy(alpha = 0.09f),
            shape = RoundedCornerShape(99.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .minimumInteractiveComponentSize()
                .testTag("splash_skip_button")
        ) {
            Text(
                text = stringResource(R.string.btn_skip_intro),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ChampagneSpark.copy(alpha = 0.92f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        // 6. Ultra-thin golden shimmer progress bar along the bottom edge
        if (!reducedMotion && !isTransitioningOut) {
            val progressFraction = (animTimeSec / INTRO_DURATION_SEC).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 48.dp, vertical = 22.dp)
                    .fillMaxWidth(0.45f)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmberOrange, EmberGold, ChampagneSpark)
                            )
                        )
                )
            }
        }
    }
}

private fun smoothStep(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
