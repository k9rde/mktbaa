package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mktbaa_settings")

data class AppPreferences(
    val glassOpacity: Float = 0.42f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val orderAlertsEnabled: Boolean = true,
    val bwPrinterName: String = "طابعة أبيض وأسود الأساسية",
    val bwPrinterNotes: String = "A4 / ليزر سريع / وجه ووجهين",
    val colorPrinterName: String = "طابعة الألوان",
    val colorPrinterNotes: String = "A4 / دقة عالية للتقارير والعروض",
    val guestMode: Boolean = false
)

class AppSettingsStore(private val context: Context) {
    private object Keys {
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val ORDER_ALERTS_ENABLED = booleanPreferencesKey("order_alerts_enabled")
        val BW_PRINTER_NAME = stringPreferencesKey("bw_printer_name")
        val BW_PRINTER_NOTES = stringPreferencesKey("bw_printer_notes")
        val COLOR_PRINTER_NAME = stringPreferencesKey("color_printer_name")
        val COLOR_PRINTER_NOTES = stringPreferencesKey("color_printer_notes")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
        val LOCAL_SHOP_JSON = stringPreferencesKey("local_shop_json")
        val LOCAL_ORDERS_JSON = stringPreferencesKey("local_orders_json")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.42f).coerceIn(0.20f, 0.85f),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            orderAlertsEnabled = prefs[Keys.ORDER_ALERTS_ENABLED] ?: true,
            bwPrinterName = prefs[Keys.BW_PRINTER_NAME] ?: "طابعة أبيض وأسود الأساسية",
            bwPrinterNotes = prefs[Keys.BW_PRINTER_NOTES] ?: "A4 / ليزر سريع / وجه ووجهين",
            colorPrinterName = prefs[Keys.COLOR_PRINTER_NAME] ?: "طابعة الألوان",
            colorPrinterNotes = prefs[Keys.COLOR_PRINTER_NOTES] ?: "A4 / دقة عالية للتقارير والعروض",
            guestMode = prefs[Keys.GUEST_MODE] ?: false
        )
    }

    val localShopFlow: Flow<Shop?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOCAL_SHOP_JSON]?.let { decodeShop(it) }
    }

    val localOrdersFlow: Flow<List<PrintOrder>> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOCAL_ORDERS_JSON]?.let { decodeOrders(it) } ?: emptyList()
    }

    suspend fun setGlassOpacity(value: Float) {
        context.dataStore.edit { it[Keys.GLASS_OPACITY] = value.coerceIn(0.20f, 0.85f) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setOrderAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ORDER_ALERTS_ENABLED] = enabled }
    }

    suspend fun setBwPrinterName(name: String) {
        context.dataStore.edit { it[Keys.BW_PRINTER_NAME] = name }
    }

    suspend fun setColorPrinterName(name: String) {
        context.dataStore.edit { it[Keys.COLOR_PRINTER_NAME] = name }
    }

    suspend fun setPrinterSettings(bwName: String, bwNotes: String, colorName: String, colorNotes: String) {
        context.dataStore.edit {
            it[Keys.BW_PRINTER_NAME] = bwName
            it[Keys.BW_PRINTER_NOTES] = bwNotes
            it[Keys.COLOR_PRINTER_NAME] = colorName
            it[Keys.COLOR_PRINTER_NOTES] = colorNotes
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GUEST_MODE] = enabled }
    }

    suspend fun saveLocalShop(shop: Shop) {
        context.dataStore.edit { it[Keys.LOCAL_SHOP_JSON] = encodeShop(shop) }
    }

    suspend fun saveLocalOrders(orders: List<PrintOrder>) {
        context.dataStore.edit { it[Keys.LOCAL_ORDERS_JSON] = encodeOrders(orders) }
    }

    suspend fun clearLocalData() {
        context.dataStore.edit {
            it.remove(Keys.LOCAL_SHOP_JSON)
            it.remove(Keys.LOCAL_ORDERS_JSON)
        }
    }

    private fun encodeShop(shop: Shop): String = JSONObject().apply {
        put("id", shop.id)
        put("ownerId", shop.ownerId)
        put("slug", shop.slug)
        put("name", shop.name)
        put("phone", shop.phone)
        put("location", shop.location)
        put("currency", shop.currency)
        put("logoUrl", shop.logoUrl ?: "")
        put("workingHours", shop.workingHours)
        put("acceptingOrders", shop.acceptingOrders)
        put("priceBwSingle", shop.priceBwSingle)
        put("priceBwDouble", shop.priceBwDouble)
        put("priceColorSingle", shop.priceColorSingle)
        put("priceColorDouble", shop.priceColorDouble)
        put("priceBinding", shop.priceBinding)
        put("nextOrderNumber", shop.nextOrderNumber)
    }.toString()

    private fun decodeShop(raw: String): Shop? = try {
        val obj = JSONObject(raw)
        Shop(
            id = obj.optString("id", "local_shop"),
            ownerId = obj.optString("ownerId", "guest"),
            slug = obj.optString("slug", "maktabati"),
            name = obj.optString("name", "مكتبتي"),
            phone = obj.optString("phone", ""),
            location = obj.optString("location", ""),
            currency = obj.optString("currency", "د.ع"),
            logoUrl = obj.optString("logoUrl", "").takeIf { it.isNotBlank() },
            workingHours = obj.optString("workingHours", "08:00 ص - 06:00 م"),
            acceptingOrders = obj.optBoolean("acceptingOrders", true),
            priceBwSingle = obj.optDouble("priceBwSingle", 50.0),
            priceBwDouble = obj.optDouble("priceBwDouble", 75.0),
            priceColorSingle = obj.optDouble("priceColorSingle", 150.0),
            priceColorDouble = obj.optDouble("priceColorDouble", 250.0),
            priceBinding = obj.optDouble("priceBinding", 1000.0),
            nextOrderNumber = obj.optLong("nextOrderNumber", 1L)
        )
    } catch (_: Exception) {
        null
    }

    private fun encodeOrders(orders: List<PrintOrder>): String {
        val arr = JSONArray()
        orders.forEach { o ->
            arr.put(JSONObject().apply {
                put("id", o.id)
                put("shopId", o.shopId)
                put("ownerId", o.ownerId)
                put("orderNumber", o.orderNumber)
                put("customerName", o.customerName)
                put("customerPhone", o.customerPhone)
                put("fileName", o.fileName)
                put("fileUrl", o.fileUrl)
                put("fileType", o.fileType)
                put("fileSizeBytes", o.fileSizeBytes)
                put("pageCount", o.pageCount)
                put("colorMode", o.colorMode)
                put("duplexMode", o.duplexMode)
                put("copies", o.copies)
                put("binding", o.binding)
                put("pageRange", o.pageRange ?: "")
                put("notes", o.notes ?: "")
                put("totalPrice", o.totalPrice)
                put("status", o.status)
            })
        }
        return arr.toString()
    }

    private fun decodeOrders(raw: String): List<PrintOrder> = try {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            PrintOrder(
                id = o.optString("id"),
                shopId = o.optString("shopId"),
                ownerId = o.optString("ownerId"),
                orderNumber = o.optLong("orderNumber", 1L),
                customerName = o.optString("customerName"),
                customerPhone = o.optString("customerPhone"),
                fileName = o.optString("fileName"),
                fileUrl = o.optString("fileUrl"),
                fileType = o.optString("fileType", "pdf"),
                fileSizeBytes = o.optLong("fileSizeBytes", 1024L),
                pageCount = o.optLong("pageCount", 1L),
                colorMode = o.optString("colorMode", "bw"),
                duplexMode = o.optString("duplexMode", "single"),
                copies = o.optLong("copies", 1L),
                binding = o.optBoolean("binding", false),
                pageRange = o.optString("pageRange", "").takeIf { it.isNotBlank() },
                notes = o.optString("notes", "").takeIf { it.isNotBlank() },
                totalPrice = o.optDouble("totalPrice", 0.0),
                status = o.optString("status", OrderStatus.RECEIVED.wireValue)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
