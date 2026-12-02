package com.example.billing

import androidx.compose.runtime.Immutable
import com.example.security.UserRole
import kotlin.math.roundToInt

enum class PortionSize(val label: String, val multiplier: Double) {
    HALF("Half", 0.70),
    REGULAR("Regular", 1.00),
    FULL("Full", 1.45);

    fun priceFor(basePrice: Double): Double {
        return ((basePrice * multiplier) * 100.0).roundToInt() / 100.0
    }

    companion object {
        fun fromLabel(raw: String?): PortionSize {
            return entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: REGULAR
        }
    }
}

@Immutable
data class FoodAddOn(
    val id: String,
    val name: String,
    val price: Double,
    val foodType: FoodType = FoodType.VEG
)

object FoodCustomizationCatalog {
    val allAddOns: List<FoodAddOn> = listOf(
        FoodAddOn("addon_extra_cheese", "Extra Cheese", 40.0, FoodType.VEG),
        FoodAddOn("addon_butter_naan", "Butter Naan (1 pc)", 50.0, FoodType.VEG),
        FoodAddOn("addon_mint_raita", "Mint Raita", 35.0, FoodType.VEG),
        FoodAddOn("addon_extra_gravy", "Extra Makhani Gravy", 45.0, FoodType.VEG),
        FoodAddOn("addon_roasted_papad", "Roasted Masala Papad", 25.0, FoodType.VEG),
        FoodAddOn("addon_extra_chicken", "Extra Tandoori Chicken", 80.0, FoodType.NON_VEG),
        FoodAddOn("addon_boiled_egg", "Extra Boiled Egg", 30.0, FoodType.NON_VEG),
        FoodAddOn("addon_less_spicy", "Less Spicy", 0.0, FoodType.VEG),
        FoodAddOn("addon_extra_spicy", "Extra Spicy", 0.0, FoodType.VEG)
    )

    private val byId: Map<String, FoodAddOn> = allAddOns.associateBy { it.id }

    fun addOnsFor(foodType: FoodType): List<FoodAddOn> {
        return if (foodType == FoodType.VEG) {
            allAddOns.filter { it.foodType == FoodType.VEG }
        } else {
            allAddOns
        }
    }

    fun resolve(ids: List<String>): List<FoodAddOn> {
        return ids.distinct().sorted().mapNotNull { byId[it] }
    }

    fun buildCartLineKey(itemId: String, portion: PortionSize, addOnIds: List<String>): String {
        val sortedAddOns = addOnIds.distinct().sorted().joinToString(",")
        return if (portion == PortionSize.REGULAR && sortedAddOns.isEmpty()) {
            itemId
        } else {
            "$itemId|${portion.name}|$sortedAddOns"
        }
    }
}

@Immutable
data class CartEntry(
    val lineKey: String,
    val itemId: String,
    val portion: PortionSize = PortionSize.REGULAR,
    val addOnIds: List<String> = emptyList(),
    val quantity: Int = 1
)

enum class BillLifecycleStatus(val label: String) {
    ACTIVE("Active"),
    CANCELLED("Cancelled"),
    REFUNDED("Refunded"),
    MERGED("Merged")
}

enum class ThermalPaperWidth(val columns: Int, val label: String) {
    MM_58(32, "58mm"),
    MM_80(48, "80mm")
}

@Immutable
data class CouponItem(
    val code: String,
    val description: String,
    val isPercentage: Boolean,
    val value: Double,
    val minSubtotal: Double,
    val isActive: Boolean = true
)

enum class KitchenOrderStatus(val label: String) {
    PREPARING("Preparing"),
    READY("Ready"),
    COMPLETED("Completed")
}

@Immutable
data class KitchenOrderItem(
    val itemName: String,
    val quantity: Int,
    val portionLabel: String,
    val addOnsSummary: String,
    val foodType: FoodType
)

@Immutable
data class KitchenOrderTicket(
    val kotId: String,
    val billNumber: String,
    val orderType: OrderType,
    val tableLabel: String,
    val customerName: String,
    val status: KitchenOrderStatus,
    val items: List<KitchenOrderItem>,
    val createdAtMillis: Long,
    val createdAtFormatted: String,
    val updatedAtFormatted: String
)

@Immutable
data class IngredientItem(
    val id: String,
    val name: String,
    val unit: String,
    val currentStock: Double,
    val lowStockThreshold: Double,
    val unitCost: Double
) {
    val isLowStock: Boolean
        get() = currentStock <= lowStockThreshold
}

enum class StockChangeType(val label: String) {
    PURCHASE("Purchase"),
    CONSUMPTION("Order Used"),
    ADJUSTMENT("Adjustment"),
    CANCELLATION_RETURN("Order Return")
}

@Immutable
data class StockHistoryEntry(
    val id: String,
    val ingredientId: String,
    val ingredientName: String,
    val unit: String,
    val changeType: StockChangeType,
    val quantityDelta: Double,
    val resultingStock: Double,
    val totalCost: Double,
    val note: String,
    val performedBy: String,
    val timestampFormatted: String,
    val timestampMillis: Long
)

@Immutable
data class CustomerProfile(
    val mobile: String,
    val name: String,
    val totalSpent: Double,
    val orderCount: Int,
    val loyaltyPoints: Int,
    val lastOrderAtFormatted: String
)

enum class ExpenseCategory(val label: String) {
    INVENTORY("Inventory"),
    RENT("Rent"),
    UTILITIES("Utilities"),
    SALARIES("Salaries"),
    MAINTENANCE("Maintenance"),
    OTHER("Other")
}

@Immutable
data class ExpenseRecord(
    val id: String,
    val category: ExpenseCategory,
    val description: String,
    val amount: Double,
    val dateKey: String,
    val displayDate: String,
    val createdBy: String,
    val createdAtMillis: Long
)

@Immutable
data class StaffActivityLog(
    val id: String,
    val username: String,
    val role: UserRole,
    val action: String,
    val details: String,
    val timestampFormatted: String,
    val timestampMillis: Long
)

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ALL_TIME("All Time")
}

@Immutable
data class DishSalesRank(
    val itemName: String,
    val foodType: FoodType,
    val unitsSold: Int,
    val revenue: Double
)

@Immutable
data class AdvancedAnalyticsReport(
    val period: AnalyticsPeriod,
    val grossCollectedRevenue: Double,
    val refundedAmount: Double,
    val totalExpenses: Double,
    val netProfit: Double,
    val totalOrders: Int,
    val paidOrders: Int,
    val cancelledOrRefundedCount: Int,
    val vegUnitsSold: Int,
    val vegRevenue: Double,
    val nonVegUnitsSold: Int,
    val nonVegRevenue: Double,
    val cashRevenue: Double,
    val upiRevenue: Double,
    val cardRevenue: Double,
    val topBestsellers: List<DishSalesRank>
)

enum class TableStatus(val label: String) {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    RESERVED("Reserved")
}

@Immutable
data class CafeTableConfig(
    val code: String,
    val zone: String,
    val seats: Int
)

@Immutable
data class CafeTableState(
    val code: String,
    val zone: String,
    val seats: Int,
    val status: TableStatus,
    val activeBillNumber: String? = null,
    val activeBillTotal: Double = 0.0,
    val activeItemCount: Int = 0,
    val activeGuestName: String = "",
    val activeKotCount: Int = 0,
    val reservationNote: String = ""
)

@Immutable
data class TodayPosSnapshot(
    val todayDateKey: String,
    val todayCollectedSales: Double,
    val todayTotalOrders: Int,
    val pendingUnpaidBills: Int,
    val pendingKitchenOrders: Int,
    val totalPendingOrders: Int,
    val totalCollectedRevenue: Double
)

object CafeTableFloorEngine {
    val floorLayout: List<CafeTableConfig> = listOf(
        CafeTableConfig("T1", "Main Dining", 2),
        CafeTableConfig("T2", "Main Dining", 2),
        CafeTableConfig("T3", "Main Dining", 4),
        CafeTableConfig("T4", "Main Dining", 4),
        CafeTableConfig("T5", "Main Dining", 4),
        CafeTableConfig("T6", "Main Dining", 6),
        CafeTableConfig("T7", "Window Booths", 2),
        CafeTableConfig("T8", "Window Booths", 4),
        CafeTableConfig("T9", "Window Booths", 4),
        CafeTableConfig("T10", "Cafe Lounge", 4),
        CafeTableConfig("T11", "Cafe Lounge", 6),
        CafeTableConfig("T12", "Cafe Lounge", 8)
    )

    fun computeTableStates(
        bills: List<CompletedBill>,
        kitchenOrders: List<KitchenOrderTicket>,
        reservedTables: Map<String, String>
    ): List<CafeTableState> {
        val activeUnpaidDineInByTable = bills
            .filter {
                it.billStatus == BillLifecycleStatus.ACTIVE &&
                    it.paymentStatus == PaymentStatus.UNPAID &&
                    it.orderType == OrderType.DINE_IN
            }
            .groupBy { it.tableLabel }

        val activeKotsByTable = kitchenOrders
            .filter {
                it.status != KitchenOrderStatus.COMPLETED &&
                    it.orderType == OrderType.DINE_IN
            }
            .groupBy { it.tableLabel }

        return floorLayout.map { cfg ->
            val unpaidBills = activeUnpaidDineInByTable[cfg.code].orEmpty()
            val activeKots = activeKotsByTable[cfg.code].orEmpty()
            val reserveNote = reservedTables[cfg.code].orEmpty().trim()
            val hasOccupiedOrder = unpaidBills.isNotEmpty() || activeKots.isNotEmpty()

            when {
                hasOccupiedOrder -> {
                    val primaryBill = unpaidBills.firstOrNull()
                    val guest = primaryBill?.customerName
                        ?: activeKots.firstOrNull()?.customerName
                        ?: "Dine-In Guest"
                    val total = unpaidBills.sumOf { it.summary.grandTotal }
                    val items = if (unpaidBills.isNotEmpty()) {
                        unpaidBills.sumOf { it.summary.totalItemCount }
                    } else {
                        activeKots.sumOf { kot -> kot.items.sumOf { it.quantity } }
                    }
                    CafeTableState(
                        code = cfg.code,
                        zone = cfg.zone,
                        seats = cfg.seats,
                        status = TableStatus.OCCUPIED,
                        activeBillNumber = primaryBill?.billNumber ?: activeKots.firstOrNull()?.billNumber,
                        activeBillTotal = total,
                        activeItemCount = items,
                        activeGuestName = guest,
                        activeKotCount = activeKots.size,
                        reservationNote = reserveNote
                    )
                }
                reservedTables.containsKey(cfg.code) -> {
                    CafeTableState(
                        code = cfg.code,
                        zone = cfg.zone,
                        seats = cfg.seats,
                        status = TableStatus.RESERVED,
                        reservationNote = reserveNote.ifBlank { "Reserved" }
                    )
                }
                else -> {
                    CafeTableState(
                        code = cfg.code,
                        zone = cfg.zone,
                        seats = cfg.seats,
                        status = TableStatus.AVAILABLE
                    )
                }
            }
        }
    }

    fun computeTodaySnapshot(
        bills: List<CompletedBill>,
        kitchenOrders: List<KitchenOrderTicket>,
        shiftStats: ShiftStats,
        todayDateKey: String
    ): TodayPosSnapshot {
        val activeTodayBills = bills.filter {
            it.dateKey == todayDateKey && it.billStatus == BillLifecycleStatus.ACTIVE
        }
        val todaySales = activeTodayBills
            .filter { it.paymentStatus == PaymentStatus.PAID }
            .sumOf { it.summary.grandTotal }
        val pendingUnpaid = shiftStats.unpaidBillCount
        val pendingKots = kitchenOrders.count { it.status != KitchenOrderStatus.COMPLETED }
        return TodayPosSnapshot(
            todayDateKey = todayDateKey,
            todayCollectedSales = todaySales,
            todayTotalOrders = activeTodayBills.size,
            pendingUnpaidBills = pendingUnpaid,
            pendingKitchenOrders = pendingKots,
            totalPendingOrders = pendingUnpaid + pendingKots,
            totalCollectedRevenue = shiftStats.collectedRevenue
        )
    }
}

object PosDefaults {
    const val LOYALTY_RUPEES_PER_POINT = 100.0

    fun defaultCoupons(): List<CouponItem> = listOf(
        CouponItem("WELCOME10", "10% off orders ₹300+", isPercentage = true, value = 10.0, minSubtotal = 300.0, isActive = true),
        CouponItem("CAFE50", "Flat ₹50 off orders ₹250+", isPercentage = false, value = 50.0, minSubtotal = 250.0, isActive = true),
        CouponItem("VIP15", "15% off orders ₹800+", isPercentage = true, value = 15.0, minSubtotal = 800.0, isActive = true)
    )

    fun defaultIngredients(): List<IngredientItem> = listOf(
        IngredientItem("ing_paneer", "Fresh Cottage Paneer", "kg", 12.0, 3.0, 380.0),
        IngredientItem("ing_chicken", "Fresh Chicken", "kg", 18.0, 4.0, 260.0),
        IngredientItem("ing_mutton", "Fresh Mutton", "kg", 8.0, 2.5, 760.0),
        IngredientItem("ing_fish", "Coastal Fish Fillets", "kg", 6.0, 2.0, 480.0),
        IngredientItem("ing_eggs", "Farm Eggs", "pcs", 90.0, 24.0, 7.0),
        IngredientItem("ing_basmati", "Aged Basmati Rice", "kg", 25.0, 5.0, 115.0),
        IngredientItem("ing_lentils", "Black Urad Dal & Chole", "kg", 14.0, 3.0, 130.0),
        IngredientItem("ing_butter_cream", "Butter & Fresh Cream", "kg", 10.0, 2.5, 520.0),
        IngredientItem("ing_noodles", "Hakka Noodles", "kg", 10.0, 2.5, 95.0),
        IngredientItem("ing_flour_batter", "Wheat Flour & Dosa Batter", "kg", 20.0, 4.0, 65.0),
        IngredientItem("ing_spices_gravy", "Tomato Onion & Whole Spices", "kg", 22.0, 5.0, 90.0)
    )

    /**
     * Realistic per-portion ingredient usage (kg or pcs) mapped by dish ID.
     * Automatically deducted when bills are confirmed.
     */
    val dishRecipes: Map<String, Map<String, Double>> = mapOf(
        "veg_paneer_butter_masala" to mapOf("ing_paneer" to 0.18, "ing_butter_cream" to 0.06, "ing_spices_gravy" to 0.12),
        "veg_biryani" to mapOf("ing_basmati" to 0.22, "ing_spices_gravy" to 0.10, "ing_butter_cream" to 0.03),
        "veg_dal_makhani" to mapOf("ing_lentils" to 0.16, "ing_butter_cream" to 0.07, "ing_spices_gravy" to 0.08),
        "veg_shahi_paneer" to mapOf("ing_paneer" to 0.18, "ing_butter_cream" to 0.08, "ing_spices_gravy" to 0.10),
        "veg_chole_bhature" to mapOf("ing_lentils" to 0.16, "ing_flour_batter" to 0.15, "ing_spices_gravy" to 0.08),
        "veg_masala_dosa" to mapOf("ing_flour_batter" to 0.18, "ing_spices_gravy" to 0.08),
        "veg_paneer_tikka" to mapOf("ing_paneer" to 0.20, "ing_spices_gravy" to 0.07, "ing_butter_cream" to 0.03),
        "veg_fried_rice" to mapOf("ing_basmati" to 0.20, "ing_spices_gravy" to 0.08),
        "veg_hakka_noodles" to mapOf("ing_noodles" to 0.18, "ing_spices_gravy" to 0.08),
        "veg_aloo_paratha" to mapOf("ing_flour_batter" to 0.16, "ing_butter_cream" to 0.04),
        "nonveg_chicken_biryani" to mapOf("ing_chicken" to 0.24, "ing_basmati" to 0.24, "ing_spices_gravy" to 0.10),
        "nonveg_butter_chicken" to mapOf("ing_chicken" to 0.24, "ing_butter_cream" to 0.08, "ing_spices_gravy" to 0.12),
        "nonveg_chicken_curry" to mapOf("ing_chicken" to 0.24, "ing_spices_gravy" to 0.14),
        "nonveg_chicken_tikka" to mapOf("ing_chicken" to 0.22, "ing_spices_gravy" to 0.08, "ing_butter_cream" to 0.04),
        "nonveg_chicken_fried_rice" to mapOf("ing_chicken" to 0.16, "ing_basmati" to 0.20, "ing_eggs" to 1.0),
        "nonveg_chicken_hakka_noodles" to mapOf("ing_chicken" to 0.16, "ing_noodles" to 0.18, "ing_spices_gravy" to 0.08),
        "nonveg_fish_curry" to mapOf("ing_fish" to 0.22, "ing_spices_gravy" to 0.12),
        "nonveg_egg_curry" to mapOf("ing_eggs" to 2.0, "ing_spices_gravy" to 0.12),
        "nonveg_chicken_lollipop" to mapOf("ing_chicken" to 0.22, "ing_spices_gravy" to 0.09),
        "nonveg_mutton_curry" to mapOf("ing_mutton" to 0.25, "ing_spices_gravy" to 0.15, "ing_butter_cream" to 0.04)
    )
}
