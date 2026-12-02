package com.example.billing

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.security.InputSanitizer
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure analytics, thermal printer formatting (58mm / 80mm), printable HTML invoice generation,
 * loyalty calculation, and recipe-based ingredient deduction engine.
 */
object AnalyticsAndThermalEngine {

    fun calculateLoyaltyPointsEarned(paidGrandTotal: Double): Int {
        if (paidGrandTotal <= 0.0) return 0
        return (paidGrandTotal / PosDefaults.LOYALTY_RUPEES_PER_POINT).toInt().coerceAtLeast(0)
    }

    /**
     * Computes ingredient consumption per ingredientId from bill line items,
     * scaling quantities by portion multiplier (Half 0.70x, Regular 1.00x, Full 1.45x).
     */
    fun computeIngredientDeductions(lineItems: List<BillLineItem>): Map<String, Double> {
        val totals = LinkedHashMap<String, Double>()
        for (line in lineItems) {
            val recipe = PosDefaults.dishRecipes[line.itemId] ?: continue
            val portionMultiplier = PortionSize.fromLabel(line.portionLabel).multiplier
            for ((ingredientId, baseQty) in recipe) {
                val needed = roundQty(baseQty * portionMultiplier * line.quantity)
                if (needed > 0.0) {
                    totals[ingredientId] = roundQty((totals[ingredientId] ?: 0.0) + needed)
                }
            }
        }
        return totals
    }

    /**
     * Generates a strict fixed-width thermal receipt for 58mm (32 cols) or 80mm (48 cols) printers.
     */
    fun formatThermalReceipt(bill: CompletedBill, width: ThermalPaperWidth): String {
        val cols = width.columns
        val sepDouble = "=".repeat(cols)
        val sepSingle = "-".repeat(cols)
        val safeCafe = InputSanitizer.sanitizeSingleLine(bill.cafeName, cols).ifBlank { "JEETESHWAR CAFE" }
        val safeGuest = InputSanitizer.sanitizeSingleLine(bill.customerName, cols - 8).ifBlank { "Walk-in Guest" }

        val sb = StringBuilder()
        sb.appendLine(sepDouble)
        sb.appendLine(centerLine(safeCafe.uppercase(Locale.getDefault()), cols))
        sb.appendLine(centerLine("Taste That Makes You Smile", cols))
        sb.appendLine(sepDouble)

        if (bill.billStatus == BillLifecycleStatus.CANCELLED || bill.billStatus == BillLifecycleStatus.REFUNDED) {
            sb.appendLine(centerLine("*** ${bill.billStatus.label.uppercase(Locale.getDefault())} ***", cols))
            if (bill.statusReason.isNotBlank()) {
                sb.appendLine(truncate("Reason: ${bill.statusReason}", cols))
            }
            sb.appendLine(sepSingle)
        } else if (bill.billStatus == BillLifecycleStatus.MERGED) {
            sb.appendLine(centerLine("*** MERGED INTO CONSOLIDATED BILL ***", cols))
            sb.appendLine(sepSingle)
        }

        sb.appendLine(truncate("Bill : ${bill.billNumber}", cols))
        if (!bill.parentBillNumber.isNullOrBlank()) {
            sb.appendLine(truncate("Ref  : Split of ${bill.parentBillNumber}", cols))
        }
        sb.appendLine(truncate("Date : ${bill.timestampFormatted}", cols))
        sb.appendLine(truncate("Guest: $safeGuest", cols))
        if (bill.customerMobile.isNotBlank()) {
            sb.appendLine(truncate("Mob  : ${bill.customerMobile}", cols))
        }
        val mode = if (bill.orderType == OrderType.DINE_IN) "Dine-In (${bill.tableLabel})" else "Takeaway"
        sb.appendLine(truncate("Mode : $mode", cols))

        val payText = when {
            bill.billStatus == BillLifecycleStatus.REFUNDED -> "REFUNDED"
            bill.billStatus == BillLifecycleStatus.CANCELLED -> "CANCELLED"
            bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null -> {
                val ref = if (bill.paymentRecord.reference.isNotBlank()) " #${bill.paymentRecord.reference}" else ""
                "PAID (${bill.paymentRecord.method.label}$ref)"
            }
            else -> "UNPAID"
        }
        sb.appendLine(truncate("Pay  : $payText", cols))
        sb.appendLine(sepSingle)

        val amountCol = if (cols >= 48) 11 else 9
        val qtyCol = 4
        val nameCol = cols - amountCol - qtyCol - 2
        sb.appendLine(
            formatColumns("ITEM", nameCol, "QTY", qtyCol, "AMT", amountCol)
        )
        sb.appendLine(sepSingle)

        for (line in bill.summary.lineItems) {
            val tag = if (line.foodType == FoodType.VEG) "[V]" else "[N]"
            val portionSuffix = if (line.portionLabel.isNotBlank() && !line.portionLabel.equals("Regular", ignoreCase = true)) {
                " (${line.portionLabel})"
            } else {
                ""
            }
            val title = "$tag ${line.itemName}$portionSuffix"
            sb.appendLine(
                formatColumns(
                    truncate(title, nameCol),
                    nameCol,
                    line.quantity.toString(),
                    qtyCol,
                    BillingEngine.formatRupees(line.lineTotal),
                    amountCol
                )
            )
            if (line.addOnsSummary.isNotBlank()) {
                sb.appendLine(truncate("  + ${line.addOnsSummary}", cols))
            }
        }

        sb.appendLine(sepSingle)
        sb.appendLine(formatLeftRight("Subtotal", BillingEngine.formatRupees(bill.summary.subtotal), cols))
        if (bill.summary.discount.amount > 0.0) {
            sb.appendLine(
                formatLeftRight("Discount", "-${BillingEngine.formatRupees(bill.summary.discount.amount)}", cols)
            )
            if (bill.summary.discount.reason.isNotBlank()) {
                sb.appendLine(truncate("  ${bill.summary.discount.reason}", cols))
            }
        }
        if (bill.summary.loyaltyDiscountAmount > 0.0) {
            sb.appendLine(
                formatLeftRight(
                    "Loyalty (${bill.summary.loyaltyPointsRedeemed} pts)",
                    "-${BillingEngine.formatRupees(bill.summary.loyaltyDiscountAmount)}",
                    cols
                )
            )
        }
        if (bill.summary.packagingFee > 0.0) {
            sb.appendLine(
                formatLeftRight("Packaging", BillingEngine.formatRupees(bill.summary.packagingFee), cols)
            )
        }
        val halfRate = BillingEngine.formatRate(bill.summary.gstRatePercent / 2.0)
        sb.appendLine(formatLeftRight("CGST ($halfRate%)", BillingEngine.formatRupees(bill.summary.cgstAmount), cols))
        sb.appendLine(formatLeftRight("SGST ($halfRate%)", BillingEngine.formatRupees(bill.summary.sgstAmount), cols))
        sb.appendLine(sepDouble)
        sb.appendLine(formatLeftRight("GRAND TOTAL", BillingEngine.formatRupees(bill.summary.grandTotal), cols))
        sb.appendLine(sepDouble)
        if (bill.loyaltyPointsEarned > 0 && bill.billStatus == BillLifecycleStatus.ACTIVE) {
            sb.appendLine(centerLine("Loyalty Earned: +${bill.loyaltyPointsEarned} pts", cols))
        }
        sb.appendLine(centerLine("Thank you for dining with us!", cols))
        return sb.toString()
    }

    /**
     * Generates a clean, XSS-safe HTML invoice formatted for thermal or A4 printing via PrintManager.
     */
    fun buildPrintableInvoiceHtml(bill: CompletedBill, width: ThermalPaperWidth): String {
        val pageWidthMm = if (width == ThermalPaperWidth.MM_58) "58mm" else "80mm"
        val safeCafe = InputSanitizer.escapeHtml(bill.cafeName.ifBlank { "JEETESHWAR CAFE" })
        val safeBillNo = InputSanitizer.escapeHtml(bill.billNumber)
        val safeDate = InputSanitizer.escapeHtml(bill.timestampFormatted)
        val safeGuest = InputSanitizer.escapeHtml(bill.customerName.ifBlank { "Walk-in Guest" })
        val safeMobile = InputSanitizer.escapeHtml(bill.customerMobile)
        val safeMode = InputSanitizer.escapeHtml(
            if (bill.orderType == OrderType.DINE_IN) "Dine-In (${bill.tableLabel})" else "Takeaway"
        )
        val safeStatusBanner = when (bill.billStatus) {
            BillLifecycleStatus.CANCELLED -> "<div class='banner'>CANCELLED — ${InputSanitizer.escapeHtml(bill.statusReason)}</div>"
            BillLifecycleStatus.REFUNDED -> "<div class='banner'>REFUNDED — ${InputSanitizer.escapeHtml(bill.statusReason)}</div>"
            BillLifecycleStatus.MERGED -> "<div class='banner'>MERGED BILL</div>"
            BillLifecycleStatus.ACTIVE -> ""
        }

        val rows = StringBuilder()
        for (line in bill.summary.lineItems) {
            val dotColor = if (line.foodType == FoodType.VEG) "#22C55E" else "#EF4444"
            val itemTitle = InputSanitizer.escapeHtml(line.itemName)
            val portion = if (line.portionLabel.isNotBlank() && !line.portionLabel.equals("Regular", ignoreCase = true)) {
                " <span class='sub'>(${InputSanitizer.escapeHtml(line.portionLabel)})</span>"
            } else {
                ""
            }
            val addOns = if (line.addOnsSummary.isNotBlank()) {
                "<div class='sub'>+ ${InputSanitizer.escapeHtml(line.addOnsSummary)}</div>"
            } else {
                ""
            }
            rows.append(
                "<tr>" +
                    "<td><span class='dot' style='background:$dotColor'></span>$itemTitle$portion$addOns</td>" +
                    "<td class='num'>${line.quantity}</td>" +
                    "<td class='num'>${InputSanitizer.escapeHtml(BillingEngine.formatRupees(line.lineTotal))}</td>" +
                    "</tr>"
            )
        }

        val halfRate = InputSanitizer.escapeHtml(BillingEngine.formatRate(bill.summary.gstRatePercent / 2.0))
        val paySummary = when {
            bill.billStatus == BillLifecycleStatus.REFUNDED -> "REFUNDED"
            bill.billStatus == BillLifecycleStatus.CANCELLED -> "CANCELLED"
            bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null -> {
                "PAID via ${InputSanitizer.escapeHtml(bill.paymentRecord.method.label)}"
            }
            else -> "UNPAID"
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                @page { size: $pageWidthMm auto; margin: 4mm; }
                body { font-family: -apple-system, Roboto, sans-serif; color: #111; margin: 0; padding: 8px; font-size: 11px; }
                .header { text-align: center; border-bottom: 2px solid #C6A253; padding-bottom: 6px; margin-bottom: 8px; }
                .brand { font-size: 16px; font-weight: 800; letter-spacing: 1px; }
                .tagline { font-size: 10px; color: #555; margin-top: 2px; }
                .banner { text-align: center; font-weight: 700; border: 1px dashed #B91C1C; color: #B91C1C; padding: 4px; margin-bottom: 8px; }
                .meta { width: 100%; margin-bottom: 8px; border-collapse: collapse; }
                .meta td { padding: 1px 0; }
                .items { width: 100%; border-collapse: collapse; border-top: 1px solid #222; border-bottom: 1px solid #222; }
                .items th { text-align: left; padding: 4px 2px; border-bottom: 1px solid #888; font-size: 10px; }
                .items td { padding: 4px 2px; vertical-align: top; }
                .num { text-align: right; white-space: nowrap; }
                .dot { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 4px; }
                .sub { font-size: 9px; color: #555; }
                .totals { width: 100%; margin-top: 6px; border-collapse: collapse; }
                .totals td { padding: 2px 0; }
                .grand { border-top: 2px solid #111; font-size: 13px; font-weight: 800; padding-top: 4px; }
                .footer { text-align: center; margin-top: 10px; font-size: 10px; color: #444; }
              </style>
            </head>
            <body>
              <div class="header">
                <div class="brand">$safeCafe</div>
                <div class="tagline">Taste That Makes You Smile • Tax Invoice (${width.label})</div>
              </div>
              $safeStatusBanner
              <table class="meta">
                <tr><td><strong>Bill No:</strong> $safeBillNo</td><td class="num">$safeDate</td></tr>
                <tr><td><strong>Guest:</strong> $safeGuest</td><td class="num">$safeMode</td></tr>
                ${if (safeMobile.isNotBlank()) "<tr><td colspan='2'><strong>Mobile:</strong> $safeMobile</td></tr>" else ""}
                <tr><td colspan="2"><strong>Payment:</strong> $paySummary</td></tr>
              </table>
              <table class="items">
                <thead><tr><th>Item</th><th class="num">Qty</th><th class="num">Amt</th></tr></thead>
                <tbody>$rows</tbody>
              </table>
              <table class="totals">
                <tr><td>Subtotal</td><td class="num">${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.subtotal))}</td></tr>
                ${if (bill.summary.discount.amount > 0.0) "<tr><td>Discount (${InputSanitizer.escapeHtml(bill.summary.discount.reason)})</td><td class='num'>-${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.discount.amount))}</td></tr>" else ""}
                ${if (bill.summary.loyaltyDiscountAmount > 0.0) "<tr><td>Loyalty (${bill.summary.loyaltyPointsRedeemed} pts)</td><td class='num'>-${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.loyaltyDiscountAmount))}</td></tr>" else ""}
                ${if (bill.summary.packagingFee > 0.0) "<tr><td>Packaging Fee</td><td class='num'>${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.packagingFee))}</td></tr>" else ""}
                <tr><td>CGST ($halfRate%)</td><td class="num">${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.cgstAmount))}</td></tr>
                <tr><td>SGST ($halfRate%)</td><td class="num">${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.sgstAmount))}</td></tr>
                <tr><td class="grand">GRAND TOTAL</td><td class="num grand">${InputSanitizer.escapeHtml(BillingEngine.formatRupees(bill.summary.grandTotal))}</td></tr>
              </table>
              ${if (bill.loyaltyPointsEarned > 0 && bill.billStatus == BillLifecycleStatus.ACTIVE) "<div class='footer'>Loyalty Points Earned: +${bill.loyaltyPointsEarned} pts</div>" else ""}
              <div class="footer">Thank you for visiting $safeCafe!</div>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * Launches Android's native PrintManager dialog for thermal/PDF printing.
     */
    fun printBillInvoice(context: Context, bill: CompletedBill, width: ThermalPaperWidth): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val html = buildPrintableInvoiceHtml(bill, width)
        val webView = WebView(context)
        webView.settings.javaScriptEnabled = false
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val jobName = "JeeteshwarCafe_${bill.billNumber}_${width.label}"
                val adapter = view?.createPrintDocumentAdapter(jobName) ?: return
                val attributes = PrintAttributes.Builder()
                    .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                    .build()
                printManager.print(jobName, adapter, attributes)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        return true
    }

    /**
     * Computes Daily / Weekly / Monthly / All-Time analytics, Veg vs Non-Veg breakdown,
     * bestselling items ranking, payment method report, expenses, and net profit.
     */
    fun computeAdvancedAnalytics(
        bills: List<CompletedBill>,
        expenses: List<ExpenseRecord>,
        period: AnalyticsPeriod,
        nowMillis: Long = System.currentTimeMillis()
    ): AdvancedAnalyticsReport {
        val cutoffMillis = periodCutoffMillis(period, nowMillis)

        var grossCollected = 0.0
        var refunded = 0.0
        var totalOrders = 0
        var paidOrders = 0
        var cancelledOrRefunded = 0
        var vegUnits = 0
        var vegRevenue = 0.0
        var nonVegUnits = 0
        var nonVegRevenue = 0.0
        var cashRev = 0.0
        var upiRev = 0.0
        var cardRev = 0.0

        class DishAcc(val name: String, val foodType: FoodType) {
            var units = 0
            var revenue = 0.0
        }
        val dishMap = LinkedHashMap<String, DishAcc>()

        for (bill in bills) {
            val timestamp = if (bill.createdAtMillis > 0L) bill.createdAtMillis else nowMillis
            if (timestamp < cutoffMillis) continue
            if (bill.billStatus == BillLifecycleStatus.MERGED) continue

            if (bill.billStatus == BillLifecycleStatus.CANCELLED) {
                cancelledOrRefunded++
                continue
            }
            if (bill.billStatus == BillLifecycleStatus.REFUNDED) {
                cancelledOrRefunded++
                refunded += bill.summary.grandTotal
                continue
            }

            totalOrders++
            val isPaid = bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null
            if (isPaid) {
                paidOrders++
                grossCollected += bill.summary.grandTotal
                when (bill.paymentRecord!!.method) {
                    PaymentMethod.CASH -> cashRev += bill.summary.grandTotal
                    PaymentMethod.UPI -> upiRev += bill.summary.grandTotal
                    PaymentMethod.CARD -> cardRev += bill.summary.grandTotal
                }
            }

            for (line in bill.summary.lineItems) {
                if (line.foodType == FoodType.VEG) {
                    vegUnits += line.quantity
                    vegRevenue += line.lineTotal
                } else {
                    nonVegUnits += line.quantity
                    nonVegRevenue += line.lineTotal
                }
                val acc = dishMap.getOrPut(line.itemName) { DishAcc(line.itemName, line.foodType) }
                acc.units += line.quantity
                acc.revenue += line.lineTotal
            }
        }

        val totalExpenses = expenses
            .filter { it.createdAtMillis >= cutoffMillis }
            .sumOf { it.amount }

        val bestsellers = dishMap.values
            .map { DishSalesRank(it.name, it.foodType, it.units, roundCurrency(it.revenue)) }
            .sortedWith(compareByDescending<DishSalesRank> { it.unitsSold }.thenByDescending { it.revenue })
            .take(8)

        val netProfit = roundCurrency(grossCollected - totalExpenses)

        return AdvancedAnalyticsReport(
            period = period,
            grossCollectedRevenue = roundCurrency(grossCollected),
            refundedAmount = roundCurrency(refunded),
            totalExpenses = roundCurrency(totalExpenses),
            netProfit = netProfit,
            totalOrders = totalOrders,
            paidOrders = paidOrders,
            cancelledOrRefundedCount = cancelledOrRefunded,
            vegUnitsSold = vegUnits,
            vegRevenue = roundCurrency(vegRevenue),
            nonVegUnitsSold = nonVegUnits,
            nonVegRevenue = roundCurrency(nonVegRevenue),
            cashRevenue = roundCurrency(cashRev),
            upiRevenue = roundCurrency(upiRev),
            cardRevenue = roundCurrency(cardRev),
            topBestsellers = bestsellers
        )
    }

    private fun periodCutoffMillis(period: AnalyticsPeriod, nowMillis: Long): Long {
        if (period == AnalyticsPeriod.ALL_TIME) return 0L
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return when (period) {
            AnalyticsPeriod.DAILY -> cal.timeInMillis
            AnalyticsPeriod.WEEKLY -> cal.timeInMillis - (6L * 24L * 60L * 60L * 1000L)
            AnalyticsPeriod.MONTHLY -> cal.timeInMillis - (29L * 24L * 60L * 60L * 1000L)
            AnalyticsPeriod.ALL_TIME -> 0L
        }
    }

    private fun centerLine(text: String, width: Int): String {
        val clean = truncate(text, width)
        val leftPad = ((width - clean.length) / 2).coerceAtLeast(0)
        return " ".repeat(leftPad) + clean
    }

    private fun formatLeftRight(left: String, right: String, width: Int): String {
        val maxLeft = (width - right.length - 1).coerceAtLeast(1)
        val cleanLeft = truncate(left, maxLeft)
        val spaces = (width - cleanLeft.length - right.length).coerceAtLeast(1)
        return cleanLeft + " ".repeat(spaces) + right
    }

    private fun formatColumns(
        c1: String,
        w1: Int,
        c2: String,
        w2: Int,
        c3: String,
        w3: Int
    ): String {
        return "${c1.padEnd(w1)} ${c2.padStart(w2)} ${c3.padStart(w3)}"
    }

    private fun truncate(text: String, maxLen: Int): String {
        if (maxLen <= 0) return ""
        return if (text.length <= maxLen) text else text.take((maxLen - 1).coerceAtLeast(1)) + "…"
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0
    private fun roundQty(value: Double): Double = (value * 1000.0).roundToInt() / 1000.0
}
