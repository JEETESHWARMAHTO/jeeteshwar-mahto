package com.example.billing

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.security.UserRole

enum class FoodType(val dbValue: String, val label: String) {
    VEG("VEG", "VEG"),
    NON_VEG("NON_VEG", "NON-VEG");

    companion object {
        fun fromDbValue(raw: String?, fallbackIsVeg: Boolean = true): FoodType {
            return when (raw?.trim()?.uppercase()) {
                "VEG" -> VEG
                "NON_VEG", "NON-VEG", "NONVEG" -> NON_VEG
                else -> if (fallbackIsVeg) VEG else NON_VEG
            }
        }
    }
}

enum class FoodTypeFilter(val label: String) {
    ALL("All"),
    VEG("VEG"),
    NON_VEG("NON-VEG")
}

enum class FoodImagePreset(
    val key: String,
    val label: String,
    @DrawableRes val drawableRes: Int
) {
    COFFEE("coffee", "Coffee & Brews", R.drawable.img_food_coffee),
    VEG_DISH("veg_dish", "Veg Platter", R.drawable.img_food_veg_dish),
    NON_VEG_DISH("nonveg_dish", "Non-Veg Grill", R.drawable.img_food_nonveg_dish),
    DESSERT("dessert", "Bakery & Dessert", R.drawable.img_food_dessert);

    companion object {
        fun defaultFor(foodType: FoodType): FoodImagePreset {
            return if (foodType == FoodType.NON_VEG) NON_VEG_DISH else VEG_DISH
        }

        fun resolve(imageKey: String?, foodType: FoodType): FoodImagePreset {
            val normalized = imageKey?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.key == normalized } ?: defaultFor(foodType)
        }
    }
}

@Immutable
data class DishImageOption(
    val path: String,
    val label: String,
    val foodType: FoodType
)

object DishImageCatalog {
    val vegOptions: List<DishImageOption> = listOf(
        DishImageOption("images/veg/paneer_butter_masala.webp", "Paneer Butter Masala", FoodType.VEG),
        DishImageOption("images/veg/veg_biryani.webp", "Veg Biryani", FoodType.VEG),
        DishImageOption("images/veg/dal_makhani.webp", "Dal Makhani", FoodType.VEG),
        DishImageOption("images/veg/shahi_paneer.webp", "Shahi Paneer", FoodType.VEG),
        DishImageOption("images/veg/chole_bhature.webp", "Chole Bhature", FoodType.VEG),
        DishImageOption("images/veg/masala_dosa.webp", "Masala Dosa", FoodType.VEG),
        DishImageOption("images/veg/paneer_tikka.webp", "Paneer Tikka", FoodType.VEG),
        DishImageOption("images/veg/veg_fried_rice.webp", "Veg Fried Rice", FoodType.VEG),
        DishImageOption("images/veg/veg_hakka_noodles.webp", "Veg Hakka Noodles", FoodType.VEG),
        DishImageOption("images/veg/aloo_paratha.webp", "Aloo Paratha", FoodType.VEG),
        DishImageOption("images/veg/veg_manchurian.webp", "Veg Manchurian", FoodType.VEG),
        DishImageOption("images/veg/paneer_chilli.webp", "Paneer Chilli", FoodType.VEG),
        DishImageOption("images/veg/chilli_potato.webp", "Chilli Potato", FoodType.VEG),
        DishImageOption("images/veg/veg_momos.webp", "Veg Momos", FoodType.VEG),
        DishImageOption("images/veg/kadai_paneer.webp", "Kadai Paneer", FoodType.VEG),
        DishImageOption("images/veg/dal_tadka.webp", "Dal Tadka", FoodType.VEG),
        DishImageOption("images/veg/jeera_rice.webp", "Jeera Rice", FoodType.VEG),
        DishImageOption("images/veg/butter_naan.webp", "Butter Naan", FoodType.VEG),
        DishImageOption("images/veg/tandoori_roti.webp", "Tandoori Roti", FoodType.VEG),
        DishImageOption("images/veg/veg_sandwich.webp", "Veg Sandwich", FoodType.VEG),
        DishImageOption("images/veg/margherita_pizza.webp", "Margherita Pizza", FoodType.VEG),
        DishImageOption("images/veg/french_fries.webp", "French Fries", FoodType.VEG)
    )

    val nonVegOptions: List<DishImageOption> = listOf(
        DishImageOption("images/non-veg/chicken_biryani.webp", "Chicken Biryani", FoodType.NON_VEG),
        DishImageOption("images/non-veg/butter_chicken.webp", "Butter Chicken", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_curry.webp", "Chicken Curry", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_tikka.webp", "Chicken Tikka", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_fried_rice.webp", "Chicken Fried Rice", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_hakka_noodles.webp", "Chicken Hakka Noodles", FoodType.NON_VEG),
        DishImageOption("images/non-veg/fish_curry.webp", "Fish Curry", FoodType.NON_VEG),
        DishImageOption("images/non-veg/egg_curry.webp", "Egg Curry", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_lollipop.webp", "Chicken Lollipop", FoodType.NON_VEG),
        DishImageOption("images/non-veg/mutton_curry.webp", "Mutton Curry", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chilli_chicken.webp", "Chilli Chicken", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_manchurian.webp", "Chicken Manchurian", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_momos.webp", "Chicken Momos", FoodType.NON_VEG),
        DishImageOption("images/non-veg/egg_fried_rice.webp", "Egg Fried Rice", FoodType.NON_VEG),
        DishImageOption("images/non-veg/egg_chowmein.webp", "Egg Chowmein", FoodType.NON_VEG),
        DishImageOption("images/non-veg/kadai_chicken.webp", "Kadai Chicken", FoodType.NON_VEG),
        DishImageOption("images/non-veg/tandoori_chicken.webp", "Tandoori Chicken", FoodType.NON_VEG),
        DishImageOption("images/non-veg/fish_fry.webp", "Fish Fry", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_roll.webp", "Chicken Roll", FoodType.NON_VEG),
        DishImageOption("images/non-veg/egg_roll.webp", "Egg Roll", FoodType.NON_VEG),
        DishImageOption("images/non-veg/chicken_sandwich.webp", "Chicken Sandwich", FoodType.NON_VEG)
    )

    val allOptions: List<DishImageOption> = vegOptions + nonVegOptions

    private val allowedPaths: Set<String> = allOptions.map { it.path }.toSet()

    fun optionsFor(foodType: FoodType): List<DishImageOption> {
        return if (foodType == FoodType.VEG) vegOptions else nonVegOptions
    }

    fun defaultPathFor(foodType: FoodType): String {
        return if (foodType == FoodType.VEG) vegOptions.first().path else nonVegOptions.first().path
    }

    fun isSafeAssetPath(path: String): Boolean {
        val clean = path.trim()
        return clean.startsWith("images/") && !clean.contains("..") && clean.endsWith(".webp")
    }

    fun normalizePath(rawPath: String?, foodType: FoodType): String {
        val clean = rawPath?.trim().orEmpty()
        return when {
            clean in allowedPaths -> clean
            isSafeAssetPath(clean) -> clean
            else -> defaultPathFor(foodType)
        }
    }

    fun toCoilModel(imagePath: String, imageKey: String, foodType: FoodType): Any {
        val cleanPath = imagePath.trim()
        return if (isSafeAssetPath(cleanPath)) {
            "file:///android_asset/$cleanPath"
        } else {
            FoodImagePreset.resolve(imageKey, foodType).drawableRes
        }
    }
}

@Immutable
data class CategoryItem(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false
)

enum class OrderType(@StringRes val labelRes: Int) {
    DINE_IN(R.string.order_type_dine_in),
    TAKEAWAY(R.string.order_type_takeaway)
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card")
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PAID("Paid")
}

@Immutable
data class PaymentRecord(
    val paymentId: String,
    val billNumber: String,
    val method: PaymentMethod,
    val amount: Double,
    val reference: String,
    val paidAtFormatted: String
)

@Immutable
data class MenuItem(
    val id: String,
    val name: String,
    val description: String,
    val categoryId: String,
    val price: Double,
    val foodType: FoodType = FoodType.VEG,
    val isAvailable: Boolean = true,
    val imageKey: String = "",
    val imagePath: String = "",
    val isSignature: Boolean = false,
    val isBestseller: Boolean = false,
    val isNewArrival: Boolean = false,
    val supportsPortions: Boolean = true,
    val prepMinutes: Int = 10
) {
    val isVeg: Boolean
        get() = foodType == FoodType.VEG
}

@Immutable
data class BillLineItem(
    val itemId: String,
    val itemName: String,
    val unitPrice: Double,
    val quantity: Int,
    val lineTotal: Double,
    val isVeg: Boolean,
    val foodType: FoodType = if (isVeg) FoodType.VEG else FoodType.NON_VEG,
    val lineKey: String = itemId,
    val portionLabel: String = PortionSize.REGULAR.label,
    val addOnsSummary: String = ""
)

@Immutable
data class DiscountResult(
    val percent: Double,
    val amount: Double,
    val reason: String,
    val promoApplied: Boolean,
    val promoError: String? = null,
    val nextTierHint: String? = null
)

@Immutable
data class BillSummary(
    val lineItems: List<BillLineItem>,
    val totalItemCount: Int,
    val subtotal: Double,
    val discount: DiscountResult,
    val loyaltyDiscountAmount: Double = 0.0,
    val loyaltyPointsRedeemed: Int = 0,
    val packagingFee: Double,
    val taxableAmount: Double,
    val gstRatePercent: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val grandTotal: Double
)

@Immutable
data class CompletedBill(
    val billNumber: String,
    val dateKey: String,
    val displayDate: String,
    val timestampFormatted: String,
    val cafeName: String,
    val customerName: String,
    val orderType: OrderType,
    val tableLabel: String,
    val summary: BillSummary,
    val paymentStatus: PaymentStatus,
    val paymentRecord: PaymentRecord?,
    val createdByRole: UserRole,
    val createdByUser: String,
    val formattedReceiptText: String,
    val createdAtMillis: Long = 0L,
    val billStatus: BillLifecycleStatus = BillLifecycleStatus.ACTIVE,
    val statusReason: String = "",
    val customerMobile: String = "",
    val loyaltyPointsEarned: Int = 0,
    val parentBillNumber: String? = null
)

@Immutable
data class DateSalesRecord(
    val dateKey: String,
    val displayDate: String,
    val totalOrders: Int,
    val paidOrders: Int,
    val unpaidOrders: Int,
    val collectedRevenue: Double,
    val pendingAmount: Double
)

@Immutable
data class CafeSettings(
    val cafeName: String = "JEETESHWAR CAFE",
    val gstRatePercent: Double = 5.0,
    val autoDiscountEnabled: Boolean = true,
    val takeawayFee: Double = 30.0,
    val defaultThermalWidth: ThermalPaperWidth = ThermalPaperWidth.MM_80,
    val staffPermissions: com.example.security.StaffPermissions = com.example.security.StaffPermissions()
)

@Immutable
data class ShiftStats(
    val billCount: Int,
    val paidBillCount: Int,
    val unpaidBillCount: Int,
    val collectedRevenue: Double,
    val pendingRevenue: Double,
    val averagePaidBill: Double,
    val totalItemsSold: Int,
    val cashRevenue: Double,
    val upiRevenue: Double,
    val cardRevenue: Double,
    val dateWiseSales: List<DateSalesRecord>,
    val refundedRevenue: Double = 0.0,
    val cancelledOrRefundedCount: Int = 0
)
