package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.billing.BillingEngine
import com.example.billing.PosDefaults

@Database(
    entities = [
        CategoryEntity::class,
        MenuItemEntity::class,
        BillEntity::class,
        BillLineItemEntity::class,
        PaymentEntity::class,
        CouponEntity::class,
        KitchenOrderEntity::class,
        IngredientEntity::class,
        StockHistoryEntity::class,
        CustomerEntity::class,
        ExpenseEntity::class,
        StaffActivityEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class JeeteshwarCafeDatabase : RoomDatabase() {
    abstract fun cafeDao(): CafeDao

    companion object {
        @Volatile
        private var INSTANCE: JeeteshwarCafeDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN food_type TEXT NOT NULL DEFAULT 'VEG'")
                db.execSQL("UPDATE menu_items SET food_type = CASE WHEN is_veg = 1 THEN 'VEG' ELSE 'NON_VEG' END")
                db.execSQL("ALTER TABLE menu_items ADD COLUMN is_available INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE menu_items ADD COLUMN image_key TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_menu_items_food_type ON menu_items(food_type)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN image_path TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    DELETE FROM menu_items WHERE id IN (
                        'jc_cold_brew','jc_hazelnut_latte','jc_masala_chai','jc_mocha_frappe','jc_peach_iced_tea',
                        'jc_paneer_sandwich','jc_peri_fries','jc_crispy_corn','jc_chicken_club','jc_peri_chicken_wings',
                        'jc_garlic_bruschetta','jc_tandoori_pizza','jc_tandoori_chicken_pizza','jc_alfredo_pasta',
                        'jc_dal_makhani_platter','jc_butter_chicken_bowl','jc_chicken_steak_bowl','jc_biscoff_cheesecake',
                        'jc_sizzling_brownie','jc_butter_croissant','jc_tiramisu_jar'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM categories WHERE id IN ('cat_coffee','cat_bites','cat_mains','cat_bakery')
                    AND NOT EXISTS (SELECT 1 FROM menu_items WHERE menu_items.category_id = categories.id)
                    """.trimIndent()
                )

                for (category in BillingEngine.defaultCategories()) {
                    db.execSQL(
                        "INSERT OR IGNORE INTO categories (id, name, is_built_in) VALUES (?, ?, ?)",
                        arrayOf<Any>(category.id, category.name, if (category.isBuiltIn) 1 else 0)
                    )
                }
                for (item in BillingEngine.defaultJeeteshwarMenu()) {
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO menu_items
                        (id, name, description, category_id, price, is_veg, food_type, is_available, image_key, image_path, is_signature, prep_minutes)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any>(
                            item.id,
                            item.name,
                            item.description,
                            item.categoryId,
                            item.price,
                            if (item.isVeg) 1 else 0,
                            item.foodType.dbValue,
                            if (item.isAvailable) 1 else 0,
                            item.imageKey,
                            item.imagePath,
                            if (item.isSignature) 1 else 0,
                            item.prepMinutes
                        )
                    )
                }
            }
        }

        /**
         * Strictly additive non-destructive migration from v3 to v4:
         * - Preserves all existing categories, menu items, bills, line items, and payments.
         * - Adds bestseller/new-arrival/portion columns to menu_items.
         * - Adds lifecycle status, customer mobile, loyalty, and split/merge columns to bills & line items.
         * - Creates tables for coupons, kitchen_orders, ingredients, stock_history, customers, expenses, and staff_activity.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN is_bestseller INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE menu_items ADD COLUMN is_new_arrival INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE menu_items ADD COLUMN supports_portions INTEGER NOT NULL DEFAULT 1")

                db.execSQL("ALTER TABLE bills ADD COLUMN bill_status TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("ALTER TABLE bills ADD COLUMN status_reason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN customer_mobile TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN loyalty_points_redeemed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN loyalty_discount_amount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE bills ADD COLUMN loyalty_points_earned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN parent_bill_number TEXT")

                db.execSQL("ALTER TABLE bill_line_items ADD COLUMN portion_label TEXT NOT NULL DEFAULT 'Regular'")
                db.execSQL("ALTER TABLE bill_line_items ADD COLUMN addons_summary TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bill_line_items ADD COLUMN food_type TEXT NOT NULL DEFAULT 'VEG'")
                db.execSQL("UPDATE bill_line_items SET food_type = CASE WHEN is_veg = 1 THEN 'VEG' ELSE 'NON_VEG' END")

                // Tag default bestseller and new arrival items without altering user prices/items
                for (item in BillingEngine.defaultJeeteshwarMenu()) {
                    if (item.isBestseller || item.isNewArrival) {
                        db.execSQL(
                            "UPDATE menu_items SET is_bestseller = ?, is_new_arrival = ? WHERE id = ?",
                            arrayOf<Any>(if (item.isBestseller) 1 else 0, if (item.isNewArrival) 1 else 0, item.id)
                        )
                    }
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS coupons (
                        code TEXT NOT NULL PRIMARY KEY,
                        description TEXT NOT NULL,
                        is_percentage INTEGER NOT NULL,
                        value REAL NOT NULL,
                        min_subtotal REAL NOT NULL,
                        is_active INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS kitchen_orders (
                        kot_id TEXT NOT NULL PRIMARY KEY,
                        bill_number TEXT NOT NULL,
                        order_type TEXT NOT NULL,
                        table_label TEXT NOT NULL,
                        customer_name TEXT NOT NULL,
                        status TEXT NOT NULL,
                        items_payload TEXT NOT NULL,
                        created_at_millis INTEGER NOT NULL,
                        created_at_formatted TEXT NOT NULL,
                        updated_at_formatted TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_kitchen_orders_status_created_at_millis ON kitchen_orders(status, created_at_millis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_kitchen_orders_bill_number ON kitchen_orders(bill_number)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ingredients (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        current_stock REAL NOT NULL,
                        low_stock_threshold REAL NOT NULL,
                        unit_cost REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ingredients_name ON ingredients(name)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        ingredient_id TEXT NOT NULL,
                        ingredient_name TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        change_type TEXT NOT NULL,
                        quantity_delta REAL NOT NULL,
                        resulting_stock REAL NOT NULL,
                        total_cost REAL NOT NULL,
                        note TEXT NOT NULL,
                        performed_by TEXT NOT NULL,
                        timestamp_formatted TEXT NOT NULL,
                        timestamp_millis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_history_timestamp_millis ON stock_history(timestamp_millis)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS customers (
                        mobile TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        total_spent REAL NOT NULL,
                        order_count INTEGER NOT NULL,
                        loyalty_points INTEGER NOT NULL,
                        last_order_at_formatted TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expenses (
                        id TEXT NOT NULL PRIMARY KEY,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amount REAL NOT NULL,
                        date_key TEXT NOT NULL,
                        display_date TEXT NOT NULL,
                        created_by TEXT NOT NULL,
                        created_at_millis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_created_at_millis ON expenses(created_at_millis)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS staff_activity (
                        id TEXT NOT NULL PRIMARY KEY,
                        username TEXT NOT NULL,
                        role TEXT NOT NULL,
                        action TEXT NOT NULL,
                        details TEXT NOT NULL,
                        timestamp_formatted TEXT NOT NULL,
                        timestamp_millis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_staff_activity_timestamp_millis ON staff_activity(timestamp_millis)")

                for (coupon in PosDefaults.defaultCoupons()) {
                    db.execSQL(
                        "INSERT OR IGNORE INTO coupons (code, description, is_percentage, value, min_subtotal, is_active) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any>(
                            coupon.code,
                            coupon.description,
                            if (coupon.isPercentage) 1 else 0,
                            coupon.value,
                            coupon.minSubtotal,
                            if (coupon.isActive) 1 else 0
                        )
                    )
                }

                for (ing in PosDefaults.defaultIngredients()) {
                    db.execSQL(
                        "INSERT OR IGNORE INTO ingredients (id, name, unit, current_stock, low_stock_threshold, unit_cost) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any>(
                            ing.id,
                            ing.name,
                            ing.unit,
                            ing.currentStock,
                            ing.lowStockThreshold,
                            ing.unitCost
                        )
                    )
                }
            }
        }

        fun getInstance(context: Context): JeeteshwarCafeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JeeteshwarCafeDatabase::class.java,
                    "jeeteshwar_cafe.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
