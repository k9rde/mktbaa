package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.PrintOrder
import com.example.data.Shop
import com.example.data.UiState
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LabeledGlassInput
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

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
    val totalRevenue = filteredOrders.sumOf { it.totalPrice }.toInt()
    val totalPages = filteredOrders.sumOf { it.pageCount * it.copies }
    val numFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Period Selector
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

        // 3 Stacked Metric Cards (matching Screenshot 5)
        StackedStatCard(
            title = "الطلبات",
            value = numFmt.format(filteredOrders.size),
            icon = Icons.Rounded.ShoppingBag,
            accent = SkyAccent
        )
        StackedStatCard(
            title = "الصفحات المطبوعة",
            value = numFmt.format(totalPages),
            icon = Icons.Rounded.Description,
            accent = TealAccent
        )
        StackedStatCard(
            title = "إجمالي الأرباح",
            value = "${shop.currency} ${numFmt.format(totalRevenue)}",
            icon = Icons.Rounded.TrendingUp,
            accent = SkyAccent
        )

        // Large Pricing & Hours Card (matching Screenshot 5)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            // Top Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "استقبال الطلبات الآن",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (acceptingOrders) "المكتبة مفتوحة وتستقبل طلبات الطلاب عبر الباركود"
                        else "المكتبة مغلقة مؤقتاً — سيظهر تنبيه للطلاب",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (acceptingOrders) TextSecondary else DangerCoral
                    )
                }
                Switch(
                    checked = acceptingOrders,
                    onCheckedChange = { acceptingOrders = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFE0F7FF),
                        checkedTrackColor = TealAccent,
                        uncheckedThumbColor = Color.White.copy(alpha = 0.78f),
                        uncheckedTrackColor = SurfaceElevated
                    ),
                    modifier = Modifier.testTag("accepting_orders_switch")
                )
            }

            Spacer(Modifier.height(18.dp))

            val cur = shop.currency
            LabeledGlassInput(
                label = "عادي وجه واحد ($cur)",
                value = bwSingle,
                onValueChange = { bwSingle = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                testTag = "price_bw_single_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "عادي وجهين ($cur)",
                value = bwDouble,
                onValueChange = { bwDouble = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                testTag = "price_bw_double_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "ملون وجه واحد ($cur)",
                value = colorSingle,
                onValueChange = { colorSingle = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                testTag = "price_color_single_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "ملون وجهين ($cur)",
                value = colorDouble,
                onValueChange = { colorDouble = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                testTag = "price_color_double_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "غلاف تجليد للنسخة ($cur)",
                value = bindingPrice,
                onValueChange = { bindingPrice = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                testTag = "price_binding_input"
            )
            Spacer(Modifier.height(12.dp))
            LabeledGlassInput(
                label = "ساعات العمل",
                value = workingHours,
                onValueChange = { workingHours = it },
                placeholder = "يومياً 8:00 ص – 6:00 م",
                labelIcon = Icons.Rounded.AccessTime,
                labelIconTint = SkyAccent,
                testTag = "working_hours_input"
            )

            Spacer(Modifier.height(16.dp))

            // Live Price Example Box matching Screenshot 5
            val liveTotal = ((bwDouble.toDoubleOrNull() ?: 150.0) * 10 + (bindingPrice.toDoubleOrNull() ?: 1000.0)).toInt()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF071625).copy(alpha = 0.78f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "مثال حي لحساب السعر",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ملزمة 20 صفحة • 10 ورقة (أبيض وأسود، وجهين) × 1 نسخة + غلاف تجليد",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(TealAccent.copy(alpha = 0.14f))
                            .border(1.dp, TealAccent.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = TealAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "$cur ${numFmt.format(liveTotal)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TabularNumFeature
                                ),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            CyanGlowButton(
                text = "حفظ التسعيرة وساعات العمل",
                onClick = {
                    onSaveSettings(
                        workingHours,
                        acceptingOrders,
                        bwSingle.toDoubleOrNull() ?: 100.0,
                        bwDouble.toDoubleOrNull() ?: 150.0,
                        colorSingle.toDoubleOrNull() ?: 250.0,
                        colorDouble.toDoubleOrNull() ?: 400.0,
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
private fun StackedStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TabularNumFeature
                    ),
                    color = TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
