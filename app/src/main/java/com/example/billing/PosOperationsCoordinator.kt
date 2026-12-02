package com.example.billing

import com.example.security.InputSanitizer
import com.example.security.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure coordination helpers for inventory deductions, customer loyalty updates,
 * split/merge bill generation, KDS tickets, and audit log creation.
 */
object PosOperationsCoordinator {

    fun formatDateKey(nowMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun formatDisplayDate(nowMillis: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(nowMillis))

    fun formatTimestamp(nowMillis: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(nowMillis))

    fun syncCartQuantities(cartEntries: Map<String, CartEntry>): Map<String, Int> {
        val totals = LinkedHashMap<String, Int>()
        for (entry in cartEntries.values) {
            if (entry.quantity > 0) {
                totals[entry.itemId] = (totals[entry.itemId] ?: 0) + entry.quantity
            }
        }
        return totals
    }

    fun buildKitchenTicket(
        bill: CompletedBill,
        nowMillis: Long,
        kotSequence: Int
    ): KitchenOrderTicket {
        val ts = formatTimestamp(nowMillis)
        return KitchenOrderTicket(
            kotId = "KOT-$kotSequence",
            billNumber = bill.billNumber,
            orderType = bill.orderType,
            tableLabel = bill.tableLabel,
            customerName = bill.customerName,
            status = KitchenOrderStatus.PREPARING,
            items = bill.summary.lineItems.map { line ->
                KitchenOrderItem(
                    itemName = line.itemName,
                    quantity = line.quantity,
                    portionLabel = line.portionLabel,
                    addOnsSummary = line.addOnsSummary,
                    foodType = line.foodType
                )
            },
            createdAtMillis = nowMillis,
            createdAtFormatted = ts,
            updatedAtFormatted = ts
        )
    }

    data class InventoryUpdateResult(
        val updatedIngredients: List<IngredientItem>,
        val changedIngredients: List<IngredientItem>,
        val historyEntries: List<StockHistoryEntry>
    )

    fun applyRecipeStockDelta(
        ingredients: List<IngredientItem>,
        lineItems: List<BillLineItem>,
        isReturn: Boolean,
        billNumber: String,
        performedBy: String,
        nowMillis: Long
    ): InventoryUpdateResult {
        val requiredMap = AnalyticsAndThermalEngine.computeIngredientDeductions(lineItems)
        if (requiredMap.isEmpty()) {
            return InventoryUpdateResult(ingredients, emptyList(), emptyList())
        }

        val ts = formatTimestamp(nowMillis)
        val changed = mutableListOf<IngredientItem>()
        val entries = mutableListOf<StockHistoryEntry>()
        var seq = 0

        val updatedList = ingredients.map { ing ->
            val rawQty = requiredMap[ing.id] ?: return@map ing
            val delta = if (isReturn) rawQty else -rawQty
            val nextStock = roundQty(max(0.0, ing.currentStock + delta))
            val updatedIng = ing.copy(currentStock = nextStock)
            changed.add(updatedIng)
            seq++
            entries.add(
                StockHistoryEntry(
                    id = "STK-${nowMillis}-${seq}-${ing.id.takeLast(4)}",
                    ingredientId = ing.id,
                    ingredientName = ing.name,
                    unit = ing.unit,
                    changeType = if (isReturn) StockChangeType.CANCELLATION_RETURN else StockChangeType.CONSUMPTION,
                    quantityDelta = roundQty(delta),
                    resultingStock = nextStock,
                    totalCost = roundCurrency(rawQty * ing.unitCost),
                    note = if (isReturn) "Returned from cancelled $billNumber" else "Consumed for $billNumber",
                    performedBy = performedBy,
                    timestampFormatted = ts,
                    timestampMillis = nowMillis
                )
            )
            updatedIng
        }

        return InventoryUpdateResult(updatedList, changed, entries)
    }

    fun upsertCustomerForBill(
        existingCustomers: List<CustomerProfile>,
        mobile: String,
        customerName: String,
        paidAmountDelta: Double,
        orderCountDelta: Int,
        pointsDelta: Int,
        timestampFormatted: String
    ): Pair<List<CustomerProfile>, CustomerProfile?> {
        if (!InputSanitizer.isValidMobile(mobile)) return existingCustomers to null
        val existing = existingCustomers.firstOrNull { it.mobile == mobile }
        val resolvedName = InputSanitizer.sanitizeSingleLine(customerName, 40)
            .ifBlank { existing?.name ?: "Guest $mobile" }
        val updated = CustomerProfile(
            mobile = mobile,
            name = resolvedName,
            totalSpent = roundCurrency(max(0.0, (existing?.totalSpent ?: 0.0) + paidAmountDelta)),
            orderCount = max(0, (existing?.orderCount ?: 0) + orderCountDelta),
            loyaltyPoints = max(0, (existing?.loyaltyPoints ?: 0) + pointsDelta),
            lastOrderAtFormatted = timestampFormatted
        )
        val nextList = (listOf(updated) + existingCustomers.filterNot { it.mobile == mobile })
            .sortedByDescending { it.totalSpent }
        return nextList to updated
    }

    fun buildEqualSplitBills(
        baseBillNumber: String,
        parts: Int,
        summary: BillSummary,
        settings: CafeSettings,
        customerName: String,
        customerMobile: String,
        orderType: OrderType,
        tableLabel: String,
        paymentStatus: PaymentStatus,
        paymentMethod: PaymentMethod,
        paymentRef: String,
        nextPaymentSeqStart: Int,
        role: UserRole,
        username: String,
        nowMillis: Long
    ): Pair<List<CompletedBill>, Int> {
        val safeParts = parts.coerceIn(2, 4)
        val dateKey = formatDateKey(nowMillis)
        val displayDate = formatDisplayDate(nowMillis)
        val timestamp = formatTimestamp(nowMillis)
        val guestName = InputSanitizer.sanitizeSingleLine(customerName, 40).ifBlank { "Walk-in Guest" }

        val bills = mutableListOf<CompletedBill>()
        var paySeq = nextPaymentSeqStart

        var remainingSubtotal = summary.subtotal
        var remainingDiscount = summary.discount.amount
        var remainingLoyalty = summary.loyaltyDiscountAmount
        var remainingPack = summary.packagingFee
        var remainingCgst = summary.cgstAmount
        var remainingSgst = summary.sgstAmount
        var remainingGrand = summary.grandTotal

        for (i in 0 until safeParts) {
            val isLast = i == safeParts - 1
            val suffix = ('A' + i)
            val partBillNo = "$baseBillNumber-$suffix"

            val partSub = if (isLast) roundCurrency(remainingSubtotal) else roundCurrency(summary.subtotal / safeParts)
            val partDisc = if (isLast) roundCurrency(remainingDiscount) else roundCurrency(summary.discount.amount / safeParts)
            val partLoy = if (isLast) roundCurrency(remainingLoyalty) else roundCurrency(summary.loyaltyDiscountAmount / safeParts)
            val partPack = if (isLast) roundCurrency(remainingPack) else roundCurrency(summary.packagingFee / safeParts)
            val partCgst = if (isLast) roundCurrency(remainingCgst) else roundCurrency(summary.cgstAmount / safeParts)
            val partSgst = if (isLast) roundCurrency(remainingSgst) else roundCurrency(summary.sgstAmount / safeParts)
            val partGrand = if (isLast) roundCurrency(remainingGrand) else roundCurrency(summary.grandTotal / safeParts)

            remainingSubtotal = roundCurrency(remainingSubtotal - partSub)
            remainingDiscount = roundCurrency(remainingDiscount - partDisc)
            remainingLoyalty = roundCurrency(remainingLoyalty - partLoy)
            remainingPack = roundCurrency(remainingPack - partPack)
            remainingCgst = roundCurrency(remainingCgst - partCgst)
            remainingSgst = roundCurrency(remainingSgst - partSgst)
            remainingGrand = roundCurrency(remainingGrand - partGrand)

            val partTaxable = roundCurrency(max(0.0, partGrand - partCgst - partSgst))
            val partLines = summary.lineItems.map { line ->
                val share = roundCurrency(line.lineTotal / safeParts)
                line.copy(
                    itemName = "${line.itemName} (1/$safeParts)",
                    unitPrice = roundCurrency(share / line.quantity.coerceAtLeast(1)),
                    lineTotal = share
                )
            }

            val partSummary = BillSummary(
                lineItems = partLines,
                totalItemCount = if (i == 0) summary.totalItemCount else 0,
                subtotal = partSub,
                discount = summary.discount.copy(amount = partDisc),
                loyaltyDiscountAmount = partLoy,
                loyaltyPointsRedeemed = if (i == 0) summary.loyaltyPointsRedeemed else 0,
                packagingFee = partPack,
                taxableAmount = partTaxable,
                gstRatePercent = summary.gstRatePercent,
                cgstAmount = partCgst,
                sgstAmount = partSgst,
                grandTotal = partGrand
            )

            val paymentRecord = if (paymentStatus == PaymentStatus.PAID) {
                PaymentRecord(
                    paymentId = "PAY-${paySeq++}",
                    billNumber = partBillNo,
                    method = paymentMethod,
                    amount = partGrand,
                    reference = InputSanitizer.sanitizePaymentReference(paymentRef),
                    paidAtFormatted = timestamp
                )
            } else {
                null
            }

            val draft = CompletedBill(
                billNumber = partBillNo,
                dateKey = dateKey,
                displayDate = displayDate,
                timestampFormatted = timestamp,
                cafeName = settings.cafeName,
                customerName = "$guestName (Split $suffix/$safeParts)",
                orderType = orderType,
                tableLabel = tableLabel,
                summary = partSummary,
                paymentStatus = paymentStatus,
                paymentRecord = paymentRecord,
                createdByRole = role,
                createdByUser = username,
                formattedReceiptText = "",
                createdAtMillis = nowMillis + i,
                billStatus = BillLifecycleStatus.ACTIVE,
                customerMobile = customerMobile,
                loyaltyPointsEarned = if (paymentStatus == PaymentStatus.PAID) {
                    AnalyticsAndThermalEngine.calculateLoyaltyPointsEarned(partGrand)
                } else 0,
                parentBillNumber = baseBillNumber
            )
            val receipt = AnalyticsAndThermalEngine.formatThermalReceipt(draft, settings.defaultThermalWidth)
            bills.add(draft.copy(formattedReceiptText = receipt))
        }
        return bills to paySeq
    }

    fun buildActivityLog(
        username: String,
        role: UserRole,
        action: String,
        details: String,
        nowMillis: Long,
        seq: Int
    ): StaffActivityLog {
        return StaffActivityLog(
            id = "ACT-$nowMillis-$seq",
            username = username,
            role = role,
            action = InputSanitizer.sanitizeSingleLine(action, 40),
            details = InputSanitizer.sanitizeSingleLine(details, 140),
            timestampFormatted = formatTimestamp(nowMillis),
            timestampMillis = nowMillis
        )
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0
    private fun roundQty(value: Double): Double = (value * 1000.0).roundToInt() / 1000.0
}
