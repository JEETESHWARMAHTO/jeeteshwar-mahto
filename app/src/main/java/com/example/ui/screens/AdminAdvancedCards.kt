package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.BillingEngine
import com.example.billing.CouponItem
import com.example.billing.StaffActivityLog
import com.example.security.InputSanitizer
import com.example.security.StaffPermissions
import com.example.security.UserRole
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

@Composable
fun CouponManagerCard(
    coupons: List<CouponItem>,
    onSaveCoupon: (code: String, description: String, isPercentage: Boolean, value: Double, minSubtotal: Double) -> Boolean,
    onToggleCouponActive: (code: String, isActive: Boolean) -> Unit,
    onDeleteCoupon: (code: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var codeInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var isPercentage by remember { mutableStateOf(true) }
    var valueText by remember { mutableStateOf("") }
    var minSubtotalText by remember { mutableStateOf("250") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Discount & Coupon Manager",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = InputSanitizer.sanitizePromoCode(it)
                        errorMsg = null
                    },
                    label = { Text("Code (e.g. FEST20)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coupon_code_input")
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = InputSanitizer.filterDecimalInput(it, 5)
                        errorMsg = null
                    },
                    label = { Text(if (isPercentage) "Percent (%)" else "Flat Off (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coupon_value_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isPercentage,
                    onClick = { isPercentage = true },
                    label = { Text("Percentage %") }
                )
                FilterChip(
                    selected = !isPercentage,
                    onClick = { isPercentage = false },
                    label = { Text("Flat ₹ Off") }
                )
                Spacer(modifier = Modifier.width(4.dp))
                OutlinedTextField(
                    value = minSubtotalText,
                    onValueChange = { minSubtotalText = InputSanitizer.filterDecimalInput(it, 5) },
                    label = { Text("Min Order ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coupon_min_order_input")
                )
            }

            OutlinedTextField(
                value = descInput,
                onValueChange = { descInput = it.take(60) },
                label = { Text("Label / Description (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val parsedVal = InputSanitizer.parseValidAmount(valueText, 1.0, if (isPercentage) 90.0 else 10_000.0)
                    val parsedMin = InputSanitizer.parseValidAmount(minSubtotalText, 0.0, 50_000.0) ?: 0.0
                    when {
                        codeInput.length < 3 -> errorMsg = "Coupon code needs at least 3 characters."
                        parsedVal == null -> errorMsg = "Enter a valid discount value."
                        else -> {
                            if (onSaveCoupon(codeInput, descInput, isPercentage, parsedVal, parsedMin)) {
                                codeInput = ""
                                descInput = ""
                                valueText = ""
                                minSubtotalText = "250"
                                errorMsg = null
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_coupon_button")
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Coupon", fontWeight = FontWeight.Bold)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                coupons.forEach { coupon ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = coupon.code,
                                        style = MonoPriceStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (coupon.isPercentage) {
                                            "${BillingEngine.formatRate(coupon.value)}% OFF"
                                        } else {
                                            "FLAT ${BillingEngine.formatRupees(coupon.value)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CafeTheme.extended.paidBadgeText
                                    )
                                }
                                Text(
                                    text = "${coupon.description} • Min ${BillingEngine.formatRupees(coupon.minSubtotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = coupon.isActive,
                                    onCheckedChange = { onToggleCouponActive(coupon.code, it) },
                                    modifier = Modifier.testTag("toggle_coupon_${coupon.code}")
                                )
                                IconButton(
                                    onClick = { onDeleteCoupon(coupon.code) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_coupon_${coupon.code}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete coupon",
                                        tint = MaterialTheme.colorScheme.error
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
fun StaffPermissionsCard(
    permissions: StaffPermissions,
    onUpdatePermissions: (StaffPermissions) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Staff Role Permissions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Control what signed-in Staff can access (Admin always has full access)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PermissionToggleRow(
                title = "Apply Coupons & Loyalty Discounts",
                subtitle = "Allow Staff to apply promo codes and redeem loyalty points",
                checked = permissions.canApplyDiscounts,
                testTag = "perm_apply_discounts",
                onCheckedChange = { onUpdatePermissions(permissions.copy(canApplyDiscounts = it)) }
            )
            PermissionToggleRow(
                title = "Cancel & Refund Bills",
                subtitle = "Allow Staff to cancel unpaid orders or issue refunds",
                checked = permissions.canRefundOrCancel,
                testTag = "perm_refund_cancel",
                onCheckedChange = { onUpdatePermissions(permissions.copy(canRefundOrCancel = it)) }
            )
            PermissionToggleRow(
                title = "Manage Inventory & Restock",
                subtitle = "Allow Staff to add stock purchases and audit adjustments",
                checked = permissions.canManageInventory,
                testTag = "perm_manage_inventory",
                onCheckedChange = { onUpdatePermissions(permissions.copy(canManageInventory = it)) }
            )
            PermissionToggleRow(
                title = "View Advanced Analytics",
                subtitle = "Allow Staff to inspect Profit, Veg/Non-Veg & Bestseller reports",
                checked = permissions.canViewAnalytics,
                testTag = "perm_view_analytics",
                onCheckedChange = { onUpdatePermissions(permissions.copy(canViewAnalytics = it)) }
            )
            PermissionToggleRow(
                title = "Toggle Dish Sold-Out Status",
                subtitle = "Allow Staff to mark menu items available or sold out",
                checked = permissions.canToggleAvailability,
                testTag = "perm_toggle_availability",
                onCheckedChange = { onUpdatePermissions(permissions.copy(canToggleAvailability = it)) }
            )
        }
    }
}

@Composable
private fun PermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun StaffActivityLogCard(
    activities: List<StaffActivityLog>,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Staff Activity History (${activities.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (activities.isEmpty()) {
                Text(
                    text = "Logins, bills, refunds, stock purchases, and settings changes will be audited here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activities.take(18).forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                            color = if (log.role == UserRole.ADMIN) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${log.role.label}: ${log.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (log.role == UserRole.ADMIN) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = log.action,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = log.timestampFormatted,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
