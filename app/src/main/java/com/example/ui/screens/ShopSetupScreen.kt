package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.MktbaaViewModel
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.DarkLiquidGlassBackground
import com.example.ui.components.LabeledGlassInput
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShopLogoThumbnail
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DialogSurfaceDark
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.UUID

private val CURRENCY_OPTIONS = listOf("د.ع", "$", "ر.س", "د.أ", "ج.م", "د.إ")

@Composable
fun ShopSetupScreen(
    isCreating: Boolean = false,
    errorMessage: String? = null,
    onBack: (() -> Unit)? = null,
    onCreateShop: (name: String, phone: String, location: String, currency: String, slug: String, logoUrl: String?) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("د.ع") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var slugInput by remember { mutableStateOf("") }
    var logoDataUrl by remember { mutableStateOf<String?>(null) }
    var logoError by remember { mutableStateOf<String?>(null) }
    var isCompressingLogo by remember { mutableStateOf(false) }

    val fallbackSuffix = remember { UUID.randomUUID().toString().take(6) }
    val effectiveSlug = remember(slugInput, name) {
        val raw = slugInput.ifBlank { name }
        val ascii = raw.lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("\\s+"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
        if (ascii.length >= 2) ascii.take(48) else "shop-$fallbackSuffix"
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingLogo = true
            logoError = null
            scope.launch {
                val encoded = MktbaaViewModel.compressLogoToDataUrl(context, uri)
                if (encoded != null) {
                    logoDataUrl = encoded
                    logoError = null
                } else {
                    logoError = "تعذر ضغط الصورة، جرب صورة أخرى أصغر حجماً"
                }
                isCompressingLogo = false
            }
        }
    }

    val canSubmit = !isCreating && !isCompressingLogo && name.trim().isNotEmpty() && phone.trim().length >= 5 && location.trim().isNotEmpty()

    DarkLiquidGlassBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    // Header: Glowing Storefront icon badge + title + subtitle (Screenshot 3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .shadow(
                                    elevation = 14.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = SkyAccent.copy(alpha = 0.48f),
                                    spotColor = TealAccent.copy(alpha = 0.50f)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(SkyAccent, CyanGlow))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = DarkOnAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إعداد مكتبتك لأول مرة",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "أدخل بيانات المكتبة لتوليد رابطك الخاص وباركود QR فوراً",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    LabeledGlassInput(
                        label = "اسم المكتبة أو المطبعة",
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "مثال: مكتبة النور الجامعية",
                        required = true,
                        testTag = "shop_name_input"
                    )

                    Spacer(Modifier.height(14.dp))

                    LabeledGlassInput(
                        label = "رقم الهاتف",
                        value = phone,
                        onValueChange = { phone = it },
                        placeholder = "0770 000 0000",
                        labelIcon = Icons.Rounded.Phone,
                        labelIconTint = SkyAccent,
                        keyboardType = KeyboardType.Phone,
                        ltrText = true,
                        testTag = "shop_phone_input"
                    )

                    Spacer(Modifier.height(14.dp))

                    // Currency Dropdown
                    Text(
                        text = "العملة",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF061322).copy(alpha = 0.80f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .clickable { currencyMenuExpanded = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("shop_currency_dropdown"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currency,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "اختر العملة",
                                tint = TextSecondary
                            )
                        }
                        DropdownMenu(
                            expanded = currencyMenuExpanded,
                            onDismissRequest = { currencyMenuExpanded = false },
                            modifier = Modifier.background(DialogSurfaceDark)
                        ) {
                            CURRENCY_OPTIONS.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option, color = TextPrimary) },
                                    onClick = {
                                        currency = option
                                        currencyMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    LabeledGlassInput(
                        label = "الموقع داخل الجامعة",
                        value = location,
                        onValueChange = { location = it },
                        placeholder = "مثال: قرب كلية الهندسة - البوابة الرئيسية",
                        labelIcon = Icons.Rounded.LocationOn,
                        labelIconTint = TealAccent,
                        testTag = "shop_location_input"
                    )

                    Spacer(Modifier.height(14.dp))

                    LabeledGlassInput(
                        label = "الاسم المختصر للرابط (إنجليزي فقط)",
                        value = slugInput,
                        onValueChange = { slugInput = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '-' } },
                        placeholder = "alnoor-print",
                        labelIcon = Icons.Rounded.Link,
                        labelIconTint = SkyAccent,
                        required = true,
                        ltrText = true,
                        testTag = "shop_slug_input"
                    )
                    Spacer(Modifier.height(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "/?shop=${slugInput.ifBlank { "your-shop" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SkyAccent,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Shop Logo Picker Box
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
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShopLogoThumbnail(logoUrl = logoDataUrl, size = 64.dp, cornerRadius = 16.dp)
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
                                    .testTag("pick_shop_logo_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Upload,
                                        contentDescription = null,
                                        tint = SkyAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isCompressingLogo) "جاري ضغط الصورة..." else "رفع صورة للمكتبة أو الشعار",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = logoError ?: "تُضغط الصورة تلقائياً بجودة عالية لتظهر بسرعة في صفحة الزبائن",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (logoError != null) DangerCoral else TextSecondary
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(DangerCoral.copy(alpha = 0.14f))
                                .border(1.dp, DangerCoral.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerCoral
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Bottom Buttons Row: "رجوع" + "إنشاء المكتبة وتوليد الباركود"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CyanGlowButton(
                            text = if (isCreating) "جاري الإنشاء..." else "إنشاء المكتبة وتوليد الباركود",
                            enabled = canSubmit,
                            onClick = {
                                onCreateShop(name, phone, location, currency, effectiveSlug, logoDataUrl)
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "create_shop_button"
                        )
                        if (onBack != null) {
                            Surface(
                                onClick = {
                                    SoundHapticEngine.triggerClick(view)
                                    onBack()
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF0E2034).copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("shop_setup_back_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "رجوع",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
