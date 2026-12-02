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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.BillingEngine
import com.example.billing.CafeTableState
import com.example.billing.CompletedBill
import com.example.billing.TableStatus
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

@Composable
fun TableManagementScreen(
    tableStates: List<CafeTableState>,
    selectedTableCode: String,
    bills: List<CompletedBill>,
    onStartOrderForTable: (tableCode: String, guestNameHint: String) -> Unit,
    onInspectBill: (CompletedBill) -> Unit,
    onReserveTable: (tableCode: String, guestNote: String) -> Unit,
    onReleaseReservedTable: (tableCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<TableStatus?>(null) }
    var reservingTable by remember { mutableStateOf<CafeTableState?>(null) }
    var reservationNoteInput by remember { mutableStateOf("") }

    val availableCount = remember(tableStates) { tableStates.count { it.status == TableStatus.AVAILABLE } }
    val occupiedCount = remember(tableStates) { tableStates.count { it.status == TableStatus.OCCUPIED } }
    val reservedCount = remember(tableStates) { tableStates.count { it.status == TableStatus.RESERVED } }

    val filteredTables = remember(tableStates, statusFilter) {
        if (statusFilter == null) tableStates
        else tableStates.filter { it.status == statusFilter }
    }
    val groupedByZone = remember(filteredTables) {
        filteredTables.groupBy { it.zone }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 1040.dp -> 4
            maxWidth >= 680.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("table_management_grid")
        ) {
            item(key = "tables_header", span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Floor & Table Management",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Select a table to start billing, manage reservations, or settle occupied checks",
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
                                text = "Active: $selectedTableCode",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Filter Chips (scrollable LazyRow so narrow phones never overflow horizontally)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "filter_all") {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("All (${tableStates.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("tables_filter_all")
                            )
                        }
                        item(key = "filter_available") {
                            FilterChip(
                                selected = statusFilter == TableStatus.AVAILABLE,
                                onClick = { statusFilter = TableStatus.AVAILABLE },
                                label = { Text("Available ($availableCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("tables_filter_available")
                            )
                        }
                        item(key = "filter_occupied") {
                            FilterChip(
                                selected = statusFilter == TableStatus.OCCUPIED,
                                onClick = { statusFilter = TableStatus.OCCUPIED },
                                label = { Text("Occupied ($occupiedCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("tables_filter_occupied")
                            )
                        }
                        item(key = "filter_reserved") {
                            FilterChip(
                                selected = statusFilter == TableStatus.RESERVED,
                                onClick = { statusFilter = TableStatus.RESERVED },
                                label = { Text("Reserved ($reservedCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier.testTag("tables_filter_reserved")
                            )
                        }
                    }
                }
            }

            if (filteredTables.isEmpty()) {
                item(key = "tables_empty", span = { GridItemSpan(columns) }) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableRestaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No ${statusFilter?.label?.lowercase().orEmpty()} tables",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedButton(
                                onClick = { statusFilter = null },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Show All Tables")
                            }
                        }
                    }
                }
            } else {
                groupedByZone.forEach { (zoneName, zoneTables) ->
                    item(key = "zone_$zoneName", span = { GridItemSpan(columns) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = zoneName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    items(
                        items = zoneTables,
                        key = { it.code }
                    ) { table ->
                        val activeBill = remember(table.activeBillNumber, bills) {
                            table.activeBillNumber?.let { num -> bills.firstOrNull { it.billNumber == num } }
                        }
                        FloorTableCard(
                            table = table,
                            isCurrentBillingTable = table.code == selectedTableCode,
                            onPrimaryAction = {
                                when (table.status) {
                                    TableStatus.AVAILABLE -> onStartOrderForTable(table.code, "")
                                    TableStatus.RESERVED -> {
                                        onReleaseReservedTable(table.code)
                                        onStartOrderForTable(table.code, table.reservationNote)
                                    }
                                    TableStatus.OCCUPIED -> {
                                        if (activeBill != null) {
                                            onInspectBill(activeBill)
                                        } else {
                                            onStartOrderForTable(table.code, table.activeGuestName)
                                        }
                                    }
                                }
                            },
                            onSecondaryAction = {
                                when (table.status) {
                                    TableStatus.AVAILABLE -> {
                                        reservingTable = table
                                        reservationNoteInput = ""
                                    }
                                    TableStatus.RESERVED -> onReleaseReservedTable(table.code)
                                    TableStatus.OCCUPIED -> onStartOrderForTable(table.code, table.activeGuestName)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    reservingTable?.let { target ->
        AlertDialog(
            onDismissRequest = { reservingTable = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Reserve Table ${target.code}",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.zone} • ${target.seats} Seats",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reservationNoteInput,
                        onValueChange = { reservationNoteInput = it.take(50) },
                        label = { Text("Guest Name / Time Note") },
                        placeholder = { Text("e.g. Sharma Family • 7:30 PM") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reserve_table_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReserveTable(target.code, reservationNoteInput)
                        reservingTable = null
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_reserve_table_button")
                ) {
                    Text("Mark Reserved")
                }
            },
            dismissButton = {
                TextButton(onClick = { reservingTable = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FloorTableCard(
    table: CafeTableState,
    isCurrentBillingTable: Boolean,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit
) {
    val extended = CafeTheme.extended
    val statusAccent: Color = when (table.status) {
        TableStatus.AVAILABLE -> extended.vegIndicator
        TableStatus.OCCUPIED -> MaterialTheme.colorScheme.primary
        TableStatus.RESERVED -> MaterialTheme.colorScheme.tertiary
    }
    val statusChipBg: Color = when (table.status) {
        TableStatus.AVAILABLE -> MaterialTheme.colorScheme.secondaryContainer
        TableStatus.OCCUPIED -> MaterialTheme.colorScheme.primaryContainer
        TableStatus.RESERVED -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val statusChipFg: Color = when (table.status) {
        TableStatus.AVAILABLE -> MaterialTheme.colorScheme.onSecondaryContainer
        TableStatus.OCCUPIED -> MaterialTheme.colorScheme.onPrimaryContainer
        TableStatus.RESERVED -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val borderColor = if (isCurrentBillingTable) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        onClick = onPrimaryAction,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isCurrentBillingTable) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floor_table_card_${table.code}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Crisp 3dp top status indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(statusAccent)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = table.code,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = statusChipBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusAccent)
                            )
                            Text(
                                text = table.status.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusChipFg
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${table.seats} Seats",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live status details
                when (table.status) {
                    TableStatus.AVAILABLE -> {
                        Text(
                            text = "Ready for guests",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TableStatus.OCCUPIED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = table.activeGuestName.ifBlank { "Dine-In Guest" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (table.activeBillTotal > 0.0) {
                                    "${BillingEngine.formatRupees(table.activeBillTotal)} • ${table.activeItemCount} items"
                                } else {
                                    "${table.activeKotCount} active KOT"
                                },
                                style = MonoPriceStyle,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TableStatus.RESERVED -> {
                        Text(
                            text = table.reservationNote.ifBlank { "Reserved" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Practical Table Controls
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (table.status == TableStatus.OCCUPIED) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (table.status == TableStatus.OCCUPIED) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("table_primary_action_${table.code}")
                    ) {
                        Icon(
                            imageVector = when (table.status) {
                                TableStatus.OCCUPIED -> Icons.Filled.ReceiptLong
                                TableStatus.RESERVED -> Icons.Filled.EventAvailable
                                TableStatus.AVAILABLE -> Icons.Filled.PointOfSale
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (table.status) {
                                TableStatus.AVAILABLE -> "Start Order"
                                TableStatus.RESERVED -> "Seat & Order"
                                TableStatus.OCCUPIED -> "Open Bill"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
                        onClick = onSecondaryAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("table_secondary_action_${table.code}")
                    ) {
                        if (table.status == TableStatus.AVAILABLE) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = when (table.status) {
                                TableStatus.AVAILABLE -> "Reserve"
                                TableStatus.RESERVED -> "Release"
                                TableStatus.OCCUPIED -> "Add Items"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
