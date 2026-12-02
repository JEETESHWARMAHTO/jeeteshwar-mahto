package com.example.billing

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CafeDataRepository
import com.example.security.ActiveSession
import com.example.security.AuthCredentialStore
import com.example.security.AuthLogic
import com.example.security.AuthState
import com.example.security.InputSanitizer
import com.example.security.PasswordHasher
import com.example.security.PermissionGuard
import com.example.security.StaffPermission
import com.example.security.StaffPermissions
import com.example.security.StoredCredentials
import com.example.security.UserRole
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class BillingUiState(
    val auth: AuthState = AuthState(),
    val categories: List<CategoryItem> = BillingEngine.defaultCategories(),
    val menuItems: List<MenuItem> = BillingEngine.defaultJeeteshwarMenu(),
    val menuById: Map<String, MenuItem> = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu()),
    val filteredMenu: List<MenuItem> = BillingEngine.defaultJeeteshwarMenu(),
    val categoryCounts: Map<String, Int> = BillingEngine.countItemsByCategory(
        BillingEngine.defaultCategories(),
        BillingEngine.defaultJeeteshwarMenu()
    ),
    val vegCount: Int = BillingEngine.countItemsByFoodType(BillingEngine.defaultJeeteshwarMenu()).first,
    val nonVegCount: Int = BillingEngine.countItemsByFoodType(BillingEngine.defaultJeeteshwarMenu()).second,
    val selectedCategoryId: String? = null,
    val selectedFoodTypeFilter: FoodTypeFilter = FoodTypeFilter.ALL,
    val searchQuery: String = "",
    val cartEntries: Map<String, CartEntry> = emptyMap(),
    val cartQuantities: Map<String, Int> = emptyMap(),
    val orderType: OrderType = OrderType.DINE_IN,
    val selectedTable: String = "T1",
    val customerName: String = "",
    val customerMobile: String = "",
    val matchedCustomer: CustomerProfile? = null,
    val loyaltyPointsToRedeem: Int = 0,
    val promoInput: String = "",
    val appliedPromoCode: String = "",
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val collectPaymentNow: Boolean = true,
    val paymentReferenceInput: String = "",
    val settings: CafeSettings = CafeSettings(),
    val coupons: List<CouponItem> = PosDefaults.defaultCoupons(),
    val billSummary: BillSummary = BillingEngine.calculateCustomizedBillSummary(
        cartEntries = emptyMap(),
        menuById = BillingEngine.buildMenuDictionary(BillingEngine.defaultJeeteshwarMenu()),
        orderType = OrderType.DINE_IN,
        promoCode = "",
        settings = CafeSettings(),
        coupons = PosDefaults.defaultCoupons()
    ),
    val billHistory: List<CompletedBill> = emptyList(),
    val shiftStats: ShiftStats = BillingEngine.calculateShiftStats(emptyList()),
    val selectedAnalyticsPeriod: AnalyticsPeriod = AnalyticsPeriod.DAILY,
    val analyticsReport: AdvancedAnalyticsReport = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
        bills = emptyList(),
        expenses = emptyList(),
        period = AnalyticsPeriod.DAILY
    ),
    val kitchenOrders: List<KitchenOrderTicket> = emptyList(),
    val ingredients: List<IngredientItem> = PosDefaults.defaultIngredients(),
    val stockHistory: List<StockHistoryEntry> = emptyList(),
    val customers: List<CustomerProfile> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val staffActivities: List<StaffActivityLog> = emptyList(),
    val selectedDateFilter: String? = null,
    val selectedPaymentFilter: PaymentStatus? = null,
    val activeReceipt: CompletedBill? = null,
    val isMobileBillSheetOpen: Boolean = false,
    val nextInvoiceSequence: Int = 1001,
    val nextPaymentSequence: Int = 5001,
    val nextKotSequence: Int = 101,
    val reservedTables: Map<String, String> = emptyMap(),
    val snackbarMessage: String? = null
) {
    fun computeTableStates(): List<CafeTableState> =
        CafeTableFloorEngine.computeTableStates(
            bills = billHistory,
            kitchenOrders = kitchenOrders,
            reservedTables = reservedTables
        )

    fun computeTodaySnapshot(todayDateKey: String): TodayPosSnapshot =
        CafeTableFloorEngine.computeTodaySnapshot(
            bills = billHistory,
            kitchenOrders = kitchenOrders,
            shiftStats = shiftStats,
            todayDateKey = todayDateKey
        )
}

class BillingViewModel(
    private val preferencesRepository: CafePreferencesRepository? = null,
    private val authCredentialStore: AuthCredentialStore? = null,
    private val cafeDataRepository: CafeDataRepository? = null,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val asyncBackgroundMode: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BillingUiState(
            auth = AuthState(isLoading = authCredentialStore != null)
        )
    )
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private var lastBillGeneratedAtMillis: Long = 0L
    private var searchFilterJob: Job? = null
    private var activitySeq: Int = 1

    init {
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                runCatching {
                    repo.settingsFlow.collect { savedSettings ->
                        _uiState.update { state ->
                            if (state.settings == savedSettings) state
                            else recomputeBillOnly(state.copy(settings = savedSettings))
                        }
                    }
                }
            }
            viewModelScope.launch {
                runCatching {
                    repo.reservedTablesFlow.collect { savedReserved ->
                        _uiState.update { state ->
                            if (state.reservedTables == savedReserved) state
                            else state.copy(reservedTables = savedReserved)
                        }
                    }
                }
            }
        }

        authCredentialStore?.let { store ->
            viewModelScope.launch {
                runCatching {
                    store.credentialsFlow.collect { creds ->
                        _uiState.update { state ->
                            state.copy(
                                auth = state.auth.copy(
                                    isLoading = false,
                                    credentials = creds
                                )
                            )
                        }
                    }
                }.onFailure {
                    _uiState.update { state ->
                        state.copy(auth = state.auth.copy(isLoading = false))
                    }
                }
            }
        }

        cafeDataRepository?.let { dbRepo ->
            viewModelScope.launch { runCatching { dbRepo.ensureSeeded() } }
            observeRepositoryFlows(dbRepo)
        }
    }

    private fun observeRepositoryFlows(dbRepo: CafeDataRepository) {
        viewModelScope.launch {
            runCatching {
                dbRepo.categoriesFlow.collect { persistedCategories ->
                    if (persistedCategories.isNotEmpty()) {
                        _uiState.update { state ->
                            if (state.categories == persistedCategories) return@update state
                            val counts = BillingEngine.countItemsByCategory(persistedCategories, state.menuItems)
                            state.copy(categories = persistedCategories, categoryCounts = counts)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.menuItemsFlow.collect { persistedItems ->
                    if (persistedItems.isNotEmpty()) {
                        _uiState.update { state ->
                            if (state.menuItems == persistedItems) return@update state
                            val dict = BillingEngine.buildMenuDictionary(persistedItems)
                            val counts = BillingEngine.countItemsByCategory(state.categories, persistedItems)
                            val (vCount, nvCount) = BillingEngine.countItemsByFoodType(persistedItems)
                            recomputeState(
                                state.copy(
                                    menuItems = persistedItems,
                                    menuById = dict,
                                    categoryCounts = counts,
                                    vegCount = vCount,
                                    nonVegCount = nvCount
                                )
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.billsFlow.collect { persistedBills ->
                    val stats = withContext(computeDispatcher) {
                        BillingEngine.calculateShiftStats(persistedBills)
                    }
                    val maxInv = persistedBills.mapNotNull { bill ->
                        bill.billNumber.removePrefix("JC-").substringBefore("-").toIntOrNull()
                    }.maxOrNull() ?: 1000
                    val maxPay = persistedBills.mapNotNull { bill ->
                        bill.paymentRecord?.paymentId?.removePrefix("PAY-")?.toIntOrNull()
                    }.maxOrNull() ?: 5000

                    _uiState.update { state ->
                        val refreshedActive = state.activeReceipt?.let { active ->
                            persistedBills.firstOrNull { it.billNumber == active.billNumber } ?: active
                        }
                        val analytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                            bills = persistedBills,
                            expenses = state.expenses,
                            period = state.selectedAnalyticsPeriod
                        )
                        state.copy(
                            billHistory = persistedBills,
                            shiftStats = stats,
                            analyticsReport = analytics,
                            activeReceipt = refreshedActive,
                            nextInvoiceSequence = max(state.nextInvoiceSequence, maxInv + 1),
                            nextPaymentSequence = max(state.nextPaymentSequence, maxPay + 1)
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.couponsFlow.collect { persistedCoupons ->
                    if (persistedCoupons.isNotEmpty()) {
                        _uiState.update { state ->
                            if (state.coupons == persistedCoupons) state
                            else recomputeBillOnly(state.copy(coupons = persistedCoupons))
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.kitchenOrdersFlow.collect { tickets ->
                    val maxKot = tickets.mapNotNull { it.kotId.removePrefix("KOT-").toIntOrNull() }.maxOrNull() ?: 100
                    _uiState.update { state ->
                        state.copy(
                            kitchenOrders = tickets,
                            nextKotSequence = max(state.nextKotSequence, maxKot + 1)
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.ingredientsFlow.collect { items ->
                    if (items.isNotEmpty()) {
                        _uiState.update { state -> state.copy(ingredients = items) }
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.stockHistoryFlow.collect { history ->
                    _uiState.update { state -> state.copy(stockHistory = history) }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.customersFlow.collect { list ->
                    _uiState.update { state ->
                        val matched = if (InputSanitizer.isValidMobile(state.customerMobile)) {
                            list.firstOrNull { it.mobile == state.customerMobile }
                        } else null
                        state.copy(customers = list, matchedCustomer = matched)
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.expensesFlow.collect { list ->
                    _uiState.update { state ->
                        val analytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                            bills = state.billHistory,
                            expenses = list,
                            period = state.selectedAnalyticsPeriod
                        )
                        state.copy(expenses = list, analyticsReport = analytics)
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                dbRepo.staffActivityFlow.collect { logs ->
                    _uiState.update { state -> state.copy(staffActivities = logs) }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Authentication & Role-Based Session Management
    // -------------------------------------------------------------------------

    fun onCompleteFirstRunSetup(
        adminUsernameRaw: String,
        adminPassword: String,
        staffUsernameRaw: String,
        staffPassword: String
    ) {
        val adminUser = InputSanitizer.sanitizeUsername(adminUsernameRaw).ifEmpty { "admin" }
        val adminPwdError = AuthLogic.validateNewPassword(adminPassword)
        if (adminPwdError != null) {
            _uiState.update { it.copy(auth = it.auth.copy(authError = "Admin: $adminPwdError")) }
            return
        }

        val staffUser = InputSanitizer.sanitizeUsername(staffUsernameRaw)
        val hasStaffInput = staffUser.isNotEmpty() || staffPassword.isNotEmpty()
        if (hasStaffInput) {
            if (staffUser.isEmpty()) {
                _uiState.update { it.copy(auth = it.auth.copy(authError = "Enter a Staff username or leave Staff fields blank.")) }
                return
            }
            if (staffUser.equals(adminUser, ignoreCase = true)) {
                _uiState.update { it.copy(auth = it.auth.copy(authError = "Staff username must differ from Admin username.")) }
                return
            }
            val staffPwdError = AuthLogic.validateNewPassword(staffPassword)
            if (staffPwdError != null) {
                _uiState.update { it.copy(auth = it.auth.copy(authError = "Staff: $staffPwdError")) }
                return
            }
        }

        if (asyncBackgroundMode) {
            if (_uiState.value.auth.isAuthenticating) return
            _uiState.update { it.copy(auth = it.auth.copy(isAuthenticating = true, authError = null)) }
            viewModelScope.launch {
                val (adminHash, staffHash) = withContext(computeDispatcher) {
                    val aHash = PasswordHasher.hashPassword(adminPassword)
                    val sHash = if (hasStaffInput) PasswordHasher.hashPassword(staffPassword) else ""
                    aHash to sHash
                }
                applyFirstRunAccountSetup(adminUser, adminHash, hasStaffInput, staffUser, staffHash)
            }
        } else {
            val adminHash = PasswordHasher.hashPassword(adminPassword)
            val staffHash = if (hasStaffInput) PasswordHasher.hashPassword(staffPassword) else ""
            applyFirstRunAccountSetup(adminUser, adminHash, hasStaffInput, staffUser, staffHash)
        }
    }

    private fun applyFirstRunAccountSetup(
        adminUser: String,
        adminHash: String,
        hasStaffInput: Boolean,
        staffUser: String,
        staffHash: String
    ) {
        val updatedCreds = StoredCredentials(
            adminUsername = adminUser,
            adminPasswordHash = adminHash,
            staffUsername = if (hasStaffInput) staffUser else "",
            staffPasswordHash = staffHash
        )
        val nowMillis = System.currentTimeMillis()
        val adminSession = ActiveSession(
            sessionToken = PasswordHasher.generateSessionToken(),
            username = adminUser,
            role = UserRole.ADMIN,
            loginTimestampMillis = nowMillis
        )

        _uiState.update { state ->
            val log = PosOperationsCoordinator.buildActivityLog(
                username = adminUser,
                role = UserRole.ADMIN,
                action = "SYSTEM_SETUP",
                details = "Admin account initialized" + if (hasStaffInput) " with staff '$staffUser'" else "",
                nowMillis = nowMillis,
                seq = activitySeq++
            )
            persistActivity(log)
            state.copy(
                auth = state.auth.copy(
                    isLoading = false,
                    isAuthenticating = false,
                    credentials = updatedCreds,
                    activeSession = adminSession,
                    failedAttempts = 0,
                    lockoutUntilMillis = 0L,
                    authError = null
                ),
                staffActivities = (listOf(log) + state.staffActivities).take(250),
                snackbarMessage = "Admin account secured. Welcome to ${state.settings.cafeName}!"
            )
        }

        authCredentialStore?.let { store ->
            viewModelScope.launch {
                runCatching {
                    store.saveAdminAccount(adminUser, adminHash)
                    if (hasStaffInput) store.saveStaffAccount(staffUser, staffHash)
                }
            }
        }
    }

    fun onLogin(role: UserRole, username: String, password: String) {
        val snapshot = _uiState.value.auth
        if (asyncBackgroundMode) {
            if (snapshot.isAuthenticating) return
            _uiState.update { it.copy(auth = it.auth.copy(isAuthenticating = true, authError = null)) }
            viewModelScope.launch {
                val outcome = withContext(computeDispatcher) {
                    AuthLogic.authenticate(
                        role = role,
                        rawUsername = username,
                        password = password,
                        credentials = snapshot.credentials,
                        currentFailedAttempts = snapshot.failedAttempts,
                        lockoutUntilMillis = snapshot.lockoutUntilMillis
                    )
                }
                applyLoginOutcome(outcome)
            }
        } else {
            val outcome = AuthLogic.authenticate(
                role = role,
                rawUsername = username,
                password = password,
                credentials = snapshot.credentials,
                currentFailedAttempts = snapshot.failedAttempts,
                lockoutUntilMillis = snapshot.lockoutUntilMillis
            )
            applyLoginOutcome(outcome)
        }
    }

    private fun applyLoginOutcome(outcome: AuthLogic.AuthOutcome) {
        _uiState.update { state ->
            when (outcome) {
                is AuthLogic.AuthOutcome.Success -> {
                    val log = PosOperationsCoordinator.buildActivityLog(
                        username = outcome.session.username,
                        role = outcome.session.role,
                        action = "LOGIN",
                        details = "Signed in as ${outcome.session.role.label}",
                        nowMillis = outcome.session.loginTimestampMillis,
                        seq = activitySeq++
                    )
                    persistActivity(log)
                    state.copy(
                        auth = state.auth.copy(
                            isAuthenticating = false,
                            activeSession = outcome.session,
                            failedAttempts = 0,
                            lockoutUntilMillis = 0L,
                            authError = null
                        ),
                        staffActivities = (listOf(log) + state.staffActivities).take(250),
                        snackbarMessage = "Signed in as ${outcome.session.role.label} (${outcome.session.username})"
                    )
                }
                is AuthLogic.AuthOutcome.Failure -> state.copy(
                    auth = state.auth.copy(
                        isAuthenticating = false,
                        failedAttempts = outcome.failedAttempts,
                        lockoutUntilMillis = outcome.lockoutUntilMillis,
                        authError = outcome.message
                    )
                )
            }
        }
    }

    fun onClearAuthError() {
        _uiState.update { it.copy(auth = it.auth.copy(authError = null)) }
    }

    fun onLogout() {
        _uiState.update { state ->
            val session = state.auth.activeSession
            val updatedLogs = if (session != null) {
                val log = PosOperationsCoordinator.buildActivityLog(
                    username = session.username,
                    role = session.role,
                    action = "LOGOUT",
                    details = "Signed out of POS session",
                    nowMillis = System.currentTimeMillis(),
                    seq = activitySeq++
                )
                persistActivity(log)
                (listOf(log) + state.staffActivities).take(250)
            } else {
                state.staffActivities
            }
            state.copy(
                auth = state.auth.copy(activeSession = null, authError = null),
                staffActivities = updatedLogs,
                activeReceipt = null,
                isMobileBillSheetOpen = false,
                snackbarMessage = "Signed out securely"
            )
        }
    }

    fun onSaveStaffAccount(staffUsernameRaw: String, staffPassword: String) {
        if (!requireAdmin("Only Admin can manage Staff accounts.")) return
        val staffUser = InputSanitizer.sanitizeUsername(staffUsernameRaw)
        if (staffUser.isEmpty()) {
            showSnackbar("Please enter a valid Staff username.")
            return
        }
        val currentAdmin = _uiState.value.auth.credentials.adminUsername
        if (staffUser.equals(currentAdmin, ignoreCase = true)) {
            showSnackbar("Staff username cannot match Admin username.")
            return
        }
        val pwdError = AuthLogic.validateNewPassword(staffPassword)
        if (pwdError != null) {
            showSnackbar(pwdError)
            return
        }

        val hashed = PasswordHasher.hashPassword(staffPassword)
        _uiState.update { state ->
            val updatedLogs = appendActivityInState(state, "STAFF_ACCOUNT", "Updated staff account '$staffUser'")
            state.copy(
                auth = state.auth.copy(
                    credentials = state.auth.credentials.copy(
                        staffUsername = staffUser,
                        staffPasswordHash = hashed
                    )
                ),
                staffActivities = updatedLogs,
                snackbarMessage = "Staff account \"$staffUser\" updated securely"
            )
        }
        authCredentialStore?.let { store ->
            viewModelScope.launch { store.saveStaffAccount(staffUser, hashed) }
        }
    }

    fun onChangeAdminPassword(currentPassword: String, newPassword: String): Boolean {
        if (!requireAdmin("Only Admin can change the Admin password.")) return false
        val creds = _uiState.value.auth.credentials
        if (!PasswordHasher.verifyPassword(currentPassword, creds.adminPasswordHash)) {
            showSnackbar("Current Admin password is incorrect.")
            return false
        }
        val pwdError = AuthLogic.validateNewPassword(newPassword)
        if (pwdError != null) {
            showSnackbar(pwdError)
            return false
        }

        val newHash = PasswordHasher.hashPassword(newPassword)
        _uiState.update { state ->
            val updatedLogs = appendActivityInState(state, "ADMIN_PASSWORD", "Changed Admin password")
            state.copy(
                auth = state.auth.copy(
                    credentials = state.auth.credentials.copy(adminPasswordHash = newHash)
                ),
                staffActivities = updatedLogs,
                snackbarMessage = "Admin password updated securely"
            )
        }
        authCredentialStore?.let { store ->
            viewModelScope.launch { store.saveAdminAccount(creds.adminUsername, newHash) }
        }
        return true
    }

    fun onUpdateStaffPermissions(permissions: StaffPermissions) {
        if (!requireAdmin("Only Admin can update Staff permissions.")) return
        val updatedSettings = _uiState.value.settings.copy(staffPermissions = permissions)
        _uiState.update { state ->
            val updatedLogs = appendActivityInState(state, "STAFF_PERMISSIONS", "Updated staff role permissions")
            state.copy(
                settings = updatedSettings,
                staffActivities = updatedLogs,
                snackbarMessage = "Staff permissions updated"
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveSettings(updatedSettings) }
        }
    }

    private fun requireAdmin(deniedMessage: String): Boolean {
        val role = _uiState.value.auth.activeSession?.role
        if (role != UserRole.ADMIN) {
            showSnackbar(deniedMessage)
            return false
        }
        return true
    }

    private fun requirePermission(permission: StaffPermission, deniedMessage: String): Boolean {
        val state = _uiState.value
        val role = state.auth.activeSession?.role
        if (!PermissionGuard.hasPermission(role, permission, state.settings.staffPermissions)) {
            showSnackbar(deniedMessage)
            return false
        }
        return true
    }

    private fun requireAuthenticated(): Boolean {
        if (_uiState.value.auth.activeSession == null) {
            showSnackbar("Please sign in to perform this action.")
            return false
        }
        return true
    }

    // -------------------------------------------------------------------------
    // Menu Filtering, Customization & Cart Controls
    // -------------------------------------------------------------------------

    fun onSearchQueryChange(query: String) {
        val sanitized = InputSanitizer.sanitizeSingleLine(query, 60)
        if (!asyncBackgroundMode || sanitized.isEmpty()) {
            searchFilterJob?.cancel()
            _uiState.update { state -> recomputeMenuOnly(state.copy(searchQuery = sanitized)) }
            return
        }
        _uiState.update { state -> state.copy(searchQuery = sanitized) }
        searchFilterJob?.cancel()
        searchFilterJob = viewModelScope.launch {
            delay(100L)
            _uiState.update { state -> recomputeMenuOnly(state) }
        }
    }

    fun onCategorySelect(categoryId: String?) {
        _uiState.update { state ->
            if (state.selectedCategoryId == categoryId) state
            else recomputeMenuOnly(state.copy(selectedCategoryId = categoryId))
        }
    }

    fun onFoodTypeFilterSelect(filter: FoodTypeFilter) {
        _uiState.update { state ->
            if (state.selectedFoodTypeFilter == filter) state
            else recomputeMenuOnly(state.copy(selectedFoodTypeFilter = filter))
        }
    }

    fun onResetFilters() {
        searchFilterJob?.cancel()
        _uiState.update { state ->
            recomputeMenuOnly(
                state.copy(
                    selectedCategoryId = null,
                    selectedFoodTypeFilter = FoodTypeFilter.ALL,
                    searchQuery = ""
                )
            )
        }
    }

    fun onIncrementItem(itemId: String) {
        onAddCustomizedItem(itemId = itemId, portion = PortionSize.REGULAR, addOnIds = emptyList(), quantityToAdd = 1)
    }

    fun onAddCustomizedItem(
        itemId: String,
        portion: PortionSize,
        addOnIds: List<String>,
        quantityToAdd: Int = 1
    ) {
        if (!requireAuthenticated()) return
        val safeQty = quantityToAdd.coerceIn(1, 20)
        _uiState.update { state ->
            val menuItem = state.menuById[itemId] ?: return@update state
            if (!menuItem.isAvailable) {
                return@update state.copy(snackbarMessage = "\"${menuItem.name}\" is currently sold out.")
            }
            val cleanAddOns = addOnIds.distinct().sorted()
            val lineKey = FoodCustomizationCatalog.buildCartLineKey(itemId, portion, cleanAddOns)
            val updatedEntries = LinkedHashMap(state.cartEntries)
            val existing = updatedEntries[lineKey]
            val nextQty = ((existing?.quantity ?: 0) + safeQty).coerceAtMost(99)
            updatedEntries[lineKey] = CartEntry(
                lineKey = lineKey,
                itemId = itemId,
                portion = portion,
                addOnIds = cleanAddOns,
                quantity = nextQty
            )
            recomputeBillOnly(
                state.copy(
                    cartEntries = updatedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(updatedEntries)
                )
            )
        }
    }

    fun onIncrementCartLine(lineKey: String) {
        if (!requireAuthenticated()) return
        _uiState.update { state ->
            val existing = state.cartEntries[lineKey] ?: return@update state
            if (existing.quantity >= 99) return@update state
            val updatedEntries = LinkedHashMap(state.cartEntries)
            updatedEntries[lineKey] = existing.copy(quantity = existing.quantity + 1)
            recomputeBillOnly(
                state.copy(
                    cartEntries = updatedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(updatedEntries)
                )
            )
        }
    }

    fun onDecrementCartLine(lineKey: String) {
        if (!requireAuthenticated()) return
        _uiState.update { state ->
            val existing = state.cartEntries[lineKey] ?: return@update state
            val updatedEntries = LinkedHashMap(state.cartEntries)
            if (existing.quantity <= 1) {
                updatedEntries.remove(lineKey)
            } else {
                updatedEntries[lineKey] = existing.copy(quantity = existing.quantity - 1)
            }
            recomputeBillOnly(
                state.copy(
                    cartEntries = updatedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(updatedEntries)
                )
            )
        }
    }

    fun onRemoveCartLine(lineKey: String) {
        if (!requireAuthenticated()) return
        _uiState.update { state ->
            if (!state.cartEntries.containsKey(lineKey)) return@update state
            val updatedEntries = LinkedHashMap(state.cartEntries)
            updatedEntries.remove(lineKey)
            recomputeBillOnly(
                state.copy(
                    cartEntries = updatedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(updatedEntries)
                )
            )
        }
    }

    fun onDecrementItem(itemId: String) {
        if (!requireAuthenticated()) return
        _uiState.update { state ->
            // Prefer decrementing standard regular line first; otherwise last customized line for itemId
            val targetKey = if (state.cartEntries.containsKey(itemId)) {
                itemId
            } else {
                state.cartEntries.values.lastOrNull { it.itemId == itemId }?.lineKey ?: return@update state
            }
            val existing = state.cartEntries[targetKey] ?: return@update state
            val updatedEntries = LinkedHashMap(state.cartEntries)
            if (existing.quantity <= 1) {
                updatedEntries.remove(targetKey)
            } else {
                updatedEntries[targetKey] = existing.copy(quantity = existing.quantity - 1)
            }
            recomputeBillOnly(
                state.copy(
                    cartEntries = updatedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(updatedEntries)
                )
            )
        }
    }

    fun onClearCart() {
        _uiState.update { state ->
            recomputeBillOnly(
                state.copy(
                    cartEntries = emptyMap(),
                    cartQuantities = emptyMap(),
                    promoInput = "",
                    appliedPromoCode = "",
                    customerName = "",
                    customerMobile = "",
                    matchedCustomer = null,
                    loyaltyPointsToRedeem = 0,
                    paymentReferenceInput = "",
                    isMobileBillSheetOpen = false,
                    snackbarMessage = "Order cleared"
                )
            )
        }
    }

    fun onOrderTypeChange(orderType: OrderType) {
        _uiState.update { state ->
            if (state.orderType == orderType) state
            else recomputeBillOnly(state.copy(orderType = orderType))
        }
    }

    fun onTableSelect(tableLabel: String) {
        if (tableLabel !in BillingEngine.availableTables) return
        _uiState.update { it.copy(selectedTable = tableLabel) }
    }

    fun onStartOrderForTable(tableLabel: String, guestNameHint: String = "") {
        if (!requireAuthenticated()) return
        if (tableLabel !in BillingEngine.availableTables) return
        val cleanHint = InputSanitizer.sanitizeSingleLine(guestNameHint, 40)
        _uiState.update { state ->
            val nextCustomer = if (state.customerName.isBlank() && cleanHint.isNotBlank() && !cleanHint.equals("Reserved", ignoreCase = true)) {
                cleanHint
            } else {
                state.customerName
            }
            recomputeBillOnly(
                state.copy(
                    orderType = OrderType.DINE_IN,
                    selectedTable = tableLabel,
                    customerName = nextCustomer
                )
            )
        }
    }

    fun onReserveTable(tableLabel: String, guestNoteRaw: String) {
        if (!requireAuthenticated()) return
        if (tableLabel !in BillingEngine.availableTables) return
        val cleanNote = InputSanitizer.sanitizeSingleLine(guestNoteRaw, 50).ifBlank { "Reserved" }
        var updatedReserved: Map<String, String> = emptyMap()
        _uiState.update { state ->
            val currentStatus = state.computeTableStates().firstOrNull { it.code == tableLabel }?.status
            if (currentStatus == TableStatus.OCCUPIED) {
                return@update state.copy(snackbarMessage = "$tableLabel is currently occupied by an active order.")
            }
            updatedReserved = state.reservedTables + (tableLabel to cleanNote)
            val logs = appendActivityInState(
                state = state,
                action = "TABLE_RESERVED",
                details = "$tableLabel reserved ($cleanNote)"
            )
            state.copy(
                reservedTables = updatedReserved,
                staffActivities = logs,
                snackbarMessage = "$tableLabel marked Reserved"
            )
        }
        if (updatedReserved.isNotEmpty()) {
            preferencesRepository?.let { repo ->
                viewModelScope.launch { runCatching { repo.saveReservedTables(updatedReserved) } }
            }
        }
    }

    fun onReleaseReservedTable(tableLabel: String) {
        if (!requireAuthenticated()) return
        if (tableLabel !in BillingEngine.availableTables) return
        var updatedReserved: Map<String, String>? = null
        _uiState.update { state ->
            if (!state.reservedTables.containsKey(tableLabel)) return@update state
            val nextMap = state.reservedTables - tableLabel
            updatedReserved = nextMap
            val logs = appendActivityInState(
                state = state,
                action = "TABLE_RELEASED",
                details = "$tableLabel reservation released"
            )
            state.copy(
                reservedTables = nextMap,
                staffActivities = logs,
                snackbarMessage = "$tableLabel is now Available"
            )
        }
        updatedReserved?.let { nextMap ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { runCatching { repo.saveReservedTables(nextMap) } }
            }
        }
    }

    fun onCustomerNameChange(name: String) {
        _uiState.update { it.copy(customerName = InputSanitizer.sanitizeSingleLine(name, 40)) }
    }

    fun onCustomerMobileChange(rawMobile: String) {
        val clean = InputSanitizer.sanitizeMobile(rawMobile)
        _uiState.update { state ->
            val matched = if (InputSanitizer.isValidMobile(clean)) {
                state.customers.firstOrNull { it.mobile == clean }
            } else {
                null
            }
            val nextName = if (state.customerName.isBlank() && matched != null) matched.name else state.customerName
            val clampedPoints = state.loyaltyPointsToRedeem.coerceIn(0, matched?.loyaltyPoints ?: 0)
            recomputeBillOnly(
                state.copy(
                    customerMobile = clean,
                    customerName = nextName,
                    matchedCustomer = matched,
                    loyaltyPointsToRedeem = clampedPoints
                )
            )
        }
    }

    fun onLoyaltyPointsToRedeemChange(points: Int) {
        if (points > 0 && !requirePermission(StaffPermission.APPLY_DISCOUNTS, "You do not have permission to redeem loyalty discounts.")) {
            return
        }
        _uiState.update { state ->
            val maxAvailable = state.matchedCustomer?.loyaltyPoints ?: 0
            val clamped = points.coerceIn(0, maxAvailable)
            recomputeBillOnly(state.copy(loyaltyPointsToRedeem = clamped))
        }
    }

    fun onPromoInputChange(code: String) {
        _uiState.update { it.copy(promoInput = InputSanitizer.sanitizePromoCode(code)) }
    }

    fun onApplyPromo(codeOverride: String? = null) {
        val candidate = InputSanitizer.sanitizePromoCode(codeOverride ?: _uiState.value.promoInput)
        if (candidate.isNotEmpty() &&
            !requirePermission(StaffPermission.APPLY_DISCOUNTS, "Staff discount permission is disabled by Admin.")
        ) {
            return
        }
        _uiState.update { state ->
            recomputeBillOnly(
                state.copy(
                    promoInput = candidate,
                    appliedPromoCode = candidate
                )
            )
        }
    }

    fun onClearPromo() {
        _uiState.update { state ->
            recomputeBillOnly(state.copy(promoInput = "", appliedPromoCode = ""))
        }
    }

    fun onPaymentMethodChange(method: PaymentMethod) {
        _uiState.update { it.copy(selectedPaymentMethod = method) }
    }

    fun onCollectPaymentNowChange(payNow: Boolean) {
        _uiState.update { it.copy(collectPaymentNow = payNow) }
    }

    fun onPaymentReferenceChange(reference: String) {
        _uiState.update { it.copy(paymentReferenceInput = InputSanitizer.sanitizePaymentReference(reference)) }
    }

    fun onOpenMobileBillSheet() {
        _uiState.update { it.copy(isMobileBillSheetOpen = true) }
    }

    fun onCloseMobileBillSheet() {
        _uiState.update { it.copy(isMobileBillSheetOpen = false) }
    }

    // -------------------------------------------------------------------------
    // Bill Generation (with KDS Dispatch, Inventory Deduction, Customer CRM)
    // -------------------------------------------------------------------------

    fun onGenerateBill(nowMillis: Long = System.currentTimeMillis()) {
        if (!requireAuthenticated()) return
        val session = _uiState.value.auth.activeSession ?: return
        if (nowMillis - lastBillGeneratedAtMillis in 0..599) return

        _uiState.update { state ->
            if (state.billSummary.totalItemCount == 0 || state.cartEntries.isEmpty()) {
                return@update state.copy(snackbarMessage = "Add at least one item to generate a bill")
            }

            val billNumber = "JC-${state.nextInvoiceSequence}"
            if (state.billHistory.any { it.billNumber == billNumber }) {
                return@update state.copy(snackbarMessage = "Duplicate bill prevented.")
            }

            val dateKey = PosOperationsCoordinator.formatDateKey(nowMillis)
            val displayDate = PosOperationsCoordinator.formatDisplayDate(nowMillis)
            val timestamp = PosOperationsCoordinator.formatTimestamp(nowMillis)
            val guestName = InputSanitizer.sanitizeSingleLine(state.customerName, 40).ifBlank { "Walk-in Guest" }
            val mobile = InputSanitizer.sanitizeMobile(state.customerMobile)

            val paymentStatus: PaymentStatus
            val paymentRecord: PaymentRecord?
            val nextPaySeq: Int

            if (state.collectPaymentNow) {
                paymentStatus = PaymentStatus.PAID
                paymentRecord = PaymentRecord(
                    paymentId = "PAY-${state.nextPaymentSequence}",
                    billNumber = billNumber,
                    method = state.selectedPaymentMethod,
                    amount = state.billSummary.grandTotal,
                    reference = InputSanitizer.sanitizePaymentReference(state.paymentReferenceInput),
                    paidAtFormatted = timestamp
                )
                nextPaySeq = state.nextPaymentSequence + 1
            } else {
                paymentStatus = PaymentStatus.UNPAID
                paymentRecord = null
                nextPaySeq = state.nextPaymentSequence
            }

            val earnedPoints = if (paymentStatus == PaymentStatus.PAID && InputSanitizer.isValidMobile(mobile)) {
                AnalyticsAndThermalEngine.calculateLoyaltyPointsEarned(state.billSummary.grandTotal)
            } else {
                0
            }

            val draftBill = CompletedBill(
                billNumber = billNumber,
                dateKey = dateKey,
                displayDate = displayDate,
                timestampFormatted = timestamp,
                cafeName = state.settings.cafeName,
                customerName = guestName,
                orderType = state.orderType,
                tableLabel = state.selectedTable,
                summary = state.billSummary,
                paymentStatus = paymentStatus,
                paymentRecord = paymentRecord,
                createdByRole = session.role,
                createdByUser = session.username,
                formattedReceiptText = "",
                createdAtMillis = nowMillis,
                billStatus = BillLifecycleStatus.ACTIVE,
                customerMobile = mobile,
                loyaltyPointsEarned = earnedPoints
            )
            val receiptText = AnalyticsAndThermalEngine.formatThermalReceipt(
                bill = draftBill,
                width = state.settings.defaultThermalWidth
            )
            val completedBill = draftBill.copy(formattedReceiptText = receiptText)

            // 1. Auto-dispatch to Kitchen Display System (KDS)
            val kotTicket = PosOperationsCoordinator.buildKitchenTicket(
                bill = completedBill,
                nowMillis = nowMillis,
                kotSequence = state.nextKotSequence
            )

            // 2. Auto-deduct ingredients from Inventory
            val invResult = PosOperationsCoordinator.applyRecipeStockDelta(
                ingredients = state.ingredients,
                lineItems = completedBill.summary.lineItems,
                isReturn = false,
                billNumber = billNumber,
                performedBy = session.username,
                nowMillis = nowMillis
            )

            // 3. Upsert Customer Profile & Loyalty Points
            val pointsDelta = earnedPoints - completedBill.summary.loyaltyPointsRedeemed
            val paidDelta = if (paymentStatus == PaymentStatus.PAID) completedBill.summary.grandTotal else 0.0
            val (updatedCustomers, persistedCustomer) = PosOperationsCoordinator.upsertCustomerForBill(
                existingCustomers = state.customers,
                mobile = mobile,
                customerName = guestName,
                paidAmountDelta = paidDelta,
                orderCountDelta = 1,
                pointsDelta = pointsDelta,
                timestampFormatted = timestamp
            )

            // 4. Activity audit log
            val updatedLogs = appendActivityInState(
                state = state,
                action = "BILL_CREATED",
                details = "$billNumber • ${BillingEngine.formatRupees(completedBill.summary.grandTotal)} (${paymentStatus.label}) -> Kitchen ${kotTicket.kotId}",
                nowMillis = nowMillis
            )

            lastBillGeneratedAtMillis = nowMillis
            val updatedHistory = listOf(completedBill) + state.billHistory
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedStockHistory = (invResult.historyEntries + state.stockHistory).take(200)
            val updatedKitchen = listOf(kotTicket) + state.kitchenOrders

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.saveBillAtomically(completedBill, nowMillis)
                    repo.insertKitchenOrder(kotTicket)
                    for (ing in invResult.changedIngredients) {
                        repo.updateIngredientStock(ing.id, ing.currentStock)
                    }
                    for (entry in invResult.historyEntries) {
                        repo.addStockHistory(entry)
                    }
                    if (persistedCustomer != null) {
                        repo.upsertCustomer(persistedCustomer)
                    }
                }
            }

            recomputeState(
                state.copy(
                    cartEntries = emptyMap(),
                    cartQuantities = emptyMap(),
                    customerName = "",
                    customerMobile = "",
                    matchedCustomer = null,
                    loyaltyPointsToRedeem = 0,
                    promoInput = "",
                    appliedPromoCode = "",
                    paymentReferenceInput = "",
                    billHistory = updatedHistory,
                    shiftStats = updatedStats,
                    analyticsReport = updatedAnalytics,
                    kitchenOrders = updatedKitchen,
                    ingredients = invResult.updatedIngredients,
                    stockHistory = updatedStockHistory,
                    customers = updatedCustomers,
                    staffActivities = updatedLogs,
                    activeReceipt = completedBill,
                    nextInvoiceSequence = state.nextInvoiceSequence + 1,
                    nextPaymentSequence = nextPaySeq,
                    nextKotSequence = state.nextKotSequence + 1,
                    isMobileBillSheetOpen = false,
                    snackbarMessage = if (paymentStatus == PaymentStatus.PAID) {
                        "Bill $billNumber paid via ${state.selectedPaymentMethod.label} & sent to Kitchen"
                    } else {
                        "Bill $billNumber created (Unpaid) & sent to Kitchen"
                    }
                )
            )
        }
    }

    /**
     * Splits the active cart equally into 2..4 linked bills (e.g. JC-1005-A, JC-1005-B),
     * dispatches a single consolidated KOT to the kitchen, and deducts inventory once.
     */
    fun onSplitActiveCartEqually(parts: Int, nowMillis: Long = System.currentTimeMillis()) {
        if (!requireAuthenticated()) return
        val session = _uiState.value.auth.activeSession ?: return
        val safeParts = parts.coerceIn(2, 4)

        _uiState.update { state ->
            if (state.billSummary.totalItemCount == 0 || state.cartEntries.isEmpty()) {
                return@update state.copy(snackbarMessage = "Add items before splitting the bill.")
            }
            val baseBillNo = "JC-${state.nextInvoiceSequence}"
            val mobile = InputSanitizer.sanitizeMobile(state.customerMobile)
            val payStatus = if (state.collectPaymentNow) PaymentStatus.PAID else PaymentStatus.UNPAID

            val (splitBills, nextPaySeq) = PosOperationsCoordinator.buildEqualSplitBills(
                baseBillNumber = baseBillNo,
                parts = safeParts,
                summary = state.billSummary,
                settings = state.settings,
                customerName = state.customerName,
                customerMobile = mobile,
                orderType = state.orderType,
                tableLabel = state.selectedTable,
                paymentStatus = payStatus,
                paymentMethod = state.selectedPaymentMethod,
                paymentRef = state.paymentReferenceInput,
                nextPaymentSeqStart = state.nextPaymentSequence,
                role = session.role,
                username = session.username,
                nowMillis = nowMillis
            )

            // Consolidated KDS ticket for the whole kitchen order
            val kot = KitchenOrderTicket(
                kotId = "KOT-${state.nextKotSequence}",
                billNumber = baseBillNo,
                orderType = state.orderType,
                tableLabel = state.selectedTable,
                customerName = state.customerName.ifBlank { "Split Order ($safeParts-way)" },
                status = KitchenOrderStatus.PREPARING,
                items = state.billSummary.lineItems.map {
                    KitchenOrderItem(it.itemName, it.quantity, it.portionLabel, it.addOnsSummary, it.foodType)
                },
                createdAtMillis = nowMillis,
                createdAtFormatted = PosOperationsCoordinator.formatTimestamp(nowMillis),
                updatedAtFormatted = PosOperationsCoordinator.formatTimestamp(nowMillis)
            )

            val invResult = PosOperationsCoordinator.applyRecipeStockDelta(
                ingredients = state.ingredients,
                lineItems = state.billSummary.lineItems,
                isReturn = false,
                billNumber = baseBillNo,
                performedBy = session.username,
                nowMillis = nowMillis
            )

            val totalPaid = if (payStatus == PaymentStatus.PAID) state.billSummary.grandTotal else 0.0
            val totalEarned = if (payStatus == PaymentStatus.PAID && InputSanitizer.isValidMobile(mobile)) {
                splitBills.sumOf { it.loyaltyPointsEarned }
            } else 0
            val (updatedCustomers, persistedCustomer) = PosOperationsCoordinator.upsertCustomerForBill(
                existingCustomers = state.customers,
                mobile = mobile,
                customerName = state.customerName,
                paidAmountDelta = totalPaid,
                orderCountDelta = 1,
                pointsDelta = totalEarned - state.billSummary.loyaltyPointsRedeemed,
                timestampFormatted = PosOperationsCoordinator.formatTimestamp(nowMillis)
            )

            val updatedLogs = appendActivityInState(
                state = state,
                action = "BILL_SPLIT",
                details = "Split $baseBillNo equally into $safeParts bills (${BillingEngine.formatRupees(state.billSummary.grandTotal)})",
                nowMillis = nowMillis
            )

            val updatedHistory = splitBills + state.billHistory
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    splitBills.forEach { b -> repo.saveBillAtomically(b, b.createdAtMillis) }
                    repo.insertKitchenOrder(kot)
                    invResult.changedIngredients.forEach { repo.updateIngredientStock(it.id, it.currentStock) }
                    invResult.historyEntries.forEach { repo.addStockHistory(it) }
                    persistedCustomer?.let { repo.upsertCustomer(it) }
                }
            }

            recomputeState(
                state.copy(
                    cartEntries = emptyMap(),
                    cartQuantities = emptyMap(),
                    customerName = "",
                    customerMobile = "",
                    matchedCustomer = null,
                    loyaltyPointsToRedeem = 0,
                    promoInput = "",
                    appliedPromoCode = "",
                    paymentReferenceInput = "",
                    billHistory = updatedHistory,
                    shiftStats = updatedStats,
                    analyticsReport = updatedAnalytics,
                    kitchenOrders = listOf(kot) + state.kitchenOrders,
                    ingredients = invResult.updatedIngredients,
                    stockHistory = (invResult.historyEntries + state.stockHistory).take(200),
                    customers = updatedCustomers,
                    staffActivities = updatedLogs,
                    activeReceipt = splitBills.first(),
                    nextInvoiceSequence = state.nextInvoiceSequence + 1,
                    nextPaymentSequence = nextPaySeq,
                    nextKotSequence = state.nextKotSequence + 1,
                    isMobileBillSheetOpen = false,
                    snackbarMessage = "Bill split into $safeParts invoices ($baseBillNo-A..${('A' + safeParts - 1)})"
                )
            )
        }
    }

    /**
     * Splits an existing ACTIVE UNPAID bill by selected line items into -A and -B.
     */
    fun onSplitUnpaidBillByItems(
        billNumber: String,
        selectedLineIndices: Set<Int>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!requireAuthenticated()) return
        val session = _uiState.value.auth.activeSession ?: return

        _uiState.update { state ->
            val target = state.billHistory.firstOrNull { it.billNumber == billNumber }
                ?: return@update state.copy(snackbarMessage = "Bill $billNumber not found.")
            if (target.billStatus != BillLifecycleStatus.ACTIVE || target.paymentStatus != PaymentStatus.UNPAID) {
                return@update state.copy(snackbarMessage = "Only active unpaid bills can be split by items.")
            }
            val lines = target.summary.lineItems
            if (selectedLineIndices.isEmpty() || selectedLineIndices.size >= lines.size) {
                return@update state.copy(snackbarMessage = "Select at least one item and leave at least one for the second bill.")
            }

            val groupA = lines.filterIndexed { idx, _ -> idx in selectedLineIndices }
            val groupB = lines.filterIndexed { idx, _ -> idx !in selectedLineIndices }

            val summaryA = BillingEngine.calculateSummaryFromLines(groupA, target.orderType, "", state.settings, state.coupons)
            val summaryB = BillingEngine.calculateSummaryFromLines(groupB, target.orderType, "", state.settings, state.coupons)

            val dateKey = PosOperationsCoordinator.formatDateKey(nowMillis)
            val displayDate = PosOperationsCoordinator.formatDisplayDate(nowMillis)
            val ts = PosOperationsCoordinator.formatTimestamp(nowMillis)

            val billA = target.copy(
                billNumber = "$billNumber-A",
                dateKey = dateKey,
                displayDate = displayDate,
                timestampFormatted = ts,
                customerName = "${target.customerName} (Part A)",
                summary = summaryA,
                createdByRole = session.role,
                createdByUser = session.username,
                createdAtMillis = nowMillis,
                billStatus = BillLifecycleStatus.ACTIVE,
                statusReason = "",
                parentBillNumber = billNumber
            ).let { it.copy(formattedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(it, state.settings.defaultThermalWidth)) }

            val billB = target.copy(
                billNumber = "$billNumber-B",
                dateKey = dateKey,
                displayDate = displayDate,
                timestampFormatted = ts,
                customerName = "${target.customerName} (Part B)",
                summary = summaryB,
                createdByRole = session.role,
                createdByUser = session.username,
                createdAtMillis = nowMillis + 1,
                billStatus = BillLifecycleStatus.ACTIVE,
                statusReason = "",
                parentBillNumber = billNumber
            ).let { it.copy(formattedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(it, state.settings.defaultThermalWidth)) }

            val reason = "Split into ${billA.billNumber} & ${billB.billNumber}"
            val retiredOriginal = target.copy(
                billStatus = BillLifecycleStatus.MERGED,
                statusReason = reason
            ).let { it.copy(formattedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(it, state.settings.defaultThermalWidth)) }

            val updatedHistory = listOf(billA, billB) + state.billHistory.map {
                if (it.billNumber == billNumber) retiredOriginal else it
            }
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(state, "BILL_SPLIT_ITEMS", "$billNumber -> ${billA.billNumber}, ${billB.billNumber}", nowMillis)

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.updateBillLifecycleStatus(billNumber, BillLifecycleStatus.MERGED, reason, retiredOriginal.formattedReceiptText)
                    repo.saveBillAtomically(billA, billA.createdAtMillis)
                    repo.saveBillAtomically(billB, billB.createdAtMillis)
                }
            }

            state.copy(
                billHistory = updatedHistory,
                shiftStats = updatedStats,
                analyticsReport = updatedAnalytics,
                staffActivities = updatedLogs,
                activeReceipt = billA,
                snackbarMessage = "Split $billNumber into ${billA.billNumber} & ${billB.billNumber}"
            )
        }
    }

    /**
     * Merges 2+ ACTIVE UNPAID Dine-In bills into a single consolidated bill.
     */
    fun onMergeUnpaidBills(
        billNumbers: List<String>,
        targetTable: String = "T1",
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!requireAuthenticated()) return
        val session = _uiState.value.auth.activeSession ?: return

        _uiState.update { state ->
            val distinctIds = billNumbers.distinct()
            val candidates = distinctIds.mapNotNull { id ->
                state.billHistory.firstOrNull {
                    it.billNumber == id &&
                        it.billStatus == BillLifecycleStatus.ACTIVE &&
                        it.paymentStatus == PaymentStatus.UNPAID &&
                        it.orderType == OrderType.DINE_IN
                }
            }
            if (candidates.size < 2) {
                return@update state.copy(snackbarMessage = "Select at least 2 active unpaid Dine-In bills to merge.")
            }

            val mergedLines = candidates.flatMap { it.summary.lineItems }
            val mergedSummary = BillingEngine.calculateSummaryFromLines(
                lineItems = mergedLines,
                orderType = OrderType.DINE_IN,
                promoCode = "",
                settings = state.settings,
                coupons = state.coupons
            )
            val mergedBillNumber = "JC-${state.nextInvoiceSequence}"
            val ts = PosOperationsCoordinator.formatTimestamp(nowMillis)
            val tableSafe = if (targetTable in BillingEngine.availableTables) targetTable else candidates.first().tableLabel
            val mergedGuest = candidates.map { it.customerName }.distinct().joinToString(" + ").take(40)
            val mobile = candidates.firstOrNull { it.customerMobile.isNotBlank() }?.customerMobile.orEmpty()

            val mergedBill = CompletedBill(
                billNumber = mergedBillNumber,
                dateKey = PosOperationsCoordinator.formatDateKey(nowMillis),
                displayDate = PosOperationsCoordinator.formatDisplayDate(nowMillis),
                timestampFormatted = ts,
                cafeName = state.settings.cafeName,
                customerName = mergedGuest.ifBlank { "Merged Table Guest" },
                orderType = OrderType.DINE_IN,
                tableLabel = tableSafe,
                summary = mergedSummary,
                paymentStatus = PaymentStatus.UNPAID,
                paymentRecord = null,
                createdByRole = session.role,
                createdByUser = session.username,
                formattedReceiptText = "",
                createdAtMillis = nowMillis,
                billStatus = BillLifecycleStatus.ACTIVE,
                customerMobile = mobile,
                parentBillNumber = candidates.joinToString(",") { it.billNumber }
            ).let { it.copy(formattedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(it, state.settings.defaultThermalWidth)) }

            val candidateSet = candidates.map { it.billNumber }.toSet()
            val mergeReason = "Merged into $mergedBillNumber"
            val updatedExisting = state.billHistory.map { existing ->
                if (existing.billNumber in candidateSet) {
                    existing.copy(
                        billStatus = BillLifecycleStatus.MERGED,
                        statusReason = mergeReason
                    ).let {
                        it.copy(formattedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(it, state.settings.defaultThermalWidth))
                    }
                } else {
                    existing
                }
            }

            val updatedHistory = listOf(mergedBill) + updatedExisting
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                "BILLS_MERGED",
                "Merged ${candidates.joinToString(", ") { it.billNumber }} -> $mergedBillNumber ($tableSafe)",
                nowMillis
            )

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    updatedExisting.filter { it.billNumber in candidateSet }.forEach { src ->
                        repo.updateBillLifecycleStatus(src.billNumber, BillLifecycleStatus.MERGED, mergeReason, src.formattedReceiptText)
                    }
                    repo.saveBillAtomically(mergedBill, nowMillis)
                }
            }

            state.copy(
                billHistory = updatedHistory,
                shiftStats = updatedStats,
                analyticsReport = updatedAnalytics,
                staffActivities = updatedLogs,
                activeReceipt = mergedBill,
                nextInvoiceSequence = state.nextInvoiceSequence + 1,
                snackbarMessage = "Merged ${candidates.size} bills into $mergedBillNumber ($tableSafe)"
            )
        }
    }

    /**
     * Records payment for an UNPAID ACTIVE bill, awards loyalty points, and updates customer spend.
     */
    fun onRecordPayment(
        billNumber: String,
        method: PaymentMethod,
        rawReference: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!requireAuthenticated()) return

        _uiState.update { state ->
            val targetIndex = state.billHistory.indexOfFirst { it.billNumber == billNumber }
            if (targetIndex == -1) {
                return@update state.copy(snackbarMessage = "Bill $billNumber not found.")
            }

            val existing = state.billHistory[targetIndex]
            if (existing.billStatus != BillLifecycleStatus.ACTIVE) {
                return@update state.copy(snackbarMessage = "Cannot pay a ${existing.billStatus.label.lowercase()} bill.")
            }
            if (existing.paymentStatus == PaymentStatus.PAID || existing.paymentRecord != null) {
                return@update state.copy(snackbarMessage = "Bill $billNumber is already paid.")
            }

            val timestamp = PosOperationsCoordinator.formatTimestamp(nowMillis)
            val record = PaymentRecord(
                paymentId = "PAY-${state.nextPaymentSequence}",
                billNumber = existing.billNumber,
                method = method,
                amount = existing.summary.grandTotal,
                reference = InputSanitizer.sanitizePaymentReference(rawReference),
                paidAtFormatted = timestamp
            )

            val earnedPoints = if (InputSanitizer.isValidMobile(existing.customerMobile)) {
                AnalyticsAndThermalEngine.calculateLoyaltyPointsEarned(existing.summary.grandTotal)
            } else 0

            val paidDraft = existing.copy(
                paymentStatus = PaymentStatus.PAID,
                paymentRecord = record,
                loyaltyPointsEarned = earnedPoints
            )
            val updatedReceiptText = AnalyticsAndThermalEngine.formatThermalReceipt(
                bill = paidDraft,
                width = state.settings.defaultThermalWidth
            )
            val paidBill = paidDraft.copy(formattedReceiptText = updatedReceiptText)

            val (updatedCustomers, persistedCustomer) = PosOperationsCoordinator.upsertCustomerForBill(
                existingCustomers = state.customers,
                mobile = existing.customerMobile,
                customerName = existing.customerName,
                paidAmountDelta = existing.summary.grandTotal,
                orderCountDelta = 0,
                pointsDelta = earnedPoints,
                timestampFormatted = timestamp
            )

            val updatedHistory = state.billHistory.toMutableList().apply { this[targetIndex] = paidBill }
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                "PAYMENT_RECORDED",
                "$billNumber settled via ${method.label} (${BillingEngine.formatRupees(record.amount)})",
                nowMillis
            )

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.recordPaymentAtomically(existing.billNumber, record, earnedPoints, updatedReceiptText)
                    persistedCustomer?.let { repo.upsertCustomer(it) }
                }
            }

            val updatedActive = if (state.activeReceipt?.billNumber == billNumber) paidBill else state.activeReceipt
            state.copy(
                billHistory = updatedHistory,
                shiftStats = updatedStats,
                analyticsReport = updatedAnalytics,
                customers = updatedCustomers,
                staffActivities = updatedLogs,
                activeReceipt = updatedActive,
                nextPaymentSequence = state.nextPaymentSequence + 1,
                snackbarMessage = "Payment recorded for $billNumber via ${method.label}"
            )
        }
    }

    /**
     * Cancels an UNPAID bill or refunds a PAID bill with permission check & mandatory reason.
     */
    fun onCancelOrRefundBill(
        billNumber: String,
        rawReason: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!requirePermission(StaffPermission.REFUND_OR_CANCEL, "You do not have permission to cancel or refund bills.")) {
            return false
        }
        val session = _uiState.value.auth.activeSession ?: return false
        val cleanReason = InputSanitizer.sanitizeSingleLine(rawReason, 100)
        if (cleanReason.length < 3) {
            showSnackbar("Enter a cancellation or refund reason (at least 3 characters).")
            return false
        }

        var succeeded = false
        _uiState.update { state ->
            val idx = state.billHistory.indexOfFirst { it.billNumber == billNumber }
            if (idx == -1) return@update state.copy(snackbarMessage = "Bill $billNumber not found.")
            val target = state.billHistory[idx]
            if (target.billStatus != BillLifecycleStatus.ACTIVE) {
                return@update state.copy(snackbarMessage = "Bill $billNumber is already ${target.billStatus.label}.")
            }

            val newStatus = if (target.paymentStatus == PaymentStatus.PAID) {
                BillLifecycleStatus.REFUNDED
            } else {
                BillLifecycleStatus.CANCELLED
            }
            val updatedDraft = target.copy(billStatus = newStatus, statusReason = cleanReason)
            val updatedReceipt = AnalyticsAndThermalEngine.formatThermalReceipt(updatedDraft, state.settings.defaultThermalWidth)
            val updatedBill = updatedDraft.copy(formattedReceiptText = updatedReceipt)

            // Return inventory if KDS order was still PREPARING
            val relatedKot = state.kitchenOrders.firstOrNull { it.billNumber == billNumber }
            val shouldReturnStock = relatedKot == null || relatedKot.status == KitchenOrderStatus.PREPARING
            val invResult = if (shouldReturnStock) {
                PosOperationsCoordinator.applyRecipeStockDelta(
                    ingredients = state.ingredients,
                    lineItems = target.summary.lineItems,
                    isReturn = true,
                    billNumber = billNumber,
                    performedBy = session.username,
                    nowMillis = nowMillis
                )
            } else {
                PosOperationsCoordinator.InventoryUpdateResult(state.ingredients, emptyList(), emptyList())
            }

            val ts = PosOperationsCoordinator.formatTimestamp(nowMillis)
            val updatedKitchen = state.kitchenOrders.map { kot ->
                if (kot.billNumber == billNumber && kot.status != KitchenOrderStatus.COMPLETED) {
                    kot.copy(status = KitchenOrderStatus.COMPLETED, updatedAtFormatted = ts)
                } else kot
            }

            // Reverse customer spend/loyalty if refunded
            val (updatedCustomers, persistedCustomer) = if (newStatus == BillLifecycleStatus.REFUNDED && InputSanitizer.isValidMobile(target.customerMobile)) {
                PosOperationsCoordinator.upsertCustomerForBill(
                    existingCustomers = state.customers,
                    mobile = target.customerMobile,
                    customerName = target.customerName,
                    paidAmountDelta = -target.summary.grandTotal,
                    orderCountDelta = 0,
                    pointsDelta = -target.loyaltyPointsEarned,
                    timestampFormatted = ts
                )
            } else {
                state.customers to null
            }

            val updatedHistory = state.billHistory.toMutableList().apply { this[idx] = updatedBill }
            val updatedStats = BillingEngine.calculateShiftStats(updatedHistory)
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = updatedHistory,
                expenses = state.expenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                if (newStatus == BillLifecycleStatus.REFUNDED) "BILL_REFUNDED" else "BILL_CANCELLED",
                "$billNumber (${BillingEngine.formatRupees(target.summary.grandTotal)}) — $cleanReason",
                nowMillis
            )

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.updateBillLifecycleStatus(billNumber, newStatus, cleanReason, updatedReceipt)
                    repo.updateKitchenOrderStatusByBill(billNumber, KitchenOrderStatus.COMPLETED, ts)
                    invResult.changedIngredients.forEach { repo.updateIngredientStock(it.id, it.currentStock) }
                    invResult.historyEntries.forEach { repo.addStockHistory(it) }
                    persistedCustomer?.let { repo.upsertCustomer(it) }
                }
            }

            succeeded = true
            state.copy(
                billHistory = updatedHistory,
                shiftStats = updatedStats,
                analyticsReport = updatedAnalytics,
                kitchenOrders = updatedKitchen,
                ingredients = invResult.updatedIngredients,
                stockHistory = (invResult.historyEntries + state.stockHistory).take(200),
                customers = updatedCustomers,
                staffActivities = updatedLogs,
                activeReceipt = if (state.activeReceipt?.billNumber == billNumber) updatedBill else state.activeReceipt,
                snackbarMessage = "Bill $billNumber marked ${newStatus.label}"
            )
        }
        return succeeded
    }

    // -------------------------------------------------------------------------
    // Kitchen Display System (KDS)
    // -------------------------------------------------------------------------

    fun onAdvanceKitchenOrderStatus(
        kotId: String,
        nextStatus: KitchenOrderStatus,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!requireAuthenticated()) return
        val ts = PosOperationsCoordinator.formatTimestamp(nowMillis)
        _uiState.update { state ->
            val target = state.kitchenOrders.firstOrNull { it.kotId == kotId } ?: return@update state
            if (target.status == nextStatus) return@update state
            val updated = state.kitchenOrders.map { kot ->
                if (kot.kotId == kotId) kot.copy(status = nextStatus, updatedAtFormatted = ts) else kot
            }
            val updatedLogs = appendActivityInState(
                state,
                "KDS_STATUS",
                "${target.kotId} (${target.billNumber}) -> ${nextStatus.label}",
                nowMillis
            )
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.updateKitchenOrderStatus(kotId, nextStatus, ts) }
            }
            state.copy(
                kitchenOrders = updated,
                staffActivities = updatedLogs,
                snackbarMessage = "${target.kotId} (${target.billNumber}) marked ${nextStatus.label}"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Inventory & Stock Purchase Management
    // -------------------------------------------------------------------------

    fun onAddIngredient(
        rawName: String,
        rawUnit: String,
        initialStock: Double,
        lowStockThreshold: Double,
        unitCost: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!requirePermission(StaffPermission.MANAGE_INVENTORY, "You do not have permission to manage inventory.")) {
            return false
        }
        val cleanName = InputSanitizer.sanitizeSingleLine(rawName, 40)
        val cleanUnit = InputSanitizer.sanitizeSingleLine(rawUnit, 12).ifBlank { "kg" }
        if (cleanName.length < 2 || !initialStock.isFinite() || initialStock < 0.0 ||
            !lowStockThreshold.isFinite() || lowStockThreshold < 0.0 || !unitCost.isFinite() || unitCost < 0.0
        ) {
            showSnackbar("Enter valid ingredient name, stock, threshold, and cost.")
            return false
        }

        _uiState.update { state ->
            val newIng = IngredientItem(
                id = "ing_${nowMillis}_${state.ingredients.size}",
                name = cleanName,
                unit = cleanUnit,
                currentStock = roundQty(initialStock),
                lowStockThreshold = roundQty(lowStockThreshold),
                unitCost = roundCurrency(unitCost)
            )
            val updated = (state.ingredients + newIng).sortedBy { it.name.lowercase() }
            val updatedLogs = appendActivityInState(state, "INVENTORY_ADD", "Added ingredient $cleanName ($initialStock $cleanUnit)", nowMillis)
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.upsertIngredient(newIng) }
            }
            state.copy(
                ingredients = updated,
                staffActivities = updatedLogs,
                snackbarMessage = "Added ingredient \"$cleanName\""
            )
        }
        return true
    }

    fun onRecordStockPurchase(
        ingredientId: String,
        quantityAdded: Double,
        totalCost: Double,
        rawNote: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!requirePermission(StaffPermission.MANAGE_INVENTORY, "You do not have permission to record stock purchases.")) {
            return false
        }
        val session = _uiState.value.auth.activeSession ?: return false
        if (!quantityAdded.isFinite() || quantityAdded <= 0.0 || !totalCost.isFinite() || totalCost < 0.0) {
            showSnackbar("Enter a valid purchase quantity (> 0) and cost.")
            return false
        }
        val cleanNote = InputSanitizer.sanitizeSingleLine(rawNote, 80).ifBlank { "Stock restock purchase" }

        var ok = false
        _uiState.update { state ->
            val target = state.ingredients.firstOrNull { it.id == ingredientId }
                ?: return@update state.copy(snackbarMessage = "Ingredient not found.")
            val nextStock = roundQty(target.currentStock + quantityAdded)
            val updatedIng = target.copy(
                currentStock = nextStock,
                unitCost = if (totalCost > 0.0) roundCurrency(totalCost / quantityAdded) else target.unitCost
            )
            val ts = PosOperationsCoordinator.formatTimestamp(nowMillis)
            val historyEntry = StockHistoryEntry(
                id = "PUR-$nowMillis-${target.id.takeLast(4)}",
                ingredientId = target.id,
                ingredientName = target.name,
                unit = target.unit,
                changeType = StockChangeType.PURCHASE,
                quantityDelta = roundQty(quantityAdded),
                resultingStock = nextStock,
                totalCost = roundCurrency(totalCost),
                note = cleanNote,
                performedBy = session.username,
                timestampFormatted = ts,
                timestampMillis = nowMillis
            )

            val expense = if (totalCost > 0.0) {
                ExpenseRecord(
                    id = "EXP-PUR-$nowMillis",
                    category = ExpenseCategory.INVENTORY,
                    description = "Purchase: ${target.name} (+${roundQty(quantityAdded)} ${target.unit})",
                    amount = roundCurrency(totalCost),
                    dateKey = PosOperationsCoordinator.formatDateKey(nowMillis),
                    displayDate = PosOperationsCoordinator.formatDisplayDate(nowMillis),
                    createdBy = session.username,
                    createdAtMillis = nowMillis
                )
            } else null

            val updatedIngredients = state.ingredients.map { if (it.id == ingredientId) updatedIng else it }
            val updatedExpenses = if (expense != null) listOf(expense) + state.expenses else state.expenses
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = state.billHistory,
                expenses = updatedExpenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                "STOCK_PURCHASE",
                "Purchased +${roundQty(quantityAdded)} ${target.unit} ${target.name} for ${BillingEngine.formatRupees(totalCost)}",
                nowMillis
            )

            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.upsertIngredient(updatedIng)
                    repo.addStockHistory(historyEntry)
                    expense?.let { repo.addExpense(it) }
                }
            }

            ok = true
            state.copy(
                ingredients = updatedIngredients,
                stockHistory = (listOf(historyEntry) + state.stockHistory).take(200),
                expenses = updatedExpenses,
                analyticsReport = updatedAnalytics,
                staffActivities = updatedLogs,
                snackbarMessage = "Restocked ${target.name} (+${roundQty(quantityAdded)} ${target.unit})"
            )
        }
        return ok
    }

    fun onAdjustIngredientStock(
        ingredientId: String,
        delta: Double,
        rawNote: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!requirePermission(StaffPermission.MANAGE_INVENTORY, "You do not have permission to adjust stock.")) return
        val session = _uiState.value.auth.activeSession ?: return
        if (!delta.isFinite() || delta == 0.0) return

        _uiState.update { state ->
            val target = state.ingredients.firstOrNull { it.id == ingredientId } ?: return@update state
            val nextStock = roundQty(max(0.0, target.currentStock + delta))
            val updatedIng = target.copy(currentStock = nextStock)
            val entry = StockHistoryEntry(
                id = "ADJ-$nowMillis-${target.id.takeLast(4)}",
                ingredientId = target.id,
                ingredientName = target.name,
                unit = target.unit,
                changeType = StockChangeType.ADJUSTMENT,
                quantityDelta = roundQty(nextStock - target.currentStock),
                resultingStock = nextStock,
                totalCost = 0.0,
                note = InputSanitizer.sanitizeSingleLine(rawNote, 80).ifBlank { "Manual stock audit adjustment" },
                performedBy = session.username,
                timestampFormatted = PosOperationsCoordinator.formatTimestamp(nowMillis),
                timestampMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                "STOCK_ADJUST",
                "Adjusted ${target.name} to $nextStock ${target.unit}",
                nowMillis
            )
            cafeDataRepository?.let { repo ->
                viewModelScope.launch {
                    repo.updateIngredientStock(ingredientId, nextStock)
                    repo.addStockHistory(entry)
                }
            }
            state.copy(
                ingredients = state.ingredients.map { if (it.id == ingredientId) updatedIng else it },
                stockHistory = (listOf(entry) + state.stockHistory).take(200),
                staffActivities = updatedLogs,
                snackbarMessage = "${target.name} stock updated to $nextStock ${target.unit}"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Dynamic Coupon Management (Admin-Only)
    // -------------------------------------------------------------------------

    fun onSaveCoupon(
        rawCode: String,
        rawDescription: String,
        isPercentage: Boolean,
        value: Double,
        minSubtotal: Double,
        isActive: Boolean = true
    ): Boolean {
        if (!requireAdmin("Only Admin can manage discount coupons.")) return false
        val code = InputSanitizer.sanitizePromoCode(rawCode)
        if (code.length < 3 || !value.isFinite() || value <= 0.0 || !minSubtotal.isFinite() || minSubtotal < 0.0) {
            showSnackbar("Enter a valid coupon code (min 3 chars), discount value, and min order.")
            return false
        }
        val clampedValue = if (isPercentage) value.coerceIn(1.0, 90.0) else value.coerceIn(1.0, 10_000.0)
        val desc = InputSanitizer.sanitizeSingleLine(rawDescription, 60).ifBlank {
            if (isPercentage) "${BillingEngine.formatRate(clampedValue)}% off orders ${BillingEngine.formatRupees(minSubtotal)}+"
            else "Flat ${BillingEngine.formatRupees(clampedValue)} off orders ${BillingEngine.formatRupees(minSubtotal)}+"
        }
        val coupon = CouponItem(
            code = code,
            description = desc,
            isPercentage = isPercentage,
            value = roundCurrency(clampedValue),
            minSubtotal = roundCurrency(minSubtotal),
            isActive = isActive
        )
        _uiState.update { state ->
            val updated = (listOf(coupon) + state.coupons.filterNot { it.code.equals(code, ignoreCase = true) })
                .sortedWith(compareByDescending<CouponItem> { it.isActive }.thenBy { it.code })
            val updatedLogs = appendActivityInState(state, "COUPON_SAVED", "Saved coupon $code ($desc)")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.upsertCoupon(coupon) }
            }
            recomputeBillOnly(
                state.copy(
                    coupons = updated,
                    staffActivities = updatedLogs,
                    snackbarMessage = "Coupon $code saved"
                )
            )
        }
        return true
    }

    fun onToggleCouponActive(code: String, isActive: Boolean) {
        if (!requireAdmin("Only Admin can enable or pause coupons.")) return
        _uiState.update { state ->
            val updated = state.coupons.map { if (it.code == code) it.copy(isActive = isActive) else it }
            val updatedLogs = appendActivityInState(state, "COUPON_TOGGLE", "Coupon $code ${if (isActive) "activated" else "paused"}")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.updateCouponActive(code, isActive) }
            }
            recomputeBillOnly(
                state.copy(
                    coupons = updated,
                    staffActivities = updatedLogs,
                    snackbarMessage = "Coupon $code ${if (isActive) "active" else "paused"}"
                )
            )
        }
    }

    fun onDeleteCoupon(code: String) {
        if (!requireAdmin("Only Admin can delete coupons.")) return
        _uiState.update { state ->
            val updated = state.coupons.filterNot { it.code == code }
            val updatedLogs = appendActivityInState(state, "COUPON_DELETED", "Deleted coupon $code")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.deleteCoupon(code) }
            }
            recomputeBillOnly(
                state.copy(
                    coupons = updated,
                    appliedPromoCode = if (state.appliedPromoCode.equals(code, ignoreCase = true)) "" else state.appliedPromoCode,
                    staffActivities = updatedLogs,
                    snackbarMessage = "Deleted coupon $code"
                )
            )
        }
    }

    // -------------------------------------------------------------------------
    // Analytics Period & Expense Tracking
    // -------------------------------------------------------------------------

    fun onSelectAnalyticsPeriod(period: AnalyticsPeriod, nowMillis: Long = System.currentTimeMillis()) {
        _uiState.update { state ->
            val report = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = state.billHistory,
                expenses = state.expenses,
                period = period,
                nowMillis = nowMillis
            )
            state.copy(selectedAnalyticsPeriod = period, analyticsReport = report)
        }
    }

    fun onAddExpense(
        category: ExpenseCategory,
        rawDescription: String,
        amount: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val allowed = _uiState.value.auth.activeSession?.role == UserRole.ADMIN ||
            (category == ExpenseCategory.INVENTORY && PermissionGuard.hasPermission(
                _uiState.value.auth.activeSession?.role,
                StaffPermission.MANAGE_INVENTORY,
                _uiState.value.settings.staffPermissions
            ))
        if (!allowed) {
            showSnackbar("Only Admin can log operating expenses.")
            return false
        }
        val session = _uiState.value.auth.activeSession ?: return false
        val cleanDesc = InputSanitizer.sanitizeSingleLine(rawDescription, 80)
        if (cleanDesc.length < 2 || !amount.isFinite() || amount <= 0.0 || amount > 10_000_000.0) {
            showSnackbar("Enter a valid expense description and positive amount.")
            return false
        }

        _uiState.update { state ->
            val record = ExpenseRecord(
                id = "EXP-$nowMillis-${state.expenses.size}",
                category = category,
                description = cleanDesc,
                amount = roundCurrency(amount),
                dateKey = PosOperationsCoordinator.formatDateKey(nowMillis),
                displayDate = PosOperationsCoordinator.formatDisplayDate(nowMillis),
                createdBy = session.username,
                createdAtMillis = nowMillis
            )
            val updatedExpenses = listOf(record) + state.expenses
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = state.billHistory,
                expenses = updatedExpenses,
                period = state.selectedAnalyticsPeriod,
                nowMillis = nowMillis
            )
            val updatedLogs = appendActivityInState(
                state,
                "EXPENSE_ADDED",
                "${category.label}: $cleanDesc (${BillingEngine.formatRupees(record.amount)})",
                nowMillis
            )
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.addExpense(record) }
            }
            state.copy(
                expenses = updatedExpenses,
                analyticsReport = updatedAnalytics,
                staffActivities = updatedLogs,
                snackbarMessage = "Logged ${category.label} expense (${BillingEngine.formatRupees(record.amount)})"
            )
        }
        return true
    }

    fun onDeleteExpense(expenseId: String) {
        if (!requireAdmin("Only Admin can delete expense records.")) return
        _uiState.update { state ->
            val updatedExpenses = state.expenses.filterNot { it.id == expenseId }
            val updatedAnalytics = AnalyticsAndThermalEngine.computeAdvancedAnalytics(
                bills = state.billHistory,
                expenses = updatedExpenses,
                period = state.selectedAnalyticsPeriod
            )
            val updatedLogs = appendActivityInState(state, "EXPENSE_DELETED", "Removed expense $expenseId")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.deleteExpense(expenseId) }
            }
            state.copy(
                expenses = updatedExpenses,
                analyticsReport = updatedAnalytics,
                staffActivities = updatedLogs,
                snackbarMessage = "Expense removed"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Receipt & Filter Controls
    // -------------------------------------------------------------------------

    fun onDismissReceipt() {
        _uiState.update { it.copy(activeReceipt = null) }
    }

    fun onStartNewBill() {
        _uiState.update { state ->
            recomputeState(
                state.copy(
                    activeReceipt = null,
                    cartEntries = emptyMap(),
                    cartQuantities = emptyMap(),
                    customerName = "",
                    customerMobile = "",
                    matchedCustomer = null,
                    loyaltyPointsToRedeem = 0,
                    promoInput = "",
                    appliedPromoCode = "",
                    paymentReferenceInput = "",
                    isMobileBillSheetOpen = false
                )
            )
        }
    }

    fun onInspectHistoryBill(bill: CompletedBill) {
        _uiState.update { it.copy(activeReceipt = bill) }
    }

    fun onSelectDateFilter(dateKey: String?) {
        _uiState.update { it.copy(selectedDateFilter = dateKey) }
    }

    fun onSelectPaymentFilter(status: PaymentStatus?) {
        _uiState.update { it.copy(selectedPaymentFilter = status) }
    }

    // -------------------------------------------------------------------------
    // Food Item, Category & Settings CRUD
    // -------------------------------------------------------------------------

    fun onAddCustomMenuItem(
        name: String,
        description: String,
        price: Double,
        categoryId: String,
        foodType: FoodType,
        isAvailable: Boolean = true,
        imagePath: String = "",
        isSignature: Boolean = false,
        isBestseller: Boolean = false,
        isNewArrival: Boolean = false
    ): Boolean {
        if (!requireAdmin("Only Admin can add menu items.")) return false

        val cleanName = InputSanitizer.sanitizeSingleLine(name, 48)
        if (cleanName.isEmpty() || !price.isFinite() || price <= 0.0 || price > 50_000.0) {
            showSnackbar("Enter a valid dish name and price (₹1 – ₹50,000).")
            return false
        }
        val stateNow = _uiState.value
        if (stateNow.categories.none { it.id == categoryId }) {
            showSnackbar("Selected category does not exist.")
            return false
        }

        _uiState.update { state ->
            val newId = "jc_item_${System.currentTimeMillis()}_${state.menuItems.size}"
            val cleanDesc = InputSanitizer.sanitizeSingleLine(description, 120)
                .ifBlank { "Freshly prepared house special at ${state.settings.cafeName}." }
            val resolvedPath = DishImageCatalog.normalizePath(imagePath, foodType)
            val resolvedKey = FoodImagePreset.defaultFor(foodType).key
            val newItem = MenuItem(
                id = newId,
                name = cleanName,
                description = cleanDesc,
                categoryId = categoryId,
                price = price,
                foodType = foodType,
                isAvailable = isAvailable,
                imageKey = resolvedKey,
                imagePath = resolvedPath,
                isSignature = isSignature,
                isBestseller = isBestseller,
                isNewArrival = isNewArrival,
                prepMinutes = 10
            )
            val updatedLogs = appendActivityInState(state, "MENU_ADDED", "Added $cleanName (${foodType.label}) • ${BillingEngine.formatRupees(price)}")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.addMenuItem(newItem) }
            }
            val updatedMenu = listOf(newItem) + state.menuItems
            rebuildMenuState(
                state.copy(staffActivities = updatedLogs),
                state.categories,
                updatedMenu,
                "Added \"$cleanName\" (${foodType.label}) to menu"
            )
        }
        return true
    }

    fun onUpdateMenuItem(
        itemId: String,
        name: String,
        description: String,
        price: Double,
        categoryId: String,
        foodType: FoodType,
        isAvailable: Boolean = true,
        imagePath: String = "",
        isSignature: Boolean = false,
        isBestseller: Boolean = false,
        isNewArrival: Boolean = false
    ): Boolean {
        if (!requireAdmin("Only Admin can edit menu items.")) return false

        val cleanName = InputSanitizer.sanitizeSingleLine(name, 48)
        if (cleanName.isEmpty() || !price.isFinite() || price <= 0.0 || price > 50_000.0) {
            showSnackbar("Enter a valid dish name and price (₹1 – ₹50,000).")
            return false
        }

        _uiState.update { state ->
            if (state.categories.none { it.id == categoryId }) {
                return@update state.copy(snackbarMessage = "Selected category does not exist.")
            }
            val cleanDesc = InputSanitizer.sanitizeSingleLine(description, 120)
                .ifBlank { "Freshly prepared house special at ${state.settings.cafeName}." }
            val resolvedPath = DishImageCatalog.normalizePath(imagePath, foodType)
            val resolvedKey = FoodImagePreset.defaultFor(foodType).key
            var updatedEntity: MenuItem? = null
            val updatedMenu = state.menuItems.map { item ->
                if (item.id == itemId) {
                    item.copy(
                        name = cleanName,
                        description = cleanDesc,
                        price = price,
                        categoryId = categoryId,
                        foodType = foodType,
                        isAvailable = isAvailable,
                        imageKey = resolvedKey,
                        imagePath = resolvedPath,
                        isSignature = isSignature,
                        isBestseller = isBestseller,
                        isNewArrival = isNewArrival
                    ).also { updatedEntity = it }
                } else {
                    item
                }
            }
            val updatedLogs = appendActivityInState(state, "MENU_UPDATED", "Updated $cleanName • ${BillingEngine.formatRupees(price)}")
            updatedEntity?.let { edited ->
                cafeDataRepository?.let { repo ->
                    viewModelScope.launch { repo.updateMenuItem(edited) }
                }
            }
            rebuildMenuState(
                state.copy(staffActivities = updatedLogs),
                state.categories,
                updatedMenu,
                "Updated \"$cleanName\" (${foodType.label})"
            )
        }
        return true
    }

    fun onToggleMenuItemAvailability(itemId: String, isAvailable: Boolean) {
        if (!requirePermission(StaffPermission.TOGGLE_AVAILABILITY, "You do not have permission to change dish availability.")) return

        _uiState.update { state ->
            val target = state.menuById[itemId] ?: return@update state
            if (target.isAvailable == isAvailable) return@update state
            val updatedMenu = state.menuItems.map { item ->
                if (item.id == itemId) item.copy(isAvailable = isAvailable) else item
            }
            val statusLabel = if (isAvailable) "Available" else "Sold Out"
            val updatedLogs = appendActivityInState(state, "MENU_AVAILABILITY", "${target.name} marked $statusLabel")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.updateMenuItemAvailability(itemId, isAvailable) }
            }
            rebuildMenuState(
                state.copy(staffActivities = updatedLogs),
                state.categories,
                updatedMenu,
                "\"${target.name}\" marked $statusLabel"
            )
        }
    }

    fun onDeleteMenuItem(itemId: String) {
        if (!requireAdmin("Only Admin can delete menu items.")) return

        _uiState.update { state ->
            val target = state.menuById[itemId] ?: return@update state
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.deleteMenuItem(itemId) }
            }
            val updatedMenu = state.menuItems.filterNot { it.id == itemId }
            val cleanedEntries = state.cartEntries.filterValues { it.itemId != itemId }
            val updatedLogs = appendActivityInState(state, "MENU_DELETED", "Deleted ${target.name}")
            rebuildMenuState(
                state.copy(
                    cartEntries = cleanedEntries,
                    cartQuantities = PosOperationsCoordinator.syncCartQuantities(cleanedEntries),
                    staffActivities = updatedLogs
                ),
                state.categories,
                updatedMenu,
                "Deleted \"${target.name}\""
            )
        }
    }

    fun onAddCategory(rawName: String): Boolean {
        if (!requireAdmin("Only Admin can create categories.")) return false
        val cleanName = InputSanitizer.sanitizeSingleLine(rawName, 30)
        if (cleanName.length < 2) {
            showSnackbar("Category name must be at least 2 characters.")
            return false
        }
        val exists = _uiState.value.categories.any { it.name.equals(cleanName, ignoreCase = true) }
        if (exists) {
            showSnackbar("Category \"$cleanName\" already exists.")
            return false
        }

        _uiState.update { state ->
            val newCat = CategoryItem(
                id = "cat_${System.currentTimeMillis()}_${state.categories.size}",
                name = cleanName,
                isBuiltIn = false
            )
            val updatedLogs = appendActivityInState(state, "CATEGORY_ADDED", "Added category $cleanName")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.addCategory(newCat) }
            }
            val updatedCategories = state.categories + newCat
            rebuildMenuState(state.copy(staffActivities = updatedLogs), updatedCategories, state.menuItems, "Category \"$cleanName\" added")
        }
        return true
    }

    fun onRenameCategory(categoryId: String, rawNewName: String): Boolean {
        if (!requireAdmin("Only Admin can rename categories.")) return false
        val cleanName = InputSanitizer.sanitizeSingleLine(rawNewName, 30)
        if (cleanName.length < 2) {
            showSnackbar("Category name must be at least 2 characters.")
            return false
        }
        val duplicate = _uiState.value.categories.any {
            it.id != categoryId && it.name.equals(cleanName, ignoreCase = true)
        }
        if (duplicate) {
            showSnackbar("Category \"$cleanName\" already exists.")
            return false
        }

        _uiState.update { state ->
            if (state.categories.none { it.id == categoryId }) return@update state
            val updatedLogs = appendActivityInState(state, "CATEGORY_RENAMED", "Renamed category to $cleanName")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.renameCategory(categoryId, cleanName) }
            }
            val updatedCategories = state.categories.map { cat ->
                if (cat.id == categoryId) cat.copy(name = cleanName) else cat
            }
            rebuildMenuState(state.copy(staffActivities = updatedLogs), updatedCategories, state.menuItems, "Category renamed to \"$cleanName\"")
        }
        return true
    }

    fun onDeleteCategory(categoryId: String) {
        if (!requireAdmin("Only Admin can delete categories.")) return

        _uiState.update { state ->
            val cat = state.categories.firstOrNull { it.id == categoryId } ?: return@update state
            val itemsInCategory = state.menuItems.count { it.categoryId == categoryId }
            if (itemsInCategory > 0) {
                return@update state.copy(
                    snackbarMessage = "Cannot delete \"${cat.name}\" while $itemsInCategory item(s) belong to it."
                )
            }
            if (state.categories.size <= 1) {
                return@update state.copy(snackbarMessage = "At least one category must remain.")
            }
            val updatedLogs = appendActivityInState(state, "CATEGORY_DELETED", "Deleted category ${cat.name}")
            cafeDataRepository?.let { repo ->
                viewModelScope.launch { repo.deleteCategory(categoryId) }
            }
            val updatedCategories = state.categories.filterNot { it.id == categoryId }
            val nextSelectedCat = if (state.selectedCategoryId == categoryId) null else state.selectedCategoryId
            rebuildMenuState(
                state.copy(selectedCategoryId = nextSelectedCat, staffActivities = updatedLogs),
                updatedCategories,
                state.menuItems,
                "Deleted category \"${cat.name}\""
            )
        }
    }

    fun onUpdateSettings(newSettings: CafeSettings) {
        if (!requireAdmin("Only Admin can update cafe & tax settings.")) return

        val sanitized = newSettings.copy(
            cafeName = InputSanitizer.sanitizeSingleLine(newSettings.cafeName, 30).ifBlank { "JEETESHWAR CAFE" },
            gstRatePercent = newSettings.gstRatePercent.coerceIn(0.0, 28.0),
            takeawayFee = newSettings.takeawayFee.coerceIn(0.0, 500.0)
        )
        _uiState.update { state ->
            val updatedLogs = appendActivityInState(
                state,
                "SETTINGS_UPDATED",
                "GST ${sanitized.gstRatePercent}% • Printer ${sanitized.defaultThermalWidth.label}"
            )
            recomputeState(
                state.copy(
                    settings = sanitized,
                    staffActivities = updatedLogs,
                    snackbarMessage = "Cafe & tax settings saved"
                )
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveSettings(sanitized) }
        }
    }

    fun onConsumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun appendActivityInState(
        state: BillingUiState,
        action: String,
        details: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<StaffActivityLog> {
        val session = state.auth.activeSession ?: return state.staffActivities
        val log = PosOperationsCoordinator.buildActivityLog(
            username = session.username,
            role = session.role,
            action = action,
            details = details,
            nowMillis = nowMillis,
            seq = activitySeq++
        )
        persistActivity(log)
        return (listOf(log) + state.staffActivities).take(250)
    }

    private fun persistActivity(log: StaffActivityLog) {
        cafeDataRepository?.let { repo ->
            viewModelScope.launch { runCatching { repo.addStaffActivity(log) } }
        }
    }

    private fun rebuildMenuState(
        state: BillingUiState,
        categories: List<CategoryItem>,
        menuItems: List<MenuItem>,
        message: String
    ): BillingUiState {
        val dict = BillingEngine.buildMenuDictionary(menuItems)
        val counts = BillingEngine.countItemsByCategory(categories, menuItems)
        val (vCount, nvCount) = BillingEngine.countItemsByFoodType(menuItems)
        return recomputeState(
            state.copy(
                categories = categories,
                menuItems = menuItems,
                menuById = dict,
                categoryCounts = counts,
                vegCount = vCount,
                nonVegCount = nvCount,
                snackbarMessage = message
            )
        )
    }

    private fun recomputeMenuOnly(state: BillingUiState): BillingUiState {
        val filtered = BillingEngine.filterMenu(
            menu = state.menuItems,
            selectedCategoryId = state.selectedCategoryId,
            foodTypeFilter = state.selectedFoodTypeFilter,
            query = state.searchQuery
        )
        return state.copy(filteredMenu = filtered)
    }

    private fun recomputeBillOnly(state: BillingUiState): BillingUiState {
        val summary = BillingEngine.calculateCustomizedBillSummary(
            cartEntries = state.cartEntries,
            menuById = state.menuById,
            orderType = state.orderType,
            promoCode = state.appliedPromoCode,
            settings = state.settings,
            coupons = state.coupons,
            loyaltyPointsToRedeem = state.loyaltyPointsToRedeem
        )
        return state.copy(billSummary = summary)
    }

    private fun recomputeState(state: BillingUiState): BillingUiState {
        return recomputeBillOnly(recomputeMenuOnly(state))
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0
    private fun roundQty(value: Double): Double = (value * 1000.0).roundToInt() / 1000.0

    companion object {
        fun factory(
            preferencesRepository: CafePreferencesRepository,
            authCredentialStore: AuthCredentialStore,
            cafeDataRepository: CafeDataRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BillingViewModel(
                        preferencesRepository = preferencesRepository,
                        authCredentialStore = authCredentialStore,
                        cafeDataRepository = cafeDataRepository,
                        computeDispatcher = Dispatchers.Default,
                        asyncBackgroundMode = true
                    ) as T
                }
            }
    }
}
