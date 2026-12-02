package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.BillLineItem
import com.example.billing.BillSummary
import com.example.billing.BillingEngine
import com.example.billing.CouponItem
import com.example.billing.CustomerProfile
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.MonoTotalStyle
import com.example.ui.theme.rememberReducedMotion

@Composable
fun LiveBillPanel(
    summary: BillSummary,
    orderType: OrderType,
    selectedTable: String,
    customerName: String,
    customerMobile: String,
    matchedCustomer: CustomerProfile?,
    loyaltyPointsToRedeem: Int,
    coupons: List<CouponItem>,
    promoInput: String,
    appliedPromoCode: String,
    collectPaymentNow: Boolean,
    selectedPaymentMethod: PaymentMethod,
    paymentReferenceInput: String,
    showCloseButton: Boolean,
    onCloseClick: () -> Unit,
    onIncrementLine: (String) -> Unit,
    onDecrementLine: (String) -> Unit,
    onRemoveLine: (String) -> Unit = {},
    onClearCart: () -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onTableSelect: (String) -> Unit,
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
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val activeCoupons = remember(coupons) { coupons.filter { it.isActive } }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        modifier = modifier.testTag("live_bill_panel")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.bill_desk_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (summary.totalItemCount > 0) {
                                "${summary.totalItemCount} items selected"
                            } else {
                                "Ready for order"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (summary.totalItemCount > 0) {
                        TextButton(
                            onClick = { showClearConfirmDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_cart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_clear_cart))
                        }
                    }

                    if (showCloseButton) {
                        IconButton(
                            onClick = onCloseClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_mobile_bill_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_bill_sheet)
                            )
                        }
                    }
                }
            }

            // Scrollable Order Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dine-in vs Takeaway toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrderType.entries.forEach { mode ->
                        val isSelected = orderType == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onOrderTypeChange(mode) },
                            label = {
                                Text(
                                    text = stringResource(mode.labelRes),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (mode == OrderType.DINE_IN) {
                                        Icons.Filled.Restaurant
                                    } else {
                                        Icons.Filled.ShoppingBag
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("order_type_${mode.name.lowercase()}")
                        )
                    }
                }

                // Table Selector when Dine-In
                AnimatedVisibility(
                    visible = orderType == OrderType.DINE_IN,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(130)) + expandVertically(tween(150)),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(110)) + shrinkVertically(tween(130))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableRestaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_select_table),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(
                                items = BillingEngine.availableTables,
                                key = { it },
                                contentType = { "table_chip" }
                            ) { table ->
                                FilterChip(
                                    selected = selectedTable == table,
                                    onClick = { onTableSelect(table) },
                                    label = { Text(table) },
                                    modifier = Modifier.testTag("table_chip_$table")
                                )
                            }
                        }
                    }
                }

                // Customer Name + Mobile + Loyalty Redemption
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text(stringResource(R.string.label_customer_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_customer_name)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = customerMobile,
                    onValueChange = onCustomerMobileChange,
                    label = { Text(stringResource(R.string.label_customer_mobile)) },
                    placeholder = { Text("10-digit mobile for loyalty pts") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_mobile_input")
                )

                if (matchedCustomer != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loyalty_member_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Loyalty,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "${matchedCustomer.name} • ${matchedCustomer.loyaltyPoints} pts",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${matchedCustomer.orderCount} visits • Spent ${BillingEngine.formatRupees(matchedCustomer.totalSpent)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (matchedCustomer.loyaltyPoints > 0 && summary.totalItemCount > 0) {
                                if (loyaltyPointsToRedeem > 0) {
                                    TextButton(
                                        onClick = { onLoyaltyPointsChange(0) },
                                        modifier = Modifier.testTag("clear_loyalty_redeem_button")
                                    ) {
                                        Text("Remove")
                                    }
                                } else {
                                    TextButton(
                                        onClick = { onLoyaltyPointsChange(matchedCustomer.loyaltyPoints) },
                                        modifier = Modifier.testTag("redeem_loyalty_button")
                                    ) {
                                        Text("Redeem")
                                    }
                                }
                            }
                        }
                    }
                }

                if (summary.lineItems.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_bill_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_bill_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Discount Tier Progress Banner
                    summary.discount.nextTierHint?.let { hint ->
                        val nextTarget = if (summary.subtotal < 500.0) 500.0 else 1000.0
                        val progress = (summary.subtotal / nextTarget).toFloat().coerceIn(0f, 1f)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }

                    // Line Items (with Portion, Add-Ons & 1-tap Remove)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        summary.lineItems.forEach { line ->
                            key(line.lineKey) {
                                BillLineItemRow(
                                    line = line,
                                    onIncrement = { onIncrementLine(line.lineKey) },
                                    onDecrement = { onDecrementLine(line.lineKey) },
                                    onRemove = { onRemoveLine(line.lineKey) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Promo Code Section (Dynamic Active Coupons)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = promoInput,
                                onValueChange = onPromoInputChange,
                                label = { Text(stringResource(R.string.label_promo_code)) },
                                placeholder = { Text(stringResource(R.string.placeholder_promo_code)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("promo_code_input")
                            )
                            if (appliedPromoCode.isNotEmpty() && promoInput.equals(appliedPromoCode, ignoreCase = true)) {
                                TextButton(
                                    onClick = onClearPromo,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("clear_promo_button")
                                ) {
                                    Text(stringResource(R.string.btn_remove_promo))
                                }
                            } else {
                                Button(
                                    onClick = { onApplyPromo(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("apply_promo_button")
                                ) {
                                    Text(stringResource(R.string.btn_apply_promo))
                                }
                            }
                        }

                        if (activeCoupons.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(
                                    items = activeCoupons,
                                    key = { it.code },
                                    contentType = { "promo_chip" }
                                ) { coupon ->
                                    FilterChip(
                                        selected = appliedPromoCode.equals(coupon.code, ignoreCase = true),
                                        onClick = { onApplyPromo(coupon.code) },
                                        label = { Text(coupon.code, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("quick_promo_${coupon.code}")
                                    )
                                }
                            }
                        }

                        summary.discount.promoError?.let { errorMsg ->
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Payment Mode & Method Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_payment_collection),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = collectPaymentNow,
                                onClick = { onCollectPaymentNowChange(true) },
                                label = { Text(stringResource(R.string.payment_mode_pay_now)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("payment_collect_now_chip")
                            )
                            FilterChip(
                                selected = !collectPaymentNow,
                                onClick = { onCollectPaymentNowChange(false) },
                                label = { Text(stringResource(R.string.payment_mode_unpaid)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("payment_save_unpaid_chip")
                            )
                        }

                        AnimatedVisibility(
                            visible = collectPaymentNow,
                            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(130)) + expandVertically(tween(150)),
                            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(110)) + shrinkVertically(tween(130))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PaymentMethod.entries.forEach { method ->
                                        FilterChip(
                                            selected = selectedPaymentMethod == method,
                                            onClick = { onPaymentMethodChange(method) },
                                            label = { Text(method.label) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = when (method) {
                                                        PaymentMethod.CASH -> Icons.Filled.Payments
                                                        PaymentMethod.UPI -> Icons.Filled.QrCode2
                                                        PaymentMethod.CARD -> Icons.Filled.CreditCard
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("payment_method_${method.name.lowercase()}")
                                        )
                                    }
                                }

                                if (selectedPaymentMethod != PaymentMethod.CASH) {
                                    OutlinedTextField(
                                        value = paymentReferenceInput,
                                        onValueChange = onPaymentReferenceChange,
                                        label = { Text(stringResource(R.string.label_payment_reference)) },
                                        placeholder = { Text(stringResource(R.string.placeholder_payment_reference)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("payment_reference_input")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Cost Breakdown Ledger
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LedgerLine(
                            label = stringResource(R.string.label_subtotal),
                            value = BillingEngine.formatRupees(summary.subtotal)
                        )
                        if (summary.discount.amount > 0.0) {
                            LedgerLine(
                                label = "${stringResource(R.string.label_discount)} (${summary.discount.reason})",
                                value = "-${BillingEngine.formatRupees(summary.discount.amount)}",
                                highlightColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (summary.loyaltyDiscountAmount > 0.0) {
                            LedgerLine(
                                label = "Loyalty (${summary.loyaltyPointsRedeemed} pts)",
                                value = "-${BillingEngine.formatRupees(summary.loyaltyDiscountAmount)}",
                                highlightColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (summary.packagingFee > 0.0) {
                            LedgerLine(
                                label = stringResource(R.string.label_packaging_fee),
                                value = BillingEngine.formatRupees(summary.packagingFee)
                            )
                        }
                        val halfRate = BillingEngine.formatRate(summary.gstRatePercent / 2.0)
                        LedgerLine(
                            label = "${stringResource(R.string.label_cgst)} ($halfRate%)",
                            value = BillingEngine.formatRupees(summary.cgstAmount)
                        )
                        LedgerLine(
                            label = "${stringResource(R.string.label_sgst)} ($halfRate%)",
                            value = BillingEngine.formatRupees(summary.sgstAmount)
                        )
                    }
                }
            }

            // Pinned Grand Total, Split Bill & Generate Customer Bill Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_grand_total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = BillingEngine.formatRupees(summary.grandTotal),
                            style = MonoTotalStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("bill_grand_total_value")
                        )
                    }

                    if (summary.totalItemCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSplitEqual(2) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("split_bill_2_button")
                            ) {
                                Icon(Icons.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Split 2-Way", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onSplitEqual(3) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("split_bill_3_button")
                            ) {
                                Icon(Icons.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Split 3-Way", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Button(
                        onClick = onGenerateBill,
                        enabled = summary.totalItemCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_bill_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (collectPaymentNow) {
                                "Generate & Mark Paid (${selectedPaymentMethod.label})"
                            } else {
                                "Generate Unpaid Bill"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.dialog_clear_cart_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_clear_cart_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearCart()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_clear_cart_button")
                ) {
                    Text(stringResource(R.string.btn_confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun BillLineItemRow(
    line: BillLineItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VegDietMark(isVeg = line.isVeg)
            Column(modifier = Modifier.weight(1f)) {
                val portionText = if (line.portionLabel.isNotBlank() && !line.portionLabel.equals("Regular", ignoreCase = true)) {
                    " (${line.portionLabel})"
                } else ""
                Text(
                    text = "${line.itemName}$portionText",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (line.addOnsSummary.isNotBlank()) {
                    Text(
                        text = "+ ${line.addOnsSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${BillingEngine.formatRupees(line.unitPrice)} × ${line.quantity}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = BillingEngine.formatRupees(line.lineTotal),
                    style = MonoPriceStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("remove_line_${line.lineKey}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_line_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            QuantityStepper(
                quantity = line.quantity,
                itemId = "bill_${line.lineKey}",
                onIncrement = onIncrement,
                onDecrement = onDecrement
            )
        }
    }
}

@Composable
private fun LedgerLine(
    label: String,
    value: String,
    highlightColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MonoPriceStyle,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
