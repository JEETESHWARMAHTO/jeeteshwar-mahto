package com.example.ui.website

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Deck
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion

@Composable
fun WebsiteInteriorSection(
    photos: List<RestaurantPhotoItem>,
    isWide: Boolean,
    onOpenLightbox: (RestaurantPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CharcoalCanvas)
            .padding(vertical = 52.dp, horizontal = 20.dp)
            .testTag("website_interior_section"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = stringResource(R.string.web_interior_eyebrow),
                heading = stringResource(R.string.web_interior_heading),
                subtitle = stringResource(R.string.web_interior_subtitle)
            )

            Spacer(modifier = Modifier.height(26.dp))

            if (photos.isNotEmpty()) {
                // Featured architectural full-bleed photograph
                InteriorArchitecturalCard(
                    photo = photos[0],
                    aspectRatio = if (isWide) 21f / 9f else 16f / 10f,
                    onClick = { onOpenLightbox(photos[0]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (photos.size >= 3) {
                Spacer(modifier = Modifier.height(16.dp))
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        InteriorArchitecturalCard(
                            photo = photos[1],
                            aspectRatio = 16f / 10f,
                            onClick = { onOpenLightbox(photos[1]) },
                            modifier = Modifier.weight(1f)
                        )
                        InteriorArchitecturalCard(
                            photo = photos[2],
                            aspectRatio = 16f / 10f,
                            onClick = { onOpenLightbox(photos[2]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        InteriorArchitecturalCard(
                            photo = photos[1],
                            aspectRatio = 16f / 10f,
                            onClick = { onOpenLightbox(photos[1]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        InteriorArchitecturalCard(
                            photo = photos[2],
                            aspectRatio = 16f / 10f,
                            onClick = { onOpenLightbox(photos[2]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteriorArchitecturalCard(
    photo: RestaurantPhotoItem,
    aspectRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        shadowElevation = 4.dp,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("interior_photo_${photo.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
            ) {
                RestaurantPhotoView(
                    source = photo.photo,
                    contentDescription = photo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = CharcoalCanvas.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = photo.categoryTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenOrangeAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = photo.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CreamWhiteInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = photo.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmStoneSubtext
                )
            }
        }
    }
}

private data class ExperiencePillar(
    val title: String,
    val description: String,
    val icon: ImageVector
)

@Composable
fun WebsiteExperiencesSection(
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val pillars = remember {
        listOf(
            ExperiencePillar(
                title = "Warm Dining Atmosphere",
                description = "Generously spaced wooden tables, upholstered armchairs, and soft Edison pendant lighting create an inviting setting for quiet dinners and family meals.",
                icon = Icons.Outlined.Restaurant
            ),
            ExperiencePillar(
                title = "Artisanal Coffee & Fresh Kitchen",
                description = "From rich espresso pours and chilled specialty lattes to freshly plated Indian mains and wood-fired classics, every order is prepared fresh to table.",
                icon = Icons.Outlined.LocalCafe
            ),
            ExperiencePillar(
                title = "Lantern-Lit Garden Patio",
                description = "Step onto our timber deck framed by lush greenery and warm table lanterns — ideal for evening coffee, celebrations, and unhurried conversation.",
                icon = Icons.Outlined.Deck
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(vertical = 52.dp, horizontal = 20.dp)
            .testTag("website_experiences_section"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = stringResource(R.string.web_experiences_eyebrow),
                heading = stringResource(R.string.web_experiences_heading),
                subtitle = "Thoughtful details across our dining room, kitchen, and outdoor patio."
            )

            Spacer(modifier = Modifier.height(26.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    pillars.forEach { pillar ->
                        ExperiencePillarCard(pillar = pillar, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    pillars.forEach { pillar ->
                        ExperiencePillarCard(pillar = pillar, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun ExperiencePillarCard(
    pillar: ExperiencePillar,
    modifier: Modifier = Modifier
) {
    Surface(
        color = WalnutPanelSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Surface(
                color = CharcoalCanvas,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, WarmWoodBorder)
            ) {
                Icon(
                    imageVector = pillar.icon,
                    contentDescription = null,
                    tint = GoldenOrangeAccent,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = pillar.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = CreamWhiteInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pillar.description,
                style = MaterialTheme.typography.bodySmall,
                color = WarmStoneSubtext
            )
        }
    }
}

/**
 * Virtualized Photo Gallery Header (composed once before the lazy photo rows).
 */
@Composable
fun WebsiteGalleryHeader(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(top = 52.dp, bottom = 24.dp, start = 20.dp, end = 20.dp)
            .testTag("website_gallery_section"),
        contentAlignment = Alignment.Center
    ) {
        EditorialSectionHeader(
            eyebrow = stringResource(R.string.web_gallery_eyebrow),
            heading = stringResource(R.string.web_gallery_heading),
            subtitle = "Tap any photograph to inspect full screen in our lightbox viewer.",
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        )
    }
}

/**
 * Single virtualized LazyColumn row of 2, 3, or 4 gallery photo tiles.
 */
@Composable
fun WebsiteGalleryPhotoRow(
    rowEntries: List<IndexedValue<RestaurantPhotoItem>>,
    columns: Int,
    isLastRow: Boolean,
    onSelectPhotoIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val captionGradient = remember {
        Brush.verticalGradient(
            0.45f to Color.Transparent,
            1.0f to CharcoalCanvas.copy(alpha = 0.86f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = if (isLastRow) 52.dp else 12.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowEntries.forEach { (index, item) ->
                Surface(
                    color = CharcoalCanvas,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WarmWoodBorder),
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f)
                        .clickable(onClick = { onSelectPhotoIndex(index) })
                        .testTag("gallery_thumb_${item.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RestaurantPhotoView(
                            source = item.photo,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(captionGradient)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = item.categoryTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldenOrangeAccent
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamWhiteInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            repeat(columns - rowEntries.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun GalleryLightboxDialog(
    photos: List<RestaurantPhotoItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (photos.isEmpty() || selectedIndex !in photos.indices) return
    val reducedMotion = rememberReducedMotion()
    val current = photos[selectedIndex]

    // Smooth entry fade + subtle scale when opening the lightbox
    val entryProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            entryProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = LuxuryEaseOut)
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalCanvas.copy(alpha = 0.96f * entryProgress.value))
                .padding(16.dp)
                .graphicsLayer {
                    val p = entryProgress.value
                    alpha = p
                    val scale = 0.96f + 0.04f * p
                    scaleX = scale
                    scaleY = scale
                }
                .testTag("gallery_lightbox_dialog")
        ) {
            // Top bar: Counter & Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedIndex + 1} / ${photos.size}  •  ${current.categoryTag}",
                    style = MaterialTheme.typography.labelLarge,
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
                            .testTag("lightbox_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                            tint = CreamWhiteInk
                        )
                    }
                }
            }

            // Center Photo & Caption with smooth directional crossfade/slide
            AnimatedContent(
                targetState = selectedIndex,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        val movingForward = (targetState > initialState && !(initialState == 0 && targetState == photos.lastIndex)) ||
                            (initialState == photos.lastIndex && targetState == 0)
                        val offsetSign = if (movingForward) 1 else -1
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(
                                animationSpec = tween(240, easing = LuxuryEaseOut),
                                initialOffsetX = { offsetSign * (it / 8) }
                            )) togetherWith
                            (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(
                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -offsetSign * (it / 10) }
                                ))
                    }
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .widthIn(max = 900.dp),
                label = "lightbox_photo_transition"
            ) { idx ->
                val photo = photos[idx]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = WarmWoodSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, WarmWoodBorder)
                    ) {
                        RestaurantPhotoView(
                            source = photo.photo,
                            contentDescription = photo.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .background(CharcoalCanvas)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamWhiteInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = photo.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmStoneSubtext
                    )
                }
            }

            // Bottom Navigation Arrows
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = WarmWoodSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    IconButton(
                        onClick = {
                            val prev = if (selectedIndex == 0) photos.lastIndex else selectedIndex - 1
                            onSelectIndex(prev)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lightbox_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_previous_photo),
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
                        onClick = {
                            val next = if (selectedIndex == photos.lastIndex) 0 else selectedIndex + 1
                            onSelectIndex(next)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lightbox_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.cd_next_photo),
                            tint = CreamWhiteInk
                        )
                    }
                }
            }
        }
    }
}
