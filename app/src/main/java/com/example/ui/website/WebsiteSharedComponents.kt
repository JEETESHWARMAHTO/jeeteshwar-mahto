package com.example.ui.website

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion

/**
 * Renders both bundled drawables and asset WebP images asynchronously off the main thread via Coil.
 * Automatically downsamples to the Composable's exact layout size, caches in memory, and uses
 * hardware bitmaps — eliminating synchronous main-thread decoding jank and infinite shimmer
 * animations while scrolling.
 */
@Composable
fun RestaurantPhotoView(
    source: DishPhotoSource,
    contentDescription: String,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    val request = remember(context, source, reducedMotion) {
        val builder = ImageRequest.Builder(context)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(true)
            .crossfade(if (reducedMotion) 0 else 150)

        when (source) {
            is DishPhotoSource.Drawable -> builder
                .data(source.resId)
                .memoryCacheKey("drawable_${source.resId}")
            is DishPhotoSource.Asset -> builder
                .data("file:///android_asset/${source.assetPath}")
                .memoryCacheKey("asset_${source.assetPath}")
        }.build()
    }

    Box(
        modifier = modifier.background(WalnutPanelSurface),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
                .then(imageModifier)
        )
    }
}

/**
 * Official JEETESHWAR CAFE chef mascot brand emblem decoded asynchronously at exact icon pixel
 * size so a full-resolution 1080x1920 drawable is never decoded synchronously on the main thread.
 */
@Composable
fun JeeteshwarMascotLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(48) }
    val shape = RoundedCornerShape(10.dp)

    val request = remember(context, targetPx) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_chef_intro_poster)
            .size(targetPx)
            .memoryCacheKey("mascot_logo_${targetPx}")
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(WarmWoodSurface)
            .border(1.dp, WarmWoodBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = "Jeeteshwar Cafe Official Chef Mascot Logo",
            alignment = Alignment.Center,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Refined editorial hospitality section header with uppercase eyebrow rule, serif display heading,
 * and optional descriptive lead copy.
 */
@Composable
fun EditorialSectionHeader(
    eyebrow: String,
    heading: String,
    subtitle: String? = null,
    centered: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(1.5.dp)
                    .background(GoldenOrangeAccent)
            )
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = GoldenOrangeAccent
            )
            if (centered) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.5.dp)
                        .background(GoldenOrangeAccent)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = heading,
            style = MaterialTheme.typography.headlineLarge,
            color = CreamWhiteInk,
            modifier = Modifier.semantics { heading() }
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmStoneSubtext
            )
        }
    }
}
