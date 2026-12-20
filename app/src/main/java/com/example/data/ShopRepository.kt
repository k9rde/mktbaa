package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class ShopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً")

    fun observeMyShop(ownerId: String): Flow<Shop?> = flow {
        val uid = requireUserId()
        check(uid == ownerId) { "Owner mismatch" }
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("ownerId", ownerId)
                .limit(1)
                .snapshots()
                .map { snap ->
                    snap.documents.firstOrNull()?.toObject(
                        Shop::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(shopId: String, ownerId: String): Flow<List<PrintOrder>> = flow {
        val uid = requireUserId()
        check(uid == ownerId) { "Owner mismatch" }
        val path = "shops/$shopId/orders"
        emitAll(
            db.collection("shops")
                .document(shopId)
                .collection("orders")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PrintOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createShop(
        name: String,
        phone: String,
        location: String,
        currency: String,
        slugInput: String,
        logoUrl: String?
    ): Result<Shop> {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(25)
        val cleanLocation = location.trim().take(150)
        val cleanCurrency = currency.trim().ifBlank { "د.ع" }.take(10)
        val baseSlug = sanitizeSlug(slugInput.ifBlank { cleanName })
        var path = "shops"
        return try {
            val uid = requireUserId()
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم المكتبة" }
            require(cleanPhone.length >= 5) { "يرجى إدخال رقم هاتف صحيح" }
            require(cleanLocation.isNotEmpty()) { "يرجى إدخال موقع المكتبة" }

            // If owner already has a shop, return it instead of forcing re-creation or failing
            val existingShop = db.collection("shops")
                .whereEqualTo("ownerId", uid)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingShop != null) {
                return Result.success(existingShop)
            }

            // Avoid slug collision if another shop already owns baseSlug
            val existingSlugSnap = try {
                db.collection("shop_slugs").document(baseSlug).get().await()
            } catch (_: Exception) {
                null
            }
            val slug = if (existingSlugSnap != null && existingSlugSnap.exists() && existingSlugSnap.getString("ownerId") != uid) {
                "${baseSlug.take(38)}-${uid.take(6).lowercase()}"
            } else {
                baseSlug
            }

            val shopId = "shop_${uid.take(16)}"
            path = "shops/$shopId"
            val shopRef = db.collection("shops").document(shopId)
            val slugRef = db.collection("shop_slugs").document(slug)

            val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120000)

            val shopPayload = mapOf(
                "ownerId" to uid,
                "slug" to slug,
                "name" to cleanName,
                "phone" to cleanPhone,
                "location" to cleanLocation,
                "currency" to cleanCurrency,
                "logoUrl" to cleanLogo,
                "workingHours" to "يومياً 8:00 ص – 6:00 م",
                "acceptingOrders" to true,
                "priceBwSingle" to 100.0,
                "priceBwDouble" to 150.0,
                "priceColorSingle" to 250.0,
                "priceColorDouble" to 400.0,
                "priceBinding" to 1000.0,
                "nextOrderNumber" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val slugPayload = mapOf(
                "shopId" to shopId,
                "ownerId" to uid,
                "slug" to slug,
                "name" to cleanName,
                "location" to cleanLocation,
                "currency" to cleanCurrency,
                "logoUrl" to cleanLogo,
                "workingHours" to "يومياً 8:00 ص – 6:00 م",
                "acceptingOrders" to true,
                "priceBwSingle" to 100.0,
                "priceBwDouble" to 150.0,
                "priceColorSingle" to 250.0,
                "priceColorDouble" to 400.0,
                "priceBinding" to 1000.0,
                "nextOrderNumber" to 1L,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(shopRef, shopPayload)
            batch.set(slugRef, slugPayload)
            batch.commit().await()

            Result.success(
                Shop(
                    id = shopId,
                    ownerId = uid,
                    slug = slug,
                    name = cleanName,
                    phone = cleanPhone,
                    location = cleanLocation,
                    currency = cleanCurrency,
                    logoUrl = cleanLogo,
                    workingHours = "يومياً 8:00 ص – 6:00 م",
                    priceBwSingle = 100.0,
                    priceBwDouble = 150.0,
                    priceColorSingle = 250.0,
                    priceColorDouble = 400.0,
                    priceBinding = 1000.0,
                    nextOrderNumber = 1L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePricingAndSettings(
        shop: Shop,
        workingHours: String,
        acceptingOrders: Boolean,
        priceBwSingle: Double,
        priceBwDouble: Double,
        priceColorSingle: Double,
        priceColorDouble: Double,
        priceBinding: Double
    ): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            check(uid == shop.ownerId) { "غير مصرح بالتعديل" }
            val cleanHours = workingHours.trim().ifBlank { "08:00 ص - 06:00 م" }.take(100)

            val shopUpdates = mapOf(
                "workingHours" to cleanHours,
                "acceptingOrders" to acceptingOrders,
                "priceBwSingle" to priceBwSingle.coerceIn(0.0, 1000000.0),
                "priceBwDouble" to priceBwDouble.coerceIn(0.0, 1000000.0),
                "priceColorSingle" to priceColorSingle.coerceIn(0.0, 1000000.0),
                "priceColorDouble" to priceColorDouble.coerceIn(0.0, 1000000.0),
                "priceBinding" to priceBinding.coerceIn(0.0, 1000000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val slugRef = db.collection("shop_slugs").document(shop.slug)
            val shopRef = db.collection("shops").document(shop.id)
            val slugExists = try {
                slugRef.get().await().exists()
            } catch (_: Exception) {
                false
            }

            val batch = db.batch()
            batch.update(shopRef, shopUpdates)
            if (slugExists) {
                batch.update(slugRef, shopUpdates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(
        shop: Shop,
        name: String,
        phone: String,
        location: String,
        logoUrl: String?,
        currency: String = shop.currency
    ): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            check(uid == shop.ownerId) { "غير مصرح بالتعديل" }
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(25)
            val cleanLocation = location.trim().take(150)
            val cleanCurrency = currency.trim().ifBlank { "د.ع" }.take(10)
            val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120000)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم المكتبة" }
            require(cleanPhone.length >= 5) { "يرجى إدخال رقم هاتف صحيح" }
            require(cleanLocation.isNotEmpty()) { "يرجى إدخال موقع المكتبة" }

            val shopUpdates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "location" to cleanLocation,
                "currency" to cleanCurrency,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val slugUpdates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "location" to cleanLocation,
                "currency" to cleanCurrency,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanLogo != null) {
                shopUpdates["logoUrl"] = cleanLogo
                slugUpdates["logoUrl"] = cleanLogo
            }

            val shopRef = db.collection("shops").document(shop.id)
            val slugRef = db.collection("shop_slugs").document(shop.slug)
            val slugExists = try {
                slugRef.get().await().exists()
            } catch (_: Exception) {
                false
            }
            val batch = db.batch()
            batch.update(shopRef, shopUpdates)
            if (slugExists) {
                batch.update(slugRef, slugUpdates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        shopId: String,
        ownerId: String,
        orderId: String,
        newStatus: OrderStatus
    ): Result<Unit> {
        val path = "shops/$shopId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "غير مصرح بتحديث الطلب" }
            val updates = mapOf(
                "status" to newStatus.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val orderRef = db.collection("shops").document(shopId).collection("orders").document(orderId)
            val statusRef = db.collection("shops").document(shopId).collection("order_status").document(orderId)

            val batch = db.batch()
            batch.update(orderRef, updates)
            batch.update(statusRef, updates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addWalkInOrder(
        shop: Shop,
        customerName: String,
        customerPhone: String,
        fileName: String,
        pageCount: Int,
        colorMode: String,
        duplexMode: String,
        copies: Int,
        binding: Boolean,
        notes: String?
    ): Result<Unit> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "shops/${shop.id}/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == shop.ownerId) { "غير مصرح" }
            val cleanCustomer = customerName.trim().ifBlank { "طالب جامعي" }.take(80)
            val cleanPhone = customerPhone.trim().ifBlank { "07700000000" }.take(25)
            val cleanFile = fileName.trim().ifBlank { "ملف_محاضرة.pdf" }.take(200)
            val total = shop.computeTotalPrice(pageCount, colorMode, duplexMode, copies, binding)
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L))

            val shopRef = db.collection("shops").document(shop.id)
            val slugRef = db.collection("shop_slugs").document(shop.slug)
            val orderRef = shopRef.collection("orders").document(orderId)
            val statusRef = shopRef.collection("order_status").document(orderId)

            db.runTransaction { tx ->
                val shopSnap = tx.get(shopRef)
                val slugSnap = tx.get(slugRef)
                val shopNext = (shopSnap.get("nextOrderNumber") as? Number)?.toLong() ?: shop.nextOrderNumber
                val slugNext = (slugSnap.get("nextOrderNumber") as? Number)?.toLong() ?: 1L
                val orderNum = maxOf(1L, shopNext, slugNext)
                val nextNum = orderNum + 1L

                val orderPayload = mapOf(
                    "shopId" to shop.id,
                    "ownerId" to uid,
                    "orderNumber" to orderNum,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "fileName" to cleanFile,
                    "fileUrl" to "local://walkin/$orderId",
                    "fileType" to detectFileType(cleanFile),
                    "fileSizeBytes" to 512000L,
                    "pageCount" to pageCount.coerceIn(1, 5000).toLong(),
                    "colorMode" to colorMode,
                    "duplexMode" to duplexMode,
                    "copies" to copies.coerceIn(1, 500).toLong(),
                    "binding" to binding,
                    "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(400),
                    "totalPrice" to total,
                    "status" to OrderStatus.RECEIVED.wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt
                ).filterValues { it != null } as Map<String, Any>

                val statusPayload = mapOf(
                    "shopId" to shop.id,
                    "ownerId" to uid,
                    "orderNumber" to orderNum,
                    "fileName" to cleanFile,
                    "totalPrice" to total,
                    "status" to OrderStatus.RECEIVED.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val counterUpdate = mapOf(
                    "nextOrderNumber" to nextNum,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                tx.set(orderRef, orderPayload)
                tx.set(statusRef, statusPayload)
                tx.update(shopRef, counterUpdate)
                if (slugSnap.exists()) {
                    tx.update(slugRef, counterUpdate)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetOrdersAndSequence(shop: Shop): Result<Unit> {
        val path = "shops/${shop.id}/orders"
        return try {
            val uid = requireUserId()
            check(uid == shop.ownerId) { "غير مصرح بتصفير الطلبات" }

            val shopRef = db.collection("shops").document(shop.id)
            val slugRef = db.collection("shop_slugs").document(shop.slug)

            val ordersSnap = shopRef.collection("orders")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
            val statusSnap = shopRef.collection("order_status")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()

            val refsToDelete = ordersSnap.documents.map { it.reference } + statusSnap.documents.map { it.reference }
            for (chunk in refsToDelete.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            val resetUpdate = mapOf(
                "nextOrderNumber" to 1L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val slugExists = slugRef.get().await().exists()
            val resetBatch = db.batch()
            resetBatch.update(shopRef, resetUpdate)
            if (slugExists) {
                resetBatch.update(slugRef, resetUpdate)
            }
            resetBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeSlug(input: String): String {
            val ascii = input.lowercase()
                .replace(Regex("[^a-z0-9\\s-]"), "")
                .trim()
                .replace(Regex("\\s+"), "-")
                .replace(Regex("-+"), "-")
                .trim('-')
            return if (ascii.length >= 2) ascii.take(48) else "shop-${UUID.randomUUID().toString().take(6)}"
        }

        fun detectFileType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "pdf" -> "pdf"
                "doc", "docx", "rtf", "odt" -> "docx"
                "xls", "xlsx", "csv", "ods" -> "excel"
                "ppt", "pptx", "odp" -> "ppt"
                "png", "jpg", "jpeg", "webp", "gif", "heic", "bmp" -> "image"
                else -> "other"
            }
        }
    }
}
