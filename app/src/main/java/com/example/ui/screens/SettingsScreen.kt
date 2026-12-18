package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.AppPreferences
import com.example.data.AuthManager
import com.example.ui.components.ContactDeveloperCard
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DialogSurfaceDark
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    isGuestMode: Boolean,
    userEmail: String?,
    onGlassOpacityChange: (Float) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onAutoUpdateToggle: (Boolean) -> Unit,
    onOrderAlertsToggle: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onLinkGoogleSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onExportBackup: () -> String,
    onResetLocalData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showPrivacySheet by remember { mutableStateOf(false) }
    var showPermissionGuide by remember { mutableStateOf(false) }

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
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Updates & Version Control
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, accentBorder = SkyAccent) {
            Text(
                text = "التحديثات والإصدار",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الإصدار المثبت حالياً", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularNumFeature),
                        color = TealAccent
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SettingsSwitchRow(
                title = "التحقق التلقائي من التحديثات",
                subtitle = "فحص الإصدارات الجديدة عند فتح التطبيق",
                checked = preferences.autoCheckUpdates,
                onCheckedChange = onAutoUpdateToggle
            )
            Spacer(Modifier.height(12.dp))
            CyanGlowButton(
                text = "التحقق من التحديثات",
                icon = Icons.Rounded.SystemUpdate,
                onClick = onCheckUpdates,
                modifier = Modifier.fillMaxWidth(),
                testTag = "check_updates_button"
            )
        }

        // 2. Appearance & Live Glass Opacity Slider
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Text(
                text = "المظهر والتحكم بالزجاج",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("شفافية البطاقات الزجاجية", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "${(preferences.glassOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumFeature),
                    color = SkyAccent
                )
            }
            Slider(
                value = preferences.glassOpacity,
                onValueChange = {
                    SoundHapticEngine.triggerClick(view)
                    onGlassOpacityChange(it)
                },
                valueRange = 0.20f..0.85f,
                colors = SliderDefaults.colors(
                    thumbColor = androidx.compose.ui.graphics.Color(0xFFE0F7FF).copy(alpha = 0.92f),
                    activeTrackColor = SkyAccent,
                    inactiveTrackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier.testTag("glass_opacity_slider")
            )
        }

        // 3. Sound, Haptics, Notifications & Account
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Text(
                text = "التحكم والتنبيهات والحساب",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))

            SettingsSwitchRow(
                title = "المؤثرات الصوتية التفاعلية",
                subtitle = "صوت زجاجي ناعم عند الأزرار والطلبات الجديدة",
                checked = preferences.soundEnabled,
                onCheckedChange = onSoundToggle
            )
            Spacer(Modifier.height(8.dp))
            SettingsSwitchRow(
                title = "الاهتزاز التفاعلي (Haptics)",
                subtitle = "استجابة لمسية دقيقة عند التفاعل",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsToggle
            )
            Spacer(Modifier.height(8.dp))
            SettingsSwitchRow(
                title = "تنبيه وصول طلب جديد",
                subtitle = "رنين وإشعار فوري عند إرسال الطالب لملفه",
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
                Text(
                    text = "الحساب المرتبط: ${userEmail ?: "حساب Google"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TealAccent
                )
                Spacer(Modifier.height(8.dp))
                GlassPillChip(
                    text = "تسجيل الخروج",
                    selected = false,
                    onClick = {
                        AuthManager.signOut(credentialManager, scope, onSignOutComplete = onSignOut)
                    },
                    accentColor = DangerCoral,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "sign_out_button"
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPillChip(
                    text = "تصدير نسخة JSON",
                    selected = true,
                    onClick = {
                        val backup = onExportBackup()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - مكتبتي")
                            putExtra(Intent.EXTRA_TEXT, backup)
                        }
                        context.startActivity(Intent.createChooser(intent, "تصدير النسخة الاحتياطية"))
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassPillChip(
                    text = "مسح البيانات المحلية",
                    selected = false,
                    onClick = onResetLocalData,
                    accentColor = DangerCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Privacy Policy (Google Play Ready)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            onClick = { showPrivacySheet = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = TealAccent
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سياسة الخصوصية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "بياناتك محمية ومشفرة ولا تُباع أو تُشارك مع أي طرف ثالث",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // 5. Bottom Contact Developer Card (EXACT Section 2)
        ContactDeveloperCard(
            onOpenWhatsApp = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/9647746088000")))
            },
            onOpenInstagram = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/0nusn")))
            }
        )
    }

    if (showPrivacySheet) {
        AlertDialog(
            onDismissRequest = { showPrivacySheet = false },
            containerColor = DialogSurfaceDark,
            title = { Text("سياسة الخصوصية — تطبيق مكتبتي", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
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
private fun SettingsSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color(0xFFE0F7FF).copy(alpha = 0.92f),
                checkedTrackColor = TealAccent,
                uncheckedThumbColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                uncheckedTrackColor = SurfaceElevated
            )
        )
    }
}
