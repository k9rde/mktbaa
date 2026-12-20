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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.draw.shadow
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
import com.example.ui.components.PersistentShopHeaderBar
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
    val activityContext = LocalContext.current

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
                    onBack = {
                        if (!isGuestMode && hasConfiguredFirebase(activityContext)) {
                            Firebase.auth.signOut()
                        }
                        onSignOut()
                    },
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
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 860.dp)
                                        .fillMaxSize()
                                ) {
                                    PersistentShopHeaderBar(
                                        shop = shop,
                                        isOnline = isOnline
                                    )

                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        when (selectedTab) {
                                            MainTab.ORDERS -> OrdersScreen(
                                                shop = shop,
                                                ordersState = ordersState,
                                                isOnline = isOnline,
                                                onAdvanceStatus = { order, next ->
                                                    viewModel.advanceOrderStatus(shop, order, next)
                                                },
                                                onPrintOrder = { order ->
                                                    viewModel.printOrder(activityContext, order, shop.name, shop.currency)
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
                                                onSavePrinterSettings = viewModel::setPrinterSettings,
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
                                                shop = shop,
                                                preferences = prefs,
                                                isGuestMode = isGuestMode,
                                                userEmail = userEmail,
                                                onSaveShopProfile = { name, phone, location, logoUrl ->
                                                    viewModel.updateShopProfile(shop, name, phone, location, logoUrl)
                                                },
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

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(36.dp),
            color = Color(0xFF0A1A2B).copy(alpha = (opacity + 0.42f).coerceIn(0.76f, 0.94f)),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        SkyAccent.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
            ),
            shadowElevation = 22.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val isCenterOrders = tab == MainTab.ORDERS
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(color = SkyAccent),
                                onClick = {
                                    SoundHapticEngine.triggerClick(view)
                                    onSelectTab(tab)
                                }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isCenterOrders) {
                            Spacer(Modifier.height(30.dp))
                        } else {
                            Icon(
                                imageVector = tabIcon(tab),
                                contentDescription = tab.title,
                                tint = if (selected) SkyAccent else TextSecondary.copy(alpha = 0.78f),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) SkyAccent else TextSecondary.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Elevated center circular glowing button for Orders (matching screenshots)
        val ordersSelected = selectedTab == MainTab.ORDERS
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(58.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = SkyAccent.copy(alpha = 0.58f),
                    spotColor = TealAccent.copy(alpha = 0.62f)
                )
                .clip(CircleShape)
                .background(
                    if (ordersSelected) Brush.verticalGradient(listOf(SkyAccent, TealAccent))
                    else Brush.verticalGradient(listOf(SkyAccent.copy(alpha = 0.85f), TealAccent.copy(alpha = 0.85f)))
                )
                .border(2.dp, Color.White.copy(alpha = 0.58f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = androidx.compose.material3.ripple(color = DarkOnAccent),
                    onClick = {
                        SoundHapticEngine.triggerPop(view)
                        onSelectTab(MainTab.ORDERS)
                    }
                )
                .testTag("nav_tab_orders_center"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Assignment,
                contentDescription = MainTab.ORDERS.title,
                tint = DarkOnAccent,
                modifier = Modifier.size(26.dp)
            )
            if (pendingOrdersCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                        .clip(CircleShape)
                        .background(DeepCanvasBottom)
                        .border(1.dp, SkyAccent, CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (pendingOrdersCount > 9) "9+" else "$pendingOrdersCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyAccent,
                        maxLines = 1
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
    MainTab.QR_CODE -> Icons.Rounded.QrCode2
    MainTab.PRINTERS -> Icons.Rounded.Print
    MainTab.ORDERS -> Icons.Rounded.Assignment
    MainTab.PRICING_STATS -> Icons.Rounded.BarChart
    MainTab.SETTINGS -> Icons.Rounded.Settings
}

