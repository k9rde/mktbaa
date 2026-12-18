package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PrintOrder
import com.example.data.Shop
import com.example.data.UiState
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class StatsPeriod(val label: String, val windowMs: Long) {
    DAILY("اليوم", 24L * 60L * 60L * 1000L),
    WEEKLY("هذا الأسبوع", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("هذا الشهر", 30L * 24L * 60L * 60L * 1000L)
}

@Composable
fun PricingStatsScreen(
    shop: Shop,
    ordersState: UiState<List<PrintOrder>>,
    onSaveSettings: (
        workingHours: String,
        acceptingOrders: Boolean,
        bwSingle: Double,
        bwDouble: Double,
        colorSingle: Double,
        colorDouble: Double,
        binding: Double
    ) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.DAILY) }

    var workingHours by remember(shop.workingHours) { mutableStateOf(shop.workingHours) }
    var acceptingOrders by remember(shop.acceptingOrders) { mutableStateOf(shop.acceptingOrders) }
    var bwSingle by remember(shop.priceBwSingle) { mutableStateOf(shop.priceBwSingle.toInt().toString()) }
    var bwDouble by remember(shop.priceBwDouble) { mutableStateOf(shop.priceBwDouble.toInt().toString()) }
    var colorSingle by remember(shop.priceColorSingle) { mutableStateOf(shop.priceColorSingle.toInt().toString()) }
    var colorDouble by remember(shop.priceColorDouble) { mutableStateOf(shop.priceColorDouble.toInt().toString()) }
    var bindingPrice by remember(shop.priceBinding) { mutableStateOf(shop.priceBinding.toInt().toString()) }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val filteredOrders = remember(allOrders, selectedPeriod) {
        val cutoff = System.currentTimeMillis() - selectedPeriod.windowMs
        allOrders.filter { order ->
            val ts = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            ts >= cutoff
        }
    }
    val totalRevenue = filteredOrders.sumOf { it.totalPrice }
    val totalPages = filteredOrders.sumOf { it.pageCount * it.copies }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Statistics Section
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, accentBorder = SkyAccent) {
            Text(
                text = "السجل والإحصائيات",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsPeriod.entries.forEach { period ->
                    GlassPillChip(
                        text = period.label,
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        modifier = Modifier.weight(1f),
                        testTag = "stats_period_${period.name.lowercase()}"
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricBox(
                    title = "عدد الطلبات",
                    value = "${filteredOrders.size}",
                    accent = SkyAccent,
                    modifier = Modifier.weight(1f)
                )
                StatMetricBox(
                    title = "الصفحات المطبوعة",
                    value = "$totalPages",
                    accent = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                StatMetricBox(
                    title = "الأرباح (د.ع)",
                    value = "${totalRevenue.toInt()}",
                    accent = SkyAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pricing Editor Section
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Text(
                text = "تسعيرة الورقة والتجليد وساعات العمل",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "حدد سعر الورقة الواحدة (عادي أو ملون، وجه أو وجهين) وسعر غلاف التجليد؛ يُحسب السعر النهائي تلقائياً للزبون.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    GlassTextField(
                        value = bwSingle,
                        onValueChange = { bwSingle = it.filter(Char::isDigit) },
                        label = "عادي (وجه واحد)",
                        leadingIcon = Icons.Rounded.AttachMoney,
                        keyboardType = KeyboardType.Number,
                        testTag = "price_bw_single_input"
                    )
                }
                Box(Modifier.weight(1f)) {
                    GlassTextField(
                        value = bwDouble,
                        onValueChange = { bwDouble = it.filter(Char::isDigit) },
                        label = "عادي (وجهين)",
                        leadingIcon = Icons.Rounded.AttachMoney,
                        keyboardType = KeyboardType.Number,
                        testTag = "price_bw_double_input"
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    GlassTextField(
                        value = colorSingle,
                        onValueChange = { colorSingle = it.filter(Char::isDigit) },
                        label = "ملون (وجه واحد)",
                        leadingIcon = Icons.Rounded.AttachMoney,
                        keyboardType = KeyboardType.Number,
                        testTag = "price_color_single_input"
                    )
                }
                Box(Modifier.weight(1f)) {
                    GlassTextField(
                        value = colorDouble,
                        onValueChange = { colorDouble = it.filter(Char::isDigit) },
                        label = "ملون (وجهين)",
                        leadingIcon = Icons.Rounded.AttachMoney,
                        keyboardType = KeyboardType.Number,
                        testTag = "price_color_double_input"
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            GlassTextField(
                value = bindingPrice,
                onValueChange = { bindingPrice = it.filter(Char::isDigit) },
                label = "سعر غلاف التجليد للنسخة",
                leadingIcon = Icons.Rounded.AttachMoney,
                keyboardType = KeyboardType.Number,
                testTag = "price_binding_input"
            )
            Spacer(Modifier.height(10.dp))
            GlassTextField(
                value = workingHours,
                onValueChange = { workingHours = it },
                label = "ساعات العمل",
                leadingIcon = Icons.Rounded.AccessTime,
                testTag = "working_hours_input"
            )
            Spacer(Modifier.height(12.dp))

            val sampleBwTotal = ((bwDouble.toDoubleOrNull() ?: 75.0) * 10 + (bindingPrice.toDoubleOrNull() ?: 1000.0)).toInt()
            val sampleColorTotal = ((colorSingle.toDoubleOrNull() ?: 150.0) * 10).toInt()
            Text(
                text = "مثال 10 ورقات: عادي وجهين + تجليد = $sampleBwTotal د.ع • ملون وجه = $sampleColorTotal د.ع",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumFeature),
                color = SkyAccent
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "استقبال الطلبات من الزبائن",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (acceptingOrders) "مفتوح حالياً" else "متوقف مؤقتاً — سيظهر تنبيه للزبائن",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (acceptingOrders) TealAccent else DangerCoral
                    )
                }
                Switch(
                    checked = acceptingOrders,
                    onCheckedChange = { acceptingOrders = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = androidx.compose.ui.graphics.Color(0xFFE0F7FF).copy(alpha = 0.92f),
                        checkedTrackColor = TealAccent,
                        uncheckedThumbColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                        uncheckedTrackColor = DangerCoral.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("accepting_orders_switch")
                )
            }

            Spacer(Modifier.height(16.dp))
            CyanGlowButton(
                text = "حفظ الأسعار والإعدادات",
                icon = Icons.Rounded.Save,
                onClick = {
                    onSaveSettings(
                        workingHours,
                        acceptingOrders,
                        bwSingle.toDoubleOrNull() ?: 50.0,
                        bwDouble.toDoubleOrNull() ?: 75.0,
                        colorSingle.toDoubleOrNull() ?: 150.0,
                        colorDouble.toDoubleOrNull() ?: 250.0,
                        bindingPrice.toDoubleOrNull() ?: 1000.0
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_pricing_button"
            )
        }
    }
}

@Composable
private fun StatMetricBox(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        accentBorder = accent.copy(alpha = 0.55f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TabularNumFeature
            ),
            color = accent
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}
