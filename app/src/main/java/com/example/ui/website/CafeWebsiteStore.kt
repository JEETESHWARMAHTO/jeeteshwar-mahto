package com.example.ui.website

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.websiteDataStore by preferencesDataStore(name = "jeeteshwar_website_prefs")

class CafeWebsiteStore(private val context: Context) {

    private object Keys {
        val ADDRESS = stringPreferencesKey("business_address")
        val PHONE = stringPreferencesKey("business_phone")
        val EMAIL = stringPreferencesKey("business_email")
        val HOURS = stringPreferencesKey("business_hours")
        val INSTAGRAM = stringPreferencesKey("social_instagram")
        val FACEBOOK = stringPreferencesKey("social_facebook")
        val MENU_OVERRIDES_JSON = stringPreferencesKey("sample_menu_overrides_json")
        val REDUCED_MOTION = booleanPreferencesKey("website_reduced_motion")
    }

    val reducedMotionFlow: Flow<Boolean> = context.websiteDataStore.data.map { prefs ->
        prefs[Keys.REDUCED_MOTION] ?: false
    }

    val contactInfoFlow: Flow<EditableBusinessContact> = context.websiteDataStore.data.map { prefs ->
        EditableBusinessContact(
            address = prefs[Keys.ADDRESS].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            openingHours = prefs[Keys.HOURS].orEmpty(),
            instagramHandle = prefs[Keys.INSTAGRAM].orEmpty(),
            facebookHandle = prefs[Keys.FACEBOOK].orEmpty()
        )
    }

    val menuOverridesFlow: Flow<Map<String, MenuItemOverride>> = context.websiteDataStore.data.map { prefs ->
        val raw = prefs[Keys.MENU_OVERRIDES_JSON].orEmpty()
        if (raw.isBlank()) {
            emptyMap()
        } else {
            runCatching {
                val root = JSONObject(raw)
                buildMap {
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val obj = root.optJSONObject(id) ?: continue
                        put(
                            id,
                            MenuItemOverride(
                                name = obj.optString("name", ""),
                                description = obj.optString("description", ""),
                                priceLabel = obj.optString("priceLabel", "")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.websiteDataStore.edit { prefs ->
            prefs[Keys.REDUCED_MOTION] = enabled
        }
    }

    suspend fun saveContactInfo(info: EditableBusinessContact) {
        context.websiteDataStore.edit { prefs ->
            prefs[Keys.ADDRESS] = info.address.trim()
            prefs[Keys.PHONE] = info.phone.trim()
            prefs[Keys.EMAIL] = info.email.trim()
            prefs[Keys.HOURS] = info.openingHours.trim()
            prefs[Keys.INSTAGRAM] = info.instagramHandle.trim()
            prefs[Keys.FACEBOOK] = info.facebookHandle.trim()
        }
    }

    suspend fun saveMenuOverride(itemId: String, override: MenuItemOverride) {
        context.websiteDataStore.edit { prefs ->
            val currentJson = prefs[Keys.MENU_OVERRIDES_JSON].orEmpty()
            val root = runCatching {
                if (currentJson.isBlank()) JSONObject() else JSONObject(currentJson)
            }.getOrElse { JSONObject() }

            val itemObj = JSONObject().apply {
                put("name", override.name.trim())
                put("description", override.description.trim())
                put("priceLabel", override.priceLabel.trim())
            }
            root.put(itemId, itemObj)
            prefs[Keys.MENU_OVERRIDES_JSON] = root.toString()
        }
    }
}
