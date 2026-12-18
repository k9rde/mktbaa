package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.DiscoveredPrinter
import com.example.data.Shop
import com.example.printing.QrAndPrintHelper
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassEmptyStateCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PrinterScreen(
    shop: Shop,
    preferences: AppPreferences,
    discoveredPrinters: List<DiscoveredPrinter>,
    isScanning: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSetBwPrinter: (String) -> Unit,
    onSetColorPrinter: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Text(
                text = "ربط وإدارة الطابعات",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "يدعم التطبيق طابعات Wi-Fi وBluetooth وUSB-OTG عبر نظام الطباعة المدمج في أندرويد، مع فصل طابعة الملون عن الأبيض وأسود.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CyanGlowButton(
                    text = if (isScanning) "إيقاف البحث" else "بحث عن الطابعات",
                    icon = Icons.Rounded.Search,
                    onClick = { if (isScanning) onStopScan() else onStartScan() },
                    modifier = Modifier.weight(1f),
                    testTag = "scan_printers_button"
                )
                GlassPillChip(
                    text = "طباعة تجريبية",
                    selected = true,
                    onClick = {
                        QrAndPrintHelper.printTestPage(
                            context = context,
                            shopName = shop.name,
                            printerLabel = preferences.bwPrinterName
                        )
                    },
                    accentColor = TealAccent,
                    modifier = Modifier.weight(0.85f),
                    testTag = "test_print_button"
                )
            }

            if (isScanning) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SkyAccent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "جاري البحث عن طابعات الشبكة وUSB-OTG...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkyAccent
                    )
                }
            }
        }

        // Active Default Printers Card
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, accentBorder = TealAccent) {
            Text(
                text = "الطابعات المحفوظة حسب نوع الطلب",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(12.dp))

            SavedPrinterRow(
                title = "طابعة الأبيض وأسود الافتراضية",
                printerName = preferences.bwPrinterName,
                icon = Icons.Rounded.Print,
                accent = SkyAccent
            )
            Spacer(Modifier.height(10.dp))
            SavedPrinterRow(
                title = "طابعة الألوان الافتراضية",
                printerName = preferences.colorPrinterName,
                icon = Icons.Rounded.Palette,
                accent = TealAccent
            )
        }

        if (discoveredPrinters.isEmpty()) {
            GlassEmptyStateCard(
                icon = Icons.Rounded.Wifi,
                title = "لم يتم العثور على طابعات مباشرة بعد",
                subtitle = "اضغط على «بحث عن الطابعات» لاكتشاف طابعات Wi-Fi وUSB-OTG، أو اضغط «طباعة تجريبية» لاستخدام نظام الطباعة العام في أندرويد (بما فيها طابعات Bluetooth)."
            )
        } else {
            Text(
                text = "الطابعات المكتشفة (${discoveredPrinters.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            discoveredPrinters.forEach { printer ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SkyAccent.copy(alpha = 0.16f))
                                .border(1.dp, SkyAccent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    printer.connectionType.contains("USB", true) -> Icons.Rounded.Usb
                                    printer.connectionType.contains("Bluetooth", true) -> Icons.Rounded.Bluetooth
                                    else -> Icons.Rounded.Wifi
                                },
                                contentDescription = null,
                                tint = SkyAccent
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = printer.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${printer.connectionType} • ${printer.address}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassPillChip(
                            text = "تعيين للأبيض وأسود",
                            selected = preferences.bwPrinterName == printer.name,
                            onClick = {
                                onSetBwPrinter(printer.name)
                                onShowMessage("تم حفظ ${printer.name} كطابعة أبيض وأسود")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillChip(
                            text = "تعيين للملون",
                            selected = preferences.colorPrinterName == printer.name,
                            onClick = {
                                onSetColorPrinter(printer.name)
                                onShowMessage("تم حفظ ${printer.name} كطابعة ألوان")
                            },
                            accentColor = TealAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPrinterRow(
    title: String,
    printerName: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(printerName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        }
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}
