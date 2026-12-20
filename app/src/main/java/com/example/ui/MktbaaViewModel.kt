package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.AppSettingsStore
import com.example.data.AppUpdateInfo
import com.example.data.DiscoveredPrinter
import com.example.data.OrderStatus
import com.example.data.PrintOrder
import com.example.data.Shop
import com.example.data.ShopRepository
import com.example.data.UiState
import com.example.printing.QrAndPrintHelper
import com.example.ui.components.SoundHapticEngine
import com.example.update.AppUpdateChecker
import com.example.update.UpdateDownloadState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Date
import java.util.UUID

enum class MainTab(val title: String) {
    QR_CODE("الباركود"),
    PRINTERS("الطابعات"),
    ORDERS("الطلبات"),
    PRICING_STATS("الأسعار"),
    SETTINGS("الإعدادات")
}

class MktbaaViewModel(
    private val appContext: Context,
    private val shopRepository: ShopRepository?,
    private val settingsStore: AppSettingsStore,
    private val currentUserId: String?,
    private val isGuestMode: Boolean
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val isOnline: StateFlow<Boolean> = observeConnectivity(appContext)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    private val _justCreatedShop = MutableStateFlow<Shop?>(null)

    private val _isCreatingShop = MutableStateFlow(false)
    val isCreatingShop: StateFlow<Boolean> = _isCreatingShop.asStateFlow()

    private val _shopSetupError = MutableStateFlow<String?>(null)
    val shopSetupError: StateFlow<String?> = _shopSetupError.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val observedShopState: Flow<UiState<Shop?>> = if (!isGuestMode && shopRepository != null && !currentUserId.isNullOrBlank()) {
        shopRepository.observeMyShop(currentUserId)
            .map<Shop?, UiState<Shop?>> { shop ->
                if (shop != null) {
                    _justCreatedShop.value = null
                }
                UiState.Success(shop)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "تعذر تحميل بيانات المكتبة"))
            }
    } else {
        settingsStore.localShopFlow
            .map<Shop?, UiState<Shop?>> { UiState.Success(it) }
    }

    val shopState: StateFlow<UiState<Shop?>> = combine(observedShopState, _justCreatedShop) { remote, localCreated ->
        when (remote) {
            is UiState.Success -> {
                if (remote.data != null) remote
                else if (localCreated != null) UiState.Success(localCreated)
                else remote
            }
            else -> if (localCreated != null) UiState.Success(localCreated) else remote
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private var previousOrderCount = -1

    @OptIn(ExperimentalCoroutinesApi::class)
    val ordersState: StateFlow<UiState<List<PrintOrder>>> = if (!isGuestMode && shopRepository != null && !currentUserId.isNullOrBlank()) {
        shopState
            .flatMapLatest { state ->
                val shop = (state as? UiState.Success)?.data
                if (shop == null) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    shopRepository.observeOrders(shop.id, currentUserId)
                        .map<List<PrintOrder>, UiState<List<PrintOrder>>> { list ->
                            if (previousOrderCount >= 0 && list.size > previousOrderCount && preferences.value.orderAlertsEnabled) {
                                SoundHapticEngine.triggerNewOrderAlert(appContext)
                            }
                            previousOrderCount = list.size
                            UiState.Success(list)
                        }
                        .catch { error ->
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            emit(UiState.Error((fsError ?: error).localizedMessage ?: "تعذر تحميل الطلبات"))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    } else {
        settingsStore.localOrdersFlow
            .map<List<PrintOrder>, UiState<List<PrintOrder>>> { list ->
                if (previousOrderCount >= 0 && list.size > previousOrderCount && preferences.value.orderAlertsEnabled) {
                    SoundHapticEngine.triggerNewOrderAlert(appContext)
                }
                previousOrderCount = list.size
                UiState.Success(list)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    private val _selectedTab = MutableStateFlow(MainTab.ORDERS)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _celebrationBanner = MutableStateFlow<String?>(null)
    val celebrationBanner: StateFlow<String?> = _celebrationBanner.asStateFlow()

    private val _discoveredPrinters = MutableStateFlow<List<DiscoveredPrinter>>(emptyList())
    val discoveredPrinters: StateFlow<List<DiscoveredPrinter>> = _discoveredPrinters.asStateFlow()

    private val _isScanningPrinters = MutableStateFlow(false)
    val isScanningPrinters: StateFlow<Boolean> = _isScanningPrinters.asStateFlow()
    private var printerScanJob: Job? = null

    private val _updateState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateState: StateFlow<UpdateDownloadState> = _updateState.asStateFlow()
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                SoundHapticEngine.soundEnabled = prefs.soundEnabled
                SoundHapticEngine.hapticsEnabled = prefs.hapticsEnabled
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun dismissCelebration() {
        _celebrationBanner.value = null
    }

    fun createShop(name: String, phone: String, location: String, currency: String, slugInput: String, logoUrl: String?) {
        if (_isCreatingShop.value) return
        _isCreatingShop.value = true
        _shopSetupError.value = null
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.createShop(name, phone, location, currency, slugInput, logoUrl)
                    .onSuccess { createdShop ->
                        _justCreatedShop.value = createdShop
                        _isCreatingShop.value = false
                        _shopSetupError.value = null
                        SoundHapticEngine.triggerSuccess(context = appContext)
                        _selectedTab.value = MainTab.QR_CODE
                        _celebrationBanner.value = "تم إنشاء مكتبتك وتوليد الباركود بنجاح!"
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "فشل إنشاء المكتبة، يرجى المحاولة مجدداً"
                        _isCreatingShop.value = false
                        _shopSetupError.value = msg
                        _statusMessage.value = msg
                    }
            } else {
                val slug = ShopRepository.sanitizeSlug(slugInput.ifBlank { name })
                val localShop = Shop(
                    id = "local_shop",
                    ownerId = "guest",
                    slug = slug,
                    name = name.trim().ifBlank { "مكتبتي" },
                    phone = phone.trim().ifBlank { "07700000000" },
                    location = location.trim().ifBlank { "الحرم الجامعي" },
                    currency = currency.trim().ifBlank { "د.ع" },
                    logoUrl = logoUrl?.takeIf { it.isNotBlank() },
                    workingHours = "يومياً 8:00 ص – 6:00 م",
                    priceBwSingle = 100.0,
                    priceBwDouble = 150.0,
                    priceColorSingle = 250.0,
                    priceColorDouble = 400.0,
                    priceBinding = 1000.0,
                    nextOrderNumber = 1L
                )
                settingsStore.saveLocalShop(localShop)
                _justCreatedShop.value = localShop
                _isCreatingShop.value = false
                SoundHapticEngine.triggerSuccess(context = appContext)
                _selectedTab.value = MainTab.QR_CODE
                _celebrationBanner.value = "تم تجهيز مكتبتك وتوليد الباركود!"
            }
        }
    }

    fun updateShopProfile(
        shop: Shop,
        name: String,
        phone: String,
        location: String,
        logoUrl: String?,
        currency: String = shop.currency
    ) {
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.updateShopProfile(shop, name, phone, location, logoUrl, currency)
                    .onSuccess {
                        SoundHapticEngine.triggerSuccess(context = appContext)
                        _statusMessage.value = "تم حفظ بيانات المكتبة بنجاح"
                    }
                    .onFailure {
                        _statusMessage.value = it.localizedMessage ?: "تعذر حفظ بيانات المكتبة"
                    }
            } else {
                settingsStore.saveLocalShop(
                    shop.copy(
                        name = name.trim().ifBlank { shop.name },
                        phone = phone.trim().ifBlank { shop.phone },
                        location = location.trim().ifBlank { shop.location },
                        currency = currency.trim().ifBlank { shop.currency },
                        logoUrl = logoUrl?.takeIf { it.isNotBlank() } ?: shop.logoUrl
                    )
                )
                SoundHapticEngine.triggerSuccess(context = appContext)
                _statusMessage.value = "تم حفظ بيانات المكتبة محلياً"
            }
        }
    }

    fun advanceOrderStatus(shop: Shop, order: PrintOrder, targetStatus: OrderStatus) {
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.updateOrderStatus(shop.id, shop.ownerId, order.id, targetStatus)
                    .onSuccess {
                        if (targetStatus == OrderStatus.READY) {
                            SoundHapticEngine.triggerSuccess(context = appContext)
                            _celebrationBanner.value = "طلب #${order.orderNumber} أصبح جاهزاً للاستلام!"
                        }
                    }
                    .onFailure {
                        _statusMessage.value = it.localizedMessage ?: "تعذر تحديث حالة الطلب"
                    }
            } else {
                val current = (ordersState.value as? UiState.Success)?.data.orEmpty()
                val updated = current.map {
                    if (it.id == order.id) it.copy(status = targetStatus.wireValue, updatedAt = Timestamp(Date()))
                    else it
                }
                settingsStore.saveLocalOrders(updated)
                if (targetStatus == OrderStatus.READY) {
                    SoundHapticEngine.triggerSuccess(context = appContext)
                    _celebrationBanner.value = "طلب #${order.orderNumber} أصبح جاهزاً للاستلام!"
                }
            }
        }
    }

    fun createWalkInOrder(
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
    ) {
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.addWalkInOrder(
                    shop, customerName, customerPhone, fileName,
                    pageCount, colorMode, duplexMode, copies, binding, notes
                ).onSuccess {
                    SoundHapticEngine.triggerNewOrderAlert(appContext)
                    _statusMessage.value = "تمت إضافة الطلب الجديد بنجاح"
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر إضافة الطلب"
                }
            } else {
                val orderNum = shop.nextOrderNumber
                val resolvedName = fileName.ifBlank { "ملخص_محاضرات.pdf" }
                val newOrder = PrintOrder(
                    id = "ord_${UUID.randomUUID().toString().take(12)}",
                    shopId = shop.id,
                    ownerId = shop.ownerId,
                    orderNumber = orderNum,
                    customerName = customerName.ifBlank { "طالب جامعي" },
                    customerPhone = customerPhone.ifBlank { "07700000000" },
                    fileName = resolvedName,
                    fileUrl = "local://walkin",
                    fileType = ShopRepository.detectFileType(resolvedName),
                    fileSizeBytes = 420_000L,
                    pageCount = pageCount.toLong(),
                    colorMode = colorMode,
                    duplexMode = duplexMode,
                    copies = copies.toLong(),
                    binding = binding,
                    notes = notes?.takeIf { it.isNotBlank() },
                    totalPrice = shop.computeTotalPrice(pageCount, colorMode, duplexMode, copies, binding),
                    status = OrderStatus.RECEIVED.wireValue,
                    createdAt = Timestamp(Date()),
                    updatedAt = Timestamp(Date())
                )
                val current = (ordersState.value as? UiState.Success)?.data.orEmpty()
                settingsStore.saveLocalOrders(listOf(newOrder) + current)
                settingsStore.saveLocalShop(shop.copy(nextOrderNumber = orderNum + 1))
                SoundHapticEngine.triggerNewOrderAlert(appContext)
                _statusMessage.value = "تمت إضافة الطلب #$orderNum"
            }
        }
    }

    fun resetOrdersAndSequence(shop: Shop) {
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.resetOrdersAndSequence(shop)
                    .onSuccess {
                        previousOrderCount = 0
                        SoundHapticEngine.triggerSuccess(context = appContext)
                        _statusMessage.value = "تم تصفير الطلبات وإعادة التسلسل إلى #1"
                    }
                    .onFailure {
                        _statusMessage.value = it.localizedMessage ?: "تعذر تصفير الطلبات"
                    }
            } else {
                previousOrderCount = 0
                settingsStore.saveLocalOrders(emptyList())
                settingsStore.saveLocalShop(shop.copy(nextOrderNumber = 1L))
                SoundHapticEngine.triggerSuccess(context = appContext)
                _statusMessage.value = "تم تصفير الطلبات وإعادة التسلسل إلى #1"
            }
        }
    }

    fun updatePricingAndShopSettings(
        shop: Shop,
        workingHours: String,
        acceptingOrders: Boolean,
        priceBwSingle: Double,
        priceBwDouble: Double,
        priceColorSingle: Double,
        priceColorDouble: Double,
        priceBinding: Double
    ) {
        viewModelScope.launch {
            if (!isGuestMode && shopRepository != null) {
                shopRepository.updatePricingAndSettings(
                    shop, workingHours, acceptingOrders,
                    priceBwSingle, priceBwDouble, priceColorSingle, priceColorDouble, priceBinding
                ).onSuccess {
                    SoundHapticEngine.triggerSuccess(context = appContext)
                    _statusMessage.value = "تم حفظ الأسعار والإعدادات بنجاح"
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر حفظ التعديلات"
                }
            } else {
                settingsStore.saveLocalShop(
                    shop.copy(
                        workingHours = workingHours,
                        acceptingOrders = acceptingOrders,
                        priceBwSingle = priceBwSingle,
                        priceBwDouble = priceBwDouble,
                        priceColorSingle = priceColorSingle,
                        priceColorDouble = priceColorDouble,
                        priceBinding = priceBinding
                    )
                )
                SoundHapticEngine.triggerSuccess(context = appContext)
                _statusMessage.value = "تم حفظ الأسعار والإعدادات محلياً"
            }
        }
    }

    private var isPrintingOrder = false

    fun printOrder(activityContext: Context, order: PrintOrder, shopName: String, currency: String = "د.ع") {
        if (isPrintingOrder) return
        isPrintingOrder = true
        viewModelScope.launch {
            try {
                _statusMessage.value = "جاري تجهيز الطلب #${order.orderNumber} للطباعة..."
                QrAndPrintHelper.printOrderDocument(
                    context = activityContext,
                    order = order,
                    shopName = shopName,
                    currency = currency,
                    onError = { err -> _statusMessage.value = err }
                )
            } catch (_: Throwable) {
                _statusMessage.value = "تعذر فتح خدمة الطباعة على هذا الجهاز"
            } finally {
                isPrintingOrder = false
            }
        }
    }

    fun scanForPrinters() {
        printerScanJob?.cancel()
        _isScanningPrinters.value = true
        printerScanJob = viewModelScope.launch {
            QrAndPrintHelper.observeNearbyPrinters(appContext).collect { list ->
                _discoveredPrinters.value = list
            }
        }
    }

    fun stopPrinterScan() {
        printerScanJob?.cancel()
        _isScanningPrinters.value = false
    }

    fun setGlassOpacity(value: Float) = viewModelScope.launch { settingsStore.setGlassOpacity(value) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setSoundEnabled(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setHapticsEnabled(enabled) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoCheckUpdates(enabled) }
    fun setOrderAlertsEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setOrderAlertsEnabled(enabled) }
    fun setBwPrinterName(name: String) = viewModelScope.launch { settingsStore.setBwPrinterName(name) }
    fun setColorPrinterName(name: String) = viewModelScope.launch { settingsStore.setColorPrinterName(name) }
    fun setPrinterSettings(bwName: String, bwNotes: String, colorName: String, colorNotes: String) =
        viewModelScope.launch {
            settingsStore.setPrinterSettings(bwName.trim(), bwNotes.trim(), colorName.trim(), colorNotes.trim())
            SoundHapticEngine.triggerSuccess(context = appContext)
            _statusMessage.value = "تم حفظ إعدادات الطابعات بنجاح"
        }

    fun checkForUpdates(silentIfUpToDate: Boolean = false) {
        viewModelScope.launch {
            _updateState.value = UpdateDownloadState.Checking
            AppUpdateChecker.checkForUpdates()
                .onSuccess { info ->
                    if (info != null) {
                        _updateState.value = UpdateDownloadState.Available(info)
                    } else if (silentIfUpToDate) {
                        _updateState.value = UpdateDownloadState.Idle
                    } else {
                        _updateState.value = UpdateDownloadState.UpToDate
                    }
                }
                .onFailure { err ->
                    _updateState.value = if (silentIfUpToDate) {
                        UpdateDownloadState.Idle
                    } else {
                        UpdateDownloadState.Error(err.localizedMessage ?: "فشل التحقق من التحديثات")
                    }
                }
        }
    }

    fun startUpdateDownload(info: AppUpdateInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.value = UpdateDownloadState.Downloading(
                info = info,
                progress = 0f,
                downloadedMb = 0.0,
                totalMb = info.apkSizeMb.toDoubleOrNull() ?: 0.0
            )
            AppUpdateChecker.downloadAndVerifyApk(appContext, info) { progress, downloadedMb, totalMb ->
                _updateState.value = UpdateDownloadState.Downloading(
                    info = info,
                    progress = progress,
                    downloadedMb = downloadedMb,
                    totalMb = totalMb
                )
            }.onSuccess { apkFile ->
                SoundHapticEngine.triggerSuccess(context = appContext)
                _updateState.value = UpdateDownloadState.ReadyToInstall(info, apkFile)
            }.onFailure { err ->
                _updateState.value = UpdateDownloadState.Error(
                    message = err.localizedMessage ?: "فشل تنزيل التحديث",
                    info = info
                )
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        _updateState.value = UpdateDownloadState.Idle
    }

    fun dismissUpdateModal() {
        downloadJob?.cancel()
        _updateState.value = UpdateDownloadState.Idle
    }

    fun installDownloadedApk(file: File) {
        if (!AppUpdateChecker.canInstallPackages(appContext)) {
            val opened = AppUpdateChecker.openUnknownSourcesSettings(appContext)
            _statusMessage.value = if (opened) {
                "يرجى السماح بتثبيت التطبيقات من هذا المصدر ثم إعادة المحاولة"
            } else {
                "تعذر فتح إعدادات التثبيت، يرجى تفعيل الإذن يدوياً من إعدادات الهاتف"
            }
            return
        }
        if (!AppUpdateChecker.launchApkInstaller(appContext, file)) {
            _statusMessage.value = "تعذر فتح مثبّت الحزم"
        }
    }

    fun resetLocalData() {
        viewModelScope.launch {
            previousOrderCount = -1
            _justCreatedShop.value = null
            settingsStore.clearLocalData()
            _statusMessage.value = "تم مسح البيانات المحلية بنجاح"
        }
    }

    private fun observeConnectivity(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            awaitClose {}
            return@callbackFlow
        }
        fun currentOnline(): Boolean {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(currentOnline())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(currentOnline()) }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(req, callback)
        } catch (_: Exception) {
        }
        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        suspend fun compressLogoToDataUrl(context: Context, uri: Uri): String? =
            withContext(Dispatchers.IO) {
                var decoded: Bitmap? = null
                var scaled: Bitmap? = null
                try {
                    val appCtx = context.applicationContext
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    } ?: return@withContext null

                    val maxDim = 160
                    var sampleSize = 1
                    val srcW = bounds.outWidth
                    val srcH = bounds.outHeight
                    if (srcW <= 0 || srcH <= 0) return@withContext null
                    while ((srcW / sampleSize) > maxDim * 2 && (srcH / sampleSize) > maxDim * 2) {
                        sampleSize *= 2
                    }

                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    decoded = appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: return@withContext null

                    val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    scaled = if (decoded.width == targetW && decoded.height == targetH) {
                        decoded
                    } else {
                        Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                    }

                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                    val bytes = out.toByteArray()
                    if (bytes.isEmpty() || bytes.size > 85_000) null
                    else "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                } catch (_: Throwable) {
                    null
                } finally {
                    if (scaled != null && scaled !== decoded && !scaled.isRecycled) {
                        scaled.recycle()
                    }
                    if (decoded != null && !decoded.isRecycled) {
                        decoded.recycle()
                    }
                }
            }
    }
}

