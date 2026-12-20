package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.DiscoveredPrinter
import com.example.data.Shop
import com.example.printing.QrAndPrintHelper
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LabeledGlassInput
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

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
    onSavePrinterSettings: (bwName: String, bwNotes: String, colorName: String, colorNotes: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var isPrinting by remember { mutableStateOf(false) }
    var bwName by remember(preferences.bwPrinterName) { mutableStateOf(preferences.bwPrinterName) }
    var bwNotes by remember(preferences.bwPrinterNotes) { mutableStateOf(preferences.bwPrinterNotes) }
    var colorName by remember(preferences.colorPrinterName) { mutableStateOf(preferences.colorPrinterName) }
    var colorNotes by remember(preferences.colorPrinterNotes) { mutableStateOf(preferences.colorPrinterNotes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Heading matching Screenshot 2
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "الطابعات والطباعة المباشرة",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "حدّد أسماء طابعات الأبيض وأسود والألوان لاختيار الطابعة المناسبة عبر نظام طباعة أندرويد أو طابعات الشبكة",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Card 1: B&W Printer
        PrinterConfigCard(
            title = "طابعة الأبيض وأسود",
            subtitle = "للملازم والمستندات العادية",
            icon = Icons.Rounded.Print,
            iconTint = TextPrimary,
            iconBg = Color(0xFF1F3044).copy(alpha = 0.85f),
            iconBorder = Color.White.copy(alpha = 0.16f),
            printerName = bwName,
            onNameChange = { bwName = it },
            printerNotes = bwNotes,
            onNotesChange = { bwNotes = it },
            testButtonLabel = "طباعة تجريبية",
            testButtonIconTint = SkyAccent,
            testButtonTag = "test_print_bw_button",
            onTestPrint = {
                if (!isPrinting) {
                    isPrinting = true
                    scope.launch {
                        try {
                            QrAndPrintHelper.printTestPage(
                                context = context,
                                shopName = shop.name,
                                printerLabel = bwName.ifBlank { preferences.bwPrinterName },
                                onError = onShowMessage
                            )
                        } finally {
                            isPrinting = false
                        }
                    }
                }
            }
        )

        // Card 2: Color Printer
        PrinterConfigCard(
            title = "طابعة الألوان",
            subtitle = "للعروض والتقارير والصور",
            icon = Icons.Rounded.Palette,
            iconTint = TealAccent,
            iconBg = TealAccent.copy(alpha = 0.18f),
            iconBorder = TealAccent.copy(alpha = 0.42f),
            printerName = colorName,
            onNameChange = { colorName = it },
            printerNotes = colorNotes,
            onNotesChange = { colorNotes = it },
            testButtonLabel = "طباعة تجريبية ملونة",
            testButtonIconTint = TealAccent,
            testButtonTag = "test_print_color_button",
            onTestPrint = {
                if (!isPrinting) {
                    isPrinting = true
                    scope.launch {
                        try {
                            QrAndPrintHelper.printTestPage(
                                context = context,
                                shopName = shop.name,
                                printerLabel = colorName.ifBlank { preferences.colorPrinterName },
                                onError = onShowMessage
                            )
                        } finally {
                            isPrinting = false
                        }
                    }
                }
            }
        )

        // Full-width Save CTA
        CyanGlowButton(
            text = "حفظ إعدادات الطابعات",
            onClick = {
                onSavePrinterSettings(
                    bwName.ifBlank { "طابعة أبيض وأسود الأساسية" },
                    bwNotes,
                    colorName.ifBlank { "طابعة الألوان" },
                    colorNotes
                )
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_printers_button"
        )

        // Compact secondary printer discovery helper (Wi-Fi / USB-OTG)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اكتشاف الطابعات القريبة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Wi-Fi IPP و USB-OTG",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Surface(
                    onClick = {
                        SoundHapticEngine.triggerClick(view)
                        if (isScanning) onStopScan() else onStartScan()
                    },
                    shape = CircleShape,
                    color = SkyAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("scan_printers_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = SkyAccent,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("إيقاف", style = MaterialTheme.typography.labelLarge, color = SkyAccent)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = SkyAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("بحث", style = MaterialTheme.typography.labelLarge, color = SkyAccent)
                        }
                    }
                }
            }

            if (discoveredPrinters.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                discoveredPrinters.forEach { printer ->
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF061322).copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                printer.connectionType.contains("USB", true) -> Icons.Rounded.Usb
                                printer.connectionType.contains("Bluetooth", true) -> Icons.Rounded.Bluetooth
                                else -> Icons.Rounded.Wifi
                            },
                            contentDescription = null,
                            tint = SkyAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(printer.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
                            Text(printer.connectionType, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassPillChip(
                            text = "أبيض وأسود",
                            selected = bwName == printer.name,
                            onClick = {
                                bwName = printer.name
                                onSetBwPrinter(printer.name)
                                onShowMessage("تم اختيار ${printer.name} للأبيض وأسود")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillChip(
                            text = "ملونة",
                            selected = colorName == printer.name,
                            onClick = {
                                colorName = printer.name
                                onSetColorPrinter(printer.name)
                                onShowMessage("تم اختيار ${printer.name} للألوان")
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
private fun PrinterConfigCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    iconBorder: Color,
    printerName: String,
    onNameChange: (String) -> Unit,
    printerNotes: String,
    onNotesChange: (String) -> Unit,
    testButtonLabel: String,
    testButtonIconTint: Color,
    testButtonTag: String,
    onTestPrint: () -> Unit
) {
    val view = LocalView.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg)
                    .border(1.dp, iconBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        LabeledGlassInput(
            label = "اسم الطابعة",
            value = printerName,
            onValueChange = onNameChange,
            placeholder = title
        )
        Spacer(Modifier.height(12.dp))
        LabeledGlassInput(
            label = "وصف أو ملاحظات",
            value = printerNotes,
            onValueChange = onNotesChange,
            placeholder = "مثال: A4 / ليزر سريع"
        )
        Spacer(Modifier.height(16.dp))

        Surface(
            onClick = {
                SoundHapticEngine.triggerPop(view)
                onTestPrint()
            },
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14283D).copy(alpha = 0.78f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 50.dp)
                .testTag(testButtonTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = testButtonIconTint,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = testButtonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        }
    }
}
