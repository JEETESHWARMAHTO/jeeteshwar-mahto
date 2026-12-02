package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CafeDao {

    // ---- Categories ----
    @Query("SELECT * FROM categories ORDER BY is_built_in DESC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET name = :newName WHERE id = :categoryId")
    suspend fun renameCategory(categoryId: String, newName: String)

    @Query("SELECT COUNT(*) FROM menu_items WHERE category_id = :categoryId")
    suspend fun countItemsInCategory(categoryId: String): Int

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: String)

    // ---- Menu Items ----
    @Query("SELECT * FROM menu_items ORDER BY is_bestseller DESC, is_signature DESC, name ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getMenuItemCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMenuItem(item: MenuItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("UPDATE menu_items SET is_available = :isAvailable WHERE id = :itemId")
    suspend fun updateMenuItemAvailability(itemId: String, isAvailable: Boolean)

    @Query("DELETE FROM menu_items WHERE id = :itemId")
    suspend fun deleteMenuItemById(itemId: String)

    // ---- Bills & Payments ----
    @Transaction
    @Query("SELECT * FROM bills ORDER BY created_at_millis DESC")
    fun observeBillsWithDetails(): Flow<List<BillWithDetails>>

    @Query("SELECT bill_number FROM bills WHERE bill_number = :billNumber LIMIT 1")
    suspend fun findBillNumber(billNumber: String): String?

    @Query("SELECT * FROM payments WHERE bill_number = :billNumber LIMIT 1")
    suspend fun getPaymentForBill(billNumber: String): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBillLineItems(lines: List<BillLineItemEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity)

    @Query(
        "UPDATE bills SET payment_status = :status, loyalty_points_earned = :pointsEarned, " +
            "formatted_receipt_text = :receiptText WHERE bill_number = :billNumber"
    )
    suspend fun updateBillPaymentStatus(
        billNumber: String,
        status: String,
        pointsEarned: Int,
        receiptText: String
    )

    @Query(
        "UPDATE bills SET bill_status = :billStatus, status_reason = :reason, " +
            "formatted_receipt_text = :receiptText WHERE bill_number = :billNumber"
    )
    suspend fun updateBillLifecycleStatus(
        billNumber: String,
        billStatus: String,
        reason: String,
        receiptText: String
    )

    // ---- Coupons ----
    @Query("SELECT * FROM coupons ORDER BY is_active DESC, code ASC")
    fun observeCoupons(): Flow<List<CouponEntity>>

    @Query("SELECT COUNT(*) FROM coupons")
    suspend fun getCouponCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCoupon(coupon: CouponEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCoupons(coupons: List<CouponEntity>)

    @Query("UPDATE coupons SET is_active = :isActive WHERE code = :code")
    suspend fun updateCouponActive(code: String, isActive: Boolean)

    @Query("DELETE FROM coupons WHERE code = :code")
    suspend fun deleteCouponByCode(code: String)

    // ---- Kitchen Display System (KDS) ----
    @Query("SELECT * FROM kitchen_orders ORDER BY created_at_millis DESC")
    fun observeKitchenOrders(): Flow<List<KitchenOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKitchenOrder(order: KitchenOrderEntity)

    @Query(
        "UPDATE kitchen_orders SET status = :status, updated_at_formatted = :updatedAt " +
            "WHERE kot_id = :kotId"
    )
    suspend fun updateKitchenOrderStatus(kotId: String, status: String, updatedAt: String)

    @Query(
        "UPDATE kitchen_orders SET status = :status, updated_at_formatted = :updatedAt " +
            "WHERE bill_number = :billNumber"
    )
    suspend fun updateKitchenOrderStatusByBill(billNumber: String, status: String, updatedAt: String)

    // ---- Inventory & Stock History ----
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun observeIngredients(): Flow<List<IngredientEntity>>

    @Query("SELECT COUNT(*) FROM ingredients")
    suspend fun getIngredientCount(): Int

    @Query("SELECT * FROM ingredients WHERE id = :id LIMIT 1")
    suspend fun getIngredientById(id: String): IngredientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredient(ingredient: IngredientEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Query("UPDATE ingredients SET current_stock = :newStock WHERE id = :id")
    suspend fun updateIngredientStock(id: String, newStock: Double)

    @Query("SELECT * FROM stock_history ORDER BY timestamp_millis DESC LIMIT 200")
    fun observeStockHistory(): Flow<List<StockHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockHistory(entry: StockHistoryEntity)

    // ---- Customers & Loyalty ----
    @Query("SELECT * FROM customers ORDER BY total_spent DESC, name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE mobile = :mobile LIMIT 1")
    suspend fun getCustomerByMobile(mobile: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    // ---- Expenses ----
    @Query("SELECT * FROM expenses ORDER BY created_at_millis DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    // ---- Staff Activity Audit ----
    @Query("SELECT * FROM staff_activity ORDER BY timestamp_millis DESC LIMIT 250")
    fun observeStaffActivity(): Flow<List<StaffActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffActivity(log: StaffActivityEntity)

    // ---- Atomic Database Transactions ----
    @Transaction
    suspend fun seedDefaultsIfEmpty(
        defaultCategories: List<CategoryEntity>,
        defaultItems: List<MenuItemEntity>,
        defaultCoupons: List<CouponEntity>,
        defaultIngredients: List<IngredientEntity>
    ) {
        if (getCategoryCount() == 0) {
            insertCategories(defaultCategories)
        }
        if (getMenuItemCount() == 0) {
            insertMenuItems(defaultItems)
        }
        if (getCouponCount() == 0) {
            insertCoupons(defaultCoupons)
        }
        if (getIngredientCount() == 0) {
            insertIngredients(defaultIngredients)
        }
    }

    @Transaction
    suspend fun insertBillAtomically(
        bill: BillEntity,
        lines: List<BillLineItemEntity>,
        payment: PaymentEntity?
    ): Boolean {
        if (findBillNumber(bill.billNumber) != null) {
            return false
        }
        insertBill(bill)
        insertBillLineItems(lines)
        if (payment != null) {
            insertPayment(payment)
        }
        return true
    }

    @Transaction
    suspend fun settlePaymentAtomically(
        billNumber: String,
        payment: PaymentEntity,
        pointsEarned: Int,
        updatedReceiptText: String
    ): Boolean {
        if (findBillNumber(billNumber) == null) return false
        if (getPaymentForBill(billNumber) != null) return false
        insertPayment(payment)
        updateBillPaymentStatus(
            billNumber = billNumber,
            status = "PAID",
            pointsEarned = pointsEarned,
            receiptText = updatedReceiptText
        )
        return true
    }
}
