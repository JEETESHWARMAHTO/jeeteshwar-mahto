package com.example.ui.website

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.EmeraldVegSecondary
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.LuxuryRubyError
import com.example.ui.theme.NaturalRedAccent
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion

@Composable
fun WebsiteAboutSection(
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CharcoalCanvas)
            .padding(vertical = 48.dp, horizontal = 20.dp)
            .testTag("website_about_section"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AboutEditorialCopy(modifier = Modifier.weight(1f))
                    AboutInteriorPhotoCard(modifier = Modifier.weight(1.1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    AboutEditorialCopy(modifier = Modifier.fillMaxWidth())
                    AboutInteriorPhotoCard(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun AboutEditorialCopy(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        EditorialSectionHeader(
            eyebrow = stringResource(R.string.web_about_eyebrow),
            heading = stringResource(R.string.web_about_heading)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.web_about_body_1),
            style = MaterialTheme.typography.bodyLarge,
            color = CreamWhiteInk.copy(alpha = 0.90f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.web_about_body_2),
            style = MaterialTheme.typography.bodyMedium,
            color = WarmStoneSubtext
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AboutHospitalityPill(
                title = "Kitchen & Coffee",
                detail = "Freshly prepared dishes & handcrafted espresso",
                modifier = Modifier.weight(1f)
            )
            AboutHospitalityPill(
                title = "Indoor & Patio",
                detail = "Warm timber dining room & lantern-lit terrace",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AboutHospitalityPill(
    title: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = GoldenOrangeAccent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = WarmStoneSubtext
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutInteriorPhotoCard(modifier: Modifier = Modifier) {
    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column {
            RestaurantPhotoView(
                source = DishPhotoSource.Drawable(R.drawable.img_interior_dining),
                contentDescription = "Jeeteshwar Cafe wooden dining hall and Edison pendant lights",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Main Dining Room & Coffee Counter",
                    style = MaterialTheme.typography.labelLarge,
                    color = CreamWhiteInk
                )
                Text(
                    text = "Warm Timber & Ambient Lighting",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmStoneSubtext
                )
            }
        }
    }
}

/**
 * Menu section header + ALL MENU / VEG / NON-VEG tabs + Search + Price Sort + Category filters.
 * Separated from the dish card rows so LazyColumn virtualizes dish cards row-by-row
 * without composing all 40 dishes in a single scroll frame.
 */
@Composable
fun WebsiteMenuHeader(
    totalCount: Int,
    vegCount: Int,
    nonVegCount: Int,
    visibleCount: Int,
    isCompactWidth: Boolean,
    selectedDietaryFilter: WebsiteDietaryFilter,
    selectedCategory: WebsiteMenuCategory,
    selectedSortOrder: WebsiteMenuSortOrder,
    searchQuery: String,
    onSelectDietaryFilter: (WebsiteDietaryFilter) -> Unit,
    onSelectCategory: (WebsiteMenuCategory) -> Unit,
    onSelectSortOrder: (WebsiteMenuSortOrder) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(
                top = 52.dp,
                bottom = 20.dp,
                start = if (isCompactWidth) 14.dp else 20.dp,
                end = if (isCompactWidth) 14.dp else 20.dp
            )
            .testTag("website_menu_section"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1160.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = stringResource(R.string.web_menu_eyebrow),
                heading = stringResource(R.string.web_menu_heading),
                subtitle = "Explore our complete $totalCount-dish menu with dedicated Vegetarian ($vegCount) and Non-Vegetarian ($nonVegCount) sections, freshly prepared to order."
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Prominent ALL MENU / VEG / NON-VEG Selector Bar
            DietaryModeSelectorBar(
                selectedFilter = selectedDietaryFilter,
                allCount = totalCount,
                vegCount = vegCount,
                nonVegCount = nonVegCount,
                isCompact = isCompactWidth,
                onSelect = onSelectDietaryFilter
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Dietary Banner (visually separates ALL MENU / VEG MENU / NON-VEG MENU cleanly)
            ActiveDietaryMenuBanner(
                selectedFilter = selectedDietaryFilter,
                vegCount = vegCount,
                nonVegCount = nonVegCount
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Live Dish Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 60) onSearchQueryChange(it) },
                placeholder = {
                    Text(
                        text = "Search Paneer, Biryani, Chicken, Noodles, Pizza...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmStoneSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = GoldenOrangeAccent
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("menu_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = WarmStoneSubtext
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CharcoalCanvas,
                    unfocusedContainerColor = CharcoalCanvas,
                    focusedBorderColor = GoldenOrangeAccent,
                    unfocusedBorderColor = WarmWoodBorder,
                    focusedTextColor = CreamWhiteInk,
                    unfocusedTextColor = CreamWhiteInk,
                    cursorColor = GoldenOrangeAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("menu_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Sort by Price Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapVert,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sort:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmStoneSubtext
                    )
                }
                WebsiteMenuSortOrder.entries.forEach { order ->
                    val isSelected = order == selectedSortOrder
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectSortOrder(order) },
                        label = {
                            Text(
                                text = order.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCanvas,
                            labelColor = WarmStoneSubtext,
                            selectedContainerColor = GoldenOrangeAccent.copy(alpha = 0.22f),
                            selectedLabelColor = GoldenOrangeAccent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = WarmWoodBorder,
                            selectedBorderColor = GoldenOrangeAccent
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("menu_sort_${order.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Working Menu Category Filters
            val activeChipAccent = when (selectedDietaryFilter) {
                WebsiteDietaryFilter.VEG -> EmeraldVegSecondary
                WebsiteDietaryFilter.NON_VEG -> NaturalRedAccent
                WebsiteDietaryFilter.ALL -> GoldenOrangeAccent
            }
            val activeChipTextColor = when (selectedDietaryFilter) {
                WebsiteDietaryFilter.NON_VEG -> CreamWhiteInk
                else -> CharcoalCanvas
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WebsiteMenuCategory.entries.forEach { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCanvas,
                            labelColor = WarmStoneSubtext,
                            selectedContainerColor = activeChipAccent,
                            selectedLabelColor = activeChipTextColor
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = WarmWoodBorder,
                            selectedBorderColor = activeChipAccent
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("menu_filter_${category.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Showing $visibleCount of $totalCount dishes • Prices in Indian Rupees (₹)",
                style = MaterialTheme.typography.labelMedium,
                color = WarmStoneSubtext,
                modifier = Modifier.testTag("menu_result_count_label")
            )
        }
    }
}

/**
 * Single virtualized LazyColumn row of 2 (mobile), 3 (tablet), or 4 (desktop) dish cards.
 */
@Composable
fun WebsiteMenuDishRow(
    rowItems: List<WebsiteMenuItem>,
    columns: Int,
    isCompactGrid: Boolean,
    isLastRow: Boolean,
    cartQuantities: Map<String, Int>,
    onAddToCart: (WebsiteMenuItem) -> Unit,
    onDecrementCart: (WebsiteMenuItem) -> Unit,
    onEditItem: (WebsiteMenuItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (isCompactGrid) 12.dp else 20.dp
    val cardSpacing = if (isCompactGrid) 10.dp else 16.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(
                start = horizontalPad,
                end = horizontalPad,
                bottom = if (isLastRow) 52.dp else cardSpacing
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1160.dp),
            horizontalArrangement = Arrangement.spacedBy(cardSpacing)
        ) {
            rowItems.forEach { item ->
                WebsiteMenuDishCard(
                    item = item,
                    quantityInCart = cartQuantities[item.id] ?: 0,
                    isCompactCard = isCompactGrid,
                    onAddToCart = { onAddToCart(item) },
                    onDecrementCart = { onDecrementCart(item) },
                    onEdit = { onEditItem(item) },
                    modifier = Modifier.weight(1f)
                )
            }
            repeat(columns - rowItems.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * Single virtualized LazyColumn empty-state row when dietary/category/search filters yield 0 items.
 */
@Composable
fun WebsiteMenuEmptyRow(
    dietaryFilter: WebsiteDietaryFilter,
    category: WebsiteMenuCategory,
    searchQuery: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WarmWoodSurface)
            .padding(start = 20.dp, end = 20.dp, bottom = 52.dp),
        contentAlignment = Alignment.Center
    ) {
        MenuEmptyFilterStateCard(
            dietaryFilter = dietaryFilter,
            category = category,
            searchQuery = searchQuery,
            onResetFilters = onResetFilters,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        )
    }
}

@Composable
private fun DietaryModeSelectorBar(
    selectedFilter: WebsiteDietaryFilter,
    allCount: Int,
    vegCount: Int,
    nonVegCount: Int,
    isCompact: Boolean,
    onSelect: (WebsiteDietaryFilter) -> Unit
) {
    Surface(
        color = CharcoalCanvas,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("menu_dietary_selector_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DietarySelectorButton(
                filter = WebsiteDietaryFilter.ALL,
                count = allCount,
                isSelected = selectedFilter == WebsiteDietaryFilter.ALL,
                isCompact = isCompact,
                onClick = { onSelect(WebsiteDietaryFilter.ALL) },
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("menu_dietary_all")
            )
            DietarySelectorButton(
                filter = WebsiteDietaryFilter.VEG,
                count = vegCount,
                isSelected = selectedFilter == WebsiteDietaryFilter.VEG,
                isCompact = isCompact,
                onClick = { onSelect(WebsiteDietaryFilter.VEG) },
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("menu_dietary_veg")
            )
            DietarySelectorButton(
                filter = WebsiteDietaryFilter.NON_VEG,
                count = nonVegCount,
                isSelected = selectedFilter == WebsiteDietaryFilter.NON_VEG,
                isCompact = isCompact,
                onClick = { onSelect(WebsiteDietaryFilter.NON_VEG) },
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("menu_dietary_non_veg")
            )
        }
    }
}

@Composable
private fun DietarySelectorButton(
    filter: WebsiteDietaryFilter,
    count: Int,
    isSelected: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val accentColor = when (filter) {
        WebsiteDietaryFilter.VEG -> EmeraldVegSecondary
        WebsiteDietaryFilter.NON_VEG -> NaturalRedAccent
        WebsiteDietaryFilter.ALL -> GoldenOrangeAccent
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected && filter == WebsiteDietaryFilter.VEG -> EmeraldVegSecondary.copy(alpha = 0.22f)
            isSelected && filter == WebsiteDietaryFilter.NON_VEG -> NaturalRedAccent.copy(alpha = 0.24f)
            isSelected -> GoldenOrangeAccent.copy(alpha = 0.20f)
            isHovered -> WarmWoodSurface
            else -> Color.Transparent
        },
        animationSpec = if (reducedMotion) snap() else tween(180, easing = FastOutSlowInEasing),
        label = "dietary_btn_bg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> accentColor
            isHovered -> WarmWoodBorder
            else -> Color.Transparent
        },
        animationSpec = if (reducedMotion) snap() else tween(180, easing = FastOutSlowInEasing),
        label = "dietary_btn_border"
    )

    val labelColor = when {
        isSelected && filter == WebsiteDietaryFilter.VEG -> EmeraldVegSecondary
        isSelected && filter == WebsiteDietaryFilter.NON_VEG -> Color(0xFFFF8A80)
        isSelected -> GoldenOrangeAccent
        else -> CreamWhiteInk.copy(alpha = 0.86f)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { selected = isSelected }
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 8.dp else 14.dp,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (filter) {
                WebsiteDietaryFilter.VEG -> {
                    DietaryDotSymbol(isVeg = true, sizeDp = 15)
                    Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 8.dp))
                }
                WebsiteDietaryFilter.NON_VEG -> {
                    DietaryDotSymbol(isVeg = false, sizeDp = 15)
                    Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 8.dp))
                }
                WebsiteDietaryFilter.ALL -> Unit
            }
            Text(
                text = filter.label,
                style = if (isCompact) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!isCompact) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = if (isSelected) accentColor.copy(alpha = 0.25f) else WalnutPanelSurface,
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) labelColor else WarmStoneSubtext,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveDietaryMenuBanner(
    selectedFilter: WebsiteDietaryFilter,
    vegCount: Int,
    nonVegCount: Int
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = selectedFilter,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(120, easing = FastOutSlowInEasing))
            }
        },
        label = "dietary_menu_banner"
    ) { filter ->
        val (bgColor, borderColor, title, subtitle) = when (filter) {
            WebsiteDietaryFilter.VEG -> Quadruple(
                EmeraldVegSecondary.copy(alpha = 0.12f),
                EmeraldVegSecondary.copy(alpha = 0.45f),
                "VEG MENU ($vegCount DISHES)",
                "Showing $vegCount vegetarian dishes only — zero non-veg items mixed."
            )
            WebsiteDietaryFilter.NON_VEG -> Quadruple(
                NaturalRedAccent.copy(alpha = 0.14f),
                NaturalRedAccent.copy(alpha = 0.48f),
                "NON-VEG MENU ($nonVegCount DISHES)",
                "Showing $nonVegCount non-vegetarian dishes only — freshly prepared to order."
            )
            WebsiteDietaryFilter.ALL -> Quadruple(
                WalnutPanelSurface,
                WarmWoodBorder,
                "ALL MENU (${vegCount + nonVegCount} DISHES)",
                "Browse all $vegCount Veg & $nonVegCount Non-Veg dishes with live search, price sort, and cart."
            )
        }

        Surface(
            color = bgColor,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("menu_dietary_banner_${filter.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (filter) {
                    WebsiteDietaryFilter.VEG -> DietaryDotSymbol(isVeg = true, sizeDp = 18)
                    WebsiteDietaryFilter.NON_VEG -> DietaryDotSymbol(isVeg = false, sizeDp = 18)
                    WebsiteDietaryFilter.ALL -> Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = when (filter) {
                            WebsiteDietaryFilter.VEG -> EmeraldVegSecondary
                            WebsiteDietaryFilter.NON_VEG -> Color(0xFFFF8A80)
                            WebsiteDietaryFilter.ALL -> GoldenOrangeAccent
                        }
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmStoneSubtext
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun DietaryDotSymbol(
    isVeg: Boolean,
    sizeDp: Int = 18
) {
    val dotColor = if (isVeg) EmeraldVegSecondary else NaturalRedAccent
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CharcoalCanvas.copy(alpha = 0.90f))
            .border(
                width = 1.2.dp,
                color = dotColor,
                shape = RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((sizeDp * 0.44f).dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun MenuEmptyFilterStateCard(
    dietaryFilter: WebsiteDietaryFilter,
    category: WebsiteMenuCategory,
    searchQuery: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CharcoalCanvas,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = modifier.testTag("menu_empty_state_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                tint = GoldenOrangeAccent,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "No matching dishes found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = CreamWhiteInk
            )
            val detail = buildString {
                append("No ")
                when (dietaryFilter) {
                    WebsiteDietaryFilter.VEG -> append("Vegetarian ")
                    WebsiteDietaryFilter.NON_VEG -> append("Non-Vegetarian ")
                    WebsiteDietaryFilter.ALL -> Unit
                }
                append("items found")
                if (category != WebsiteMenuCategory.ALL) {
                    append(" in ${category.label}")
                }
                if (searchQuery.isNotBlank()) {
                    append(" matching \"${searchQuery.trim()}\"")
                }
                append(".")
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = WarmStoneSubtext
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onResetFilters,
                border = BorderStroke(1.dp, GoldenOrangeAccent),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("menu_reset_filters_button")
            ) {
                Text(
                    text = "Show All Menu Items",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldenOrangeAccent
                )
            }
        }
    }
}

@Composable
private fun WebsiteMenuDishCard(
    item: WebsiteMenuItem,
    quantityInCart: Int,
    isCompactCard: Boolean,
    onAddToCart: () -> Unit,
    onDecrementCart: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = if (item.isVeg) EmeraldVegSecondary else NaturalRedAccent
    val cardPadding = if (isCompactCard) 10.dp else 14.dp

    Surface(
        color = CharcoalCanvas,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (quantityInCart > 0) 1.5.dp else 1.dp,
            color = if (quantityInCart > 0) GoldenOrangeAccent.copy(alpha = 0.72f) else WarmWoodBorder
        ),
        shadowElevation = 3.dp,
        modifier = modifier.testTag("website_menu_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                RestaurantPhotoView(
                    source = item.photo,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Category label pill (shown cleanly on tablet/desktop to keep 2-col phone photos crisp)
                if (!isCompactCard) {
                    Surface(
                        color = CharcoalCanvas.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = item.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamWhiteInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                // Clear VEG / NON-VEG indicator badge with standard color-coded emblem
                Surface(
                    color = CharcoalCanvas.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (isCompactCard) 6.dp else 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (isCompactCard) 5.dp else 7.dp,
                            vertical = 3.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DietaryDotSymbol(isVeg = item.isVeg, sizeDp = if (isCompactCard) 11 else 12)
                        Text(
                            text = if (item.isVeg) "VEG" else "NON-VEG",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isCompactCard) 9.sp else 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            ),
                            color = if (item.isVeg) EmeraldVegSecondary else Color(0xFFFF8A80)
                        )
                    }
                }

                // Discreet owner edit action at bottom-end of photo so dish title gets full card width
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("edit_menu_item_${item.id}")
                ) {
                    Surface(
                        color = CharcoalCanvas.copy(alpha = 0.76f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, WarmWoodBorder.copy(alpha = 0.8f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit ${item.name}",
                            tint = CreamWhiteInk.copy(alpha = 0.85f),
                            modifier = Modifier
                                .padding(6.dp)
                                .size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(cardPadding)
            ) {
                Text(
                    text = item.name,
                    style = if (isCompactCard) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = CreamWhiteInk,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmStoneSubtext,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Prominent Indian Rupee Price + Category hint on compact cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.samplePriceLabel,
                        style = if (isCompactCard) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = GoldenOrangeAccent,
                        maxLines = 1,
                        modifier = Modifier.testTag("menu_price_${item.id}")
                    )
                    if (quantityInCart > 0) {
                        Text(
                            text = "₹${item.priceInr * quantityInCart}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmStoneSubtext,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Add to Cart button / Live Quantity Stepper
                if (quantityInCart <= 0) {
                    Button(
                        onClick = onAddToCart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldenOrangeAccent,
                            contentColor = CharcoalCanvas
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompactCard) 8.dp else 14.dp,
                            vertical = 10.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("menu_add_cart_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add to Cart",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Surface(
                        color = WalnutPanelSurface,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, GoldenOrangeAccent.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDecrementCart,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("menu_cart_minus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Remove one ${item.name}",
                                    tint = CreamWhiteInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = quantityInCart.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldenOrangeAccent,
                                modifier = Modifier.testTag("menu_cart_qty_${item.id}")
                            )
                            IconButton(
                                onClick = onAddToCart,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("menu_cart_plus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add one more ${item.name}",
                                    tint = GoldenOrangeAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditWebsiteMenuItemDialog(
    item: WebsiteMenuItem,
    onDismiss: () -> Unit,
    onSave: (MenuItemOverride) -> Unit
) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var description by remember(item.id) { mutableStateOf(item.description) }
    var priceLabel by remember(item.id) { mutableStateOf(item.samplePriceLabel) }
    var errorMessage by remember(item.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWoodSurface,
        titleContentColor = CreamWhiteInk,
        textContentColor = WarmStoneSubtext,
        title = {
            Text(
                text = "Edit Menu Item",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Customize this dish's display name, description, or price in Indian Rupees (₹).",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmStoneSubtext
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 80) {
                            name = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Dish Name") },
                    singleLine = true,
                    isError = errorMessage != null && name.trim().length < 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        if (it.length <= 240) {
                            description = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Short Description") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceLabel,
                    onValueChange = {
                        if (it.length <= 32) {
                            priceLabel = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Menu Price in ₹ (e.g. ₹240)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryRubyError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.length < 2) {
                        errorMessage = "Please enter a dish name (at least 2 characters)."
                    } else {
                        val rawPrice = priceLabel.trim()
                        val normalizedPrice = when {
                            rawPrice.isBlank() -> "₹${item.priceInr}"
                            rawPrice.all { it.isDigit() || it == '.' } -> "₹$rawPrice"
                            else -> rawPrice
                        }
                        onSave(
                            MenuItemOverride(
                                name = cleanName,
                                description = description.trim().ifBlank { item.description },
                                priceLabel = normalizedPrice
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldenOrangeAccent,
                    contentColor = CharcoalCanvas
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_menu_item_override_button")
            ) {
                Text("Save Changes", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel", color = WarmStoneSubtext)
            }
        }
    )
}
