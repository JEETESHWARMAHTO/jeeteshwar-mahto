package com.example.ui.website

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Refined, natural luxury-hospitality easing curve (subtle deceleration, zero overshoot)
 * used for deliberate user-initiated transitions (e.g. lightbox, confirmation states, hero entrance).
 */
val LuxuryEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

/**
 * Lightweight, zero-overhead section container.
 * Renders content immediately without scroll-blocking Animatables or giant offscreen
 * graphicsLayers so rapid mobile touch scrolling stays instant, fluid, and 60/120fps.
 */
@Composable
fun ScrollRevealSection(
    revealKey: String,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    slideDistance: Dp = 0.dp,
    durationMillis: Int = 0,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}
