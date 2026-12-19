package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(
    val wireValue: String,
    val arabicLabel: String,
    val stepIndex: Int
) {
    RECEIVED("received", "وصل الملف", 0),
    PRINTING("printing", "على الماكينة", 1),
    READY("ready", "جاهز للاستلام", 2),
    PICKED_UP("picked_up", "تم الاستلام", 3);

    fun nextStatus(): OrderStatus? = when (this) {
        RECEIVED -> PRINTING
        PRINTING -> READY
        READY -> PICKED_UP
        PICKED_UP -> null
    }

    companion object {
        fun fromWire(raw: String?): OrderStatus =
            entries.firstOrNull { it.wireValue == raw } ?: RECEIVED
    }
}

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val slug: String = "",
    val name: String = "",
    val phone: String = "",
    val location: String = "",
    val currency: String = "د.ع",
    val logoUrl: String? = null,
    val workingHours: String = "08:00 ص - 06:00 م",
    val acceptingOrders: Boolean = true,
    val priceBwSingle: Double = 50.0,
    val priceBwDouble: Double = 75.0,
    val priceColorSingle: Double = 150.0,
    val priceColorDouble: Double = 250.0,
    val priceBinding: Double = 1000.0,
    val nextOrderNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun customerPortalUrl(): String =
        "https://k9rde.github.io/mktbaa/m/?shop=$slug"

    fun computeTotalPrice(
        pageCount: Int,
        colorMode: String,
        duplexMode: String,
        copies: Int,
        binding: Boolean
    ): Double {
        val perPage = when {
            colorMode == "color" && duplexMode == "double" -> priceColorDouble
            colorMode == "color" -> priceColorSingle
            duplexMode == "double" -> priceBwDouble
            else -> priceBwSingle
        }
        val printCost = pageCount.coerceAtLeast(1) * perPage * copies.coerceAtLeast(1)
        val bindCost = if (binding) priceBinding * copies.coerceAtLeast(1) else 0.0
        return printCost + bindCost
    }
}

@Keep
@IgnoreExtraProperties
data class PrintOrder(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerId: String = "",
    val orderNumber: Long = 1L,
    val customerName: String = "",
    val customerPhone: String = "",
    val fileName: String = "",
    val fileUrl: String = "",
    val fileType: String = "pdf",
    val fileSizeBytes: Long = 0L,
    val pageCount: Long = 1L,
    val colorMode: String = "bw",
    val duplexMode: String = "single",
    val copies: Long = 1L,
    val binding: Boolean = false,
    val pageRange: String? = null,
    val notes: String? = null,
    val totalPrice: Double = 0.0,
    val status: String = OrderStatus.RECEIVED.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
) {
    val orderStatus: OrderStatus
        get() = OrderStatus.fromWire(status)

    val isColor: Boolean
        get() = colorMode == "color"

    val isDuplex: Boolean
        get() = duplexMode == "double"
}

@Keep
data class DiscoveredPrinter(
    val id: String = "",
    val name: String = "",
    val connectionType: String = "Wi-Fi",
    val address: String = ""
)

@Keep
data class AppUpdateInfo(
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val releaseDate: String = "",
    val apkSizeMb: String = "0.0",
    val apkUrl: String = "",
    val releaseNotes: List<String> = emptyList()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
