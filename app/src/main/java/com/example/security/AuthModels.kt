package com.example.security

import androidx.compose.runtime.Immutable

enum class UserRole(val label: String) {
    ADMIN("Admin"),
    STAFF("Staff")
}

@Immutable
data class StoredCredentials(
    val adminUsername: String = "",
    val adminPasswordHash: String = "",
    val staffUsername: String = "",
    val staffPasswordHash: String = ""
) {
    val isAdminConfigured: Boolean
        get() = adminUsername.isNotBlank() && adminPasswordHash.isNotBlank()

    val isStaffConfigured: Boolean
        get() = staffUsername.isNotBlank() && staffPasswordHash.isNotBlank()
}

@Immutable
data class ActiveSession(
    val sessionToken: String,
    val username: String,
    val role: UserRole,
    val loginTimestampMillis: Long
)

@Immutable
data class AuthState(
    val isLoading: Boolean = true,
    val isAuthenticating: Boolean = false,
    val credentials: StoredCredentials = StoredCredentials(),
    val activeSession: ActiveSession? = null,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val authError: String? = null
) {
    val isFirstRunSetupRequired: Boolean
        get() = !isLoading && !credentials.isAdminConfigured
}

enum class StaffPermission(val label: String, val description: String) {
    APPLY_DISCOUNTS("Apply Coupons & Discounts", "Allow staff to apply promo coupons and redeem loyalty points"),
    REFUND_OR_CANCEL("Refund & Cancel Bills", "Allow staff to cancel unpaid orders or refund paid bills"),
    MANAGE_INVENTORY("Manage Stock & Purchases", "Allow staff to record stock purchases and inventory adjustments"),
    VIEW_ANALYTICS("View Sales & Profit Analytics", "Allow staff to inspect sales reports and profit tracking"),
    TOGGLE_AVAILABILITY("Toggle Sold-Out Status", "Allow staff to mark menu dishes available or sold out")
}

@Immutable
data class StaffPermissions(
    val canApplyDiscounts: Boolean = true,
    val canRefundOrCancel: Boolean = false,
    val canManageInventory: Boolean = true,
    val canViewAnalytics: Boolean = true,
    val canToggleAvailability: Boolean = false
) {
    fun allows(permission: StaffPermission): Boolean = when (permission) {
        StaffPermission.APPLY_DISCOUNTS -> canApplyDiscounts
        StaffPermission.REFUND_OR_CANCEL -> canRefundOrCancel
        StaffPermission.MANAGE_INVENTORY -> canManageInventory
        StaffPermission.VIEW_ANALYTICS -> canViewAnalytics
        StaffPermission.TOGGLE_AVAILABILITY -> canToggleAvailability
    }
}

object PermissionGuard {
    fun hasPermission(
        role: UserRole?,
        permission: StaffPermission,
        staffPermissions: StaffPermissions
    ): Boolean {
        return when (role) {
            UserRole.ADMIN -> true
            UserRole.STAFF -> staffPermissions.allows(permission)
            null -> false
        }
    }
}
