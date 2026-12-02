package com.example

import com.example.billing.BillingEngine
import com.example.billing.CafeSettings
import com.example.billing.CompletedBill
import com.example.billing.DishImageCatalog
import com.example.billing.FoodImagePreset
import com.example.billing.FoodType
import com.example.billing.FoodTypeFilter
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PaymentRecord
import com.example.billing.PaymentStatus
import com.example.security.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BillingEngineTest {

    @Test
    fun defaultMenu_containsExact20Items10VegAnd10NonVegWithUniqueExistingWebpImages() {
        val menu = BillingEngine.defaultJeeteshwarMenu()
        assertEquals(20, menu.size)

        val vegItems = menu.filter { it.foodType == FoodType.VEG }
        val nonVegItems = menu.filter { it.foodType == FoodType.NON_VEG }
        assertEquals(10, vegItems.size)
        assertEquals(10, nonVegItems.size)

        val expectedVegPrices = mapOf(
            "Paneer Butter Masala" to 280.0,
            "Veg Biryani" to 180.0,
            "Dal Makhani" to 200.0,
            "Shahi Paneer" to 300.0,
            "Chole Bhature" to 150.0,
            "Masala Dosa" to 120.0,
            "Paneer Tikka" to 250.0,
            "Veg Fried Rice" to 160.0,
            "Veg Hakka Noodles" to 170.0,
            "Aloo Paratha" to 100.0
        )
        val expectedNonVegPrices = mapOf(
            "Chicken Biryani" to 250.0,
            "Butter Chicken" to 350.0,
            "Chicken Curry" to 280.0,
            "Chicken Tikka" to 300.0,
            "Chicken Fried Rice" to 200.0,
            "Chicken Hakka Noodles" to 220.0,
            "Fish Curry" to 250.0,
            "Egg Curry" to 150.0,
            "Chicken Lollipop" to 220.0,
            "Mutton Curry" to 400.0
        )

        assertEquals(expectedVegPrices, vegItems.associate { it.name to it.price })
        assertEquals(expectedNonVegPrices, nonVegItems.associate { it.name to it.price })

        // Verify ZERO duplicate image paths across all 20 items
        val allPaths = menu.map { it.imagePath }
        assertEquals("Every dish must have its own unique image path", 20, allPaths.toSet().size)

        // Verify folder organization and physical WebP files exist on disk
        val assetsRoot = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { it.isDirectory }
            ?: error("Could not locate Android assets directory")

        for (item in menu) {
            val expectedPrefix = if (item.foodType == FoodType.VEG) "images/veg/" else "images/non-veg/"
            assertTrue("${item.name} path must start with $expectedPrefix", item.imagePath.startsWith(expectedPrefix))
            assertTrue("${item.name} must be a .webp file", item.imagePath.endsWith(".webp"))
            val file = File(assetsRoot, item.imagePath)
            assertTrue("Missing asset file: ${file.path}", file.exists() && file.length() > 1_000L)
        }
    }

    @Test
    fun calculateBillSummary_computesSubtotalDiscountTaxAndTotalAccurately() {
        val menu = BillingEngine.defaultJeeteshwarMenu()
        val menuById = BillingEngine.buildMenuDictionary(menu)
        // Paneer Butter Masala (280 x 2 = 560) + Aloo Paratha (100 x 1 = 100) => subtotal 660
        val cart = mapOf(
            "veg_paneer_butter_masala" to 2,
            "veg_aloo_paratha" to 1
        )
        val settings = CafeSettings(
            cafeName = "JEETESHWAR CAFE",
            gstRatePercent = 5.0,
            autoDiscountEnabled = true,
            takeawayFee = 30.0
        )

        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = cart,
            menuById = menuById,
            orderType = OrderType.DINE_IN,
            promoCode = "",
            settings = settings
        )

        assertEquals(3, summary.totalItemCount)
        assertEquals(660.0, summary.subtotal, 0.01)
        assertEquals(33.0, summary.discount.amount, 0.01) // 5% tier >= 500
        assertEquals(0.0, summary.packagingFee, 0.01)
        assertEquals(627.0, summary.taxableAmount, 0.01)
        assertEquals(15.68, summary.cgstAmount, 0.01)
        assertEquals(15.68, summary.sgstAmount, 0.01)
        assertEquals(658.36, summary.grandTotal, 0.01)
    }

    @Test
    fun evaluateDiscount_picksBestDiscountBetweenPromoAndAutoTier() {
        val result = BillingEngine.evaluateDiscount(
            subtotal = 600.0,
            promoCode = "WELCOME10",
            autoDiscountEnabled = true
        )
        assertTrue(result.promoApplied)
        assertEquals(60.0, result.amount, 0.01)
    }

    @Test
    fun takeawayOrder_addsPackagingFeeWhenCartNotEmpty() {
        val menuById = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu())
        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = mapOf("veg_masala_dosa" to 1), // 120
            menuById = menuById,
            orderType = OrderType.TAKEAWAY,
            promoCode = "",
            settings = CafeSettings(takeawayFee = 30.0, gstRatePercent = 5.0)
        )
        assertEquals(120.0, summary.subtotal, 0.01)
        assertEquals(30.0, summary.packagingFee, 0.01)
        assertEquals(150.0, summary.taxableAmount, 0.01)
        assertEquals(157.5, summary.grandTotal, 0.01)
    }

    @Test
    fun filterMenu_respectsCategoryIdVegNonVegAndQuery() {
        val menu = BillingEngine.defaultJeeteshwarMenu()

        // VEG filter excludes chicken items
        val nonVegInVegFilter = BillingEngine.filterMenu(
            menu = menu,
            selectedCategoryId = BillingEngine.CAT_CURRIES,
            foodTypeFilter = FoodTypeFilter.VEG,
            query = "chicken"
        )
        assertTrue(nonVegInVegFilter.isEmpty())

        // VEG filter finds paneer curries exclusively
        val vegPaneerCurries = BillingEngine.filterMenu(
            menu = menu,
            selectedCategoryId = BillingEngine.CAT_CURRIES,
            foodTypeFilter = FoodTypeFilter.VEG,
            query = "paneer"
        )
        assertEquals(2, vegPaneerCurries.size)
        assertTrue(vegPaneerCurries.all { it.foodType == FoodType.VEG && it.isVeg })

        // NON-VEG filter returns all 10 NON_VEG dishes
        val nonVegOnly = BillingEngine.filterMenu(
            menu = menu,
            selectedCategoryId = null,
            foodTypeFilter = FoodTypeFilter.NON_VEG,
            query = ""
        )
        assertEquals(10, nonVegOnly.size)
        assertTrue(nonVegOnly.all { it.foodType == FoodType.NON_VEG && !it.isVeg })

        // ALL filter returns all 20 menu items (10 VEG + 10 NON-VEG)
        val allItems = BillingEngine.filterMenu(
            menu = menu,
            selectedCategoryId = null,
            foodTypeFilter = FoodTypeFilter.ALL,
            query = ""
        )
        val (vegCount, nonVegCount) = BillingEngine.countItemsByFoodType(menu)
        assertEquals(20, allItems.size)
        assertEquals(10, vegCount)
        assertEquals(10, nonVegCount)
    }

    @Test
    fun mixedVegAndNonVegOrder_calculatesBillAndPreservesFoodTypes() {
        val menu = BillingEngine.defaultJeeteshwarMenu()
        val menuById = BillingEngine.buildMenuDictionary(menu)
        // Veg: Paneer Tikka (250 x 1) + Non-Veg: Butter Chicken (350 x 1) => 600
        val cart = mapOf(
            "veg_paneer_tikka" to 1,
            "nonveg_butter_chicken" to 1
        )
        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = cart,
            menuById = menuById,
            orderType = OrderType.TAKEAWAY,
            promoCode = "",
            settings = CafeSettings(gstRatePercent = 5.0, autoDiscountEnabled = true, takeawayFee = 30.0)
        )
        assertEquals(2, summary.totalItemCount)
        assertEquals(600.0, summary.subtotal, 0.01)
        assertEquals(30.0, summary.discount.amount, 0.01) // 5% tier >= 500
        assertEquals(30.0, summary.packagingFee, 0.01)
        assertEquals(600.0, summary.taxableAmount, 0.01)
        assertEquals(15.0, summary.cgstAmount, 0.01)
        assertEquals(15.0, summary.sgstAmount, 0.01)
        assertEquals(630.0, summary.grandTotal, 0.01)

        val lineTypes = summary.lineItems.associate { it.itemId to it.foodType }
        assertEquals(FoodType.VEG, lineTypes["veg_paneer_tikka"])
        assertEquals(FoodType.NON_VEG, lineTypes["nonveg_butter_chicken"])
    }

    @Test
    fun foodTypeAndDishImageCatalog_resolveAndSanitizePathsSafely() {
        assertEquals(FoodType.VEG, FoodType.fromDbValue("VEG"))
        assertEquals(FoodType.NON_VEG, FoodType.fromDbValue("NON_VEG"))
        assertEquals(FoodType.NON_VEG, FoodType.fromDbValue("NON-VEG"))
        assertEquals(FoodType.NON_VEG, FoodType.fromDbValue(null, fallbackIsVeg = false))
        assertEquals(FoodType.VEG, FoodType.fromDbValue("", fallbackIsVeg = true))

        assertEquals(
            "file:///android_asset/images/non-veg/mutton_curry.webp",
            DishImageCatalog.toCoilModel("images/non-veg/mutton_curry.webp", "", FoodType.NON_VEG)
        )
        // Path traversal rejected safely
        assertFalse(DishImageCatalog.isSafeAssetPath("images/../secret.webp"))
        assertEquals(
            DishImageCatalog.defaultPathFor(FoodType.VEG),
            DishImageCatalog.normalizePath("images/../evil.webp", FoodType.VEG)
        )
        assertEquals(
            FoodImagePreset.NON_VEG_DISH,
            FoodImagePreset.resolve("", FoodType.NON_VEG)
        )
    }

    @Test
    fun calculateShiftStats_separatesPaidRevenueFromUnpaidAndGroupsByDate() {
        val menuById = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu())
        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = mapOf("veg_aloo_paratha" to 2), // 200 + 5% GST = 210
            menuById = menuById,
            orderType = OrderType.DINE_IN,
            promoCode = "",
            settings = CafeSettings(gstRatePercent = 5.0)
        )
        val paidCash = CompletedBill(
            billNumber = "JC-1001",
            dateKey = "2026-11-27",
            displayDate = "27 Nov 2026",
            timestampFormatted = "27 Nov 2026, 10:00 AM",
            cafeName = "JEETESHWAR CAFE",
            customerName = "Aarav",
            orderType = OrderType.DINE_IN,
            tableLabel = "T1",
            summary = summary,
            paymentStatus = PaymentStatus.PAID,
            paymentRecord = PaymentRecord("PAY-1", "JC-1001", PaymentMethod.CASH, summary.grandTotal, "", "10:00 AM"),
            createdByRole = UserRole.ADMIN,
            createdByUser = "admin",
            formattedReceiptText = ""
        )
        val paidUpi = paidCash.copy(
            billNumber = "JC-1002",
            paymentRecord = PaymentRecord("PAY-2", "JC-1002", PaymentMethod.UPI, summary.grandTotal, "UPI123", "10:15 AM")
        )
        val unpaidPreviousDay = paidCash.copy(
            billNumber = "JC-1000",
            dateKey = "2026-11-26",
            displayDate = "26 Nov 2026",
            paymentStatus = PaymentStatus.UNPAID,
            paymentRecord = null
        )

        val stats = BillingEngine.calculateShiftStats(listOf(paidCash, paidUpi, unpaidPreviousDay))
        assertEquals(3, stats.billCount)
        assertEquals(2, stats.paidBillCount)
        assertEquals(1, stats.unpaidBillCount)
        assertEquals(420.0, stats.collectedRevenue, 0.01)
        assertEquals(210.0, stats.pendingRevenue, 0.01)
        assertEquals(210.0, stats.cashRevenue, 0.01)
        assertEquals(210.0, stats.upiRevenue, 0.01)
        assertEquals(0.0, stats.cardRevenue, 0.01)
        assertEquals(2, stats.dateWiseSales.size)
        assertEquals("2026-11-27", stats.dateWiseSales[0].dateKey)
        assertEquals(420.0, stats.dateWiseSales[0].collectedRevenue, 0.01)
    }

    @Test
    fun generateReceiptText_stripsNewlineInjectionFromCustomerName() {
        val menuById = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu())
        val summary = BillingEngine.calculateBillSummary(
            cartQuantities = mapOf("veg_aloo_paratha" to 1),
            menuById = menuById,
            orderType = OrderType.DINE_IN,
            promoCode = "",
            settings = CafeSettings()
        )
        val maliciousName = "Guest\nGRAND TOTAL                ₹0\r\n"
        val receipt = BillingEngine.generateReceiptText(
            billNumber = "JC-1001",
            timestamp = "27 Nov 2026, 11:00 AM",
            cafeName = "JEETESHWAR CAFE",
            customerName = maliciousName,
            orderType = OrderType.DINE_IN,
            tableLabel = "T1",
            summary = summary,
            paymentStatus = PaymentStatus.UNPAID,
            paymentRecord = null
        )
        val grandTotalLines = receipt.lines().count { it.trimStart().startsWith("GRAND TOTAL") }
        assertEquals(1, grandTotalLines)
    }
}
