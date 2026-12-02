package com.example.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * App-wide user preference override for reduced motion.
 * When true (or when the Android system ANIMATOR_DURATION_SCALE == 0f),
 * scroll reveals, hover/press scaling, and transitions switch to minimal/instant behavior.
 */
val LocalUserReducedMotion = compositionLocalOf { false }

/**
 * Checks both the Android system reduced-motion setting (ANIMATOR_DURATION_SCALE == 0f)
 * and the in-app Reduced Motion accessibility toggle so animations and video playback
 * always respect user comfort and device performance preferences.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val userOverride = LocalUserReducedMotion.current
    val systemReduced = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    return systemReduced || userOverride
}
