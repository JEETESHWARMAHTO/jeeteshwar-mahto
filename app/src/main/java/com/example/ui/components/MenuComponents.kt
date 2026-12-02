package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.billing.BillingEngine
import com.example.billing.CategoryItem
import com.example.billing.DishImageCatalog
import com.example.billing.FoodType
import com.example.billing.FoodTypeFilter
import com.example.billing.MenuItem
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

@Composable
fun MenuSearchAndFilterBar(
    searchQuery: String,
    selectedFoodTypeFilter: FoodTypeFilter,
    vegCount: Int,
    nonVegCount: Int,
    categories: List<CategoryItem>,
    selectedCategoryId: String?,
    totalMenuCount: Int,
    categoryCounts: Map<String, Int>,
    onSearchQueryChange: (String) -> Unit,
    onFoodTypeFilterSelect: (FoodTypeFilter) -> Unit,
    onCategorySelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = CafeTheme.extended

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_menu_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("menu_search_input")
        )

        // Clean ALL / VEG / NON-VEG Food Classification Filter Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodTypeFilterButton(
                label = "${stringResource(R.string.filter_food_all)} ($totalMenuCount)",
                selected = selectedFoodTypeFilter == FoodTypeFilter.ALL,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                selectedBorderColor = MaterialTheme.colorScheme.primary,
                onClick = { onFoodTypeFilterSelect(FoodTypeFilter.ALL) },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("food_filter_all")
            )

            FoodTypeFilterButton(
                label = "${stringResource(R.string.filter_food_veg)} ($vegCount)",
                selected = selectedFoodTypeFilter == FoodTypeFilter.VEG,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedBorderColor = extended.vegIndicator,
                onClick = { onFoodTypeFilterSelect(FoodTypeFilter.VEG) },
                leadingContent = {
                    FoodTypeIndicator(foodType = FoodType.VEG)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("food_filter_veg")
            )

            FoodTypeFilterButton(
                label = "${stringResource(R.string.filter_food_non_veg)} ($nonVegCount)",
                selected = selectedFoodTypeFilter == FoodTypeFilter.NON_VEG,
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedBorderColor = extended.nonVegIndicator,
                onClick = { onFoodTypeFilterSelect(FoodTypeFilter.NON_VEG) },
                leadingContent = {
                    FoodTypeIndicator(foodType = FoodType.NON_VEG)
                },
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("food_filter_non_veg")
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            item(key = "cat_all", contentType = "category_chip") {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { onCategorySelect(null) },
                    label = {
                        Text(
                            text = "${stringResource(R.string.category_all)} ($totalMenuCount)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("category_chip_all")
                )
            }

            items(
                items = categories,
                key = { it.id },
                contentType = { "category_chip" }
            ) { category ->
                val count = categoryCounts[category.id] ?: 0
                FilterChip(
                    selected = selectedCategoryId == category.id,
                    onClick = { onCategorySelect(category.id) },
                    label = {
                        Text(
                            text = "${category.name} ($count)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("category_chip_${category.id}")
                )
            }
        }
    }
}

@Composable
private fun FoodTypeFilterButton(
    label: String,
    selected: Boolean,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    selectedBorderColor: Color,
    onClick: () -> Unit,
    leadingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 1.dp else 1.dp,
            color = if (selected) selectedBorderColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingContent()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FoodTypeIndicator(
    foodType: FoodType,
    modifier: Modifier = Modifier
) {
    val markColor = if (foodType == FoodType.VEG) {
        CafeTheme.extended.vegIndicator
    } else {
        CafeTheme.extended.nonVegIndicator
    }
    Box(
        modifier = modifier
            .size(15.dp)
            .border(1.5.dp, markColor, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(markColor)
        )
    }
}

@Composable
fun FoodTypeBadge(
    foodType: FoodType,
    modifier: Modifier = Modifier
) {
    val isVeg = foodType == FoodType.VEG
    val accent = if (isVeg) CafeTheme.extended.vegIndicator else CafeTheme.extended.nonVegIndicator
    Surface(
        color = CafeTheme.extended.heroBadgeBg.copy(alpha = 0.90f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FoodTypeIndicator(foodType = foodType)
            Text(
                text = foodType.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun VegDietMark(
    isVeg: Boolean,
    modifier: Modifier = Modifier
) {
    FoodTypeIndicator(
        foodType = if (isVeg) FoodType.VEG else FoodType.NON_VEG,
        modifier = modifier
    )
}

@Composable
fun MenuDishCard(
    item: MenuItem,
    categoryName: String,
    quantity: Int,
    onIncrementItem: (String) -> Unit,
    onDecrementItem: (String) -> Unit,
    onCustomizeItem: ((MenuItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isSelected = quantity > 0
    val extended = CafeTheme.extended
    val formattedPrice = remember(item.price) { BillingEngine.formatRupees(item.price) }
    val imageRequest = remember(item.imagePath, item.imageKey, item.foodType) {
        val model = DishImageCatalog.toCoilModel(item.imagePath, item.imageKey, item.foodType)
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(120)
            .build()
    }
    val borderColor = when {
        !item.isAvailable -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("menu_item_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Consistent 4:3 Uncluttered Authentic Food Photography
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (item.isAvailable) 1f else 0.42f)
                )

                // Clean Top-Start Veg / Non-Veg Badge (no clutter over the food photo)
                FoodTypeBadge(
                    foodType = item.foodType,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .testTag("dish_food_type_badge_${item.id}")
                )

                // Show Sold Out overlay only when unavailable
                if (!item.isAvailable) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("dish_availability_badge_${item.id}")
                    ) {
                        Text(
                            text = stringResource(R.string.badge_sold_out),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Clean Category + Availability Metadata Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.isAvailable) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("dish_availability_badge_${item.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(extended.vegIndicator)
                            )
                            Text(
                                text = stringResource(R.string.status_available),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.isAvailable) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = formattedPrice,
                            style = MonoPriceStyle,
                            color = if (item.isAvailable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (isSelected) {
                            Text(
                                text = "$quantity in bill",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (item.isAvailable && item.supportsPortions) {
                            Text(
                                text = "Half • Reg • Full",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.isAvailable && onCustomizeItem != null) {
                            OutlinedButton(
                                onClick = { onCustomizeItem(item) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("customize_item_button_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_customize),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (!isSelected) {
                            Button(
                                onClick = { onIncrementItem(item.id) },
                                enabled = item.isAvailable,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_item_button_${item.id}")
                            ) {
                                if (item.isAvailable) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(R.string.btn_add_item),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.badge_sold_out),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        } else {
                            QuantityStepper(
                                quantity = quantity,
                                itemId = item.id,
                                onIncrement = { onIncrementItem(item.id) },
                                onDecrement = { onDecrementItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    itemId: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .testTag("decrement_item_${itemId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.cd_decrease_quantity),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = quantity.toString(),
                style = MonoPriceStyle,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(24.dp)
                    .testTag("quantity_value_${itemId}")
            )

            IconButton(
                onClick = onIncrement,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .testTag("increment_item_${itemId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_increase_quantity),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyMenuState(
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = stringResource(R.string.empty_menu_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_menu_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onResetFilters,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reset_filters_button")
            ) {
                Text(stringResource(R.string.btn_reset_filters))
            }
        }
    }
}
