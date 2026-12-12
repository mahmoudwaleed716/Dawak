package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.notifications.HealthTipLibrary
import com.example.ui.perf.VisualQualityMode
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "risha_prefs")

data class CartEntryPref(
    val productId: Long,
    val quantity: Int,
    val code: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val price: Double = 0.0,
    val category: String = "medicine",
    val subcategory: String = "",
    val imageUrl: String = "",
    val inStock: Boolean = true
) {
    fun toProductEntity(): ProductEntity {
        val isCosmetic = category.equals("cosmetic", ignoreCase = true) ||
            category.equals("skincare", ignoreCase = true)
        val section = if (isCosmetic) "skincare" else "medicine"
        val resolvedNameAr = nameAr.ifBlank { nameEn }
        val resolvedNameEn = nameEn.ifBlank { nameAr }
        val resolvedCatEn = when (subcategory.lowercase()) {
            "skin" -> "Skin"
            "body" -> "Body"
            "hair" -> "Hair"
            else -> if (isCosmetic) "Cosmetics" else "Medicines"
        }
        val resolvedCatAr = when (subcategory.lowercase()) {
            "skin" -> "بشرة"
            "body" -> "جسم"
            "hair" -> "شعر"
            else -> if (isCosmetic) "مستحضرات تجميل" else "أدوية"
        }
        return ProductEntity(
            id = productId,
            barcode = code.ifBlank { productId.toString() },
            nameEn = resolvedNameEn,
            nameAr = resolvedNameAr,
            categoryEn = resolvedCatEn,
            categoryAr = resolvedCatAr,
            section = section,
            price = price,
            stock = if (inStock) 99 else 0,
            imageUrl = imageUrl,
            imageStatus = if (imageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
            imageApproved = imageUrl.isNotBlank()
        )
    }

    companion object {
        fun fromProduct(product: ProductEntity, quantity: Int): CartEntryPref {
            val isCosmetic = product.section.equals("skincare", ignoreCase = true) ||
                product.section.equals("cosmetic", ignoreCase = true)
            val subcat = when {
                !isCosmetic -> ""
                product.categoryEn.equals("skin", ignoreCase = true) || product.categoryAr == "بشرة" -> "skin"
                product.categoryEn.equals("body", ignoreCase = true) || product.categoryAr == "جسم" -> "body"
                product.categoryEn.equals("hair", ignoreCase = true) || product.categoryAr == "شعر" -> "hair"
                else -> ""
            }
            return CartEntryPref(
                productId = product.id,
                quantity = quantity,
                code = product.barcode.ifBlank { product.id.toString() },
                nameAr = product.nameAr.ifBlank { product.nameEn },
                nameEn = product.nameEn,
                price = product.price,
                category = if (isCosmetic) "cosmetic" else "medicine",
                subcategory = subcat,
                imageUrl = product.imageUrl,
                inStock = product.stock > 0
            )
        }
    }
}

data class ChatContactOverride(
    val name: String = "",
    val phone: String = ""
)

data class ChatAppearancePref(
    val wallpaperId: String = DEFAULT_WALLPAPER_ID,
    val customWallpaperPath: String = "",
    val bubbleThemeId: String = DEFAULT_BUBBLE_THEME_ID
) {
    companion object {
        const val DEFAULT_WALLPAPER_ID = "royal_plus"
        const val CUSTOM_WALLPAPER_ID = "custom_gallery"
        const val DEFAULT_BUBBLE_THEME_ID = "royal_blue"
    }
}

data class WellnessNotificationSettings(
    val dailyTipEnabled: Boolean = true,
    val dailyTipHour: Int = HealthTipLibrary.DEFAULT_TIP_HOUR,
    val dailyTipMinute: Int = HealthTipLibrary.DEFAULT_TIP_MINUTE,
    val waterReminderEnabled: Boolean = true,
    val waterStartHour: Int = HealthTipLibrary.DEFAULT_WATER_START_HOUR,
    val waterEndHour: Int = HealthTipLibrary.DEFAULT_WATER_END_HOUR,
    val waterCustomTimes: List<String> = emptyList()
)

data class TipRotationState(
    val order: List<Int> = emptyList(),
    val pointer: Int = 0
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENT_USER_ID = longPreferencesKey("current_user_id")
        val CART_JSON = stringPreferencesKey("cart_json")
        val CHAT_PENDING_QUEUE_JSON = stringPreferencesKey("chat_pending_queue_json")
        val CHAT_CONTACT_OVERRIDES_JSON = stringPreferencesKey("chat_contact_overrides_json")
        val CHAT_APPEARANCE_BY_USER_JSON = stringPreferencesKey("chat_appearance_by_user_json")
        val DAILY_TIP_ENABLED = booleanPreferencesKey("daily_tip_enabled")
        val DAILY_TIP_HOUR = intPreferencesKey("daily_tip_hour")
        val DAILY_TIP_MINUTE = intPreferencesKey("daily_tip_minute")
        val WATER_REMINDER_ENABLED = booleanPreferencesKey("water_reminder_enabled")
        val WATER_START_HOUR = intPreferencesKey("water_start_hour")
        val WATER_END_HOUR = intPreferencesKey("water_end_hour")
        val WATER_CUSTOM_TIMES = stringPreferencesKey("water_custom_times")
        val TIP_ROTATION_ORDER = stringPreferencesKey("tip_rotation_order")
        val TIP_ROTATION_POINTER = intPreferencesKey("tip_rotation_pointer")
        val WATER_MESSAGE_INDEX = intPreferencesKey("water_message_index")
        val SENIOR_MODE_ENABLED = booleanPreferencesKey("senior_mode_enabled")
        val VISUAL_QUALITY_MODE = stringPreferencesKey("visual_quality_mode")
        val BATTERY_OPT_PROMPT_SHOWN = booleanPreferencesKey("battery_opt_prompt_shown")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        if (prefs[Keys.LANGUAGE] == AppLanguage.EN.name) AppLanguage.EN else AppLanguage.AR
    }

    val currentUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.CURRENT_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val cartItems: Flow<List<CartEntryPref>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.CART_JSON].orEmpty()
        if (raw.isBlank()) emptyList() else decodeCart(raw)
    }

    val pendingChatQueueJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CHAT_PENDING_QUEUE_JSON].orEmpty()
    }

    val chatContactOverrides: Flow<Map<String, ChatContactOverride>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.CHAT_CONTACT_OVERRIDES_JSON].orEmpty()
        if (raw.isBlank()) emptyMap() else decodeChatContactOverrides(raw)
    }

    val chatAppearanceByUser: Flow<Map<String, ChatAppearancePref>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.CHAT_APPEARANCE_BY_USER_JSON].orEmpty()
        if (raw.isBlank()) emptyMap() else decodeChatAppearances(raw)
    }

    val wellnessNotificationSettings: Flow<WellnessNotificationSettings> = context.dataStore.data.map { prefs ->
        val (safeStart, safeEnd) = HealthTipLibrary.sanitizeWaterWindow(
            prefs[Keys.WATER_START_HOUR] ?: HealthTipLibrary.DEFAULT_WATER_START_HOUR,
            prefs[Keys.WATER_END_HOUR] ?: HealthTipLibrary.DEFAULT_WATER_END_HOUR
        )
        val customTimes = prefs[Keys.WATER_CUSTOM_TIMES].orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.matches(Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$")) }
            .take(3)
        WellnessNotificationSettings(
            dailyTipEnabled = prefs[Keys.DAILY_TIP_ENABLED] ?: true,
            dailyTipHour = (prefs[Keys.DAILY_TIP_HOUR] ?: HealthTipLibrary.DEFAULT_TIP_HOUR).coerceIn(0, 23),
            dailyTipMinute = (prefs[Keys.DAILY_TIP_MINUTE] ?: HealthTipLibrary.DEFAULT_TIP_MINUTE).coerceIn(0, 59),
            waterReminderEnabled = prefs[Keys.WATER_REMINDER_ENABLED] ?: true,
            waterStartHour = safeStart,
            waterEndHour = safeEnd,
            waterCustomTimes = if (customTimes.size == 3) customTimes else emptyList()
        )
    }

    val tipRotationState: Flow<TipRotationState> = context.dataStore.data.map { prefs ->
        val order = prefs[Keys.TIP_ROTATION_ORDER].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
        val pointer = (prefs[Keys.TIP_ROTATION_POINTER] ?: 0).coerceAtLeast(0)
        TipRotationState(order = order, pointer = pointer)
    }

    val waterMessageIndex: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.WATER_MESSAGE_INDEX] ?: 0).coerceAtLeast(0)
    }

    val seniorModeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SENIOR_MODE_ENABLED] ?: false
    }

    val visualQualityMode: Flow<VisualQualityMode> = context.dataStore.data.map { prefs ->
        VisualQualityMode.fromStored(prefs[Keys.VISUAL_QUALITY_MODE])
    }

    val batteryOptPromptShown: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.BATTERY_OPT_PROMPT_SHOWN] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setCurrentUserId(userId: Long?) {
        context.dataStore.edit {
            if (userId == null) it.remove(Keys.CURRENT_USER_ID) else it[Keys.CURRENT_USER_ID] = userId
        }
    }

    suspend fun saveChatContactOverride(accountKey: String, name: String, phone: String) {
        val cleanKey = accountKey.trim()
        if (cleanKey.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = decodeChatContactOverrides(prefs[Keys.CHAT_CONTACT_OVERRIDES_JSON].orEmpty()).toMutableMap()
            val prev = current[cleanKey]
            val merged = ChatContactOverride(
                name = name.trim().ifBlank { prev?.name.orEmpty() },
                phone = phone.trim().ifBlank { prev?.phone.orEmpty() }
            )
            current[cleanKey] = merged
            prefs[Keys.CHAT_CONTACT_OVERRIDES_JSON] = encodeChatContactOverrides(current)
        }
    }

    suspend fun saveChatAppearance(accountKey: String, appearance: ChatAppearancePref) {
        val cleanKey = accountKey.trim().ifBlank { "default" }
        context.dataStore.edit { prefs ->
            val current = decodeChatAppearances(prefs[Keys.CHAT_APPEARANCE_BY_USER_JSON].orEmpty()).toMutableMap()
            current[cleanKey] = appearance
            prefs[Keys.CHAT_APPEARANCE_BY_USER_JSON] = encodeChatAppearances(current)
        }
    }

    suspend fun savePendingChatQueueJson(json: String) {
        context.dataStore.edit { prefs ->
            if (json.isBlank()) prefs.remove(Keys.CHAT_PENDING_QUEUE_JSON)
            else prefs[Keys.CHAT_PENDING_QUEUE_JSON] = json
        }
    }

    suspend fun setDailyTipEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_TIP_ENABLED] = enabled }
    }

    suspend fun setDailyTipTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_TIP_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_TIP_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setWaterReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WATER_REMINDER_ENABLED] = enabled }
    }

    suspend fun setWaterWindowHours(startHour: Int, endHour: Int) {
        val (safeStart, safeEnd) = HealthTipLibrary.sanitizeWaterWindow(startHour, endHour)
        context.dataStore.edit {
            it[Keys.WATER_START_HOUR] = safeStart
            it[Keys.WATER_END_HOUR] = safeEnd
        }
    }

    suspend fun setWaterCustomReminderSettings(enabled: Boolean, times: List<String>) {
        val valid = times.map { it.trim() }
            .filter { it.matches(Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$")) }
            .take(3)
        context.dataStore.edit {
            it[Keys.WATER_REMINDER_ENABLED] = enabled
            if (valid.size == 3) {
                it[Keys.WATER_CUSTOM_TIMES] = valid.joinToString(",")
            }
        }
    }

    suspend fun saveTipRotationState(order: List<Int>, pointer: Int) {
        context.dataStore.edit {
            it[Keys.TIP_ROTATION_ORDER] = order.joinToString(",")
            it[Keys.TIP_ROTATION_POINTER] = pointer.coerceAtLeast(0)
        }
    }

    suspend fun saveWaterMessageIndex(index: Int) {
        context.dataStore.edit { it[Keys.WATER_MESSAGE_INDEX] = index.coerceAtLeast(0) }
    }

    suspend fun setSeniorModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SENIOR_MODE_ENABLED] = enabled }
    }

    suspend fun setVisualQualityMode(mode: VisualQualityMode) {
        context.dataStore.edit { it[Keys.VISUAL_QUALITY_MODE] = mode.name }
    }

    suspend fun markBatteryOptPromptShown() {
        context.dataStore.edit { it[Keys.BATTERY_OPT_PROMPT_SHOWN] = true }
    }

    suspend fun saveCart(entries: List<CartEntryPref>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(JSONObject().apply {
                put("id", entry.productId)
                put("qty", entry.quantity)
                put("code", entry.code)
                put("name_ar", entry.nameAr)
                put("name_en", entry.nameEn)
                put("price", entry.price)
                put("category", entry.category)
                put("subcategory", entry.subcategory)
                put("image_url", entry.imageUrl)
                put("in_stock", entry.inStock)
            })
        }
        context.dataStore.edit { it[Keys.CART_JSON] = arr.toString() }
    }

    private fun decodeCart(raw: String): List<CartEntryPref> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optLong("id", -1L)
                    val qty = obj.optInt("qty", 0)
                    val code = obj.optString("code", "").trim()
                    val nameAr = obj.optString("name_ar", "").trim()
                    val nameEn = obj.optString("name_en", "").trim()
                    val price = obj.optDouble("price", 0.0)
                    val category = obj.optString("category", "medicine").trim()
                    val subcategory = obj.optString("subcategory", "").trim()
                    val imageUrl = obj.optString("image_url", "").trim()
                    val inStock = obj.optBoolean("in_stock", true)
                    if (id > 0L && qty > 0) {
                        add(
                            CartEntryPref(
                                productId = id,
                                quantity = qty,
                                code = code,
                                nameAr = nameAr,
                                nameEn = nameEn,
                                price = price,
                                category = category,
                                subcategory = subcategory,
                                imageUrl = imageUrl,
                                inStock = inStock
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeChatContactOverrides(map: Map<String, ChatContactOverride>): String {
        val root = JSONObject()
        map.forEach { (key, value) ->
            root.put(
                key,
                JSONObject().apply {
                    put("name", value.name)
                    put("phone", value.phone)
                }
            )
        }
        return root.toString()
    }

    private fun decodeChatContactOverrides(raw: String): Map<String, ChatContactOverride> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, ChatContactOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                result[k] = ChatContactOverride(
                    name = obj.optString("name", "").trim(),
                    phone = obj.optString("phone", "").trim()
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeChatAppearances(map: Map<String, ChatAppearancePref>): String {
        val root = JSONObject()
        map.forEach { (key, value) ->
            root.put(
                key,
                JSONObject().apply {
                    put("wallpaper_id", value.wallpaperId)
                    put("custom_wallpaper_path", value.customWallpaperPath)
                    put("bubble_theme_id", value.bubbleThemeId)
                }
            )
        }
        return root.toString()
    }

    private fun decodeChatAppearances(raw: String): Map<String, ChatAppearancePref> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, ChatAppearancePref>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                result[k] = ChatAppearancePref(
                    wallpaperId = obj.optString("wallpaper_id", ChatAppearancePref.DEFAULT_WALLPAPER_ID)
                        .trim()
                        .ifBlank { ChatAppearancePref.DEFAULT_WALLPAPER_ID },
                    customWallpaperPath = obj.optString("custom_wallpaper_path", "").trim(),
                    bubbleThemeId = obj.optString("bubble_theme_id", ChatAppearancePref.DEFAULT_BUBBLE_THEME_ID)
                        .trim()
                        .ifBlank { ChatAppearancePref.DEFAULT_BUBBLE_THEME_ID }
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
