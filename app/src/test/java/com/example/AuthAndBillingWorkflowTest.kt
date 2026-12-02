package com.example

import com.example.billing.BillingEngine
import com.example.billing.BillingViewModel
import com.example.billing.CafeSettings
import com.example.billing.FoodType
import com.example.billing.FoodTypeFilter
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PaymentStatus
import com.example.security.AuthLogic
import com.example.security.PasswordHasher
import com.example.security.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthAndBillingWorkflowTest {

    @Test
    fun passwordHasher_usesUniqueSaltAndVerifiesCorrectly() {
        val hash1 = PasswordHasher.hashPassword("CafeAdmin@2026")
        val hash2 = PasswordHasher.hashPassword("CafeAdmin@2026")

        assertNotEquals(hash1, hash2)
        assertFalse(hash1.contains("CafeAdmin@2026"))
        assertTrue(PasswordHasher.verifyPassword("CafeAdmin@2026", hash1))
        assertFalse(PasswordHasher.verifyPassword("WrongPassword", hash1))
    }

    @Test
    fun authFlow_supportsAdminAndStaffLoginWrongPasswordLockoutAndLogout() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "cashier1", "StaffPass99")

        assertNotNull(vm.uiState.value.auth.activeSession)
        assertEquals(UserRole.ADMIN, vm.uiState.value.auth.activeSession?.role)

        // Logout clears session
        vm.onLogout()
        assertNull(vm.uiState.value.auth.activeSession)

        // Staff login with wrong password rejected
        vm.onLogin(UserRole.STAFF, "cashier1", "WrongPass")
        assertNull(vm.uiState.value.auth.activeSession)
        assertNotNull(vm.uiState.value.auth.authError)

        // Staff login with correct password succeeds
        vm.onLogin(UserRole.STAFF, "cashier1", "StaffPass99")
        assertEquals(UserRole.STAFF, vm.uiState.value.auth.activeSession?.role)

        // Brute-force lockout after 5 wrong attempts
        vm.onLogout()
        repeat(AuthLogic.MAX_FAILED_ATTEMPTS) {
            vm.onLogin(UserRole.ADMIN, "admin", "badpass")
        }
        assertTrue(vm.uiState.value.auth.lockoutUntilMillis > System.currentTimeMillis())
        // Even correct password is blocked while locked out
        vm.onLogin(UserRole.ADMIN, "admin", "AdminPass99")
        assertNull(vm.uiState.value.auth.activeSession)
    }

    @Test
    fun rbac_blocksStaffFromAdminMenuCategoryAndSettingsMutations() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "staff", "StaffPass99")
        vm.onLogout()
        vm.onLogin(UserRole.STAFF, "staff", "StaffPass99")

        val initialMenuSize = vm.uiState.value.menuItems.size
        val initialCategorySize = vm.uiState.value.categories.size
        val initialGst = vm.uiState.value.settings.gstRatePercent

        // Staff attempts restricted admin mutations
        assertFalse(
            vm.onAddCustomMenuItem(
                name = "Unauthorized Dish",
                description = "Desc",
                price = 150.0,
                categoryId = BillingEngine.CAT_CURRIES,
                foodType = FoodType.VEG,
                isAvailable = true,
                imagePath = "images/veg/paneer_butter_masala.webp",
                isSignature = false
            )
        )
        assertFalse(vm.onAddCategory("Secret Category"))
        vm.onToggleMenuItemAvailability("veg_masala_dosa", false)
        assertTrue(vm.uiState.value.menuById["veg_masala_dosa"]?.isAvailable == true)
        vm.onDeleteMenuItem("veg_masala_dosa")
        vm.onUpdateSettings(CafeSettings(cafeName = "Hacked", gstRatePercent = 0.0))

        assertEquals(initialMenuSize, vm.uiState.value.menuItems.size)
        assertEquals(initialCategorySize, vm.uiState.value.categories.size)
        assertEquals(initialGst, vm.uiState.value.settings.gstRatePercent, 0.001)
    }

    @Test
    fun billingAndPayment_preventsDuplicateBillsAndDuplicatePayments() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "", "")

        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onIncrementItem("veg_paneer_butter_masala")
        vm.onOrderTypeChange(OrderType.DINE_IN)
        vm.onCollectPaymentNowChange(false) // Save as UNPAID

        val t0 = 1_700_000_000_000L
        vm.onGenerateBill(nowMillis = t0)
        // Rapid duplicate click must NOT create a second bill
        vm.onGenerateBill(nowMillis = t0 + 100L)

        assertEquals(1, vm.uiState.value.billHistory.size)
        assertTrue(vm.uiState.value.cartQuantities.isEmpty())

        val generatedBill = vm.uiState.value.billHistory.first()
        assertEquals(PaymentStatus.UNPAID, generatedBill.paymentStatus)
        assertNull(generatedBill.paymentRecord)
        // Unpaid bill must NOT count as collected revenue
        assertEquals(0.0, vm.uiState.value.shiftStats.collectedRevenue, 0.01)
        assertTrue(vm.uiState.value.shiftStats.pendingRevenue > 0.0)

        // Settle payment via UPI
        vm.onRecordPayment(generatedBill.billNumber, PaymentMethod.UPI, "UPI-998877", nowMillis = t0 + 5_000L)
        val paidBill = vm.uiState.value.billHistory.first()
        assertEquals(PaymentStatus.PAID, paidBill.paymentStatus)
        assertEquals(PaymentMethod.UPI, paidBill.paymentRecord?.method)
        assertEquals("PAY-5001", paidBill.paymentRecord?.paymentId)
        assertEquals(paidBill.summary.grandTotal, vm.uiState.value.shiftStats.collectedRevenue, 0.01)
        assertEquals(0.0, vm.uiState.value.shiftStats.pendingRevenue, 0.01)

        // Attempt duplicate payment on already-paid bill -> must be ignored!
        vm.onRecordPayment(generatedBill.billNumber, PaymentMethod.CARD, "CARD-1111", nowMillis = t0 + 10_000L)
        val afterSecondAttempt = vm.uiState.value.billHistory.first()
        assertEquals(PaymentMethod.UPI, afterSecondAttempt.paymentRecord?.method)
        assertEquals("PAY-5001", afterSecondAttempt.paymentRecord?.paymentId)
        assertEquals(5002, vm.uiState.value.nextPaymentSequence)
    }

    @Test
    fun adminFoodAndCategoryCrud_addEditDeleteAndCleanupCart() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "", "")

        // Add custom category
        assertTrue(vm.onAddCategory("Chef Specials"))
        val specialsCat = vm.uiState.value.categories.first { it.name == "Chef Specials" }

        // Add item to Chef Specials category
        assertTrue(
            vm.onAddCustomMenuItem(
                name = "Kadhai Paneer Royal",
                description = "Char-roasted cottage cheese with bell peppers and whole coriander.",
                price = 290.0,
                categoryId = specialsCat.id,
                foodType = FoodType.VEG,
                isAvailable = true,
                imagePath = "images/veg/shahi_paneer.webp",
                isSignature = true
            )
        )
        val addedDish = vm.uiState.value.menuItems.first { it.name == "Kadhai Paneer Royal" }
        assertEquals("images/veg/shahi_paneer.webp", addedDish.imagePath)

        // Cannot delete category while item belongs to it
        vm.onDeleteCategory(specialsCat.id)
        assertTrue(vm.uiState.value.categories.any { it.id == specialsCat.id })

        // Edit dish price & name
        assertTrue(
            vm.onUpdateMenuItem(
                itemId = addedDish.id,
                name = "Jeeteshwar Kadhai Paneer",
                description = "Fresh paneer tossed in spicy kadhai masala.",
                price = 310.0,
                categoryId = specialsCat.id,
                foodType = FoodType.VEG,
                isAvailable = true,
                imagePath = "images/veg/paneer_butter_masala.webp",
                isSignature = true
            )
        )
        assertEquals(310.0, vm.uiState.value.menuById[addedDish.id]?.price ?: 0.0, 0.01)
        assertEquals("images/veg/paneer_butter_masala.webp", vm.uiState.value.menuById[addedDish.id]?.imagePath)

        // Add dish to cart, then delete dish -> cart should clean up orphan ID automatically
        vm.onIncrementItem(addedDish.id)
        assertEquals(1, vm.uiState.value.cartQuantities[addedDish.id])
        vm.onDeleteMenuItem(addedDish.id)
        assertNull(vm.uiState.value.cartQuantities[addedDish.id])

        // Now category is empty -> deleting succeeds cleanly
        vm.onDeleteCategory(specialsCat.id)
        assertFalse(vm.uiState.value.categories.any { it.id == specialsCat.id })
    }

    @Test
    fun adminRenameCategoryAndRotatePassword_enforcesValidationAndRbac() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "staff", "StaffPass99")

        // Rename category succeeds for Admin
        assertTrue(vm.onRenameCategory(BillingEngine.CAT_CURRIES, "Royal Curries"))
        assertEquals(
            "Royal Curries",
            vm.uiState.value.categories.first { it.id == BillingEngine.CAT_CURRIES }.name
        )

        // Duplicate or too-short category name rejected
        assertFalse(vm.onRenameCategory(BillingEngine.CAT_STARTERS, "Royal Curries"))
        assertFalse(vm.onRenameCategory(BillingEngine.CAT_STARTERS, "A"))

        // Admin password rotation rejects wrong current password and updates hash on valid request
        assertFalse(vm.onChangeAdminPassword("WrongCurrent", "NewAdminPass1"))
        assertTrue(vm.onChangeAdminPassword("AdminPass99", "NewAdminPass1"))

        // Old password fails, new password succeeds
        vm.onLogout()
        vm.onLogin(UserRole.ADMIN, "admin", "AdminPass99")
        assertNull(vm.uiState.value.auth.activeSession)

        vm.onLogin(UserRole.ADMIN, "admin", "NewAdminPass1")
        assertEquals(UserRole.ADMIN, vm.uiState.value.auth.activeSession?.role)

        // Staff cannot rename category or change admin password
        vm.onLogout()
        vm.onLogin(UserRole.STAFF, "staff", "StaffPass99")
        assertFalse(vm.onRenameCategory(BillingEngine.CAT_CURRIES, "Hacked Cat"))
        assertFalse(vm.onChangeAdminPassword("NewAdminPass1", "HackedPass1"))
    }

    @Test
    fun decoupledSearchAndLargeShiftAnalytics_stayAccurateAndFast() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "", "")

        // Add item to cart, then search for a different item -> cart & bill summary stay untouched
        vm.onIncrementItem("veg_paneer_butter_masala")
        val totalBeforeSearch = vm.uiState.value.billSummary.grandTotal
        vm.onSearchQueryChange("biryani")
        assertEquals(totalBeforeSearch, vm.uiState.value.billSummary.grandTotal, 0.001)
        assertEquals(2, vm.uiState.value.filteredMenu.size)
        assertTrue(vm.uiState.value.filteredMenu.all { it.name.contains("Biryani", ignoreCase = true) })

        // Generate 300 bills and verify single-pass shift stats stay 100% exact
        val menuById = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu())
        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = mapOf("veg_aloo_paratha" to 1),
            menuById = menuById,
            orderType = OrderType.DINE_IN,
            promoCode = "",
            settings = CafeSettings(gstRatePercent = 5.0)
        )
        val generated = (1..300).map { i ->
            val isPaid = i % 3 != 0
            val day = (i % 10) + 10
            val method = when (i % 3) {
                1 -> PaymentMethod.CASH
                2 -> PaymentMethod.UPI
                else -> PaymentMethod.CARD
            }
            com.example.billing.CompletedBill(
                billNumber = "JC-${1000 + i}",
                dateKey = "2026-11-$day",
                displayDate = "$day Nov 2026",
                timestampFormatted = "$day Nov 2026, 12:00 PM",
                cafeName = "JEETESHWAR CAFE",
                customerName = "Guest $i",
                orderType = OrderType.DINE_IN,
                tableLabel = "T1",
                summary = summary,
                paymentStatus = if (isPaid) PaymentStatus.PAID else PaymentStatus.UNPAID,
                paymentRecord = if (isPaid) {
                    com.example.billing.PaymentRecord(
                        paymentId = "PAY-${5000 + i}",
                        billNumber = "JC-${1000 + i}",
                        method = method,
                        amount = summary.grandTotal,
                        reference = "",
                        paidAtFormatted = "$day Nov 2026, 12:00 PM"
                    )
                } else null,
                createdByRole = UserRole.ADMIN,
                createdByUser = "admin",
                formattedReceiptText = ""
            )
        }

        val stats = BillingEngine.calculateShiftStats(generated)
        assertEquals(300, stats.billCount)
        assertEquals(200, stats.paidBillCount)
        assertEquals(100, stats.unpaidBillCount)
        assertEquals(10, stats.dateWiseSales.size)
        assertEquals(summary.grandTotal * 200, stats.collectedRevenue, 0.05)
        assertEquals(summary.grandTotal * 100, stats.pendingRevenue, 0.05)
    }

    @Test
    fun vegAndNonVegClassification_filtersAdminCrudAvailabilityAndMixedBilling() {
        val vm = BillingViewModel()
        vm.onCompleteFirstRunSetup("admin", "AdminPass99", "staff", "StaffPass99")

        assertEquals(20, vm.uiState.value.menuItems.size)
        assertEquals(10, vm.uiState.value.vegCount)
        assertEquals(10, vm.uiState.value.nonVegCount)

        // Filter VEG -> exclusively 10 VEG items
        vm.onFoodTypeFilterSelect(FoodTypeFilter.VEG)
        assertEquals(10, vm.uiState.value.filteredMenu.size)
        assertTrue(vm.uiState.value.filteredMenu.all { it.foodType == FoodType.VEG })

        // Filter NON-VEG -> exclusively 10 NON-VEG items
        vm.onFoodTypeFilterSelect(FoodTypeFilter.NON_VEG)
        assertEquals(10, vm.uiState.value.filteredMenu.size)
        assertTrue(vm.uiState.value.filteredMenu.all { it.foodType == FoodType.NON_VEG })

        // Filter ALL -> all 20 items restored
        vm.onFoodTypeFilterSelect(FoodTypeFilter.ALL)
        assertEquals(20, vm.uiState.value.filteredMenu.size)

        // Admin adds a new NON-VEG dish with explicit imagePath and availability
        assertTrue(
            vm.onAddCustomMenuItem(
                name = "Smoked Mutton Keema",
                description = "Spiced minced lamb slow-cooked in royal spices.",
                price = 390.0,
                categoryId = BillingEngine.CAT_CURRIES,
                foodType = FoodType.NON_VEG,
                isAvailable = true,
                imagePath = "images/non-veg/mutton_curry.webp",
                isSignature = true
            )
        )
        assertEquals(11, vm.uiState.value.nonVegCount)
        val newNonVeg = vm.uiState.value.menuItems.first { it.name == "Smoked Mutton Keema" }
        assertEquals(FoodType.NON_VEG, newNonVeg.foodType)
        assertEquals("images/non-veg/mutton_curry.webp", newNonVeg.imagePath)
        assertTrue(newNonVeg.isAvailable)

        // Toggle dish unavailable -> cart must reject adding it
        vm.onToggleMenuItemAvailability(newNonVeg.id, false)
        assertFalse(vm.uiState.value.menuById[newNonVeg.id]?.isAvailable ?: true)
        vm.onIncrementItem(newNonVeg.id)
        assertNull(vm.uiState.value.cartQuantities[newNonVeg.id])

        // Re-enable availability -> Staff signs in and mixes VEG + NON-VEG in one Dine-In bill
        vm.onToggleMenuItemAvailability(newNonVeg.id, true)
        vm.onLogout()
        vm.onLogin(UserRole.STAFF, "staff", "StaffPass99")

        vm.onFoodTypeFilterSelect(FoodTypeFilter.VEG)
        vm.onIncrementItem("veg_paneer_tikka") // 250 VEG
        vm.onFoodTypeFilterSelect(FoodTypeFilter.NON_VEG)
        vm.onIncrementItem("nonveg_chicken_biryani") // 250 NON-VEG
        vm.onIncrementItem("nonveg_chicken_biryani") // x2 = 500 NON-VEG
        vm.onOrderTypeChange(OrderType.DINE_IN)
        vm.onTableSelect("T4")
        vm.onPaymentMethodChange(PaymentMethod.CARD)
        vm.onCollectPaymentNowChange(true)

        val t0 = 1_710_000_000_000L
        vm.onGenerateBill(nowMillis = t0)

        assertEquals(1, vm.uiState.value.billHistory.size)
        val mixedBill = vm.uiState.value.billHistory.first()
        assertEquals(3, mixedBill.summary.totalItemCount)
        assertEquals(750.0, mixedBill.summary.subtotal, 0.01)
        assertEquals(PaymentStatus.PAID, mixedBill.paymentStatus)
        assertEquals(PaymentMethod.CARD, mixedBill.paymentRecord?.method)
        assertTrue(mixedBill.summary.lineItems.any { it.foodType == FoodType.VEG })
        assertTrue(mixedBill.summary.lineItems.any { it.foodType == FoodType.NON_VEG })
        assertEquals(mixedBill.summary.grandTotal, vm.uiState.value.shiftStats.cardRevenue, 0.01)
    }
}
