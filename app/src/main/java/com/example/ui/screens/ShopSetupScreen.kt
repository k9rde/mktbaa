package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.ShopRepository
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.DarkLiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.UUID

@Composable
fun ShopSetupScreen(
    isCreating: Boolean = false,
    errorMessage: String? = null,
    onCreateShop: (name: String, phone: String, location: String, slug: String, logoUrl: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var slugInput by remember { mutableStateOf("") }
    var logoUrl by remember { mutableStateOf("") }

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
    val canSubmit = !isCreating && name.trim().isNotEmpty() && phone.trim().length >= 5 && location.trim().isNotEmpty()

    DarkLiquidGlassBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "إعداد مكتبتك لأول مرة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "أدخل بيانات مكتبتك ليتم توليد رابط الزبائن وباركود QR تلقائياً",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
                    GlassTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "اسم المكتبة أو المطبعة",
                        placeholder = "مثال: مكتبة النور الجامعية",
                        leadingIcon = Icons.Rounded.Storefront,
                        testTag = "shop_name_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = "رقم هاتف المكتبة",
                        placeholder = "07701234567",
                        leadingIcon = Icons.Rounded.Phone,
                        keyboardType = KeyboardType.Phone,
                        testTag = "shop_phone_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = "الموقع داخل الجامعة",
                        placeholder = "كلية الهندسة - قرب البوابة الرئيسية",
                        leadingIcon = Icons.Rounded.LocationOn,
                        testTag = "shop_location_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = slugInput,
                        onValueChange = { slugInput = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '-' } },
                        label = "الاسم المختصر للرابط (إنجليزي)",
                        placeholder = "alnoor-print",
                        leadingIcon = Icons.Rounded.Link,
                        testTag = "shop_slug_input"
                    )
                    Spacer(Modifier.height(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "https://k9rde.github.io/mktbaa/m/?shop=$effectiveSlug",
                            style = MaterialTheme.typography.labelMedium,
                            color = TealAccent
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = logoUrl,
                        onValueChange = { logoUrl = it },
                        label = "رابط الشعار (اختياري)",
                        placeholder = "https://...",
                        leadingIcon = Icons.Rounded.AddBusiness
                    )
                }

                if (errorMessage != null) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        accentBorder = DangerCoral
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DangerCoral
                        )
                    }
                }

                CyanGlowButton(
                    text = if (isCreating) "جاري إنشاء المكتبة..." else "إنشاء المكتبة وتوليد الباركود",
                    icon = Icons.Rounded.AddBusiness,
                    enabled = canSubmit,
                    onClick = {
                        onCreateShop(name, phone, location, effectiveSlug, logoUrl.takeIf { it.isNotBlank() })
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "create_shop_button"
                )
            }
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextMuted) },
        leadingIcon = leadingIcon?.let {
            { Icon(imageVector = it, contentDescription = null, tint = SkyAccent) }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceElevated.copy(alpha = 0.78f),
            unfocusedContainerColor = SurfaceElevated.copy(alpha = 0.48f),
            focusedBorderColor = SkyAccent,
            unfocusedBorderColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f),
            focusedLabelColor = SkyAccent,
            unfocusedLabelColor = TextSecondary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = SkyAccent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}
