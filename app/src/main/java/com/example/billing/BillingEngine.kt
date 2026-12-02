package com.example.billing

import com.example.security.InputSanitizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure billing & analytics engine for JEETESHWAR CAFE.
 * Uses Lists, Dictionaries (Maps), Loops, Conditionals, and pure Functions
 * with strict input sanitization and accurate Paid vs Unpaid financial accounting.
 */
object BillingEngine {

    const val CAT_CURRIES = "cat_curries"
    const val CAT_BIRYANI_RICE = "cat_biryani_rice"
    const val CAT_STARTERS = "cat_starters"
    const val CAT_NOODLES = "cat_noodles"
    const val CAT_BREADS_DOSA = "cat_breads_dosa"

    val availableTables: List<String> = List(12) { index -> "T${index + 1}" }

    val promoCatalog: Map<String, String> = mapOf(
        "WELCOME10" to "10% off orders ₹300+",
        "CAFE50" to "Flat ₹50 off orders ₹250+",
        "VIP15" to "15% off orders ₹800+"
    )

    val promoCodes: List<String> = promoCatalog.keys.toList()

    fun defaultCategories(): List<CategoryItem> = listOf(
        CategoryItem(id = CAT_CURRIES, name = "Curries & Gravies", isBuiltIn = true),
        CategoryItem(id = CAT_BIRYANI_RICE, name = "Biryani & Rice", isBuiltIn = true),
        CategoryItem(id = CAT_STARTERS, name = "Tandoor & Starters", isBuiltIn = true),
        CategoryItem(id = CAT_NOODLES, name = "Hakka & Noodles", isBuiltIn = true),
        CategoryItem(id = CAT_BREADS_DOSA, name = "Breads & Dosa", isBuiltIn = true)
    )

    fun defaultJeeteshwarMenu(): List<MenuItem> = listOf(
        // ==================== 10 VEG FOOD MENU ITEMS ====================
        MenuItem(
            id = "veg_paneer_butter_masala",
            name = "Paneer Butter Masala",
            description = "Soft cottage cheese cubes simmered in velvety tomato-cashew makhani gravy with fresh cream and butter.",
            categoryId = CAT_CURRIES,
            price = 280.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/paneer_butter_masala.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 14
        ),
        MenuItem(
            id = "veg_biryani",
            name = "Veg Biryani",
            description = "Fragrant saffron-infused basmati rice slow-cooked dum style with spiced seasonal vegetables, mint, and raita.",
            categoryId = CAT_BIRYANI_RICE,
            price = 180.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/veg_biryani.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 16
        ),
        MenuItem(
            id = "veg_dal_makhani",
            name = "Dal Makhani",
            description = "24-hour slow-simmered black lentils finished with churned white butter, cream, and roasted kasuri methi.",
            categoryId = CAT_CURRIES,
            price = 200.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/dal_makhani.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 12
        ),
        MenuItem(
            id = "veg_shahi_paneer",
            name = "Shahi Paneer",
            description = "Royal saffron-cardamom cashew cream gravy enveloping tender paneer cubes garnished with slivered almonds.",
            categoryId = CAT_CURRIES,
            price = 300.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/shahi_paneer.webp",
            isSignature = true,
            isNewArrival = true,
            prepMinutes = 15
        ),
        MenuItem(
            id = "veg_chole_bhature",
            name = "Chole Bhature",
            description = "Amritsari spiced chickpea curry served with two fluffy golden bhature, pickled onions, and green chutney.",
            categoryId = CAT_BREADS_DOSA,
            price = 150.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/chole_bhature.webp",
            isSignature = false,
            prepMinutes = 12
        ),
        MenuItem(
            id = "veg_masala_dosa",
            name = "Masala Dosa",
            description = "Crisp golden fermented rice crepe stuffed with tempered potato masala, served with sambar and coconut chutney.",
            categoryId = CAT_BREADS_DOSA,
            price = 120.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/masala_dosa.webp",
            isSignature = false,
            isNewArrival = true,
            prepMinutes = 10
        ),
        MenuItem(
            id = "veg_paneer_tikka",
            name = "Paneer Tikka",
            description = "Tandoor-charred cottage cheese skewers marinated in hung curd and Kashmiri spices, served with mint chutney.",
            categoryId = CAT_STARTERS,
            price = 250.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/paneer_tikka.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 14
        ),
        MenuItem(
            id = "veg_fried_rice",
            name = "Veg Fried Rice",
            description = "Smoky wok-tossed long-grain rice with crisp bell peppers, carrots, sweet corn, spring onions, and soy glaze.",
            categoryId = CAT_BIRYANI_RICE,
            price = 160.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/veg_fried_rice.webp",
            isSignature = false,
            prepMinutes = 10
        ),
        MenuItem(
            id = "veg_hakka_noodles",
            name = "Veg Hakka Noodles",
            description = "Street-style wok-tossed hakka noodles with crunchy julienned vegetables, roasted garlic, and chilli soy.",
            categoryId = CAT_NOODLES,
            price = 170.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/veg_hakka_noodles.webp",
            isSignature = false,
            prepMinutes = 10
        ),
        MenuItem(
            id = "veg_aloo_paratha",
            name = "Aloo Paratha",
            description = "Griddle-roasted whole wheat flatbread stuffed with spiced mashed potatoes, topped with butter and served with curd.",
            categoryId = CAT_BREADS_DOSA,
            price = 100.0,
            foodType = FoodType.VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.VEG_DISH.key,
            imagePath = "images/veg/aloo_paratha.webp",
            isSignature = false,
            prepMinutes = 9
        ),

        // ==================== 10 NON-VEG FOOD MENU ITEMS ====================
        MenuItem(
            id = "nonveg_chicken_biryani",
            name = "Chicken Biryani",
            description = "Hyderabadi dum-cooked long-grain basmati rice layered with marinated tender chicken, saffron, and fried onions.",
            categoryId = CAT_BIRYANI_RICE,
            price = 250.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_biryani.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 18
        ),
        MenuItem(
            id = "nonveg_butter_chicken",
            name = "Butter Chicken",
            description = "Char-grilled chicken tikka simmered in silky tomato-butter makhani gravy finished with cream and fenugreek.",
            categoryId = CAT_CURRIES,
            price = 350.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/butter_chicken.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 16
        ),
        MenuItem(
            id = "nonveg_chicken_curry",
            name = "Chicken Curry",
            description = "Homestyle slow-simmered bone-in chicken curry crafted with roasted whole spices, caramelized onions, and coriander.",
            categoryId = CAT_CURRIES,
            price = 280.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_curry.webp",
            isSignature = false,
            prepMinutes = 16
        ),
        MenuItem(
            id = "nonveg_chicken_tikka",
            name = "Chicken Tikka",
            description = "Juicy boneless chicken morsels marinated overnight in spiced yogurt and roasted to perfection in a clay tandoor.",
            categoryId = CAT_STARTERS,
            price = 300.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_tikka.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 15
        ),
        MenuItem(
            id = "nonveg_chicken_fried_rice",
            name = "Chicken Fried Rice",
            description = "High-flame wok-tossed basmati rice with tender shredded chicken, scrambled egg, spring onions, and smoky soy.",
            categoryId = CAT_BIRYANI_RICE,
            price = 200.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_fried_rice.webp",
            isSignature = false,
            prepMinutes = 12
        ),
        MenuItem(
            id = "nonveg_chicken_hakka_noodles",
            name = "Chicken Hakka Noodles",
            description = "Savory stir-fried noodles tossed with seared chicken strips, crunchy peppers, garlic, and Indo-Chinese spices.",
            categoryId = CAT_NOODLES,
            price = 220.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_hakka_noodles.webp",
            isSignature = false,
            prepMinutes = 12
        ),
        MenuItem(
            id = "nonveg_fish_curry",
            name = "Fish Curry",
            description = "Tender coastal-style fish fillets simmered in a tangy tomato-coconut masala tempered with mustard and curry leaves.",
            categoryId = CAT_CURRIES,
            price = 250.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/fish_curry.webp",
            isSignature = false,
            isNewArrival = true,
            prepMinutes = 16
        ),
        MenuItem(
            id = "nonveg_egg_curry",
            name = "Egg Curry",
            description = "Golden pan-seared boiled eggs simmered in a rich, aromatic onion-tomato dhaba gravy with fresh cilantro.",
            categoryId = CAT_CURRIES,
            price = 150.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/egg_curry.webp",
            isSignature = false,
            prepMinutes = 12
        ),
        MenuItem(
            id = "nonveg_chicken_lollipop",
            name = "Chicken Lollipop",
            description = "Crispy fried chicken drumettes glazed in fiery Schezwan garlic sauce and garnished with fresh spring onions.",
            categoryId = CAT_STARTERS,
            price = 220.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/chicken_lollipop.webp",
            isSignature = true,
            isNewArrival = true,
            prepMinutes = 14
        ),
        MenuItem(
            id = "nonveg_mutton_curry",
            name = "Mutton Curry",
            description = "Royal slow-braised tender mutton simmered in a bold, deep red Rogan Josh style spiced gravy.",
            categoryId = CAT_CURRIES,
            price = 400.0,
            foodType = FoodType.NON_VEG,
            isAvailable = true,
            imageKey = FoodImagePreset.NON_VEG_DISH.key,
            imagePath = "images/non-veg/mutton_curry.webp",
            isSignature = true,
            isBestseller = true,
            prepMinutes = 22
        )
    )

    fun buildMenuDictionary(menu: List<MenuItem>): Map<String, MenuItem> {
        val dictionary = LinkedHashMap<String, MenuItem>(menu.size)
        for (item in menu) {
            dictionary[item.id] = item
        }
        return dictionary
    }

    fun countItemsByCategory(
        categories: List<CategoryItem>,
        menu: List<MenuItem>
    ): Map<String, Int> {
        val counts = LinkedHashMap<String, Int>(categories.size)
        for (cat in categories) {
            counts[cat.id] = 0
        }
        for (item in menu) {
            counts[item.categoryId] = (counts[item.categoryId] ?: 0) + 1
        }
        return counts
    }

    fun countItemsByFoodType(menu: List<MenuItem>): Pair<Int, Int> {
        var vegCount = 0
        var nonVegCount = 0
        for (item in menu) {
            if (item.foodType == FoodType.VEG) vegCount++ else nonVegCount++
        }
        return vegCount to nonVegCount
    }

    fun filterMenu(
        menu: List<MenuItem>,
        selectedCategoryId: String?,
        foodTypeFilter: FoodTypeFilter = FoodTypeFilter.ALL,
        query: String
    ): List<MenuItem> {
        val normalizedQuery = InputSanitizer.sanitizeSingleLine(query, 60).lowercase(Locale.getDefault())
        val result = mutableListOf<MenuItem>()
        for (item in menu) {
            if (selectedCategoryId != null && item.categoryId != selectedCategoryId) {
                continue
            }
            when (foodTypeFilter) {
                FoodTypeFilter.ALL -> Unit
                FoodTypeFilter.VEG -> if (item.foodType != FoodType.VEG) continue
                FoodTypeFilter.NON_VEG -> if (item.foodType != FoodType.NON_VEG) continue
            }
            if (normalizedQuery.isNotEmpty()) {
                val matchesName = item.name.lowercase(Locale.getDefault()).contains(normalizedQuery)
                val matchesDesc = item.description.lowercase(Locale.getDefault()).contains(normalizedQuery)
                val matchesType = item.foodType.label.lowercase(Locale.getDefault()).contains(normalizedQuery)
                val matchesBadge = (item.isBestseller && "bestseller".contains(normalizedQuery)) ||
                    (item.isNewArrival && "new".contains(normalizedQuery))
                if (!matchesName && !matchesDesc && !matchesType && !matchesBadge) {
                    continue
                }
            }
            result.add(item)
        }
        return result
    }

    fun evaluateDiscount(
        subtotal: Double,
        promoCode: String,
        autoDiscountEnabled: Boolean,
        coupons: List<CouponItem> = PosDefaults.defaultCoupons()
    ): DiscountResult {
        if (subtotal <= 0.0) {
            return DiscountResult(
                percent = 0.0,
                amount = 0.0,
                reason = "",
                promoApplied = false,
                nextTierHint = if (autoDiscountEnabled) "Add ₹500 to unlock 5% Cafe Value Discount" else null
            )
        }

        var autoPercent = 0.0
        var autoReason = ""
        var nextHint: String? = null

        if (autoDiscountEnabled) {
            when {
                subtotal >= 1000.0 -> {
                    autoPercent = 10.0
                    autoReason = "10% Feast Tier (≥ ₹1,000)"
                }
                subtotal >= 500.0 -> {
                    autoPercent = 5.0
                    autoReason = "5% Value Tier (≥ ₹500)"
                    val remaining = roundCurrency(1000.0 - subtotal)
                    nextHint = "Add ${formatRupees(remaining)} more for 10% off"
                }
                else -> {
                    val remaining = roundCurrency(500.0 - subtotal)
                    nextHint = "Add ${formatRupees(remaining)} more for 5% off"
                }
            }
        }
        val autoAmount = roundCurrency(subtotal * (autoPercent / 100.0))

        val cleanedPromo = InputSanitizer.sanitizePromoCode(promoCode)
        var promoAmount = 0.0
        var promoPercent = 0.0
        var promoReason = ""
        var promoError: String? = null

        if (cleanedPromo.isNotEmpty()) {
            val activeCoupons = coupons.ifEmpty { PosDefaults.defaultCoupons() }
            val matched = activeCoupons.firstOrNull { it.code.equals(cleanedPromo, ignoreCase = true) }
            when {
                matched == null -> {
                    val suggested = activeCoupons.filter { it.isActive }.take(3).joinToString(", ") { it.code }
                    promoError = if (suggested.isNotBlank()) {
                        "Invalid code. Try $suggested"
                    } else {
                        "Invalid coupon code"
                    }
                }
                !matched.isActive -> {
                    promoError = "${matched.code} is currently paused by Admin"
                }
                subtotal < matched.minSubtotal -> {
                    promoError = "${matched.code} requires minimum subtotal of ${formatRupees(matched.minSubtotal)}"
                }
                else -> {
                    if (matched.isPercentage) {
                        val safePct = matched.value.coerceIn(0.0, 90.0)
                        promoPercent = safePct
                        promoAmount = roundCurrency(subtotal * (safePct / 100.0))
                        promoReason = "Promo ${matched.code} (${formatRate(safePct)}% off)"
                    } else {
                        val safeFlat = matched.value.coerceIn(0.0, subtotal)
                        promoAmount = roundCurrency(safeFlat)
                        promoPercent = roundCurrency((promoAmount / subtotal) * 100.0)
                        promoReason = "Promo ${matched.code} (Flat ${formatRupees(promoAmount)} off)"
                    }
                }
            }
        }

        return if (promoAmount > 0.0 && promoAmount >= autoAmount) {
            DiscountResult(
                percent = promoPercent,
                amount = promoAmount,
                reason = promoReason,
                promoApplied = true,
                promoError = null,
                nextTierHint = null
            )
        } else {
            DiscountResult(
                percent = autoPercent,
                amount = autoAmount,
                reason = autoReason,
                promoApplied = false,
                promoError = promoError,
                nextTierHint = nextHint
            )
        }
    }

    fun calculateCustomizedBillSummary(
        cartEntries: Map<String, CartEntry>,
        menuById: Map<String, MenuItem>,
        orderType: OrderType,
        promoCode: String,
        settings: CafeSettings,
        coupons: List<CouponItem> = PosDefaults.defaultCoupons(),
        loyaltyPointsToRedeem: Int = 0
    ): BillSummary {
        val lineItems = mutableListOf<BillLineItem>()
        var totalCount = 0
        var subtotal = 0.0

        for ((_, entry) in cartEntries) {
            if (entry.quantity <= 0) continue
            val menuItem = menuById[entry.itemId] ?: continue
            val portionPrice = entry.portion.priceFor(menuItem.price)
            val resolvedAddOns = FoodCustomizationCatalog.resolve(entry.addOnIds)
            val addOnsUnitCost = resolvedAddOns.sumOf { it.price }
            val unitPrice = roundCurrency(portionPrice + addOnsUnitCost)
            val lineTotal = roundCurrency(unitPrice * entry.quantity)
            val addOnsSummary = resolvedAddOns.joinToString(", ") { it.name }

            lineItems.add(
                BillLineItem(
                    itemId = menuItem.id,
                    itemName = menuItem.name,
                    unitPrice = unitPrice,
                    quantity = entry.quantity,
                    lineTotal = lineTotal,
                    isVeg = menuItem.isVeg,
                    foodType = menuItem.foodType,
                    lineKey = entry.lineKey,
                    portionLabel = entry.portion.label,
                    addOnsSummary = addOnsSummary
                )
            )
            totalCount += entry.quantity
            subtotal += lineTotal
        }

        return calculateSummaryFromLines(
            lineItems = lineItems,
            orderType = orderType,
            promoCode = promoCode,
            settings = settings,
            coupons = coupons,
            loyaltyPointsToRedeem = loyaltyPointsToRedeem
        )
    }

    fun calculateSummaryFromLines(
        lineItems: List<BillLineItem>,
        orderType: OrderType,
        promoCode: String,
        settings: CafeSettings,
        coupons: List<CouponItem> = PosDefaults.defaultCoupons(),
        loyaltyPointsToRedeem: Int = 0
    ): BillSummary {
        val totalCount = lineItems.sumOf { it.quantity }
        val subtotal = roundCurrency(lineItems.sumOf { it.lineTotal })
        val discount = evaluateDiscount(
            subtotal = subtotal,
            promoCode = promoCode,
            autoDiscountEnabled = settings.autoDiscountEnabled,
            coupons = coupons
        )

        val afterPromo = roundCurrency(max(0.0, subtotal - discount.amount))
        val safePoints = if (totalCount > 0 && loyaltyPointsToRedeem > 0) {
            loyaltyPointsToRedeem.coerceAtMost(afterPromo.toInt())
        } else {
            0
        }
        val loyaltyDiscount = roundCurrency(safePoints.toDouble())

        val packagingFee = if (totalCount > 0 && orderType == OrderType.TAKEAWAY) {
            roundCurrency(max(0.0, settings.takeawayFee))
        } else {
            0.0
        }

        val taxableAmount = roundCurrency(max(0.0, afterPromo - loyaltyDiscount + packagingFee))
        val safeGstRate = settings.gstRatePercent.coerceIn(0.0, 28.0)
        val halfGstRate = safeGstRate / 2.0
        val cgst = roundCurrency(taxableAmount * (halfGstRate / 100.0))
        val sgst = roundCurrency(taxableAmount * (halfGstRate / 100.0))
        val grandTotal = roundCurrency(taxableAmount + cgst + sgst)

        return BillSummary(
            lineItems = lineItems,
            totalItemCount = totalCount,
            subtotal = subtotal,
            discount = discount,
            loyaltyDiscountAmount = loyaltyDiscount,
            loyaltyPointsRedeemed = safePoints,
            packagingFee = packagingFee,
            taxableAmount = taxableAmount,
            gstRatePercent = safeGstRate,
            cgstAmount = cgst,
            sgstAmount = sgst,
            grandTotal = grandTotal
        )
    }

    fun calculateBillSummary(
        cartQuantities: Map<String, Int>,
        menuById: Map<String, MenuItem>,
        orderType: OrderType,
        promoCode: String,
        settings: CafeSettings,
        coupons: List<CouponItem> = PosDefaults.defaultCoupons(),
        loyaltyPointsToRedeem: Int = 0
    ): BillSummary {
        val entries = LinkedHashMap<String, CartEntry>(cartQuantities.size)
        for ((itemId, qty) in cartQuantities) {
            if (qty > 0) {
                entries[itemId] = CartEntry(
                    lineKey = itemId,
                    itemId = itemId,
                    portion = PortionSize.REGULAR,
                    addOnIds = emptyList(),
                    quantity = qty
                )
            }
        }
        return calculateCustomizedBillSummary(
            cartEntries = entries,
            menuById = menuById,
            orderType = orderType,
            promoCode = promoCode,
            settings = settings,
            coupons = coupons,
            loyaltyPointsToRedeem = loyaltyPointsToRedeem
        )
    }

    /**
     * Computes accurate dashboard statistics:
     * - MERGED source bills are skipped (their consolidated bill carries the revenue).
     * - CANCELLED and REFUNDED bills are excluded from net revenue & tracked separately.
     * - Only ACTIVE + PAID bills count toward collected revenue.
     */
    fun calculateShiftStats(bills: List<CompletedBill>): ShiftStats {
        if (bills.isEmpty()) {
            return ShiftStats(
                billCount = 0,
                paidBillCount = 0,
                unpaidBillCount = 0,
                collectedRevenue = 0.0,
                pendingRevenue = 0.0,
                averagePaidBill = 0.0,
                totalItemsSold = 0,
                cashRevenue = 0.0,
                upiRevenue = 0.0,
                cardRevenue = 0.0,
                dateWiseSales = emptyList(),
                refundedRevenue = 0.0,
                cancelledOrRefundedCount = 0
            )
        }

        var activeBillCount = 0
        var paidCount = 0
        var unpaidCount = 0
        var collected = 0.0
        var pending = 0.0
        var totalItems = 0
        var cashTotal = 0.0
        var upiTotal = 0.0
        var cardTotal = 0.0
        var refundedTotal = 0.0
        var cancelledOrRefunded = 0

        class DateAccumulator(val dateKey: String, val displayDate: String) {
            var totalOrders = 0
            var paidOrders = 0
            var unpaidOrders = 0
            var collectedRevenue = 0.0
            var pendingAmount = 0.0
        }

        val dateMap = LinkedHashMap<String, DateAccumulator>()

        for (bill in bills) {
            when (bill.billStatus) {
                BillLifecycleStatus.MERGED -> continue
                BillLifecycleStatus.CANCELLED -> {
                    cancelledOrRefunded++
                    continue
                }
                BillLifecycleStatus.REFUNDED -> {
                    cancelledOrRefunded++
                    refundedTotal += bill.summary.grandTotal
                    continue
                }
                BillLifecycleStatus.ACTIVE -> Unit
            }

            activeBillCount++
            totalItems += bill.summary.totalItemCount
            val dayAcc = dateMap.getOrPut(bill.dateKey) {
                DateAccumulator(bill.dateKey, bill.displayDate)
            }
            dayAcc.totalOrders++

            if (bill.paymentStatus == PaymentStatus.PAID && bill.paymentRecord != null) {
                paidCount++
                collected += bill.summary.grandTotal
                dayAcc.paidOrders++
                dayAcc.collectedRevenue += bill.summary.grandTotal
                when (bill.paymentRecord.method) {
                    PaymentMethod.CASH -> cashTotal += bill.summary.grandTotal
                    PaymentMethod.UPI -> upiTotal += bill.summary.grandTotal
                    PaymentMethod.CARD -> cardTotal += bill.summary.grandTotal
                }
            } else {
                unpaidCount++
                pending += bill.summary.grandTotal
                dayAcc.unpaidOrders++
                dayAcc.pendingAmount += bill.summary.grandTotal
            }
        }

        val dateRecords = ArrayList<DateSalesRecord>(dateMap.size)
        for (acc in dateMap.values) {
            dateRecords.add(
                DateSalesRecord(
                    dateKey = acc.dateKey,
                    displayDate = acc.displayDate,
                    totalOrders = acc.totalOrders,
                    paidOrders = acc.paidOrders,
                    unpaidOrders = acc.unpaidOrders,
                    collectedRevenue = roundCurrency(acc.collectedRevenue),
                    pendingAmount = roundCurrency(acc.pendingAmount)
                )
            )
        }

        val avgPaid = if (paidCount > 0) roundCurrency(collected / paidCount) else 0.0

        return ShiftStats(
            billCount = activeBillCount,
            paidBillCount = paidCount,
            unpaidBillCount = unpaidCount,
            collectedRevenue = roundCurrency(collected),
            pendingRevenue = roundCurrency(pending),
            averagePaidBill = avgPaid,
            totalItemsSold = totalItems,
            cashRevenue = roundCurrency(cashTotal),
            upiRevenue = roundCurrency(upiTotal),
            cardRevenue = roundCurrency(cardTotal),
            dateWiseSales = dateRecords,
            refundedRevenue = roundCurrency(refundedTotal),
            cancelledOrRefundedCount = cancelledOrRefunded
        )
    }

    fun formatRupees(amount: Double): String {
        val rounded = roundCurrency(amount)
        return if (rounded % 1.0 == 0.0) {
            String.format(Locale.US, "₹%,.0f", rounded)
        } else {
            String.format(Locale.US, "₹%,.2f", rounded)
        }
    }

    fun generateReceiptText(
        billNumber: String,
        timestamp: String,
        cafeName: String,
        customerName: String,
        orderType: OrderType,
        tableLabel: String,
        summary: BillSummary,
        paymentStatus: PaymentStatus,
        paymentRecord: PaymentRecord?
    ): String {
        val safeCafe = InputSanitizer.sanitizeSingleLine(cafeName, 32).ifBlank { "JEETESHWAR CAFE" }
        val safeGuest = InputSanitizer.sanitizeSingleLine(customerName, 40).ifBlank { "Walk-in Guest" }
        val divider = "----------------------------------------"
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("       ${safeCafe.uppercase(Locale.getDefault())}")
        sb.appendLine("      Taste That Makes You Smile")
        sb.appendLine("========================================")
        sb.appendLine("Bill No  : $billNumber")
        sb.appendLine("Date     : $timestamp")
        sb.appendLine("Guest    : $safeGuest")
        val modeText = if (orderType == OrderType.DINE_IN) "Dine-In ($tableLabel)" else "Takeaway"
        sb.appendLine("Order    : $modeText")
        val payLine = if (paymentStatus == PaymentStatus.PAID && paymentRecord != null) {
            val refPart = if (paymentRecord.reference.isNotBlank()) " [Ref: ${paymentRecord.reference}]" else ""
            "PAID via ${paymentRecord.method.label}$refPart"
        } else {
            "UNPAID (Payment Pending)"
        }
        sb.appendLine("Payment  : $payLine")
        sb.appendLine(divider)
        sb.appendLine(String.format(Locale.US, "%-22s %3s %13s", "ITEM", "QTY", "AMOUNT"))
        sb.appendLine(divider)

        for (line in summary.lineItems) {
            val safeItemName = InputSanitizer.sanitizeSingleLine(line.itemName, 45)
            val shortName = if (safeItemName.length > 22) {
                safeItemName.take(21) + "…"
            } else {
                safeItemName
            }
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%-22s %3d %13s",
                    shortName,
                    line.quantity,
                    formatRupees(line.lineTotal)
                )
            )
        }

        sb.appendLine(divider)
        sb.appendLine(String.format(Locale.US, "%-24s %15s", "Subtotal", formatRupees(summary.subtotal)))
        if (summary.discount.amount > 0.0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%-24s %15s",
                    "Discount",
                    "-${formatRupees(summary.discount.amount)}"
                )
            )
            if (summary.discount.reason.isNotBlank()) {
                sb.appendLine("  (${summary.discount.reason})")
            }
        }
        if (summary.packagingFee > 0.0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%-24s %15s",
                    "Takeaway Packaging",
                    formatRupees(summary.packagingFee)
                )
            )
        }
        val halfRateLabel = formatRate(summary.gstRatePercent / 2.0)
        sb.appendLine(String.format(Locale.US, "%-24s %15s", "CGST ($halfRateLabel%)", formatRupees(summary.cgstAmount)))
        sb.appendLine(String.format(Locale.US, "%-24s %15s", "SGST ($halfRateLabel%)", formatRupees(summary.sgstAmount)))
        sb.appendLine("========================================")
        sb.appendLine(String.format(Locale.US, "%-24s %15s", "GRAND TOTAL", formatRupees(summary.grandTotal)))
        sb.appendLine("========================================")
        sb.appendLine("   Thank you for visiting $safeCafe!")
        return sb.toString()
    }

    fun formatRate(rate: Double): String {
        val rounded = roundCurrency(rate)
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
