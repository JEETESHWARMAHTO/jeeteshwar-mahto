package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.KitchenOrderStatus
import com.example.billing.KitchenOrderTicket
import com.example.billing.OrderType
import com.example.ui.components.FoodTypeIndicator
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

@Composable
fun KitchenDisplayScreen(
    tickets: List<KitchenOrderTicket>,
    onAdvanceStatus: (kotId: String, nextStatus: KitchenOrderStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStatusFilter by remember { mutableStateOf<KitchenOrderStatus?>(null) }

    val preparingCount = remember(tickets) { tickets.count { it.status == KitchenOrderStatus.PREPARING } }
    val readyCount = remember(tickets) { tickets.count { it.status == KitchenOrderStatus.READY } }
    val completedCount = remember(tickets) { tickets.count { it.status == KitchenOrderStatus.COMPLETED } }

    val displayedTickets = remember(tickets, selectedStatusFilter) {
        if (selectedStatusFilter == null) {
            tickets.sortedWith(
                compareBy<KitchenOrderTicket> {
                    when (it.status) {
                        KitchenOrderStatus.PREPARING -> 0
                        KitchenOrderStatus.READY -> 1
                        KitchenOrderStatus.COMPLETED -> 2
                    }
                }.thenByDescending { it.createdAtMillis }
            )
        } else {
            tickets.filter { it.status == selectedStatusFilter }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 1040.dp -> 3
            maxWidth >= 660.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("kitchen_display_grid")
        ) {
            item(key = "kds_header", span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kitchen Display",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Live kitchen order tickets — Preparing, Ready & Completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${preparingCount + readyCount} Active",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Scrollable filter bar to guarantee zero horizontal clipping on narrow screens
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "kds_all") {
                            FilterChip(
                                selected = selectedStatusFilter == null,
                                onClick = { selectedStatusFilter = null },
                                label = { Text("All (${tickets.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("kds_filter_all")
                            )
                        }
                        item(key = "kds_prep") {
                            FilterChip(
                                selected = selectedStatusFilter == KitchenOrderStatus.PREPARING,
                                onClick = { selectedStatusFilter = KitchenOrderStatus.PREPARING },
                                label = { Text("Preparing ($preparingCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("kds_filter_preparing")
                            )
                        }
                        item(key = "kds_ready") {
                            FilterChip(
                                selected = selectedStatusFilter == KitchenOrderStatus.READY,
                                onClick = { selectedStatusFilter = KitchenOrderStatus.READY },
                                label = { Text("Ready ($readyCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("kds_filter_ready")
                            )
                        }
                        item(key = "kds_done") {
                            FilterChip(
                                selected = selectedStatusFilter == KitchenOrderStatus.COMPLETED,
                                onClick = { selectedStatusFilter = KitchenOrderStatus.COMPLETED },
                                label = { Text("Completed ($completedCount)") },
                                modifier = Modifier.testTag("kds_filter_completed")
                            )
                        }
                    }
                }
            }

            if (displayedTickets.isEmpty()) {
                item(key = "kds_empty", span = { GridItemSpan(columns) }) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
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
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "Kitchen Queue is Clear",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Confirmed orders from the Billing desk automatically appear here with item quantities and customizations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayedTickets,
                    key = { it.kotId }
                ) { ticket ->
                    KitchenTicketCard(
                        ticket = ticket,
                        onAdvanceStatus = onAdvanceStatus
                    )
                }
            }
        }
    }
}

@Composable
private fun KitchenTicketCard(
    ticket: KitchenOrderTicket,
    onAdvanceStatus: (kotId: String, nextStatus: KitchenOrderStatus) -> Unit
) {
    val extended = CafeTheme.extended
    val statusAccent = when (ticket.status) {
        KitchenOrderStatus.PREPARING -> MaterialTheme.colorScheme.primary
        KitchenOrderStatus.READY -> extended.vegIndicator
        KitchenOrderStatus.COMPLETED -> MaterialTheme.colorScheme.outline
    }
    val statusContainerColor = when (ticket.status) {
        KitchenOrderStatus.PREPARING -> MaterialTheme.colorScheme.primaryContainer
        KitchenOrderStatus.READY -> MaterialTheme.colorScheme.secondaryContainer
        KitchenOrderStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusTextColor = when (ticket.status) {
        KitchenOrderStatus.PREPARING -> MaterialTheme.colorScheme.onPrimaryContainer
        KitchenOrderStatus.READY -> MaterialTheme.colorScheme.onSecondaryContainer
        KitchenOrderStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val elapsedLabel = remember(ticket.createdAtMillis, ticket.status) {
        if (ticket.createdAtMillis <= 0L) ""
        else {
            val mins = ((System.currentTimeMillis() - ticket.createdAtMillis) / 60_000L).coerceAtLeast(0L)
            if (mins == 0L) "Just now" else "${mins}m ago"
        }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kot_card_${ticket.kotId}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Crisp 3dp top status indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(statusAccent)
            )

            // Clean KOT Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${ticket.kotId} • ${ticket.billNumber}",
                        style = MonoPriceStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (ticket.orderType == OrderType.DINE_IN) {
                                Icons.Filled.Restaurant
                            } else {
                                Icons.Filled.ShoppingBag
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (ticket.orderType == OrderType.DINE_IN) {
                                "Table ${ticket.tableLabel} • ${ticket.customerName}"
                            } else {
                                "Takeaway • ${ticket.customerName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = statusContainerColor,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = ticket.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Order time + elapsed strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = ticket.createdAtFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (elapsedLabel.isNotBlank() && ticket.status != KitchenOrderStatus.COMPLETED) {
                    Text(
                        text = elapsedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusAccent
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Dish Items Checklist
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ticket.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${item.quantity}×",
                                    style = MonoPriceStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FoodTypeIndicator(foodType = item.foodType)
                                    val portionSuffix = if (item.portionLabel.isNotBlank() && !item.portionLabel.equals("Regular", true)) {
                                        " (${item.portionLabel})"
                                    } else ""
                                    Text(
                                        text = "${item.itemName}$portionSuffix",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (item.addOnsSummary.isNotBlank()) {
                                    Text(
                                        text = "+ ${item.addOnsSummary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 21.dp, top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Practical Status Progression Button
                when (ticket.status) {
                    KitchenOrderStatus.PREPARING -> {
                        Button(
                            onClick = { onAdvanceStatus(ticket.kotId, KitchenOrderStatus.READY) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("kot_mark_ready_${ticket.kotId}")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Ready", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    KitchenOrderStatus.READY -> {
                        Button(
                            onClick = { onAdvanceStatus(ticket.kotId, KitchenOrderStatus.COMPLETED) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("kot_mark_completed_${ticket.kotId}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Completed", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    KitchenOrderStatus.COMPLETED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Completed • ${ticket.updatedAtFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
