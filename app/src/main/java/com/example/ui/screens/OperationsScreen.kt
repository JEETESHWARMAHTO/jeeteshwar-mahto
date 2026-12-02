package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.billing.BillingEngine
import com.example.billing.CompletedBill
import com.example.billing.CustomerProfile
import com.example.billing.IngredientItem
import com.example.billing.StockChangeType
import com.example.billing.StockHistoryEntry
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

@Composable
fun OperationsScreen(
    ingredients: List<IngredientItem>,
    stockHistory: List<StockHistoryEntry>,
    customers: List<CustomerProfile>,
    bills: List<CompletedBill>,
    canManageInventory: Boolean,
    onAddIngredient: (name: String, unit: String, stock: Double, threshold: Double, unitCost: Double) -> Boolean,
    onRecordStockPurchase: (ingredientId: String, qtyAdded: Double, totalCost: Double, note: String) -> Boolean,
    onAdjustStock: (ingredientId: String, delta: Double, note: String) -> Unit,
    onInspectBill: (CompletedBill) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Inventory, 1 = Customers
    val lowStockCount = remember(ingredients) { ingredients.count { it.isLowStock } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dual Hub Switcher: Inventory & Customers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                leadingIcon = { Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = {
                    val alertSuffix = if (lowStockCount > 0) " ($lowStockCount low)" else ""
                    Text("Inventory$alertSuffix", fontWeight = FontWeight.Bold)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ops_tab_inventory")
            )
            FilterChip(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                leadingIcon = { Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text("Customers (${customers.size})", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ops_tab_customers")
            )
        }

        if (activeTab == 0) {
            InventoryHubContent(
                ingredients = ingredients,
                stockHistory = stockHistory,
                lowStockCount = lowStockCount,
                canManageInventory = canManageInventory,
                onAddIngredient = onAddIngredient,
                onRecordStockPurchase = onRecordStockPurchase,
                onAdjustStock = onAdjustStock
            )
        } else {
            CustomersHubContent(
                customers = customers,
                bills = bills,
                onInspectBill = onInspectBill
            )
        }
    }
}

@Composable
private fun InventoryHubContent(
    ingredients: List<IngredientItem>,
    stockHistory: List<StockHistoryEntry>,
    lowStockCount: Int,
    canManageInventory: Boolean,
    onAddIngredient: (String, String, Double, Double, Double) -> Boolean,
    onRecordStockPurchase: (String, Double, Double, String) -> Boolean,
    onAdjustStock: (String, Double, String) -> Unit
) {
    var showLowOnly by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showAddForm by remember { mutableStateOf(false) }
    var purchasingTarget by remember { mutableStateOf<IngredientItem?>(null) }
    var adjustingTarget by remember { mutableStateOf<IngredientItem?>(null) }

    val displayedIngredients = remember(ingredients, showLowOnly) {
        if (showLowOnly) ingredients.filter { it.isLowStock } else ingredients
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("inventory_list")
    ) {
        if (lowStockCount > 0) {
            item(key = "low_stock_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("low_stock_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$lowStockCount Ingredient(s) Running Low",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Record a stock purchase to replenish kitchen supplies.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "inv_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showHistory && !showLowOnly,
                    onClick = { showHistory = false; showLowOnly = false },
                    label = { Text("All Stock (${ingredients.size})") }
                )
                FilterChip(
                    selected = !showHistory && showLowOnly,
                    onClick = { showHistory = false; showLowOnly = true },
                    label = { Text("Low ($lowStockCount)") }
                )
                FilterChip(
                    selected = showHistory,
                    onClick = { showHistory = !showHistory },
                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("History") },
                    modifier = Modifier.testTag("toggle_stock_history_chip")
                )
            }
        }

        if (canManageInventory && !showHistory) {
            item(key = "add_ingredient_btn") {
                OutlinedButton(
                    onClick = { showAddForm = !showAddForm },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_add_ingredient_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAddForm) "Hide Add Ingredient Form" else "Add New Ingredient")
                }
            }
        }

        if (showAddForm && canManageInventory && !showHistory) {
            item(key = "add_ingredient_form") {
                AddIngredientCard(
                    onAdd = { name, unit, stock, threshold, cost ->
                        if (onAddIngredient(name, unit, stock, threshold, cost)) {
                            showAddForm = false
                        }
                    }
                )
            }
        }

        if (showHistory) {
            if (stockHistory.isEmpty()) {
                item(key = "empty_stock_history") {
                    EmptyOperationsCard(
                        title = "No Stock Movements Yet",
                        subtitle = "Order deductions, stock purchases, and manual adjustments will appear here automatically."
                    )
                }
            } else {
                items(items = stockHistory, key = { it.id }) { entry ->
                    StockHistoryRowCard(entry = entry)
                }
            }
        } else {
            items(items = displayedIngredients, key = { it.id }) { ing ->
                IngredientCard(
                    item = ing,
                    canManage = canManageInventory,
                    onPurchaseClick = { purchasingTarget = ing },
                    onAdjustClick = { adjustingTarget = ing }
                )
            }
        }
    }

    purchasingTarget?.let { target ->
        RecordPurchaseDialog(
            ingredient = target,
            onDismiss = { purchasingTarget = null },
            onConfirm = { qty, cost, note ->
                if (onRecordStockPurchase(target.id, qty, cost, note)) {
                    purchasingTarget = null
                }
            }
        )
    }

    adjustingTarget?.let { target ->
        AdjustStockDialog(
            ingredient = target,
            onDismiss = { adjustingTarget = null },
            onConfirm = { delta, note ->
                onAdjustStock(target.id, delta, note)
                adjustingTarget = null
            }
        )
    }
}

@Composable
private fun IngredientCard(
    item: IngredientItem,
    canManage: Boolean,
    onPurchaseClick: () -> Unit,
    onAdjustClick: () -> Unit
) {
    val extended = CafeTheme.extended
    val ratio = if (item.lowStockThreshold > 0.0) {
        (item.currentStock / (item.lowStockThreshold * 3.0)).toFloat().coerceIn(0f, 1f)
    } else 1f

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.isLowStock) 1.5.dp else 1.dp,
            color = if (item.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ingredient_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Alert ≤ ${item.lowStockThreshold} ${item.unit} • Cost ${BillingEngine.formatRupees(item.unitCost)}/${item.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = if (item.isLowStock) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${item.currentStock} ${item.unit}",
                        style = MonoPriceStyle,
                        color = if (item.isLowStock) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                color = if (item.isLowStock) MaterialTheme.colorScheme.error else extended.vegIndicator,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            if (canManage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPurchaseClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("purchase_stock_${item.id}")
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Purchase", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onAdjustClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("adjust_stock_${item.id}")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Adjust", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StockHistoryRowCard(entry: StockHistoryEntry) {
    val isPositive = entry.quantityDelta >= 0.0
    val deltaText = "${if (isPositive) "+" else ""}${entry.quantityDelta} ${entry.unit}"
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.ingredientName} • ${entry.changeType.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.note} • by ${entry.performedBy}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.timestampFormatted,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = deltaText,
                    style = MonoPriceStyle,
                    color = if (isPositive) CafeTheme.extended.vegIndicator else MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Bal: ${entry.resultingStock} ${entry.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.changeType == StockChangeType.PURCHASE && entry.totalCost > 0.0) {
                    Text(
                        text = BillingEngine.formatRupees(entry.totalCost),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AddIngredientCard(
    onAdd: (name: String, unit: String, stock: Double, threshold: Double, cost: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var stock by remember { mutableStateOf("5") }
    var threshold by remember { mutableStateOf("2") }
    var cost by remember { mutableStateOf("100") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("New Ingredient", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ingredient Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it },
                    label = { Text("Stock") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = threshold,
                    onValueChange = { threshold = it },
                    label = { Text("Low Alert") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("₹/Unit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    onAdd(
                        name,
                        unit,
                        stock.toDoubleOrNull() ?: -1.0,
                        threshold.toDoubleOrNull() ?: -1.0,
                        cost.toDoubleOrNull() ?: -1.0
                    )
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Text("Save Ingredient", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecordPurchaseDialog(
    ingredient: IngredientItem,
    onDismiss: () -> Unit,
    onConfirm: (qty: Double, totalCost: Double, note: String) -> Unit
) {
    var qtyText by remember { mutableStateOf("5") }
    var costText by remember { mutableStateOf((ingredient.unitCost * 5).toInt().toString()) }
    var noteText by remember { mutableStateOf("Supplier restock") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Record Stock Purchase", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${ingredient.name} (Current: ${ingredient.currentStock} ${ingredient.unit})", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Quantity Purchased (${ingredient.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Total Purchase Cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Supplier / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Cost is automatically recorded as an Inventory Expense for Profit Analytics.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(
                                qtyText.toDoubleOrNull() ?: 0.0,
                                costText.toDoubleOrNull() ?: 0.0,
                                noteText
                            )
                        }
                    ) {
                        Text("Save Purchase")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustStockDialog(
    ingredient: IngredientItem,
    onDismiss: () -> Unit,
    onConfirm: (delta: Double, note: String) -> Unit
) {
    var deltaText by remember { mutableStateOf("-1") }
    var noteText by remember { mutableStateOf("Kitchen audit adjustment") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Adjust Stock • ${ingredient.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Current Stock: ${ingredient.currentStock} ${ingredient.unit}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it },
                    label = { Text("Change (+ to add, - to deduct)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val d = deltaText.toDoubleOrNull() ?: 0.0
                            if (d != 0.0) onConfirm(d, noteText)
                        }
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomersHubContent(
    customers: List<CustomerProfile>,
    bills: List<CompletedBill>,
    onInspectBill: (CompletedBill) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var inspectingCustomer by remember { mutableStateOf<CustomerProfile?>(null) }

    val filtered = remember(customers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter { it.name.lowercase().contains(q) || it.mobile.contains(q) }
    }

    val totalLoyaltyPoints = remember(customers) { customers.sumOf { it.loyaltyPoints } }
    val totalCustomerSpend = remember(customers) { customers.sumOf { it.totalSpent } }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("customers_crm_list")
    ) {
        item(key = "crm_summary") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryChipCard(
                    label = "Members",
                    value = customers.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                SummaryChipCard(
                    label = "Loyalty Pts",
                    value = totalLoyaltyPoints.toString(),
                    modifier = Modifier.weight(1f)
                )
                SummaryChipCard(
                    label = "Member Spend",
                    value = BillingEngine.formatRupees(totalCustomerSpend),
                    modifier = Modifier.weight(1.3f)
                )
            }
        }

        item(key = "crm_search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search customer name or 10-digit mobile...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item(key = "crm_empty") {
                EmptyOperationsCard(
                    title = "No Customer Profiles Yet",
                    subtitle = "Enter a guest's 10-digit mobile number on the Order Desk to track visits, spending, and loyalty points (1 pt per ₹100)."
                )
            }
        } else {
            items(items = filtered, key = { it.mobile }) { customer ->
                Card(
                    onClick = { inspectingCustomer = customer },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_card_${customer.mobile}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${customer.mobile} • ${customer.orderCount} orders",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Last visit: ${customer.lastOrderAtFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = BillingEngine.formatRupees(customer.totalSpent),
                                style = MonoPriceStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Loyalty,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${customer.loyaltyPoints} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingCustomer?.let { profile ->
        val customerBills = remember(bills, profile.mobile) {
            bills.filter { it.customerMobile == profile.mobile }
        }
        Dialog(onDismissRequest = { inspectingCustomer = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${profile.mobile} • ${profile.loyaltyPoints} Loyalty Points", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { inspectingCustomer = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close customer history")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (customerBills.isEmpty()) {
                        Text("No invoices linked yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        customerBills.take(8).forEach { bill ->
                            Surface(
                                onClick = {
                                    inspectingCustomer = null
                                    onInspectBill(bill)
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(bill.billNumber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(bill.timestampFormatted, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = BillingEngine.formatRupees(bill.summary.grandTotal),
                                        style = MonoPriceStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryChipCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MonoPriceStyle, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyOperationsCard(title: String, subtitle: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
