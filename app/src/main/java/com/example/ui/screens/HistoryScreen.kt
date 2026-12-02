package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.AdvancedAnalyticsReport
import com.example.billing.AnalyticsPeriod
import com.example.billing.BillLifecycleStatus
import com.example.billing.BillingEngine
import com.example.billing.CompletedBill
import com.example.billing.DateSalesRecord
import com.example.billing.ExpenseCategory
import com.example.billing.ExpenseRecord
import com.example.billing.OrderType
import com.example.billing.PaymentStatus
import com.example.billing.ShiftStats
import com.example.ui.components.shareReceiptText
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.MonoTotalStyle

private const val HISTORY_PAGE_SIZE = 25

@Composable
fun HistoryScreen(
    bills: List<CompletedBill>,
    shiftStats: ShiftStats,
    analyticsReport: AdvancedAnalyticsReport,
    selectedAnalyticsPeriod: AnalyticsPeriod,
    expenses: List<ExpenseRecord>,
    canViewAnalytics: Boolean,
    isAdmin: Boolean,
    selectedDateFilter: String?,
    selectedPaymentFilter: PaymentStatus?,
    onSelectAnalyticsPeriod: (AnalyticsPeriod) -> Unit,
    onAddExpense: (ExpenseCategory, String, Double) -> Boolean,
    onDeleteExpense: (String) -> Unit,
    onMergeUnpaidBills: (List<String>, String) -> Unit,
    onSelectDateFilter: (String?) -> Unit,
    onSelectPaymentFilter: (PaymentStatus?) -> Unit,
    onInspectBill: (CompletedBill) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchBillQuery by remember { mutableStateOf("") }
    var visibleBillLimit by remember(selectedDateFilter, selectedPaymentFilter, searchBillQuery) {
        mutableIntStateOf(HISTORY_PAGE_SIZE)
    }

    val unpaidDineInBills = remember(bills) {
        bills.filter {
            it.billStatus == BillLifecycleStatus.ACTIVE &&
                it.paymentStatus == PaymentStatus.UNPAID &&
                it.orderType == OrderType.DINE_IN
        }
    }

    val filteredBills = remember(bills, selectedDateFilter, selectedPaymentFilter, searchBillQuery) {
        val needle = searchBillQuery.trim().lowercase()
        bills.filter { bill ->
            val dateMatch = selectedDateFilter == null || bill.dateKey == selectedDateFilter
            val paymentMatch = selectedPaymentFilter == null || bill.paymentStatus == selectedPaymentFilter
            val queryMatch = needle.isEmpty() ||
                bill.billNumber.lowercase().contains(needle) ||
                bill.customerName.lowercase().contains(needle) ||
                bill.customerMobile.contains(needle) ||
                bill.tableLabel.lowercase().contains(needle)
            dateMatch && paymentMatch && queryMatch
        }
    }

    val pagedBills = remember(filteredBills, visibleBillLimit) {
        if (filteredBills.size <= visibleBillLimit) filteredBills
        else filteredBills.take(visibleBillLimit)
    }
    val remainingCount = (filteredBills.size - pagedBills.size).coerceAtLeast(0)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val billColumns = if (maxWidth >= 780.dp) 2 else 1
        val isWideKpi = maxWidth >= 640.dp

        LazyVerticalGrid(
            columns = GridCells.Fixed(billColumns),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("bill_history_grid")
        ) {
            item(key = "history_header", span = { GridItemSpan(billColumns) }, contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.history_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Verified Financial KPIs (Collected Paid Revenue vs Pending Unpaid)
            item(key = "shift_kpis", span = { GridItemSpan(billColumns) }, contentType = "kpi_row") {
                if (isWideKpi) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            title = stringResource(R.string.kpi_collected_revenue),
                            value = BillingEngine.formatRupees(shiftStats.collectedRevenue),
                            subtitle = "${shiftStats.paidBillCount} paid",
                            icon = Icons.Filled.AccountBalanceWallet,
                            valueColor = CafeTheme.extended.paidBadgeText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = stringResource(R.string.kpi_pending_dues),
                            value = BillingEngine.formatRupees(shiftStats.pendingRevenue),
                            subtitle = "${shiftStats.unpaidBillCount} unpaid",
                            icon = Icons.Filled.Schedule,
                            valueColor = CafeTheme.extended.unpaidBadgeText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = stringResource(R.string.kpi_total_orders),
                            value = shiftStats.billCount.toString(),
                            subtitle = "${shiftStats.totalItemsSold} items",
                            icon = Icons.Filled.ReceiptLong,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = stringResource(R.string.kpi_avg_bill),
                            value = BillingEngine.formatRupees(shiftStats.averagePaidBill),
                            subtitle = "per paid order",
                            icon = Icons.Filled.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = stringResource(R.string.kpi_collected_revenue),
                                value = BillingEngine.formatRupees(shiftStats.collectedRevenue),
                                subtitle = "${shiftStats.paidBillCount} paid",
                                icon = Icons.Filled.AccountBalanceWallet,
                                valueColor = CafeTheme.extended.paidBadgeText,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = stringResource(R.string.kpi_pending_dues),
                                value = BillingEngine.formatRupees(shiftStats.pendingRevenue),
                                subtitle = "${shiftStats.unpaidBillCount} unpaid",
                                icon = Icons.Filled.Schedule,
                                valueColor = CafeTheme.extended.unpaidBadgeText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = stringResource(R.string.kpi_total_orders),
                                value = shiftStats.billCount.toString(),
                                subtitle = "${shiftStats.totalItemsSold} items",
                                icon = Icons.Filled.ReceiptLong,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = stringResource(R.string.kpi_avg_bill),
                                value = BillingEngine.formatRupees(shiftStats.averagePaidBill),
                                subtitle = "per paid order",
                                icon = Icons.Filled.TrendingUp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Payment Method Breakdown (Cash / UPI / Card)
            item(key = "payment_breakdown", span = { GridItemSpan(billColumns) }, contentType = "payment_breakdown") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.section_payment_breakdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethodStatTile(
                                label = "Cash",
                                amount = BillingEngine.formatRupees(shiftStats.cashRevenue),
                                icon = Icons.Filled.Payments,
                                modifier = Modifier.weight(1f)
                            )
                            PaymentMethodStatTile(
                                label = "UPI",
                                amount = BillingEngine.formatRupees(shiftStats.upiRevenue),
                                icon = Icons.Filled.QrCode2,
                                modifier = Modifier.weight(1f)
                            )
                            PaymentMethodStatTile(
                                label = "Card",
                                amount = BillingEngine.formatRupees(shiftStats.cardRevenue),
                                icon = Icons.Filled.CreditCard,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Advanced Analytics (Daily/Weekly/Monthly, Profit & Expense, Veg vs Non-Veg, Bestsellers)
            if (canViewAnalytics) {
                item(key = "analytics_period_selector", span = { GridItemSpan(billColumns) }, contentType = "analytics_period") {
                    AnalyticsPeriodSelector(
                        selectedPeriod = selectedAnalyticsPeriod,
                        onSelectPeriod = onSelectAnalyticsPeriod
                    )
                }
                item(key = "profit_expense_card", span = { GridItemSpan(billColumns) }, contentType = "profit_expense") {
                    ProfitExpenseCard(
                        report = analyticsReport,
                        expenses = expenses,
                        isAdmin = isAdmin,
                        onAddExpense = onAddExpense,
                        onDeleteExpense = onDeleteExpense
                    )
                }
                item(key = "veg_nonveg_sales_card", span = { GridItemSpan(billColumns) }, contentType = "veg_nonveg") {
                    VegVsNonVegSalesCard(report = analyticsReport)
                }
                item(key = "bestsellers_card", span = { GridItemSpan(billColumns) }, contentType = "bestsellers") {
                    BestsellersLeaderboardCard(report = analyticsReport)
                }
            }

            // Merge Active Unpaid Dine-In Bills Bar
            if (unpaidDineInBills.size >= 2) {
                item(key = "merge_unpaid_bar", span = { GridItemSpan(billColumns) }, contentType = "merge_bar") {
                    MergeUnpaidBillsBar(
                        unpaidDineInBills = unpaidDineInBills,
                        onMergeBills = onMergeUnpaidBills
                    )
                }
            }

            // Date-Wise Sales Records
            if (shiftStats.dateWiseSales.isNotEmpty()) {
                item(key = "date_wise_sales", span = { GridItemSpan(billColumns) }, contentType = "date_sales") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.section_date_wise_sales),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(
                                items = shiftStats.dateWiseSales,
                                key = { it.dateKey },
                                contentType = { "date_card" }
                            ) { record ->
                                DateSalesCard(
                                    record = record,
                                    selected = selectedDateFilter == record.dateKey,
                                    onClick = {
                                        onSelectDateFilter(
                                            if (selectedDateFilter == record.dateKey) null else record.dateKey
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search & Payment Status Filter Chips
            if (bills.isNotEmpty()) {
                item(key = "payment_filters", span = { GridItemSpan(billColumns) }, contentType = "filter_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchBillQuery,
                            onValueChange = { searchBillQuery = it.take(40) },
                            placeholder = { Text("Search bill no, guest, or table…") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                if (searchBillQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchBillQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "filter_all", contentType = "status_chip") {
                                FilterChip(
                                    selected = selectedPaymentFilter == null && selectedDateFilter == null && searchBillQuery.isEmpty(),
                                    onClick = {
                                        onSelectPaymentFilter(null)
                                        onSelectDateFilter(null)
                                        searchBillQuery = ""
                                    },
                                    label = { Text("All Bills (${bills.size})") },
                                    modifier = Modifier.testTag("history_filter_all")
                                )
                            }
                            item(key = "filter_paid", contentType = "status_chip") {
                                FilterChip(
                                    selected = selectedPaymentFilter == PaymentStatus.PAID,
                                    onClick = {
                                        onSelectPaymentFilter(
                                            if (selectedPaymentFilter == PaymentStatus.PAID) null else PaymentStatus.PAID
                                        )
                                    },
                                    label = { Text("Paid (${shiftStats.paidBillCount})") },
                                    modifier = Modifier.testTag("history_filter_paid")
                                )
                            }
                            item(key = "filter_unpaid", contentType = "status_chip") {
                                FilterChip(
                                    selected = selectedPaymentFilter == PaymentStatus.UNPAID,
                                    onClick = {
                                        onSelectPaymentFilter(
                                            if (selectedPaymentFilter == PaymentStatus.UNPAID) null else PaymentStatus.UNPAID
                                        )
                                    },
                                    label = { Text("Unpaid (${shiftStats.unpaidBillCount})") },
                                    modifier = Modifier.testTag("history_filter_unpaid")
                                )
                            }
                        }
                    }
                }
            }

            if (filteredBills.isEmpty()) {
                item(key = "empty_history", span = { GridItemSpan(billColumns) }, contentType = "empty_state") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_history_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_history_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = pagedBills,
                    key = { it.billNumber },
                    contentType = { "bill_card" }
                ) { bill ->
                    CompletedBillHistoryCard(
                        bill = bill,
                        onInspect = { onInspectBill(bill) },
                        onShare = { shareReceiptText(context, bill) }
                    )
                }

                if (remainingCount > 0) {
                    item(key = "load_more_bills", span = { GridItemSpan(billColumns) }, contentType = "load_more") {
                        OutlinedButton(
                            onClick = { visibleBillLimit += HISTORY_PAGE_SIZE },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("load_more_bills_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Load More Orders ($remainingCount remaining)",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MonoTotalStyle,
                color = valueColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentMethodStatTile(
    label: String,
    amount: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = amount,
                style = MonoPriceStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DateSalesCard(
    record: DateSalesRecord,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.testTag("date_sales_card_${record.dateKey}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = record.displayDate,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = BillingEngine.formatRupees(record.collectedRevenue),
                style = MonoPriceStyle,
                color = CafeTheme.extended.paidBadgeText
            )
            Text(
                text = "${record.paidOrders} paid • ${record.unpaidOrders} unpaid",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompletedBillHistoryCard(
    bill: CompletedBill,
    onInspect: () -> Unit,
    onShare: () -> Unit
) {
    val extended = CafeTheme.extended
    val isPaid = bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null
    val isActive = bill.billStatus == BillLifecycleStatus.ACTIVE

    val statusBg = when {
        bill.billStatus == BillLifecycleStatus.REFUNDED || bill.billStatus == BillLifecycleStatus.CANCELLED ->
            MaterialTheme.colorScheme.errorContainer
        bill.billStatus == BillLifecycleStatus.MERGED ->
            MaterialTheme.colorScheme.surfaceVariant
        isPaid -> extended.paidBadgeBg
        else -> extended.unpaidBadgeBg
    }
    val statusTextColor = when {
        bill.billStatus == BillLifecycleStatus.REFUNDED || bill.billStatus == BillLifecycleStatus.CANCELLED ->
            MaterialTheme.colorScheme.onErrorContainer
        bill.billStatus == BillLifecycleStatus.MERGED ->
            MaterialTheme.colorScheme.onSurfaceVariant
        isPaid -> extended.paidBadgeText
        else -> extended.unpaidBadgeText
    }
    val statusLabel = when {
        bill.billStatus != BillLifecycleStatus.ACTIVE -> bill.billStatus.label
        isPaid -> "Paid (${bill.paymentRecord!!.method.label})"
        else -> "Unpaid"
    }

    Card(
        onClick = onInspect,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_bill_card_${bill.billNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = bill.billNumber,
                            style = MonoPriceStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaid && isActive) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = statusTextColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor
                            )
                        }
                    }
                }

                Text(
                    text = BillingEngine.formatRupees(bill.summary.grandTotal),
                    style = MonoTotalStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val modeLabel = if (bill.orderType == OrderType.DINE_IN) {
                    "Dine-In (${bill.tableLabel})"
                } else {
                    "Takeaway"
                }
                Text(
                    text = "${bill.customerName} • $modeLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${bill.summary.totalItemCount} items • ${bill.timestampFormatted} • by ${bill.createdByUser}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (bill.statusReason.isNotBlank()) {
                    Text(
                        text = "${bill.billStatus.label}: ${bill.statusReason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isActive && !isPaid) {
                    Button(
                        onClick = onInspect,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("collect_payment_${bill.billNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_collect_payment),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onInspect,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inspect_bill_${bill.billNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_view_receipt),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("share_history_bill_${bill.billNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.btn_share_receipt),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
