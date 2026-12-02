package com.example.data

import com.example.billing.BillLifecycleStatus
import com.example.billing.BillLineItem
import com.example.billing.BillSummary
import com.example.billing.BillingEngine
import com.example.billing.CategoryItem
import com.example.billing.CompletedBill
import com.example.billing.CouponItem
import com.example.billing.CustomerProfile
import com.example.billing.DiscountResult
import com.example.billing.ExpenseCategory
import com.example.billing.ExpenseRecord
import com.example.billing.FoodType
import com.example.billing.IngredientItem
import com.example.billing.KitchenOrderItem
import com.example.billing.KitchenOrderStatus
import com.example.billing.KitchenOrderTicket
import com.example.billing.MenuItem
import com.example.billing.OrderType
import com.example.billing.PaymentMethod
import com.example.billing.PaymentRecord
import com.example.billing.PaymentStatus
import com.example.billing.PosDefaults
import com.example.billing.StaffActivityLog
import com.example.billing.StockChangeType
import com.example.billing.StockHistoryEntry
import com.example.security.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

interface CafeDataRepository {
    val categoriesFlow: Flow<List<CategoryItem>>
    val menuItemsFlow: Flow<List<MenuItem>>
    val billsFlow: Flow<List<CompletedBill>>
    val couponsFlow: Flow<List<CouponItem>>
    val kitchenOrdersFlow: Flow<List<KitchenOrderTicket>>
    val ingredientsFlow: Flow<List<IngredientItem>>
    val stockHistoryFlow: Flow<List<StockHistoryEntry>>
    val customersFlow: Flow<List<CustomerProfile>>
    val expensesFlow: Flow<List<ExpenseRecord>>
    val staffActivityFlow: Flow<List<StaffActivityLog>>

    suspend fun ensureSeeded()
    suspend fun addCategory(category: CategoryItem)
    suspend fun renameCategory(categoryId: String, newName: String)
    suspend fun deleteCategory(categoryId: String): Boolean
    suspend fun addMenuItem(item: MenuItem)
    suspend fun updateMenuItem(item: MenuItem)
    suspend fun updateMenuItemAvailability(itemId: String, isAvailable: Boolean)
    suspend fun deleteMenuItem(itemId: String)
    suspend fun saveBillAtomically(bill: CompletedBill, createdAtMillis: Long): Boolean
    suspend fun recordPaymentAtomically(
        billNumber: String,
        payment: PaymentRecord,
        pointsEarned: Int,
        updatedReceiptText: String
    ): Boolean
    suspend fun updateBillLifecycleStatus(
        billNumber: String,
        billStatus: BillLifecycleStatus,
        reason: String,
        updatedReceiptText: String
    )
    suspend fun upsertCoupon(coupon: CouponItem)
    suspend fun updateCouponActive(code: String, isActive: Boolean)
    suspend fun deleteCoupon(code: String)
    suspend fun insertKitchenOrder(ticket: KitchenOrderTicket)
    suspend fun updateKitchenOrderStatus(kotId: String, status: KitchenOrderStatus, updatedAtFormatted: String)
    suspend fun updateKitchenOrderStatusByBill(billNumber: String, status: KitchenOrderStatus, updatedAtFormatted: String)
    suspend fun upsertIngredient(ingredient: IngredientItem)
    suspend fun updateIngredientStock(ingredientId: String, newStock: Double)
    suspend fun addStockHistory(entry: StockHistoryEntry)
    suspend fun upsertCustomer(customer: CustomerProfile)
    suspend fun addExpense(expense: ExpenseRecord)
    suspend fun deleteExpense(id: String)
    suspend fun addStaffActivity(log: StaffActivityLog)
}

class RoomCafeRepository(private val dao: CafeDao) : CafeDataRepository {

    override val categoriesFlow: Flow<List<CategoryItem>> =
        dao.observeCategories()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val menuItemsFlow: Flow<List<MenuItem>> =
        dao.observeMenuItems()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val billsFlow: Flow<List<CompletedBill>> =
        dao.observeBillsWithDetails()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val couponsFlow: Flow<List<CouponItem>> =
        dao.observeCoupons()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val kitchenOrdersFlow: Flow<List<KitchenOrderTicket>> =
        dao.observeKitchenOrders()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val ingredientsFlow: Flow<List<IngredientItem>> =
        dao.observeIngredients()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val stockHistoryFlow: Flow<List<StockHistoryEntry>> =
        dao.observeStockHistory()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val customersFlow: Flow<List<CustomerProfile>> =
        dao.observeCustomers()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val expensesFlow: Flow<List<ExpenseRecord>> =
        dao.observeExpenses()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override val staffActivityFlow: Flow<List<StaffActivityLog>> =
        dao.observeStaffActivity()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun ensureSeeded() {
        val defaultCats = BillingEngine.defaultCategories().map { it.toEntity() }
        val defaultItems = BillingEngine.defaultJeeteshwarMenu().map { it.toEntity() }
        val defaultCoupons = PosDefaults.defaultCoupons().map { it.toEntity() }
        val defaultIngredients = PosDefaults.defaultIngredients().map { it.toEntity() }
        dao.seedDefaultsIfEmpty(defaultCats, defaultItems, defaultCoupons, defaultIngredients)
    }

    override suspend fun addCategory(category: CategoryItem) {
        dao.insertCategory(category.toEntity())
    }

    override suspend fun renameCategory(categoryId: String, newName: String) {
        dao.renameCategory(categoryId, newName)
    }

    override suspend fun deleteCategory(categoryId: String): Boolean {
        if (dao.countItemsInCategory(categoryId) > 0) return false
        dao.deleteCategoryById(categoryId)
        return true
    }

    override suspend fun addMenuItem(item: MenuItem) {
        dao.insertMenuItem(item.toEntity())
    }

    override suspend fun updateMenuItem(item: MenuItem) {
        dao.updateMenuItem(item.toEntity())
    }

    override suspend fun updateMenuItemAvailability(itemId: String, isAvailable: Boolean) {
        dao.updateMenuItemAvailability(itemId, isAvailable)
    }

    override suspend fun deleteMenuItem(itemId: String) {
        dao.deleteMenuItemById(itemId)
    }

    override suspend fun saveBillAtomically(bill: CompletedBill, createdAtMillis: Long): Boolean {
        val billEntity = bill.toEntity(createdAtMillis)
        val lineEntities = bill.summary.lineItems.map { it.toEntity(bill.billNumber) }
        val paymentEntity = bill.paymentRecord?.toEntity()
        return dao.insertBillAtomically(billEntity, lineEntities, paymentEntity)
    }

    override suspend fun recordPaymentAtomically(
        billNumber: String,
        payment: PaymentRecord,
        pointsEarned: Int,
        updatedReceiptText: String
    ): Boolean {
        return dao.settlePaymentAtomically(
            billNumber = billNumber,
            payment = payment.toEntity(),
            pointsEarned = pointsEarned,
            updatedReceiptText = updatedReceiptText
        )
    }

    override suspend fun updateBillLifecycleStatus(
        billNumber: String,
        billStatus: BillLifecycleStatus,
        reason: String,
        updatedReceiptText: String
    ) {
        dao.updateBillLifecycleStatus(
            billNumber = billNumber,
            billStatus = billStatus.name,
            reason = reason,
            receiptText = updatedReceiptText
        )
    }

    override suspend fun upsertCoupon(coupon: CouponItem) {
        dao.upsertCoupon(coupon.toEntity())
    }

    override suspend fun updateCouponActive(code: String, isActive: Boolean) {
        dao.updateCouponActive(code, isActive)
    }

    override suspend fun deleteCoupon(code: String) {
        dao.deleteCouponByCode(code)
    }

    override suspend fun insertKitchenOrder(ticket: KitchenOrderTicket) {
        dao.insertKitchenOrder(ticket.toEntity())
    }

    override suspend fun updateKitchenOrderStatus(
        kotId: String,
        status: KitchenOrderStatus,
        updatedAtFormatted: String
    ) {
        dao.updateKitchenOrderStatus(kotId, status.name, updatedAtFormatted)
    }

    override suspend fun updateKitchenOrderStatusByBill(
        billNumber: String,
        status: KitchenOrderStatus,
        updatedAtFormatted: String
    ) {
        dao.updateKitchenOrderStatusByBill(billNumber, status.name, updatedAtFormatted)
    }

    override suspend fun upsertIngredient(ingredient: IngredientItem) {
        dao.upsertIngredient(ingredient.toEntity())
    }

    override suspend fun updateIngredientStock(ingredientId: String, newStock: Double) {
        dao.updateIngredientStock(ingredientId, newStock)
    }

    override suspend fun addStockHistory(entry: StockHistoryEntry) {
        dao.insertStockHistory(entry.toEntity())
    }

    override suspend fun upsertCustomer(customer: CustomerProfile) {
        dao.upsertCustomer(customer.toEntity())
    }

    override suspend fun addExpense(expense: ExpenseRecord) {
        dao.insertExpense(expense.toEntity())
    }

    override suspend fun deleteExpense(id: String) {
        dao.deleteExpenseById(id)
    }

    override suspend fun addStaffActivity(log: StaffActivityLog) {
        dao.insertStaffActivity(log.toEntity())
    }
}

private const val ITEM_SEP = "\u001E"
private const val FIELD_SEP = "\u001F"

private fun serializeKotItems(items: List<KitchenOrderItem>): String {
    return items.joinToString(ITEM_SEP) { item ->
        listOf(
            item.itemName.replace(ITEM_SEP, " ").replace(FIELD_SEP, " "),
            item.quantity.toString(),
            item.portionLabel.replace(ITEM_SEP, " ").replace(FIELD_SEP, " "),
            item.addOnsSummary.replace(ITEM_SEP, " ").replace(FIELD_SEP, " "),
            item.foodType.dbValue
        ).joinToString(FIELD_SEP)
    }
}

private fun deserializeKotItems(payload: String): List<KitchenOrderItem> {
    if (payload.isBlank()) return emptyList()
    return payload.split(ITEM_SEP).mapNotNull { row ->
        val parts = row.split(FIELD_SEP)
        if (parts.size < 2) return@mapNotNull null
        KitchenOrderItem(
            itemName = parts.getOrElse(0) { "" },
            quantity = parts.getOrElse(1) { "1" }.toIntOrNull() ?: 1,
            portionLabel = parts.getOrElse(2) { "Regular" },
            addOnsSummary = parts.getOrElse(3) { "" },
            foodType = FoodType.fromDbValue(parts.getOrElse(4) { "VEG" })
        )
    }
}

private fun CategoryEntity.toDomain() = CategoryItem(id = id, name = name, isBuiltIn = isBuiltIn)
private fun CategoryItem.toEntity() = CategoryEntity(id = id, name = name, isBuiltIn = isBuiltIn)

private fun MenuItemEntity.toDomain() = MenuItem(
    id = id,
    name = name,
    description = description,
    categoryId = categoryId,
    price = price,
    foodType = FoodType.fromDbValue(foodType, fallbackIsVeg = isVeg),
    isAvailable = isAvailable,
    imageKey = imageKey,
    imagePath = imagePath,
    isSignature = isSignature,
    isBestseller = isBestseller,
    isNewArrival = isNewArrival,
    supportsPortions = supportsPortions,
    prepMinutes = prepMinutes
)

private fun MenuItem.toEntity() = MenuItemEntity(
    id = id,
    name = name,
    description = description,
    categoryId = categoryId,
    price = price,
    isVeg = isVeg,
    foodType = foodType.dbValue,
    isAvailable = isAvailable,
    imageKey = imageKey,
    imagePath = imagePath,
    isSignature = isSignature,
    prepMinutes = prepMinutes,
    isBestseller = isBestseller,
    isNewArrival = isNewArrival,
    supportsPortions = supportsPortions
)

private fun BillLineItem.toEntity(billNumber: String) = BillLineItemEntity(
    billNumber = billNumber,
    itemId = itemId,
    itemName = itemName,
    unitPrice = unitPrice,
    quantity = quantity,
    lineTotal = lineTotal,
    isVeg = isVeg,
    portionLabel = portionLabel,
    addOnsSummary = addOnsSummary,
    foodType = foodType.dbValue
)

private fun BillLineItemEntity.toDomain() = BillLineItem(
    itemId = itemId,
    itemName = itemName,
    unitPrice = unitPrice,
    quantity = quantity,
    lineTotal = lineTotal,
    isVeg = isVeg,
    foodType = FoodType.fromDbValue(foodType, fallbackIsVeg = isVeg),
    lineKey = "$itemId|$portionLabel|$addOnsSummary",
    portionLabel = portionLabel,
    addOnsSummary = addOnsSummary
)

private fun PaymentRecord.toEntity() = PaymentEntity(
    paymentId = paymentId,
    billNumber = billNumber,
    method = method.name,
    amount = amount,
    reference = reference,
    paidAtFormatted = paidAtFormatted
)

private fun PaymentEntity.toDomain() = PaymentRecord(
    paymentId = paymentId,
    billNumber = billNumber,
    method = runCatching { PaymentMethod.valueOf(method) }.getOrDefault(PaymentMethod.CASH),
    amount = amount,
    reference = reference,
    paidAtFormatted = paidAtFormatted
)

private fun CompletedBill.toEntity(createdAtMillis: Long) = BillEntity(
    billNumber = billNumber,
    dateKey = dateKey,
    displayDate = displayDate,
    timestampFormatted = timestampFormatted,
    createdAtMillis = createdAtMillis,
    cafeName = cafeName,
    customerName = customerName,
    orderType = orderType.name,
    tableLabel = tableLabel,
    subtotal = summary.subtotal,
    discountPercent = summary.discount.percent,
    discountAmount = summary.discount.amount,
    discountReason = summary.discount.reason,
    packagingFee = summary.packagingFee,
    taxableAmount = summary.taxableAmount,
    gstRatePercent = summary.gstRatePercent,
    cgstAmount = summary.cgstAmount,
    sgstAmount = summary.sgstAmount,
    grandTotal = summary.grandTotal,
    totalItemCount = summary.totalItemCount,
    paymentStatus = paymentStatus.name,
    createdByRole = createdByRole.name,
    createdByUser = createdByUser,
    formattedReceiptText = formattedReceiptText,
    billStatus = billStatus.name,
    statusReason = statusReason,
    customerMobile = customerMobile,
    loyaltyPointsRedeemed = summary.loyaltyPointsRedeemed,
    loyaltyDiscountAmount = summary.loyaltyDiscountAmount,
    loyaltyPointsEarned = loyaltyPointsEarned,
    parentBillNumber = parentBillNumber
)

private fun BillWithDetails.toDomain(): CompletedBill {
    val lines = lineItems.map { it.toDomain() }
    val summary = BillSummary(
        lineItems = lines,
        totalItemCount = bill.totalItemCount,
        subtotal = bill.subtotal,
        discount = DiscountResult(
            percent = bill.discountPercent,
            amount = bill.discountAmount,
            reason = bill.discountReason,
            promoApplied = bill.discountReason.startsWith("Promo ")
        ),
        loyaltyDiscountAmount = bill.loyaltyDiscountAmount,
        loyaltyPointsRedeemed = bill.loyaltyPointsRedeemed,
        packagingFee = bill.packagingFee,
        taxableAmount = bill.taxableAmount,
        gstRatePercent = bill.gstRatePercent,
        cgstAmount = bill.cgstAmount,
        sgstAmount = bill.sgstAmount,
        grandTotal = bill.grandTotal
    )
    return CompletedBill(
        billNumber = bill.billNumber,
        dateKey = bill.dateKey,
        displayDate = bill.displayDate,
        timestampFormatted = bill.timestampFormatted,
        cafeName = bill.cafeName,
        customerName = bill.customerName,
        orderType = runCatching { OrderType.valueOf(bill.orderType) }.getOrDefault(OrderType.DINE_IN),
        tableLabel = bill.tableLabel,
        summary = summary,
        paymentStatus = runCatching { PaymentStatus.valueOf(bill.paymentStatus) }.getOrDefault(PaymentStatus.UNPAID),
        paymentRecord = payment?.toDomain(),
        createdByRole = runCatching { UserRole.valueOf(bill.createdByRole) }.getOrDefault(UserRole.ADMIN),
        createdByUser = bill.createdByUser,
        formattedReceiptText = bill.formattedReceiptText,
        createdAtMillis = bill.createdAtMillis,
        billStatus = runCatching { BillLifecycleStatus.valueOf(bill.billStatus) }.getOrDefault(BillLifecycleStatus.ACTIVE),
        statusReason = bill.statusReason,
        customerMobile = bill.customerMobile,
        loyaltyPointsEarned = bill.loyaltyPointsEarned,
        parentBillNumber = bill.parentBillNumber
    )
}

private fun CouponEntity.toDomain() = CouponItem(
    code = code,
    description = description,
    isPercentage = isPercentage,
    value = value,
    minSubtotal = minSubtotal,
    isActive = isActive
)

private fun CouponItem.toEntity() = CouponEntity(
    code = code,
    description = description,
    isPercentage = isPercentage,
    value = value,
    minSubtotal = minSubtotal,
    isActive = isActive
)

private fun KitchenOrderEntity.toDomain() = KitchenOrderTicket(
    kotId = kotId,
    billNumber = billNumber,
    orderType = runCatching { OrderType.valueOf(orderType) }.getOrDefault(OrderType.DINE_IN),
    tableLabel = tableLabel,
    customerName = customerName,
    status = runCatching { KitchenOrderStatus.valueOf(status) }.getOrDefault(KitchenOrderStatus.PREPARING),
    items = deserializeKotItems(itemsPayload),
    createdAtMillis = createdAtMillis,
    createdAtFormatted = createdAtFormatted,
    updatedAtFormatted = updatedAtFormatted
)

private fun KitchenOrderTicket.toEntity() = KitchenOrderEntity(
    kotId = kotId,
    billNumber = billNumber,
    orderType = orderType.name,
    tableLabel = tableLabel,
    customerName = customerName,
    status = status.name,
    itemsPayload = serializeKotItems(items),
    createdAtMillis = createdAtMillis,
    createdAtFormatted = createdAtFormatted,
    updatedAtFormatted = updatedAtFormatted
)

private fun IngredientEntity.toDomain() = IngredientItem(
    id = id,
    name = name,
    unit = unit,
    currentStock = currentStock,
    lowStockThreshold = lowStockThreshold,
    unitCost = unitCost
)

private fun IngredientItem.toEntity() = IngredientEntity(
    id = id,
    name = name,
    unit = unit,
    currentStock = currentStock,
    lowStockThreshold = lowStockThreshold,
    unitCost = unitCost
)

private fun StockHistoryEntity.toDomain() = StockHistoryEntry(
    id = id,
    ingredientId = ingredientId,
    ingredientName = ingredientName,
    unit = unit,
    changeType = runCatching { StockChangeType.valueOf(changeType) }.getOrDefault(StockChangeType.ADJUSTMENT),
    quantityDelta = quantityDelta,
    resultingStock = resultingStock,
    totalCost = totalCost,
    note = note,
    performedBy = performedBy,
    timestampFormatted = timestampFormatted,
    timestampMillis = timestampMillis
)

private fun StockHistoryEntry.toEntity() = StockHistoryEntity(
    id = id,
    ingredientId = ingredientId,
    ingredientName = ingredientName,
    unit = unit,
    changeType = changeType.name,
    quantityDelta = quantityDelta,
    resultingStock = resultingStock,
    totalCost = totalCost,
    note = note,
    performedBy = performedBy,
    timestampFormatted = timestampFormatted,
    timestampMillis = timestampMillis
)

private fun CustomerEntity.toDomain() = CustomerProfile(
    mobile = mobile,
    name = name,
    totalSpent = totalSpent,
    orderCount = orderCount,
    loyaltyPoints = loyaltyPoints,
    lastOrderAtFormatted = lastOrderAtFormatted
)

private fun CustomerProfile.toEntity() = CustomerEntity(
    mobile = mobile,
    name = name,
    totalSpent = totalSpent,
    orderCount = orderCount,
    loyaltyPoints = loyaltyPoints,
    lastOrderAtFormatted = lastOrderAtFormatted
)

private fun ExpenseEntity.toDomain() = ExpenseRecord(
    id = id,
    category = runCatching { ExpenseCategory.valueOf(category) }.getOrDefault(ExpenseCategory.OTHER),
    description = description,
    amount = amount,
    dateKey = dateKey,
    displayDate = displayDate,
    createdBy = createdBy,
    createdAtMillis = createdAtMillis
)

private fun ExpenseRecord.toEntity() = ExpenseEntity(
    id = id,
    category = category.name,
    description = description,
    amount = amount,
    dateKey = dateKey,
    displayDate = displayDate,
    createdBy = createdBy,
    createdAtMillis = createdAtMillis
)

private fun StaffActivityEntity.toDomain() = StaffActivityLog(
    id = id,
    username = username,
    role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.STAFF),
    action = action,
    details = details,
    timestampFormatted = timestampFormatted,
    timestampMillis = timestampMillis
)

private fun StaffActivityLog.toEntity() = StaffActivityEntity(
    id = id,
    username = username,
    role = role.name,
    action = action,
    details = details,
    timestampFormatted = timestampFormatted,
    timestampMillis = timestampMillis
)
