package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.BillLifecycleStatus
import com.example.billing.BillingEngine
import com.example.billing.BillingUiState
import com.example.billing.CafeTableState
import com.example.billing.CompletedBill
import com.example.billing.OrderType
import com.example.billing.PaymentStatus
import com.example.billing.TableStatus
import com.example.security.ActiveSession
import com.example.security.UserRole
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.MonoTotalStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PosDashboardScreen(
    session: ActiveSession,
    uiState: BillingUiState,
    onOpenNewOrder: () -> Unit,
    onOpenTables: () -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSettings: () -> Unit,
    onInspectBill: (CompletedBill) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDateKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val todayDisplay = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
    }
    val todaySnapshot = remember(uiState.billHistory, uiState.kitchenOrders, uiState.shiftStats, todayDateKey) {
        uiState.computeTodaySnapshot(todayDateKey)
    }
    val tableStates = remember(uiState.billHistory, uiState.kitchenOrders, uiState.reservedTables) {
        uiState.computeTableStates()
    }
    val availableTablesCount = remember(tableStates) { tableStates.count { it.status == TableStatus.AVAILABLE } }
    val occupiedTablesCount = remember(tableStates) { tableStates.count { it.status == TableStatus.OCCUPIED } }
    val reservedTablesCount = remember(tableStates) { tableStates.count { it.status == TableStatus.RESERVED } }
    val lowStockCount = remember(uiState.ingredients) { uiState.ingredients.count { it.isLowStock } }
    val recentOrders = remember(uiState.billHistory) { uiState.billHistory.take(6) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("pos_dashboard_list")
        ) {
            // 1. Clean Commercial Shift Header
            item(key = "dashboard_header") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_jeeteshwar_logo),
                                contentDescription = stringResource(R.string.cd_cafe_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = uiState.settings.cafeName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$todayDisplay • ${session.role.label} (${session.username})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = onOpenNewOrder,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_new_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New Order",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 2. Four Core Live KPI Cards (Today's Sales, Total Orders, Pending Orders, Revenue)
            item(key = "dashboard_kpis") {
                val extended = CafeTheme.extended
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardMetricCard(
                            label = "Today's Sales",
                            value = BillingEngine.formatRupees(todaySnapshot.todayCollectedSales),
                            caption = "${todaySnapshot.todayTotalOrders} orders today",
                            icon = Icons.Filled.PointOfSale,
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_today_sales")
                        )
                        DashboardMetricCard(
                            label = "Total Orders",
                            value = uiState.shiftStats.billCount.toString(),
                            caption = "${uiState.shiftStats.totalItemsSold} dishes billed",
                            icon = Icons.Filled.ReceiptLong,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_orders")
                        )
                        DashboardMetricCard(
                            label = "Pending Orders",
                            value = todaySnapshot.totalPendingOrders.toString(),
                            caption = "${todaySnapshot.pendingUnpaidBills} unpaid • ${todaySnapshot.pendingKitchenOrders} kitchen",
                            icon = Icons.Filled.Schedule,
                            valueColor = if (todaySnapshot.totalPendingOrders > 0) extended.unpaidBadgeText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_pending_orders")
                        )
                        DashboardMetricCard(
                            label = "Collected Revenue",
                            value = BillingEngine.formatRupees(todaySnapshot.totalCollectedRevenue),
                            caption = "${uiState.shiftStats.paidBillCount} paid bills",
                            icon = Icons.Filled.AccountBalanceWallet,
                            valueColor = extended.paidBadgeText,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_collected_revenue")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardMetricCard(
                                label = "Today's Sales",
                                value = BillingEngine.formatRupees(todaySnapshot.todayCollectedSales),
                                caption = "${todaySnapshot.todayTotalOrders} orders today",
                                icon = Icons.Filled.PointOfSale,
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_today_sales")
                            )
                            DashboardMetricCard(
                                label = "Total Orders",
                                value = uiState.shiftStats.billCount.toString(),
                                caption = "${uiState.shiftStats.totalItemsSold} dishes billed",
                                icon = Icons.Filled.ReceiptLong,
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_orders")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardMetricCard(
                                label = "Pending Orders",
                                value = todaySnapshot.totalPendingOrders.toString(),
                                caption = "${todaySnapshot.pendingUnpaidBills} unpaid • ${todaySnapshot.pendingKitchenOrders} kitchen",
                                icon = Icons.Filled.Schedule,
                                valueColor = if (todaySnapshot.totalPendingOrders > 0) extended.unpaidBadgeText else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_pending_orders")
                            )
                            DashboardMetricCard(
                                label = "Collected Revenue",
                                value = BillingEngine.formatRupees(todaySnapshot.totalCollectedRevenue),
                                caption = "${uiState.shiftStats.paidBillCount} paid bills",
                                icon = Icons.Filled.AccountBalanceWallet,
                                valueColor = extended.paidBadgeText,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_collected_revenue")
                            )
                        }
                    }
                }
            }

            // 3. Floor Occupancy Snapshot + Quick Navigation Actions
            item(key = "dashboard_floor_and_actions") {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        FloorSummaryCard(
                            availableCount = availableTablesCount,
                            occupiedCount = occupiedTablesCount,
                            reservedCount = reservedTablesCount,
                            occupiedTables = tableStates.filter { it.status == TableStatus.OCCUPIED }.take(4),
                            onOpenTables = onOpenTables,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionsCard(
                            activeKitchenCount = todaySnapshot.pendingKitchenOrders,
                            unpaidCount = todaySnapshot.pendingUnpaidBills,
                            lowStockCount = lowStockCount,
                            isAdmin = session.role == UserRole.ADMIN,
                            onOpenNewOrder = onOpenNewOrder,
                            onOpenTables = onOpenTables,
                            onOpenKitchen = onOpenKitchen,
                            onOpenReports = onOpenReports,
                            onOpenInventory = onOpenInventory,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FloorSummaryCard(
                            availableCount = availableTablesCount,
                            occupiedCount = occupiedTablesCount,
                            reservedCount = reservedTablesCount,
                            occupiedTables = tableStates.filter { it.status == TableStatus.OCCUPIED }.take(4),
                            onOpenTables = onOpenTables,
                            modifier = Modifier.fillMaxWidth()
                        )
                        QuickActionsCard(
                            activeKitchenCount = todaySnapshot.pendingKitchenOrders,
                            unpaidCount = todaySnapshot.pendingUnpaidBills,
                            lowStockCount = lowStockCount,
                            isAdmin = session.role == UserRole.ADMIN,
                            onOpenNewOrder = onOpenNewOrder,
                            onOpenTables = onOpenTables,
                            onOpenKitchen = onOpenKitchen,
                            onOpenReports = onOpenReports,
                            onOpenInventory = onOpenInventory,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 4. Recent Live Orders Header
            item(key = "recent_orders_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Recent Orders",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any order to view thermal receipt or settle payment",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.billHistory.isNotEmpty()) {
                        TextButton(
                            onClick = onOpenReports,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_view_all_orders")
                        ) {
                            Text("All Reports")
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

            // 5. Recent Live Orders or Clean Empty State
            if (recentOrders.isEmpty()) {
                item(key = "recent_orders_empty") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No orders recorded yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Start a Dine-In or Takeaway order from the Billing desk. Sales, table status, and kitchen tickets update automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onOpenNewOrder,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_start_first_order")
                            ) {
                                Text("Open Billing Desk")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = recentOrders,
                    key = { it.billNumber }
                ) { bill ->
                    DashboardOrderRow(
                        bill = bill,
                        onClick = { onInspectBill(bill) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MonoTotalStyle,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FloorSummaryCard(
    availableCount: Int,
    occupiedCount: Int,
    reservedCount: Int,
    occupiedTables: List<CafeTableState>,
    onOpenTables: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = CafeTheme.extended
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TableRestaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Dining Floor Status",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = onOpenTables,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_open_floor_button")
                ) {
                    Text("Floor Plan")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCountPill(
                    label = "Available",
                    count = availableCount,
                    dotColor = extended.vegIndicator,
                    modifier = Modifier.weight(1f)
                )
                StatusCountPill(
                    label = "Occupied",
                    count = occupiedCount,
                    dotColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatusCountPill(
                    label = "Reserved",
                    count = reservedCount,
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (occupiedTables.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    occupiedTables.forEach { table ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${table.code} • ${table.activeGuestName.ifBlank { "Dine-In" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (table.activeBillTotal > 0.0) {
                                    BillingEngine.formatRupees(table.activeBillTotal)
                                } else {
                                    "${table.activeKotCount} KOT"
                                },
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

@Composable
private fun StatusCountPill(
    label: String,
    count: Int,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = count.toString(),
                style = MonoPriceStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickActionsCard(
    activeKitchenCount: Int,
    unpaidCount: Int,
    lowStockCount: Int,
    isAdmin: Boolean,
    onOpenNewOrder: () -> Unit,
    onOpenTables: () -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Operations",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    label = "Billing Desk",
                    subtitle = "Create order",
                    icon = Icons.Filled.PointOfSale,
                    onClick = onOpenNewOrder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_billing")
                )
                QuickActionTile(
                    label = "Tables",
                    subtitle = "Floor plan",
                    icon = Icons.Filled.TableRestaurant,
                    onClick = onOpenTables,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_tables")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    label = "Kitchen KDS",
                    subtitle = if (activeKitchenCount > 0) "$activeKitchenCount active" else "All clear",
                    icon = Icons.Filled.SoupKitchen,
                    onClick = onOpenKitchen,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_kitchen")
                )
                QuickActionTile(
                    label = "Sales & Bills",
                    subtitle = if (unpaidCount > 0) "$unpaidCount unpaid" else "Reports",
                    icon = Icons.Filled.Analytics,
                    onClick = onOpenReports,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_reports")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    label = "Inventory",
                    subtitle = if (lowStockCount > 0) "$lowStockCount low stock" else "Stock & CRM",
                    icon = Icons.Filled.Inventory2,
                    onClick = onOpenInventory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_inventory")
                )
                if (isAdmin) {
                    QuickActionTile(
                        label = "Settings",
                        subtitle = "Menu & GST",
                        icon = Icons.Filled.Tune,
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_settings")
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardOrderRow(
    bill: CompletedBill,
    onClick: () -> Unit
) {
    val extended = CafeTheme.extended
    val isPaid = bill.paymentStatus == PaymentStatus.PAID && bill.billStatus == BillLifecycleStatus.ACTIVE
    val statusBg = when {
        bill.billStatus != BillLifecycleStatus.ACTIVE -> MaterialTheme.colorScheme.surfaceVariant
        isPaid -> extended.paidBadgeBg
        else -> extended.unpaidBadgeBg
    }
    val statusFg = when {
        bill.billStatus != BillLifecycleStatus.ACTIVE -> MaterialTheme.colorScheme.onSurfaceVariant
        isPaid -> extended.paidBadgeText
        else -> extended.unpaidBadgeText
    }
    val statusText = when {
        bill.billStatus != BillLifecycleStatus.ACTIVE -> bill.billStatus.label
        isPaid -> "Paid • ${bill.paymentRecord?.method?.label ?: ""}".trimEnd(' ', '•')
        else -> "Unpaid"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_order_${bill.billNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = bill.billNumber,
                        style = MonoPriceStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                val modeText = if (bill.orderType == OrderType.DINE_IN) {
                    "Table ${bill.tableLabel}"
                } else {
                    "Takeaway"
                }
                Text(
                    text = "${bill.customerName} • $modeText • ${bill.summary.totalItemCount} items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BillingEngine.formatRupees(bill.summary.grandTotal),
                    style = MonoPriceStyle,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = bill.timestampFormatted.substringAfter(", ").ifBlank { bill.displayDate },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
