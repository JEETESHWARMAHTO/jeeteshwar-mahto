package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "is_built_in") val isBuiltIn: Boolean
)

@Entity(
    tableName = "menu_items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["category_id"]),
        Index(value = ["is_signature", "name"]),
        Index(value = ["food_type"])
    ]
)
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val price: Double,
    @ColumnInfo(name = "is_veg") val isVeg: Boolean,
    @ColumnInfo(name = "food_type", defaultValue = "'VEG'") val foodType: String = "VEG",
    @ColumnInfo(name = "is_available", defaultValue = "1") val isAvailable: Boolean = true,
    @ColumnInfo(name = "image_key", defaultValue = "''") val imageKey: String = "",
    @ColumnInfo(name = "image_path", defaultValue = "''") val imagePath: String = "",
    @ColumnInfo(name = "is_signature") val isSignature: Boolean,
    @ColumnInfo(name = "prep_minutes") val prepMinutes: Int,
    @ColumnInfo(name = "is_bestseller", defaultValue = "0") val isBestseller: Boolean = false,
    @ColumnInfo(name = "is_new_arrival", defaultValue = "0") val isNewArrival: Boolean = false,
    @ColumnInfo(name = "supports_portions", defaultValue = "1") val supportsPortions: Boolean = true
)

@Entity(
    tableName = "bills",
    indices = [
        Index(value = ["created_at_millis"]),
        Index(value = ["date_key", "created_at_millis"]),
        Index(value = ["payment_status", "created_at_millis"])
    ]
)
data class BillEntity(
    @PrimaryKey @ColumnInfo(name = "bill_number") val billNumber: String,
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "display_date") val displayDate: String,
    @ColumnInfo(name = "timestamp_formatted") val timestampFormatted: String,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
    @ColumnInfo(name = "cafe_name") val cafeName: String,
    @ColumnInfo(name = "customer_name") val customerName: String,
    @ColumnInfo(name = "order_type") val orderType: String,
    @ColumnInfo(name = "table_label") val tableLabel: String,
    val subtotal: Double,
    @ColumnInfo(name = "discount_percent") val discountPercent: Double,
    @ColumnInfo(name = "discount_amount") val discountAmount: Double,
    @ColumnInfo(name = "discount_reason") val discountReason: String,
    @ColumnInfo(name = "packaging_fee") val packagingFee: Double,
    @ColumnInfo(name = "taxable_amount") val taxableAmount: Double,
    @ColumnInfo(name = "gst_rate_percent") val gstRatePercent: Double,
    @ColumnInfo(name = "cgst_amount") val cgstAmount: Double,
    @ColumnInfo(name = "sgst_amount") val sgstAmount: Double,
    @ColumnInfo(name = "grand_total") val grandTotal: Double,
    @ColumnInfo(name = "total_item_count") val totalItemCount: Int,
    @ColumnInfo(name = "payment_status") val paymentStatus: String,
    @ColumnInfo(name = "created_by_role") val createdByRole: String,
    @ColumnInfo(name = "created_by_user") val createdByUser: String,
    @ColumnInfo(name = "formatted_receipt_text") val formattedReceiptText: String,
    @ColumnInfo(name = "bill_status", defaultValue = "'ACTIVE'") val billStatus: String = "ACTIVE",
    @ColumnInfo(name = "status_reason", defaultValue = "''") val statusReason: String = "",
    @ColumnInfo(name = "customer_mobile", defaultValue = "''") val customerMobile: String = "",
    @ColumnInfo(name = "loyalty_points_redeemed", defaultValue = "0") val loyaltyPointsRedeemed: Int = 0,
    @ColumnInfo(name = "loyalty_discount_amount", defaultValue = "0.0") val loyaltyDiscountAmount: Double = 0.0,
    @ColumnInfo(name = "loyalty_points_earned", defaultValue = "0") val loyaltyPointsEarned: Int = 0,
    @ColumnInfo(name = "parent_bill_number") val parentBillNumber: String? = null
)

@Entity(
    tableName = "bill_line_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["bill_number"],
            childColumns = ["bill_number"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bill_number"])]
)
data class BillLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "bill_number") val billNumber: String,
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "item_name") val itemName: String,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    val quantity: Int,
    @ColumnInfo(name = "line_total") val lineTotal: Double,
    @ColumnInfo(name = "is_veg") val isVeg: Boolean,
    @ColumnInfo(name = "portion_label", defaultValue = "'Regular'") val portionLabel: String = "Regular",
    @ColumnInfo(name = "addons_summary", defaultValue = "''") val addOnsSummary: String = "",
    @ColumnInfo(name = "food_type", defaultValue = "'VEG'") val foodType: String = "VEG"
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["bill_number"],
            childColumns = ["bill_number"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bill_number"], unique = true)]
)
data class PaymentEntity(
    @PrimaryKey @ColumnInfo(name = "payment_id") val paymentId: String,
    @ColumnInfo(name = "bill_number") val billNumber: String,
    val method: String,
    val amount: Double,
    val reference: String,
    @ColumnInfo(name = "paid_at_formatted") val paidAtFormatted: String
)

data class BillWithDetails(
    @Embedded val bill: BillEntity,
    @Relation(
        parentColumn = "bill_number",
        entityColumn = "bill_number"
    )
    val lineItems: List<BillLineItemEntity>,
    @Relation(
        parentColumn = "bill_number",
        entityColumn = "bill_number"
    )
    val payment: PaymentEntity?
)

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey val code: String,
    val description: String,
    @ColumnInfo(name = "is_percentage") val isPercentage: Boolean,
    val value: Double,
    @ColumnInfo(name = "min_subtotal") val minSubtotal: Double,
    @ColumnInfo(name = "is_active") val isActive: Boolean
)

@Entity(
    tableName = "kitchen_orders",
    indices = [
        Index(value = ["status", "created_at_millis"]),
        Index(value = ["bill_number"])
    ]
)
data class KitchenOrderEntity(
    @PrimaryKey @ColumnInfo(name = "kot_id") val kotId: String,
    @ColumnInfo(name = "bill_number") val billNumber: String,
    @ColumnInfo(name = "order_type") val orderType: String,
    @ColumnInfo(name = "table_label") val tableLabel: String,
    @ColumnInfo(name = "customer_name") val customerName: String,
    val status: String,
    @ColumnInfo(name = "items_payload") val itemsPayload: String,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
    @ColumnInfo(name = "created_at_formatted") val createdAtFormatted: String,
    @ColumnInfo(name = "updated_at_formatted") val updatedAtFormatted: String
)

@Entity(
    tableName = "ingredients",
    indices = [Index(value = ["name"])]
)
data class IngredientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    @ColumnInfo(name = "current_stock") val currentStock: Double,
    @ColumnInfo(name = "low_stock_threshold") val lowStockThreshold: Double,
    @ColumnInfo(name = "unit_cost") val unitCost: Double
)

@Entity(
    tableName = "stock_history",
    indices = [Index(value = ["timestamp_millis"])]
)
data class StockHistoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "ingredient_id") val ingredientId: String,
    @ColumnInfo(name = "ingredient_name") val ingredientName: String,
    val unit: String,
    @ColumnInfo(name = "change_type") val changeType: String,
    @ColumnInfo(name = "quantity_delta") val quantityDelta: Double,
    @ColumnInfo(name = "resulting_stock") val resultingStock: Double,
    @ColumnInfo(name = "total_cost") val totalCost: Double,
    val note: String,
    @ColumnInfo(name = "performed_by") val performedBy: String,
    @ColumnInfo(name = "timestamp_formatted") val timestampFormatted: String,
    @ColumnInfo(name = "timestamp_millis") val timestampMillis: Long
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val mobile: String,
    val name: String,
    @ColumnInfo(name = "total_spent") val totalSpent: Double,
    @ColumnInfo(name = "order_count") val orderCount: Int,
    @ColumnInfo(name = "loyalty_points") val loyaltyPoints: Int,
    @ColumnInfo(name = "last_order_at_formatted") val lastOrderAtFormatted: String
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["created_at_millis"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val description: String,
    val amount: Double,
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "display_date") val displayDate: String,
    @ColumnInfo(name = "created_by") val createdBy: String,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long
)

@Entity(
    tableName = "staff_activity",
    indices = [Index(value = ["timestamp_millis"])]
)
data class StaffActivityEntity(
    @PrimaryKey val id: String,
    val username: String,
    val role: String,
    val action: String,
    val details: String,
    @ColumnInfo(name = "timestamp_formatted") val timestampFormatted: String,
    @ColumnInfo(name = "timestamp_millis") val timestampMillis: Long
)
