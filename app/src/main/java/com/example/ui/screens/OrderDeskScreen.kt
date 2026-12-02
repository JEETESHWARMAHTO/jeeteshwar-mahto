package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.BillingEngine
import com.example.billing.BillingUiState
import com.example.billing.CategoryItem
import com.example.billing.FoodTypeFilter
import com.example.billing.MenuItem
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PortionSize
import com.example.ui.components.DishCustomizationDialog
import com.example.ui.components.EmptyMenuState
import com.example.ui.components.LiveBillPanel
import com.example.ui.components.MenuDishCard
import com.example.ui.components.MenuSearchAndFilterBar
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.rememberReducedMotion

@Composable
fun OrderDeskScreen(
    uiState: BillingUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onFoodTypeFilterSelect: (FoodTypeFilter) -> Unit,
    onResetFilters: () -> Unit,
    onIncrementItem: (String) -> Unit,
    onDecrementItem: (String) -> Unit,
    onAddCustomizedItem: (itemId: String, portion: PortionSize, addOnIds: List<String>, qty: Int) -> Unit,
    onIncrementCartLine: (String) -> Unit,
    onDecrementCartLine: (String) -> Unit,
    onRemoveCartLine: (String) -> Unit,
    onClearCart: () -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onTableSelect: (String) -> Unit,
    onOpenTables: () -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerMobileChange: (String) -> Unit,
    onLoyaltyPointsChange: (Int) -> Unit,
    onPromoInputChange: (String) -> Unit,
    onApplyPromo: (String?) -> Unit,
    onClearPromo: () -> Unit,
    onCollectPaymentNowChange: (Boolean) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onPaymentReferenceChange: (String) -> Unit,
    onGenerateBill: () -> Unit,
    onSplitEqual: (Int) -> Unit,
    onOpenMobileBillSheet: () -> Unit,
    onCloseMobileBillSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var customizingDish by remember { mutableStateOf<MenuItem?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 680.dp
        val menuColumns = when {
            maxWidth >= 1160.dp -> 3
            maxWidth >= 680.dp -> 2
            maxWidth >= 500.dp -> 2
            else -> 1
        }
        val billPaneWidth = if (maxWidth >= 1024.dp) 400.dp else 350.dp

        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MenuCatalogGrid(
                    orderType = uiState.orderType,
                    selectedTable = uiState.selectedTable,
                    totalMenuCount = uiState.menuItems.size,
                    categories = uiState.categories,
                    categoryCounts = uiState.categoryCounts,
                    filteredMenu = uiState.filteredMenu,
                    cartQuantities = uiState.cartQuantities,
                    selectedCategoryId = uiState.selectedCategoryId,
                    selectedFoodTypeFilter = uiState.selectedFoodTypeFilter,
                    vegCount = uiState.vegCount,
                    nonVegCount = uiState.nonVegCount,
                    searchQuery = uiState.searchQuery,
                    columns = menuColumns,
                    bottomContentPadding = 24.dp,
                    onOpenTables = onOpenTables,
                    onSearchQueryChange = onSearchQueryChange,
                    onCategorySelect = onCategorySelect,
                    onFoodTypeFilterSelect = onFoodTypeFilterSelect,
                    onResetFilters = onResetFilters,
                    onIncrementItem = onIncrementItem,
                    onDecrementItem = onDecrementItem,
                    onCustomizeItem = { customizingDish = it },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                LiveBillPanel(
                    summary = uiState.billSummary,
                    orderType = uiState.orderType,
                    selectedTable = uiState.selectedTable,
                    customerName = uiState.customerName,
                    customerMobile = uiState.customerMobile,
                    matchedCustomer = uiState.matchedCustomer,
                    loyaltyPointsToRedeem = uiState.loyaltyPointsToRedeem,
                    coupons = uiState.coupons,
                    promoInput = uiState.promoInput,
                    appliedPromoCode = uiState.appliedPromoCode,
                    collectPaymentNow = uiState.collectPaymentNow,
                    selectedPaymentMethod = uiState.selectedPaymentMethod,
                    paymentReferenceInput = uiState.paymentReferenceInput,
                    showCloseButton = false,
                    onCloseClick = {},
                    onIncrementLine = onIncrementCartLine,
                    onDecrementLine = onDecrementCartLine,
                    onRemoveLine = onRemoveCartLine,
                    onClearCart = onClearCart,
                    onOrderTypeChange = onOrderTypeChange,
                    onTableSelect = onTableSelect,
                    onCustomerNameChange = onCustomerNameChange,
                    onCustomerMobileChange = onCustomerMobileChange,
                    onLoyaltyPointsChange = onLoyaltyPointsChange,
                    onPromoInputChange = onPromoInputChange,
                    onApplyPromo = onApplyPromo,
                    onClearPromo = onClearPromo,
                    onCollectPaymentNowChange = onCollectPaymentNowChange,
                    onPaymentMethodChange = onPaymentMethodChange,
                    onPaymentReferenceChange = onPaymentReferenceChange,
                    onGenerateBill = onGenerateBill,
                    onSplitEqual = onSplitEqual,
                    modifier = Modifier
                        .width(billPaneWidth)
                        .fillMaxHeight()
                )
            }
        } else {
            if (uiState.isMobileBillSheetOpen) {
                BackHandler { onCloseMobileBillSheet() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    LiveBillPanel(
                        summary = uiState.billSummary,
                        orderType = uiState.orderType,
                        selectedTable = uiState.selectedTable,
                        customerName = uiState.customerName,
                        customerMobile = uiState.customerMobile,
                        matchedCustomer = uiState.matchedCustomer,
                        loyaltyPointsToRedeem = uiState.loyaltyPointsToRedeem,
                        coupons = uiState.coupons,
                        promoInput = uiState.promoInput,
                        appliedPromoCode = uiState.appliedPromoCode,
                        collectPaymentNow = uiState.collectPaymentNow,
                        selectedPaymentMethod = uiState.selectedPaymentMethod,
                        paymentReferenceInput = uiState.paymentReferenceInput,
                        showCloseButton = true,
                        onCloseClick = onCloseMobileBillSheet,
                        onIncrementLine = onIncrementCartLine,
                        onDecrementLine = onDecrementCartLine,
                        onRemoveLine = onRemoveCartLine,
                        onClearCart = onClearCart,
                        onOrderTypeChange = onOrderTypeChange,
                        onTableSelect = onTableSelect,
                        onCustomerNameChange = onCustomerNameChange,
                        onCustomerMobileChange = onCustomerMobileChange,
                        onLoyaltyPointsChange = onLoyaltyPointsChange,
                        onPromoInputChange = onPromoInputChange,
                        onApplyPromo = onApplyPromo,
                        onClearPromo = onClearPromo,
                        onCollectPaymentNowChange = onCollectPaymentNowChange,
                        onPaymentMethodChange = onPaymentMethodChange,
                        onPaymentReferenceChange = onPaymentReferenceChange,
                        onGenerateBill = onGenerateBill,
                        onSplitEqual = onSplitEqual,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    MenuCatalogGrid(
                        orderType = uiState.orderType,
                        selectedTable = uiState.selectedTable,
                        totalMenuCount = uiState.menuItems.size,
                        categories = uiState.categories,
                        categoryCounts = uiState.categoryCounts,
                        filteredMenu = uiState.filteredMenu,
                        cartQuantities = uiState.cartQuantities,
                        selectedCategoryId = uiState.selectedCategoryId,
                        selectedFoodTypeFilter = uiState.selectedFoodTypeFilter,
                        vegCount = uiState.vegCount,
                        nonVegCount = uiState.nonVegCount,
                        searchQuery = uiState.searchQuery,
                        columns = menuColumns,
                        bottomContentPadding = if (uiState.billSummary.totalItemCount > 0) 96.dp else 20.dp,
                        onOpenTables = onOpenTables,
                        onSearchQueryChange = onSearchQueryChange,
                        onCategorySelect = onCategorySelect,
                        onFoodTypeFilterSelect = onFoodTypeFilterSelect,
                        onResetFilters = onResetFilters,
                        onIncrementItem = onIncrementItem,
                        onDecrementItem = onDecrementItem,
                        onCustomizeItem = { customizingDish = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                    )

                    AnimatedVisibility(
                        visible = uiState.billSummary.totalItemCount > 0,
                        enter = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInVertically(tween(150)) { it / 2 } + fadeIn(tween(140))
                        },
                        exit = if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutVertically(tween(130)) { it / 2 } + fadeOut(tween(120))
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        FloatingMobileBillBar(
                            itemCount = uiState.billSummary.totalItemCount,
                            grandTotal = uiState.billSummary.grandTotal,
                            onReviewBill = onOpenMobileBillSheet
                        )
                    }
                }
            }
        }
    }

    customizingDish?.let { dish ->
        DishCustomizationDialog(
            item = dish,
            onDismiss = { customizingDish = null },
            onConfirm = { portion, addOnIds, qty ->
                onAddCustomizedItem(dish.id, portion, addOnIds, qty)
                customizingDish = null
            }
        )
    }
}

@Composable
private fun MenuCatalogGrid(
    orderType: OrderType,
    selectedTable: String,
    totalMenuCount: Int,
    categories: List<CategoryItem>,
    categoryCounts: Map<String, Int>,
    filteredMenu: List<MenuItem>,
    cartQuantities: Map<String, Int>,
    selectedCategoryId: String?,
    selectedFoodTypeFilter: FoodTypeFilter,
    vegCount: Int,
    nonVegCount: Int,
    searchQuery: String,
    columns: Int,
    bottomContentPadding: Dp,
    onOpenTables: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onFoodTypeFilterSelect: (FoodTypeFilter) -> Unit,
    onResetFilters: () -> Unit,
    onIncrementItem: (String) -> Unit,
    onDecrementItem: (String) -> Unit,
    onCustomizeItem: (MenuItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val categoryNamesById = remember(categories) {
        categories.associate { it.id to it.name }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(columns),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding),
        modifier = modifier.testTag("menu_catalog_grid")
    ) {
        // Slim, zero-lag Commercial POS Active Order Header (replaces heavy video banner)
        item(
            key = "pos_context_bar",
            span = { GridItemSpan(columns) },
            contentType = "pos_context_bar"
        ) {
            PosOrderContextBar(
                orderType = orderType,
                selectedTable = selectedTable,
                visibleDishCount = filteredMenu.size,
                totalDishCount = totalMenuCount,
                onOpenTables = onOpenTables
            )
        }

        item(
            key = "search_filters",
            span = { GridItemSpan(columns) },
            contentType = "search_filters"
        ) {
            MenuSearchAndFilterBar(
                searchQuery = searchQuery,
                selectedFoodTypeFilter = selectedFoodTypeFilter,
                vegCount = vegCount,
                nonVegCount = nonVegCount,
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                totalMenuCount = totalMenuCount,
                categoryCounts = categoryCounts,
                onSearchQueryChange = onSearchQueryChange,
                onFoodTypeFilterSelect = onFoodTypeFilterSelect,
                onCategorySelect = onCategorySelect
            )
        }

        if (filteredMenu.isEmpty()) {
            item(
                key = "empty_state",
                span = { GridItemSpan(columns) },
                contentType = "empty_state"
            ) {
                EmptyMenuState(onResetFilters = onResetFilters)
            }
        } else {
            items(
                items = filteredMenu,
                key = { it.id },
                contentType = { "dish_card" }
            ) { menuItem ->
                val qty = cartQuantities[menuItem.id] ?: 0
                MenuDishCard(
                    item = menuItem,
                    categoryName = categoryNamesById[menuItem.categoryId] ?: "Menu",
                    quantity = qty,
                    onIncrementItem = onIncrementItem,
                    onDecrementItem = onDecrementItem,
                    onCustomizeItem = onCustomizeItem
                )
            }
        }
    }
}

@Composable
private fun PosOrderContextBar(
    orderType: OrderType,
    selectedTable: String,
    visibleDishCount: Int,
    totalDishCount: Int,
    onOpenTables: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_order_context_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = if (orderType == OrderType.DINE_IN) {
                            Icons.Filled.TableRestaurant
                        } else {
                            Icons.Filled.ShoppingBag
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (orderType == OrderType.DINE_IN) {
                            "Dine-In • Table $selectedTable"
                        } else {
                            "Takeaway Order"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Showing $visibleDishCount of $totalDishCount menu items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenTables,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pos_switch_table_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.TableRestaurant,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tables",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun FloatingMobileBillBar(
    itemCount: Int,
    grandTotal: Double,
    onReviewBill: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_mobile_bill_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "$itemCount ${if (itemCount == 1) "item" else "items"} in bill",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BillingEngine.formatRupees(grandTotal),
                        style = MonoPriceStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = onReviewBill,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("review_bill_button")
            ) {
                Text(
                    text = stringResource(R.string.btn_review_bill),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
