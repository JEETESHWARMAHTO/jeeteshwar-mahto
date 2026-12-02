package com.example

import com.example.billing.AnalyticsAndThermalEngine
import com.example.billing.AnalyticsPeriod
import com.example.billing.BillLifecycleStatus
import com.example.billing.BillingEngine
import com.example.billing.BillingViewModel
import com.example.billing.ExpenseCategory
import com.example.billing.FoodType
import com.example.billing.KitchenOrderStatus
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PaymentStatus
import com.example.billing.PortionSize
import com.example.billing.TableStatus
import com.example.billing.ThermalPaperWidth
import com.example.security.InputSanitizer
import com.example.security.StaffPermissions
import com.example.security.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PosAdvancedWorkflowTest {

    private fun authenticatedAdminVm(): BillingViewModel {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "Admin@2026", "staff1", "Staff@2026")
        return vm
    }

    @Test
    fun menuCustomization_portionsAndAddOnsCalculateAccurateLineTotalsAndAllowMultipleVariants() {
        val vm = authenticatedAdminVm()
        // Paneer Butter Masala base price = ₹280
        // Half (0.70x = ₹196) + Extra Cheese (₹40) = ₹236 x 1
        vm.onAddCustomizedItem(
            itemId = "veg_paneer_butter_masala",
            portion = PortionSize.HALF,
            addOnIds = listOf("addon_extra_cheese"),
            quantityToAdd = 1
        )
        // Full (1.45x = ₹406) + Butter Naan (₹50) = ₹456 x 2 = ₹912
        vm.onAddCustomizedItem(
            itemId = "veg_paneer_butter_masala",
            portion = PortionSize.FULL,
            addOnIds = listOf("addon_butter_naan"),
            quantityToAdd = 2
        )

        val state = vm.uiState.value
        assertEquals(2, state.billSummary.lineItems.size)
        assertEquals(3, state.cartQuantities["veg_paneer_butter_masala"])
        assertEquals(236.0 + 912.0, state.billSummary.subtotal, 0.01)

        val halfLine = state.billSummary.lineItems.first { it.portionLabel == "Half" }
        assertTrue(halfLine.addOnsSummary.contains("Extra Cheese"))
        assertEquals(236.0, halfLine.unitPrice, 0.01)

        // Default menu has Bestseller & New Arrival badges configured
        assertTrue(state.menuItems.any { it.isBestseller })
        assertTrue(state.menuItems.any { it.isNewArrival })
    }

    @Test
    fun dynamicCoupons_adminCanCreateToggleAndApplyCustomCoupon() {
        val vm = authenticatedAdminVm()
        assertTrue(vm.onSaveCoupon("DIWALI25", "Festive 25% off", isPercentage = true, value = 25.0, minSubtotal = 300.0))

        vm.onIncrementItem("nonveg_mutton_curry") // ₹400
        vm.onApplyPromo("DIWALI25")
        assertEquals(100.0, vm.uiState.value.billSummary.discount.amount, 0.01)
        assertTrue(vm.uiState.value.billSummary.discount.promoApplied)
        assertTrue(vm.uiState.value.billSummary.discount.reason.contains("DIWALI25"))

        // Pausing the coupon immediately invalidates its discount
        vm.onToggleCouponActive("DIWALI25", false)
        assertFalse(vm.uiState.value.billSummary.discount.promoApplied)
        assertFalse(vm.uiState.value.billSummary.discount.reason.contains("DIWALI25"))
    }

    @Test
    fun billingFlow_dispatchesKitchenTicketDeductsInventoryAndAwardsLoyaltyPoints() {
        val vm = authenticatedAdminVm()
        val initialChicken = vm.uiState.value.ingredients.first { it.id == "ing_chicken" }.currentStock
        val initialBasmati = vm.uiState.value.ingredients.first { it.id == "ing_basmati" }.currentStock

        vm.onCustomerNameChange("Rohan Sharma")
        vm.onCustomerMobileChange("9876543210")
        vm.onIncrementItem("nonveg_chicken_biryani") // ₹250
        vm.onIncrementItem("nonveg_chicken_biryani") // ₹500 subtotal
        vm.onCollectPaymentNowChange(true)
        vm.onPaymentMethodChange(PaymentMethod.UPI)

        val t0 = 1_730_000_000_000L
        vm.onGenerateBill(nowMillis = t0)

        val state = vm.uiState.value
        assertEquals(1, state.billHistory.size)
        val bill = state.billHistory.first()
        assertEquals("9876543210", bill.customerMobile)
        assertTrue(bill.loyaltyPointsEarned >= 4)

        // 1. Kitchen Display System auto-received KOT in PREPARING status
        assertEquals(1, state.kitchenOrders.size)
        val kot = state.kitchenOrders.first()
        assertEquals(bill.billNumber, kot.billNumber)
        assertEquals(KitchenOrderStatus.PREPARING, kot.status)
        assertEquals(2, kot.items.first().quantity)

        // KDS progression: Preparing -> Ready -> Completed
        vm.onAdvanceKitchenOrderStatus(kot.kotId, KitchenOrderStatus.READY, t0 + 60_000L)
        assertEquals(KitchenOrderStatus.READY, vm.uiState.value.kitchenOrders.first().status)
        vm.onAdvanceKitchenOrderStatus(kot.kotId, KitchenOrderStatus.COMPLETED, t0 + 120_000L)
        assertEquals(KitchenOrderStatus.COMPLETED, vm.uiState.value.kitchenOrders.first().status)

        // 2. Inventory auto-deducted for 2x Chicken Biryani (2 * 0.24 kg = 0.48 kg each)
        val afterChicken = vm.uiState.value.ingredients.first { it.id == "ing_chicken" }.currentStock
        val afterBasmati = vm.uiState.value.ingredients.first { it.id == "ing_basmati" }.currentStock
        assertEquals(initialChicken - 0.48, afterChicken, 0.005)
        assertEquals(initialBasmati - 0.48, afterBasmati, 0.005)
        assertTrue(vm.uiState.value.stockHistory.isNotEmpty())

        // 3. Customer CRM profile created with total spent & loyalty points; redeemable on next order
        val customer = vm.uiState.value.customers.firstOrNull { it.mobile == "9876543210" }
        assertNotNull(customer)
        assertEquals(1, customer!!.orderCount)
        assertEquals(bill.summary.grandTotal, customer.totalSpent, 0.01)
        assertEquals(bill.loyaltyPointsEarned, customer.loyaltyPoints)

        vm.onCustomerMobileChange("9876543210")
        assertNotNull(vm.uiState.value.matchedCustomer)
        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onLoyaltyPointsToRedeemChange(customer.loyaltyPoints)
        assertEquals(customer.loyaltyPoints.toDouble(), vm.uiState.value.billSummary.loyaltyDiscountAmount, 0.01)
    }

    @Test
    fun splitAndMergeBills_equalSplitItemSplitAndMergeUnpaidDineInWorkAccurately() {
        val vm = authenticatedAdminVm()
        val t0 = 1_730_100_000_000L

        // Equal 2-way split on active cart
        vm.onIncrementItem("veg_paneer_butter_masala") // ₹280
        vm.onIncrementItem("nonveg_butter_chicken") // ₹350
        vm.onCollectPaymentNowChange(true)
        vm.onSplitActiveCartEqually(parts = 2, nowMillis = t0)

        val afterEqual = vm.uiState.value.billHistory
        assertEquals(2, afterEqual.size)
        assertTrue(afterEqual.any { it.billNumber.endsWith("-A") })
        assertTrue(afterEqual.any { it.billNumber.endsWith("-B") })

        // Create two unpaid Dine-In bills and merge them
        vm.onCollectPaymentNowChange(false)
        vm.onOrderTypeChange(OrderType.DINE_IN)
        vm.onTableSelect("T2")
        vm.onIncrementItem("veg_masala_dosa") // ₹120
        vm.onGenerateBill(nowMillis = t0 + 2_000L)
        val unpaid1 = vm.uiState.value.billHistory.first().billNumber

        vm.onTableSelect("T3")
        vm.onIncrementItem("veg_dal_makhani") // ₹200
        vm.onIncrementItem("veg_aloo_paratha") // ₹100
        vm.onGenerateBill(nowMillis = t0 + 4_000L)
        val unpaid2 = vm.uiState.value.billHistory.first().billNumber

        vm.onMergeUnpaidBills(listOf(unpaid1, unpaid2), targetTable = "T4", nowMillis = t0 + 6_000L)
        val mergedBill = vm.uiState.value.billHistory.first()
        assertEquals("T4", mergedBill.tableLabel)
        assertEquals(BillLifecycleStatus.ACTIVE, mergedBill.billStatus)
        assertEquals(3, mergedBill.summary.lineItems.size)

        // Old source bills are retired as MERGED so they are never double-counted
        assertEquals(BillLifecycleStatus.MERGED, vm.uiState.value.billHistory.first { it.billNumber == unpaid1 }.billStatus)
        assertEquals(BillLifecycleStatus.MERGED, vm.uiState.value.billHistory.first { it.billNumber == unpaid2 }.billStatus)

        // Now split the merged unpaid bill by item indices (item 0 vs items 1,2)
        vm.onSplitUnpaidBillByItems(mergedBill.billNumber, setOf(0), nowMillis = t0 + 8_000L)
        assertEquals(BillLifecycleStatus.MERGED, vm.uiState.value.billHistory.first { it.billNumber == mergedBill.billNumber }.billStatus)
        val partA = vm.uiState.value.billHistory.first { it.billNumber == "${mergedBill.billNumber}-A" }
        val partB = vm.uiState.value.billHistory.first { it.billNumber == "${mergedBill.billNumber}-B" }
        assertEquals(1, partA.summary.lineItems.size)
        assertEquals(2, partB.summary.lineItems.size)
    }

    @Test
    fun refundAndCancel_enforcesPermissionsMandatoryReasonAndReturnsPreparingStock() {
        val vm = authenticatedAdminVm()
        val t0 = 1_730_200_000_000L
        val paneerBefore = vm.uiState.value.ingredients.first { it.id == "ing_paneer" }.currentStock

        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onCollectPaymentNowChange(true)
        vm.onGenerateBill(nowMillis = t0)
        val billNumber = vm.uiState.value.billHistory.first().billNumber

        // Stock was deducted
        val paneerAfterOrder = vm.uiState.value.ingredients.first { it.id == "ing_paneer" }.currentStock
        assertTrue(paneerAfterOrder < paneerBefore)

        // Switch to Staff (default canRefundOrCancel = false) -> blocked
        vm.onLogout()
        vm.onLogin(UserRole.STAFF, "staff1", "Staff@2026")
        assertFalse(vm.onCancelOrRefundBill(billNumber, "Guest changed mind", t0 + 5_000L))

        // Switch back to Admin -> blank/short reason rejected, valid reason refunds & returns stock
        vm.onLogout()
        vm.onLogin(UserRole.ADMIN, "admin", "Admin@2026")
        assertFalse(vm.onCancelOrRefundBill(billNumber, "no", t0 + 6_000L))
        assertTrue(vm.onCancelOrRefundBill(billNumber, "Guest cancelled before prep", t0 + 7_000L))

        val refunded = vm.uiState.value.billHistory.first { it.billNumber == billNumber }
        assertEquals(BillLifecycleStatus.REFUNDED, refunded.billStatus)
        assertEquals(0.0, vm.uiState.value.shiftStats.collectedRevenue, 0.01)

        // Because KOT was still PREPARING, paneer stock was returned
        val paneerAfterRefund = vm.uiState.value.ingredients.first { it.id == "ing_paneer" }.currentStock
        assertEquals(paneerBefore, paneerAfterRefund, 0.005)
    }

    @Test
    fun thermalFormattingAndHtmlInvoice_respects58mmAnd80mmWidthsAndEscapesHtml() {
        val vm = authenticatedAdminVm()
        vm.onCustomerNameChange("Raj <script>alert(1)</script>")
        vm.onIncrementItem("veg_masala_dosa")
        vm.onGenerateBill(nowMillis = 1_730_300_000_000L)
        val bill = vm.uiState.value.billHistory.first()

        val slip58 = AnalyticsAndThermalEngine.formatThermalReceipt(bill, ThermalPaperWidth.MM_58)
        val slip80 = AnalyticsAndThermalEngine.formatThermalReceipt(bill, ThermalPaperWidth.MM_80)
        assertTrue(slip58.lines().all { it.length <= ThermalPaperWidth.MM_58.columns })
        assertTrue(slip80.lines().all { it.length <= ThermalPaperWidth.MM_80.columns })

        val html = AnalyticsAndThermalEngine.buildPrintableInvoiceHtml(bill, ThermalPaperWidth.MM_80)
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains(bill.billNumber))
        assertEquals("&lt;b&gt;Test&lt;/b&gt;", InputSanitizer.escapeHtml("<b>Test</b>"))
    }

    @Test
    fun inventoryPurchaseAndAnalytics_tracksVegVsNonVegBestsellersExpensesAndNetProfit() {
        val vm = authenticatedAdminVm()
        val now = 1_730_400_000_000L

        // Bill 1: VEG Paneer Butter Masala x 2
        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onCollectPaymentNowChange(true)
        vm.onPaymentMethodChange(PaymentMethod.CASH)
        vm.onGenerateBill(nowMillis = now)

        // Bill 2: NON-VEG Mutton Curry x 1
        vm.onIncrementItem("nonveg_mutton_curry")
        vm.onPaymentMethodChange(PaymentMethod.CARD)
        vm.onGenerateBill(nowMillis = now + 2_000L)

        // Stock purchase automatically creates an INVENTORY expense
        assertTrue(vm.onRecordStockPurchase("ing_paneer", quantityAdded = 2.0, totalCost = 400.0, rawNote = "Dairy delivery", nowMillis = now + 3_000L))
        // Manual operating expense
        assertTrue(vm.onAddExpense(ExpenseCategory.UTILITIES, "Gas refill", 200.0, nowMillis = now + 4_000L))

        vm.onSelectAnalyticsPeriod(AnalyticsPeriod.DAILY, nowMillis = now + 5_000L)
        val report = vm.uiState.value.analyticsReport

        assertEquals(2, report.vegUnitsSold)
        assertEquals(1, report.nonVegUnitsSold)
        assertEquals(560.0, report.vegRevenue, 0.01)
        assertEquals(400.0, report.nonVegRevenue, 0.01)
        assertEquals("Paneer Butter Masala", report.topBestsellers.first().itemName)
        assertEquals(600.0, report.totalExpenses, 0.01)
        assertEquals(report.grossCollectedRevenue - 600.0, report.netProfit, 0.01)

        // Staff permissions update & audit log check
        vm.onUpdateStaffPermissions(StaffPermissions(canApplyDiscounts = false, canRefundOrCancel = true))
        assertFalse(vm.uiState.value.settings.staffPermissions.canApplyDiscounts)
        assertTrue(vm.uiState.value.settings.staffPermissions.canRefundOrCancel)
        assertTrue(vm.uiState.value.staffActivities.any { it.action == "STOCK_PURCHASE" })
        assertTrue(vm.uiState.value.staffActivities.any { it.action == "BILL_CREATED" })
    }

    @Test
    fun tableManagement_tracksAvailableReservedAndOccupiedStatesFromLiveOrders() {
        val vm = authenticatedAdminVm()
        val now = 1_730_500_000_000L

        // Initially all 12 tables are AVAILABLE
        val initialTables = vm.uiState.value.computeTableStates()
        assertEquals(12, initialTables.size)
        assertTrue(initialTables.all { it.status == TableStatus.AVAILABLE })

        // Reserve T5 for a guest
        vm.onReserveTable("T5", "Verma Family 8 PM")
        val t5Reserved = vm.uiState.value.computeTableStates().first { it.code == "T5" }
        assertEquals(TableStatus.RESERVED, t5Reserved.status)
        assertEquals("Verma Family 8 PM", t5Reserved.reservationNote)

        // Release T5 -> Available again
        vm.onReleaseReservedTable("T5")
        assertEquals(TableStatus.AVAILABLE, vm.uiState.value.computeTableStates().first { it.code == "T5" }.status)

        // Start unpaid Dine-In order on T3 -> T3 automatically becomes OCCUPIED
        vm.onStartOrderForTable("T3", "Aarav")
        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onCollectPaymentNowChange(false)
        vm.onGenerateBill(nowMillis = now)
        val t3Occupied = vm.uiState.value.computeTableStates().first { it.code == "T3" }
        assertEquals(TableStatus.OCCUPIED, t3Occupied.status)
        assertEquals("Aarav", t3Occupied.activeGuestName)
        assertTrue(t3Occupied.activeBillTotal > 0.0)

        // Paying the bill AND completing its KOT releases T3 back to AVAILABLE
        val bill = vm.uiState.value.billHistory.first()
        val kot = vm.uiState.value.kitchenOrders.first()
        vm.onRecordPayment(bill.billNumber, PaymentMethod.UPI, "UPI123", nowMillis = now + 2_000L)
        vm.onAdvanceKitchenOrderStatus(kot.kotId, KitchenOrderStatus.COMPLETED, nowMillis = now + 4_000L)
        assertEquals(TableStatus.AVAILABLE, vm.uiState.value.computeTableStates().first { it.code == "T3" }.status)
    }

    @Test
    fun removeCartLineAndTodaySnapshot_removeLineInOneTapAndComputeLiveDashboardMetrics() {
        val vm = authenticatedAdminVm()
        val now = 1_730_600_000_000L

        // Add qty 3 of Paneer Butter Masala and qty 1 of Masala Dosa
        repeat(3) { vm.onIncrementItem("veg_paneer_butter_masala") }
        vm.onIncrementItem("veg_masala_dosa")
        assertEquals(4, vm.uiState.value.billSummary.totalItemCount)

        // 1-tap remove removes entire multi-quantity line item cleanly
        vm.onRemoveCartLine("veg_paneer_butter_masala")
        assertEquals(1, vm.uiState.value.billSummary.totalItemCount)
        assertEquals("Masala Dosa", vm.uiState.value.billSummary.lineItems.single().itemName)

        // Generate 1 paid bill and verify TodayPosSnapshot reflects exact live totals
        vm.onCollectPaymentNowChange(true)
        vm.onPaymentMethodChange(PaymentMethod.CASH)
        vm.onGenerateBill(nowMillis = now)
        val generatedBill = vm.uiState.value.billHistory.first()
        val snapshot = vm.uiState.value.computeTodaySnapshot(generatedBill.dateKey)

        assertEquals(1, snapshot.todayTotalOrders)
        assertEquals(generatedBill.summary.grandTotal, snapshot.todayCollectedSales, 0.01)
        assertEquals(0, snapshot.pendingUnpaidBills)
        assertEquals(1, snapshot.pendingKitchenOrders)
        assertEquals(1, snapshot.totalPendingOrders)
    }
}
