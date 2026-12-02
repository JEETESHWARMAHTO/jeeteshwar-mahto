package com.example.billing

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

import com.example.security.StaffPermissions

private val Context.cafeSettingsDataStore by preferencesDataStore(name = "jeeteshwar_cafe_settings")

class CafePreferencesRepository(private val context: Context) {

    private object Keys {
        val CAFE_NAME = stringPreferencesKey("cafe_name")
        val GST_RATE = doublePreferencesKey("gst_rate_percent")
        val AUTO_DISCOUNT = booleanPreferencesKey("auto_discount_enabled")
        val TAKEAWAY_FEE = doublePreferencesKey("takeaway_fee")
        val THERMAL_WIDTH = stringPreferencesKey("thermal_width")
        val PERM_DISCOUNTS = booleanPreferencesKey("perm_staff_discounts")
        val PERM_REFUNDS = booleanPreferencesKey("perm_staff_refunds")
        val PERM_INVENTORY = booleanPreferencesKey("perm_staff_inventory")
        val PERM_ANALYTICS = booleanPreferencesKey("perm_staff_analytics")
        val PERM_AVAILABILITY = booleanPreferencesKey("perm_staff_availability")
        val RESERVED_TABLES = stringPreferencesKey("reserved_tables_map")
    }

    val reservedTablesFlow: Flow<Map<String, String>> = context.cafeSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val raw = prefs[Keys.RESERVED_TABLES].orEmpty()
            if (raw.isBlank()) {
                emptyMap()
            } else {
                raw.split('\n')
                    .mapNotNull { entry ->
                        val sep = entry.indexOf('|')
                        if (sep <= 0) null
                        else {
                            val code = entry.substring(0, sep).trim()
                            val note = entry.substring(sep + 1).trim()
                            if (code in BillingEngine.availableTables) code to note else null
                        }
                    }
                    .toMap()
            }
        }

    val settingsFlow: Flow<CafeSettings> = context.cafeSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val width = runCatching {
                ThermalPaperWidth.valueOf(prefs[Keys.THERMAL_WIDTH] ?: ThermalPaperWidth.MM_80.name)
            }.getOrDefault(ThermalPaperWidth.MM_80)
            CafeSettings(
                cafeName = prefs[Keys.CAFE_NAME]?.takeIf { it.isNotBlank() } ?: "JEETESHWAR CAFE",
                gstRatePercent = prefs[Keys.GST_RATE] ?: 5.0,
                autoDiscountEnabled = prefs[Keys.AUTO_DISCOUNT] ?: true,
                takeawayFee = prefs[Keys.TAKEAWAY_FEE] ?: 30.0,
                defaultThermalWidth = width,
                staffPermissions = StaffPermissions(
                    canApplyDiscounts = prefs[Keys.PERM_DISCOUNTS] ?: true,
                    canRefundOrCancel = prefs[Keys.PERM_REFUNDS] ?: false,
                    canManageInventory = prefs[Keys.PERM_INVENTORY] ?: true,
                    canViewAnalytics = prefs[Keys.PERM_ANALYTICS] ?: true,
                    canToggleAvailability = prefs[Keys.PERM_AVAILABILITY] ?: false
                )
            )
        }

    suspend fun saveSettings(settings: CafeSettings) {
        context.cafeSettingsDataStore.edit { prefs ->
            prefs[Keys.CAFE_NAME] = settings.cafeName.trim().ifBlank { "JEETESHWAR CAFE" }
            prefs[Keys.GST_RATE] = settings.gstRatePercent.coerceIn(0.0, 28.0)
            prefs[Keys.AUTO_DISCOUNT] = settings.autoDiscountEnabled
            prefs[Keys.TAKEAWAY_FEE] = settings.takeawayFee.coerceAtLeast(0.0)
            prefs[Keys.THERMAL_WIDTH] = settings.defaultThermalWidth.name
            prefs[Keys.PERM_DISCOUNTS] = settings.staffPermissions.canApplyDiscounts
            prefs[Keys.PERM_REFUNDS] = settings.staffPermissions.canRefundOrCancel
            prefs[Keys.PERM_INVENTORY] = settings.staffPermissions.canManageInventory
            prefs[Keys.PERM_ANALYTICS] = settings.staffPermissions.canViewAnalytics
            prefs[Keys.PERM_AVAILABILITY] = settings.staffPermissions.canToggleAvailability
        }
    }

    suspend fun saveReservedTables(reservedTables: Map<String, String>) {
        val serialized = reservedTables.entries
            .filter { it.key in BillingEngine.availableTables }
            .joinToString("\n") { (code, note) ->
                val cleanNote = note.replace('\n', ' ').replace('|', ' ').trim().take(60)
                "$code|$cleanNote"
            }
        context.cafeSettingsDataStore.edit { prefs ->
            prefs[Keys.RESERVED_TABLES] = serialized
        }
    }
}
