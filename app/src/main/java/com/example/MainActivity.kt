package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.AppSettingsStore
import com.example.data.ShopRepository
import com.example.data.UiState
import com.example.data.createConfiguredFirestore
import com.example.data.hasConfiguredFirebase
import com.example.ui.MainTab
import com.example.ui.MktbaaViewModel
import com.example.ui.components.CelebrationParticlesOverlay
import com.example.ui.components.CrashRecoveryHandler
import com.example.ui.components.CrashRecoveryScreen
import com.example.ui.components.DarkLiquidGlassBackground
import com.example.ui.components.GlassShimmerCard
import com.example.ui.components.SoundHapticEngine
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LiveUpdateModal
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PricingStatsScreen
import com.example.ui.screens.PrinterScreen
import com.example.ui.screens.QrCodeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopSetupScreen
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DeepCanvasBottom
import com.example.ui.theme.LocalGlassOpacity
import com.example.ui.theme.MktbaaTheme
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        CrashRecoveryHandler.install(this)

        setContent {
            val context = LocalContext.current
            val settingsStore = remember(context) { AppSettingsStore(context.applicationContext) }
            val prefs by settingsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
            var crashMessage by remember { mutableStateOf(CrashRecoveryHandler.consumeLastCrash(context)) }

            MktbaaTheme(glassOpacity = prefs.glassOpacity) {
                if (crashMessage != null) {
                    CrashRecoveryScreen(
                        errorSummary = crashMessage!!,
                        onRestart = { CrashRecoveryHandler.restartApp(context) },
                        onDismiss = { crashMessage = null }
                    )
                } else {
                    MktbaaRootApp(settingsStore = settingsStore, prefs = prefs)
                }
            }
        }
    }
}

@Composable
private fun MktbaaRootApp(
    settingsStore: AppSettingsStore,
    prefs: AppPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseAvailable = remember(context) { hasConfiguredFirebase(context) }

    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(if (firebaseAvailable) Firebase.auth.currentUser else null)
    }

    if (firebaseAvailable) {
        DisposableEffect(Unit) {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    val activeUser = currentUser
    val isGuestMode = prefs.guestMode && activeUser == null

    if (activeUser == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = if (firebaseAvailable) Firebase.auth.currentUser else null
            },
            onContinueAsGuest = {
                scope.launch { settingsStore.setGuestMode(true) }
            }
        )
    } else {
        val sessionKey = activeUser?.uid ?: "guest_local"
        key(sessionKey) {
            val viewModel: MktbaaViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = if (activeUser != null) createConfiguredFirestore(app) else null
                        val repo = db?.let { ShopRepository(it) }
                        MktbaaViewModel(
                            appContext = app,
                            shopRepository = repo,
                            settingsStore = settingsStore,
                            currentUserId = activeUser?.uid,
                            isGuestMode = activeUser == null
                        )
                    }
                }
            )
            ShopkeeperShell(
                viewModel = viewModel,
                isGuestMode = activeUser == null,
                userEmail = activeUser?.email,
                onLinkGoogleSuccess = {
                    scope.launch { settingsStore.setGuestMode(false) }
                    currentUser = if (firebaseAvailable) Firebase.auth.currentUser else null
                },
                onSignOut = {
                    scope.launch { settingsStore.setGuestMode(false) }
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun ShopkeeperShell(
    viewModel: MktbaaViewModel,
    isGuestMode: Boolean,
    userEmail: String?,
    onLinkGoogleSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val celebrationBanner by viewModel.celebrationBanner.collectAsStateWithLifecycle()
    val discoveredPrinters by viewModel.discoveredPrinters.collectAsStateWithLifecycle()
    val isScanningPrinters by viewModel.isScanningPrinters.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isCreatingShop by viewModel.isCreatingShop.collectAsStateWithLifecycle()
    val shopSetupError by viewModel.shopSetupError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    LaunchedEffect(prefs.autoCheckUpdates) {
        if (prefs.autoCheckUpdates) {
            viewModel.checkForUpdates(silentIfUpToDate = true)
        }
    }

    if (selectedTab != MainTab.ORDERS) {
        BackHandler { viewModel.selectTab(MainTab.ORDERS) }
    }

    when (val s = shopState) {
        UiState.Loading -> {
            DarkLiquidGlassBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassShimmerCard()
                    GlassShimmerCard()
                }
            }
        }

        is UiState.Error -> {
            DarkLiquidGlassBackground {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(text = s.message, color = TextPrimary)
                }
            }
        }

        is UiState.Success -> {
            val shop = s.data
            if (shop == null) {
                ShopSetupScreen(
                    isCreating = isCreatingShop,
                    errorMessage = shopSetupError,
                    onCreateShop = viewModel::createShop
                )
            } else {
                DarkLiquidGlassBackground {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 700.dp

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (isWide) {
                                GlassNavigationRail(
                                    selectedTab = selectedTab,
                                    onSelectTab = viewModel::selectTab
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .statusBarsPadding(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 860.dp)
                                        .fillMaxSize()
                                ) {
                                    when (selectedTab) {
                                        MainTab.ORDERS -> OrdersScreen(
                                            shop = shop,
                                            ordersState = ordersState,
                                            isOnline = isOnline,
                                            onAdvanceStatus = { order, next ->
                                                viewModel.advanceOrderStatus(shop, order, next)
                                            },
                                            onPrintOrder = { order ->
                                                viewModel.printOrder(order, shop.name)
                                            },
                                            onAddWalkInOrder = { name, phone, file, pages, color, duplex, copies, binding, notes ->
                                                viewModel.createWalkInOrder(
                                                    shop, name, phone, file, pages, color, duplex, copies, binding, notes
                                                )
                                            },
                                            onResetOrders = {
                                                viewModel.resetOrdersAndSequence(shop)
                                            }
                                        )

                                        MainTab.QR_CODE -> QrCodeScreen(
                                            shop = shop,
                                            onShowMessage = viewModel::showMessage
                                        )

                                        MainTab.PRINTERS -> PrinterScreen(
                                            shop = shop,
                                            preferences = prefs,
                                            discoveredPrinters = discoveredPrinters,
                                            isScanning = isScanningPrinters,
                                            onStartScan = viewModel::scanForPrinters,
                                            onStopScan = viewModel::stopPrinterScan,
                                            onSetBwPrinter = viewModel::setBwPrinterName,
                                            onSetColorPrinter = viewModel::setColorPrinterName,
                                            onShowMessage = viewModel::showMessage
                                        )

                                        MainTab.PRICING_STATS -> PricingStatsScreen(
                                            shop = shop,
                                            ordersState = ordersState,
                                            onSaveSettings = { hours, accepting, bwS, bwD, cS, cD, bind ->
                                                viewModel.updatePricingAndShopSettings(
                                                    shop, hours, accepting, bwS, bwD, cS, cD, bind
                                                )
                                            }
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            preferences = prefs,
                                            isGuestMode = isGuestMode,
                                            userEmail = userEmail,
                                            onGlassOpacityChange = viewModel::setGlassOpacity,
                                            onSoundToggle = viewModel::setSoundEnabled,
                                            onHapticsToggle = viewModel::setHapticsEnabled,
                                            onAutoUpdateToggle = viewModel::setAutoCheckUpdates,
                                            onOrderAlertsToggle = viewModel::setOrderAlertsEnabled,
                                            onCheckUpdates = { viewModel.checkForUpdates(silentIfUpToDate = false) },
                                            onLinkGoogleSuccess = onLinkGoogleSuccess,
                                            onSignOut = onSignOut,
                                            onResetLocalData = viewModel::resetLocalData,
                                            onShowMessage = viewModel::showMessage
                                        )
                                    }
                                }

                                if (!isWide) {
                                    val activeOrdersCount = (ordersState as? UiState.Success)?.data
                                        ?.count { it.orderStatus != com.example.data.OrderStatus.PICKED_UP }
                                        ?: 0
                                    FloatingGlassBottomBar(
                                        selectedTab = selectedTab,
                                        pendingOrdersCount = activeOrdersCount,
                                        onSelectTab = viewModel::selectTab,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .navigationBarsPadding()
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }

                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = if (isWide) 16.dp else 94.dp)
                                )
                            }
                        }

                        CelebrationParticlesOverlay(
                            visible = celebrationBanner != null,
                            bannerText = celebrationBanner.orEmpty(),
                            onDismiss = viewModel::dismissCelebration
                        )

                        LiveUpdateModal(
                            state = updateState,
                            onStartDownload = viewModel::startUpdateDownload,
                            onCancelDownload = viewModel::cancelUpdateDownload,
                            onInstallApk = viewModel::installDownloadedApk,
                            onDismiss = viewModel::dismissUpdateModal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    selectedTab: MainTab,
    pendingOrdersCount: Int,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val opacity = LocalGlassOpacity.current
    val view = LocalView.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(34.dp),
        color = SurfaceElevated.copy(alpha = (opacity + 0.36f).coerceIn(0.68f, 0.92f)),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.28f), SkyAccent.copy(alpha = 0.40f), Color.White.copy(alpha = 0.14f))
            )
        ),
        shadowElevation = 20.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val icon = tabIcon(tab)
                val isCenterQr = tab == MainTab.QR_CODE
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (selected && !isCenterQr) {
                                Brush.verticalGradient(
                                    listOf(SkyAccent.copy(alpha = 0.20f), TealAccent.copy(alpha = 0.10f))
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = androidx.compose.material3.ripple(color = SkyAccent),
                            onClick = {
                                SoundHapticEngine.triggerClick(view)
                                onSelectTab(tab)
                            }
                        )
                        .padding(vertical = 6.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isCenterQr) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Brush.linearGradient(listOf(SkyAccent, TealAccent))
                                    else Brush.linearGradient(listOf(SkyAccent.copy(alpha = 0.20f), TealAccent.copy(alpha = 0.16f)))
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.45f) else SkyAccent.copy(alpha = 0.55f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.title,
                                tint = if (selected) DarkOnAccent else SkyAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.title,
                                tint = if (selected) SkyAccent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).size(22.dp)
                            )
                            if (tab == MainTab.ORDERS && pendingOrdersCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(SkyAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (pendingOrdersCount > 9) "9+" else "$pendingOrdersCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkOnAccent
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) SkyAccent else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassNavigationRail(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationRail(
        containerColor = SurfaceElevated.copy(alpha = 0.86f),
        contentColor = TextPrimary,
        modifier = Modifier.statusBarsPadding().navigationBarsPadding()
    ) {
        Spacer(Modifier.height(16.dp))
        MainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.title) },
                label = { Text(tab.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = DarkOnAccent,
                    selectedTextColor = SkyAccent,
                    indicatorColor = SkyAccent,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.ORDERS -> Icons.Rounded.ReceiptLong
    MainTab.QR_CODE -> Icons.Rounded.QrCode2
    MainTab.PRINTERS -> Icons.Rounded.Print
    MainTab.PRICING_STATS -> Icons.Rounded.Analytics
    MainTab.SETTINGS -> Icons.Rounded.Settings
}
