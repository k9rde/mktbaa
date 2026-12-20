package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.AppPreferences
import com.example.data.AuthManager
import com.example.data.Shop
import com.example.ui.MktbaaViewModel
import com.example.ui.components.ContactDeveloperCard
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.LabeledGlassInput
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShopLogoThumbnail
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DialogSurfaceDark
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    shop: Shop,
    preferences: AppPreferences,
    isGuestMode: Boolean,
    userEmail: String?,
    onSaveShopProfile: (name: String, phone: String, location: String, logoUrl: String?) -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onAutoUpdateToggle: (Boolean) -> Unit,
    onOrderAlertsToggle: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onLinkGoogleSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onResetLocalData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var shopName by remember(shop.name) { mutableStateOf(shop.name) }
    var shopPhone by remember(shop.phone) { mutableStateOf(shop.phone) }
    var shopLocation by remember(shop.location) { mutableStateOf(shop.location) }
    var shopLogoUrl by remember(shop.logoUrl) { mutableStateOf(shop.logoUrl) }
    var logoError by remember { mutableStateOf<String?>(null) }
    var isCompressingLogo by remember { mutableStateOf(false) }
    var lastSliderTickPct by remember { mutableStateOf((preferences.glassOpacity * 100).roundToInt()) }

    var showPrivacySheet by remember { mutableStateOf(false) }
    var showPermissionGuide by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingLogo = true
            logoError = null
            scope.launch {
                val encoded = MktbaaViewModel.compressLogoToDataUrl(context, uri)
                if (encoded != null) {
                    shopLogoUrl = encoded
                    logoError = null
                } else {
                    logoError = "تعذر ضغط الصورة، اختر صورة أصغر"
                }
                isCompressingLogo = false
            }
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onOrderAlertsToggle(true)
            onShowMessage("تم تفعيل إشعارات الطلبات الجديدة")
        } else {
            showPermissionGuide = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Heading matching Screenshot 6
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "الإعدادات",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "خصّص بيانات مكتبتك والمظهر الزجاجي والأصوات والحساب",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Card 1: Edit Shop Profile (Screenshot 6)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = SkyAccent,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "تعديل بيانات المكتبة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(14.dp))
            LabeledGlassInput(
                label = "اسم المكتبة",
                value = shopName,
                onValueChange = { shopName = it },
                testTag = "settings_shop_name_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "رقم الهاتف",
                value = shopPhone,
                onValueChange = { shopPhone = it },
                keyboardType = KeyboardType.Phone,
                ltrText = true,
                testTag = "settings_shop_phone_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "الموقع داخل الجامعة",
                value = shopLocation,
                onValueChange = { shopLocation = it },
                testTag = "settings_shop_location_input"
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "صورة المحل أو شعار المكتبة (اختياري)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF061322).copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShopLogoThumbnail(logoUrl = shopLogoUrl, size = 56.dp, cornerRadius = 15.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = {
                            if (!isCompressingLogo) {
                                SoundHapticEngine.triggerClick(view)
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = !isCompressingLogo,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF102438),
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_pick_logo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = SkyAccent,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isCompressingLogo) "جاري ضغط الصورة..." else "رفع صورة للمكتبة أو الشعار",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = logoError ?: "تُضغط الصورة تلقائياً بجودة عالية لتظهر بسرعة في صفحة الزبائن",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (logoError != null) DangerCoral else TextSecondary
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                CyanGlowButton(
                    text = "حفظ بيانات المكتبة",
                    onClick = { onSaveShopProfile(shopName, shopPhone, shopLocation, shopLogoUrl) },
                    testTag = "save_shop_profile_button"
                )
            }
        }

        // Card 2: Appearance & Live Glass Opacity Slider
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = SkyAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "المظهر والتحكم بشفافية الزجاج",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "شفافية البطاقات الزجاجية",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "${(preferences.glassOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TabularNumFeature
                    ),
                    color = SkyAccent
                )
            }
            Slider(
                value = preferences.glassOpacity,
                onValueChange = { newValue ->
                    val pct = (newValue * 100).roundToInt()
                    if (abs(pct - lastSliderTickPct) >= 5) {
                        lastSliderTickPct = pct
                        SoundHapticEngine.triggerClick(view)
                    }
                    onGlassOpacityChange(newValue)
                },
                valueRange = 0.20f..0.85f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFE0F7FF),
                    activeTrackColor = TealAccent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier.testTag("glass_opacity_slider")
            )
        }

        // Card 3: Sound, Order Alert, and Haptics Toggles
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            SettingsIconSwitchRow(
                icon = Icons.Rounded.VolumeUp,
                iconTint = TealAccent,
                title = "المؤثرات الصوتية التفاعلية",
                subtitle = "أصوات النقر والنجاح الخفيفة",
                checked = preferences.soundEnabled,
                onCheckedChange = onSoundToggle
            )
            Spacer(Modifier.height(14.dp))
            SettingsIconSwitchRow(
                icon = Icons.Rounded.NotificationsNone,
                iconTint = SkyAccent,
                title = "تنبيه صوتي عند وصول طلب جديد",
                subtitle = "يُطلق رنيناً فورياً لحظة استلام ملف جديد",
                checked = preferences.orderAlertsEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) onOrderAlertsToggle(true)
                        else notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onOrderAlertsToggle(enabled)
                    }
                }
            )
            Spacer(Modifier.height(14.dp))
            SettingsIconSwitchRow(
                icon = Icons.Rounded.Vibration,
                iconTint = TealAccent,
                title = "الاهتزاز الخفيف (Haptics)",
                subtitle = "استجابة لمسية على الأجهزة الداعمة",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsToggle
            )
        }

        // Card 4: Google Account Card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            if (isGuestMode) {
                CyanGlowButton(
                    text = "ربط حساب Google والمزامنة السحابية",
                    icon = Icons.Rounded.Login,
                    onClick = {
                        AuthManager.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                onLinkGoogleSuccess()
                                onShowMessage("تم ربط حساب Google بنجاح")
                            },
                            onAuthError = { msg -> onShowMessage(msg) },
                            scope = scope
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "link_google_button"
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = SkyAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حساب Google مرتبط",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = userEmail ?: "Google Account",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        onClick = {
                            SoundHapticEngine.triggerClick(view)
                            AuthManager.signOut(credentialManager, scope, onSignOutComplete = onSignOut)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF102235),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = null,
                                tint = DangerCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "تسجيل الخروج",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Card 5: Clear Local Data (Red-tinted glass pill — NO Export JSON button!)
        Surface(
            onClick = {
                SoundHapticEngine.triggerClick(view)
                onResetLocalData()
            },
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF2B1220).copy(alpha = 0.85f),
            border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.42f)),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("reset_local_data_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = Color(0xFFFFB4C2),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "مسح البيانات المحلية",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFB4C2)
                )
            }
        }

        // Card 6: Privacy Policy Row
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            onClick = { showPrivacySheet = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = TealAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "سياسة الخصوصية وحذف الملفات التلقائي",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "عرض",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SkyAccent,
                    modifier = Modifier
                        .clickable { showPrivacySheet = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        // Card 7: Live App Update Check (keeps in-app updater accessible & consistent)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التحديثات والإصدار",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularNumFeature),
                            color = TealAccent
                        )
                    }
                }
                Surface(
                    onClick = {
                        SoundHapticEngine.triggerPop(view)
                        onCheckUpdates()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = SkyAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("check_updates_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = SkyAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "تحقق الآن",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SkyAccent
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            SettingsIconSwitchRow(
                icon = Icons.Rounded.SystemUpdate,
                iconTint = SkyAccent,
                title = "فحص تلقائي للتحديثات",
                subtitle = "التحقق عند تشغيل التطبيق",
                checked = preferences.autoCheckUpdates,
                onCheckedChange = onAutoUpdateToggle
            )
        }

        // Card 8: Bottom Contact Developer Card (EXACT Screenshot 6 + Section 2)
        ContactDeveloperCard(
            onOpenWhatsApp = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/9647746088000")))
                } catch (_: Exception) {
                    onShowMessage("تعذر فتح واتساب على هذا الجهاز")
                }
            },
            onOpenInstagram = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/0nusn")))
                } catch (_: Exception) {
                    onShowMessage("تعذر فتح انستغرام على هذا الجهاز")
                }
            }
        )
    }

    if (showPrivacySheet) {
        AlertDialog(
            onDismissRequest = { showPrivacySheet = false },
            containerColor = DialogSurfaceDark,
            title = { Text("سياسة الخصوصية — تطبيق مكتبتي", color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "• تُخزَّن تفضيلات التطبيق والطابعات محلياً على جهازك أولاً، وتُحفظ بيانات مكتبتك وطلبات الطباعة في حسابك المحمي عبر Firebase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "• تُحذف ملفات الطلبات المرفوعة تلقائياً بعد 7 أيام حفاظاً على خصوصية الطلاب وملفاتهم الأكاديمية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "• لا نبيع بيانات المستخدمين ولا نشاركها مع أي جهات إعلانية أو أطراف ثالثة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                CyanGlowButton(
                    text = "إغلاق",
                    onClick = { showPrivacySheet = false }
                )
            }
        )
    }

    if (showPermissionGuide) {
        AlertDialog(
            onDismissRequest = { showPermissionGuide = false },
            containerColor = DialogSurfaceDark,
            title = { Text("إذن الإشعارات مطلوب", color = TextPrimary) },
            text = {
                Text(
                    text = "لتنبيهك فور وصول طلب طباعة جديد من الطلاب، يرجى تفعيل إذن الإشعارات من إعدادات التطبيق.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                CyanGlowButton(
                    text = "فتح الإعدادات",
                    onClick = {
                        showPermissionGuide = false
                        try {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            onShowMessage("تعذر فتح إعدادات التطبيق، يمكنك التفعيل يدوياً")
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showPermissionGuide = false }) {
                    Text("لاحقاً", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsIconSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFE0F7FF),
                checkedTrackColor = TealAccent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.78f),
                uncheckedTrackColor = SurfaceElevated
            )
        )
    }
}
