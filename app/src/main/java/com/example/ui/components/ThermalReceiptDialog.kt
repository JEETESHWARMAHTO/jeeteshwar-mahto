package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.billing.AnalyticsAndThermalEngine
import com.example.billing.BillLifecycleStatus
import com.example.billing.BillingEngine
import com.example.billing.CompletedBill
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PaymentStatus
import com.example.billing.ThermalPaperWidth
import com.example.security.InputSanitizer
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.MonoReceiptBodyStyle
import com.example.ui.theme.MonoTotalStyle

@Composable
fun ThermalReceiptDialog(
    bill: CompletedBill,
    defaultThermalWidth: ThermalPaperWidth = ThermalPaperWidth.MM_80,
    canRefundOrCancel: Boolean = true,
    onRecordPayment: (billNumber: String, method: PaymentMethod, reference: String) -> Unit,
    onCancelOrRefund: (billNumber: String, reason: String) -> Boolean = { _, _ -> false },
    onSplitByItems: (billNumber: String, selectedIndices: Set<Int>) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onStartNewBill: () -> Unit
) {
    val context = LocalContext.current
    val extended = CafeTheme.extended
    var settlementRef by remember(bill.billNumber) { mutableStateOf("") }
    var paperWidth by remember(bill.billNumber, defaultThermalWidth) { mutableStateOf(defaultThermalWidth) }
    var showRawThermalPreview by remember(bill.billNumber) { mutableStateOf(false) }
    var showRefundForm by remember(bill.billNumber) { mutableStateOf(false) }
    var refundReason by remember(bill.billNumber) { mutableStateOf("") }
    var showSplitItemForm by remember(bill.billNumber) { mutableStateOf(false) }
    var selectedSplitIndices by remember(bill.billNumber) { mutableStateOf(setOf<Int>()) }

    val formattedThermal = remember(bill, paperWidth) {
        AnalyticsAndThermalEngine.formatThermalReceipt(bill, paperWidth)
    }

    val isActive = bill.billStatus == BillLifecycleStatus.ACTIVE
    val isPaid = bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = extended.receiptPaper,
            contentColor = extended.receiptInk,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .testTag("thermal_receipt_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status Badge
                val badgeBg = when {
                    !isActive -> MaterialTheme.colorScheme.errorContainer
                    isPaid -> extended.paidBadgeBg
                    else -> extended.unpaidBadgeBg
                }
                val badgeInk = when {
                    !isActive -> MaterialTheme.colorScheme.onErrorContainer
                    isPaid -> extended.paidBadgeText
                    else -> extended.unpaidBadgeText
                }
                val badgeText = when (bill.billStatus) {
                    BillLifecycleStatus.REFUNDED -> "REFUNDED"
                    BillLifecycleStatus.CANCELLED -> "CANCELLED"
                    BillLifecycleStatus.MERGED -> "MERGED"
                    BillLifecycleStatus.ACTIVE -> if (isPaid) {
                        "PAID • ${bill.paymentRecord!!.method.label.uppercase()}"
                    } else {
                        "UNPAID • PAYMENT PENDING"
                    }
                }

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                !isActive -> Icons.Filled.Cancel
                                isPaid -> Icons.Filled.CheckCircle
                                else -> Icons.Filled.Schedule
                            },
                            contentDescription = null,
                            tint = badgeInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeInk,
                            modifier = Modifier.testTag("receipt_payment_status_badge")
                        )
                    }
                }

                if (bill.statusReason.isNotBlank()) {
                    Text(
                        text = "Reason: ${bill.statusReason}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 58mm / 80mm Thermal Paper Width Switch + Raw Preview Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThermalPaperWidth.entries.forEach { width ->
                        FilterChip(
                            selected = paperWidth == width,
                            onClick = { paperWidth = width },
                            label = { Text("${width.label} Thermal", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("thermal_width_${width.label}")
                        )
                    }
                    FilterChip(
                        selected = showRawThermalPreview,
                        onClick = { showRawThermalPreview = !showRawThermalPreview },
                        label = { Text("Raw Slip", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("toggle_raw_thermal_preview")
                    )
                }

                if (showRawThermalPreview) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formattedThermal,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (paperWidth == ThermalPaperWidth.MM_58) 11.sp else 10.sp,
                            lineHeight = 14.sp,
                            color = extended.receiptInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .testTag("raw_thermal_slip_text")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_jeeteshwar_logo),
                            contentDescription = stringResource(R.string.cd_cafe_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = extended.heroGoldAccent.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("receipt_brand_logo")
                        )
                        Text(
                            text = bill.cafeName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${stringResource(R.string.cafe_tagline)} • ${paperWidth.label} Invoice",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DashedReceiptDivider()

                    // Metadata
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReceiptMetaRow("Bill No", bill.billNumber)
                        if (!bill.parentBillNumber.isNullOrBlank()) {
                            ReceiptMetaRow("Linked Ref", bill.parentBillNumber)
                        }
                        ReceiptMetaRow("Date & Time", bill.timestampFormatted)
                        ReceiptMetaRow("Customer", bill.customerName)
                        if (bill.customerMobile.isNotBlank()) {
                            ReceiptMetaRow("Mobile", bill.customerMobile)
                        }
                        val modeDisplay = if (bill.orderType == OrderType.DINE_IN) {
                            "Dine-In (${bill.tableLabel})"
                        } else {
                            "Takeaway"
                        }
                        ReceiptMetaRow("Order Type", modeDisplay)
                        ReceiptMetaRow("Billed By", "${bill.createdByRole.label} (${bill.createdByUser})")
                        bill.paymentRecord?.let { pay ->
                            ReceiptMetaRow("Payment ID", "${pay.paymentId} (${pay.method.label})")
                            if (pay.reference.isNotBlank()) {
                                ReceiptMetaRow("Txn Ref", pay.reference)
                            }
                        }
                    }

                    DashedReceiptDivider()

                    // Column Headers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.receipt_col_item),
                            style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.receipt_col_qty),
                            style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(42.dp)
                        )
                        Text(
                            text = stringResource(R.string.receipt_col_amount),
                            style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(88.dp)
                        )
                    }

                    // Itemized Rows
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        bill.summary.lineItems.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    FoodTypeIndicator(
                                        foodType = line.foodType,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val pLabel = if (line.portionLabel.isNotBlank() && !line.portionLabel.equals("Regular", true)) {
                                            " (${line.portionLabel})"
                                        } else ""
                                        Text(
                                            text = "${line.itemName}$pLabel",
                                            style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Medium),
                                            color = extended.receiptInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (line.addOnsSummary.isNotBlank()) {
                                            Text(
                                                text = "+ ${line.addOnsSummary}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "@ ${BillingEngine.formatRupees(line.unitPrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "x${line.quantity}",
                                    style = MonoReceiptBodyStyle,
                                    color = extended.receiptInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(42.dp)
                                )
                                Text(
                                    text = BillingEngine.formatRupees(line.lineTotal),
                                    style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Bold),
                                    color = extended.receiptInk,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(88.dp)
                                )
                            }
                        }
                    }

                    DashedReceiptDivider()

                    // Totals
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReceiptAmountRow(
                            label = stringResource(R.string.label_subtotal),
                            amount = BillingEngine.formatRupees(bill.summary.subtotal)
                        )
                        if (bill.summary.discount.amount > 0.0) {
                            ReceiptAmountRow(
                                label = "Discount (${bill.summary.discount.reason})",
                                amount = "-${BillingEngine.formatRupees(bill.summary.discount.amount)}",
                                isDiscount = true
                            )
                        }
                        if (bill.summary.loyaltyDiscountAmount > 0.0) {
                            ReceiptAmountRow(
                                label = "Loyalty (${bill.summary.loyaltyPointsRedeemed} pts)",
                                amount = "-${BillingEngine.formatRupees(bill.summary.loyaltyDiscountAmount)}",
                                isDiscount = true
                            )
                        }
                        if (bill.summary.packagingFee > 0.0) {
                            ReceiptAmountRow(
                                label = stringResource(R.string.label_packaging_fee),
                                amount = BillingEngine.formatRupees(bill.summary.packagingFee)
                            )
                        }
                        val halfGst = BillingEngine.formatRate(bill.summary.gstRatePercent / 2.0)
                        ReceiptAmountRow(
                            label = "${stringResource(R.string.label_cgst)} ($halfGst%)",
                            amount = BillingEngine.formatRupees(bill.summary.cgstAmount)
                        )
                        ReceiptAmountRow(
                            label = "${stringResource(R.string.label_sgst)} ($halfGst%)",
                            amount = BillingEngine.formatRupees(bill.summary.sgstAmount)
                        )
                    }

                    // Bold Grand Total
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_grand_total),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = BillingEngine.formatRupees(bill.summary.grandTotal),
                                style = MonoTotalStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("receipt_grand_total")
                            )
                        }
                    }

                    if (bill.loyaltyPointsEarned > 0 && isActive) {
                        Text(
                            text = "Loyalty Points Earned: +${bill.loyaltyPointsEarned} pts",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Settle Unpaid Active Bill Section
                if (isActive && !isPaid) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_settle_unpaid),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = settlementRef,
                                onValueChange = { settlementRef = InputSanitizer.sanitizePaymentReference(it) },
                                label = { Text(stringResource(R.string.label_payment_reference)) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PaymentMethod.entries.forEach { method ->
                                    FilledTonalButton(
                                        onClick = { onRecordPayment(bill.billNumber, method, settlementRef) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("settle_payment_${method.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = when (method) {
                                                PaymentMethod.CASH -> Icons.Filled.Payments
                                                PaymentMethod.UPI -> Icons.Filled.QrCode2
                                                PaymentMethod.CARD -> Icons.Filled.CreditCard
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(method.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    // Item-Based Split for Unpaid Bills with 2+ items
                    if (bill.summary.lineItems.size >= 2) {
                        if (!showSplitItemForm) {
                            OutlinedButton(
                                onClick = { showSplitItemForm = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_split_by_items_button")
                            ) {
                                Icon(Icons.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Split Bill by Items")
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Select items to move to Part A:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    bill.summary.lineItems.forEachIndexed { idx, line ->
                                        val checked = idx in selectedSplitIndices
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = {
                                                    selectedSplitIndices = if (checked) {
                                                        selectedSplitIndices - idx
                                                    } else {
                                                        selectedSplitIndices + idx
                                                    }
                                                }
                                            )
                                            Text(
                                                text = "${line.quantity}× ${line.itemName} (${BillingEngine.formatRupees(line.lineTotal)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { showSplitItemForm = false }) { Text("Cancel") }
                                        Button(
                                            onClick = {
                                                onSplitByItems(bill.billNumber, selectedSplitIndices)
                                                showSplitItemForm = false
                                                selectedSplitIndices = emptySet()
                                            },
                                            enabled = selectedSplitIndices.isNotEmpty() && selectedSplitIndices.size < bill.summary.lineItems.size,
                                            modifier = Modifier.testTag("confirm_split_by_items_button")
                                        ) {
                                            Text("Split Now")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cancel / Refund Active Bill Section
                if (isActive && canRefundOrCancel) {
                    if (!showRefundForm) {
                        TextButton(
                            onClick = { showRefundForm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .minimumInteractiveComponentSize()
                                .testTag("open_refund_cancel_button")
                        ) {
                            Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPaid) "Issue Refund" else "Cancel Bill")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isPaid) "Refund Bill ${bill.billNumber}" else "Cancel Bill ${bill.billNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                OutlinedTextField(
                                    value = refundReason,
                                    onValueChange = { refundReason = InputSanitizer.sanitizeSingleLine(it, 100) },
                                    label = { Text("Mandatory Reason") },
                                    placeholder = { Text("e.g., Guest changed order") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("refund_reason_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { showRefundForm = false }) { Text("Back") }
                                    Button(
                                        onClick = {
                                            if (onCancelOrRefund(bill.billNumber, refundReason)) {
                                                showRefundForm = false
                                                refundReason = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        modifier = Modifier.testTag("confirm_refund_cancel_button")
                                    ) {
                                        Text(if (isPaid) "Confirm Refund" else "Confirm Cancel")
                                    }
                                }
                            }
                        }
                    }
                }

                // Print / Share / New Order Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { AnalyticsAndThermalEngine.printBillInvoice(context, bill, paperWidth) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("print_invoice_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print ${paperWidth.label}", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = { shareReceiptText(context, bill, formattedThermal) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_share_receipt), style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dismiss_receipt_button")
                    ) {
                        Text(stringResource(R.string.btn_done))
                    }

                    Button(
                        onClick = onStartNewBill,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .minimumInteractiveComponentSize()
                            .testTag("start_new_bill_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_new_order))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashedReceiptDivider() {
    val lineColor = MaterialTheme.colorScheme.outline
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = lineColor,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2f,
            pathEffect = dashEffect
        )
    }
}

@Composable
private fun ReceiptMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MonoReceiptBodyStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoReceiptBodyStyle.copy(fontWeight = FontWeight.Medium),
            color = CafeTheme.extended.receiptInk
        )
    }
}

@Composable
private fun ReceiptAmountRow(
    label: String,
    amount: String,
    isDiscount: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MonoReceiptBodyStyle,
            color = if (isDiscount) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = amount,
            style = MonoPriceStyle,
            color = if (isDiscount) MaterialTheme.colorScheme.secondary else CafeTheme.extended.receiptInk
        )
    }
}

fun shareReceiptText(context: Context, bill: CompletedBill, overrideText: String = bill.formattedReceiptText) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${bill.cafeName} Bill ${bill.billNumber}")
        putExtra(Intent.EXTRA_TEXT, overrideText)
    }
    val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_bill_chooser_title))
    context.startActivity(chooser)
}
