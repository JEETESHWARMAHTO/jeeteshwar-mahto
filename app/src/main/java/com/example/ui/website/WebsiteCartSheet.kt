package com.example.ui.website

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.EmeraldVegSecondary
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.NaturalRedAccent
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface

/**
 * Compact docked bottom summary bar shown whenever the guest has added dishes to their selection cart.
 * Lives in Scaffold.bottomBar so LazyColumn touch scrolling stays 100% unobstructed.
 */
@Composable
fun WebsiteCartBottomBar(
    itemCount: Int,
    totalInr: Int,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = itemCount > 0,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = WalnutPanelSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, GoldenOrangeAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("website_cart_summary_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = GoldenOrangeAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GoldenOrangeAccent.copy(alpha = 0.50f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = GoldenOrangeAccent,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "$itemCount ${if (itemCount == 1) "Dish" else "Dishes"} Selected",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = CreamWhiteInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Estimated Total: ₹$totalInr",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldenOrangeAccent,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onOpenCart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldenOrangeAccent,
                            contentColor = CharcoalCanvas
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("website_open_cart_button")
                    ) {
                        Text(
                            text = "View Cart",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Cart Sheet showing selected dishes, quantities, per-dish subtotals, and exact INR total.
 * Provides real, honest actions (Copy Summary to Clipboard & Reserve a Table with Selection) —
 * never shows a simulated or fake online order confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebsiteCartSheet(
    entries: List<WebsiteCartEntry>,
    onIncrement: (WebsiteMenuItem) -> Unit,
    onDecrement: (WebsiteMenuItem) -> Unit,
    onClearCart: () -> Unit,
    onCopySummary: () -> Unit,
    onReserveWithSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalCount = entries.sumOf { it.quantity }
    val grandTotal = entries.sumOf { it.lineTotalInr }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmWoodSurface,
        contentColor = CreamWhiteInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("website_cart_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Menu Selection",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = CreamWhiteInk
                    )
                    Text(
                        text = "$totalCount ${if (totalCount == 1) "item" else "items"} • JEETESHWAR CAFE",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmStoneSubtext
                    )
                }
                if (entries.isNotEmpty()) {
                    TextButton(
                        onClick = onClearCart,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("website_cart_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = WarmStoneSubtext,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear", color = WarmStoneSubtext)
                    }
                }
            }

            HorizontalDivider(color = WarmWoodBorder)

            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Your selection is empty",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreamWhiteInk
                    )
                    Text(
                        text = "Tap Add to Cart on any Veg or Non-Veg dish to plan your meal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmStoneSubtext
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = entries,
                        key = { it.item.id }
                    ) { entry ->
                        WebsiteCartLineRow(
                            entry = entry,
                            onIncrement = { onIncrement(entry.item) },
                            onDecrement = { onDecrement(entry.item) }
                        )
                    }
                }

                HorizontalDivider(color = WarmWoodBorder)

                // Exact Grand Total Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total ($totalCount ${if (totalCount == 1) "item" else "items"})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreamWhiteInk
                        )
                        Text(
                            text = "Prices in Indian Rupees (₹)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmStoneSubtext
                        )
                    }
                    Text(
                        text = "₹$grandTotal",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldenOrangeAccent,
                        modifier = Modifier.testTag("website_cart_grand_total")
                    )
                }

                // Transparent dine-in / table-booking note (no fake online checkout)
                Surface(
                    color = CharcoalCanvas,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = GoldenOrangeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Attach this selection to a table reservation or copy the list to share with our dining desk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmStoneSubtext
                        )
                    }
                }

                Button(
                    onClick = onReserveWithSelection,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldenOrangeAccent,
                        contentColor = CharcoalCanvas
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("website_cart_reserve_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventAvailable,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reserve a Table with Selection",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onCopySummary,
                    border = BorderStroke(1.dp, WarmWoodBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("website_cart_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = CreamWhiteInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Copy Order Summary",
                        style = MaterialTheme.typography.labelLarge,
                        color = CreamWhiteInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WebsiteCartLineRow(
    entry: WebsiteCartEntry,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val item = entry.item
    Surface(
        color = CharcoalCanvas,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("website_cart_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RestaurantPhotoView(
                source = item.photo,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (item.isVeg) EmeraldVegSecondary else NaturalRedAccent)
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamWhiteInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "₹${item.priceInr} each • Subtotal ₹${entry.lineTotalInr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldenOrangeAccent
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cart_sheet_minus_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease ${item.name}",
                        tint = CreamWhiteInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = entry.quantity.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CreamWhiteInk
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cart_sheet_plus_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase ${item.name}",
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
