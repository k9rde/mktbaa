package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.Shop
import com.example.printing.QrAndPrintHelper
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QrCodeScreen(
    shop: Shop,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val url = shop.customerPortalUrl()
    val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = url) {
        value = withContext(Dispatchers.Default) {
            try {
                QrAndPrintHelper.generateQrBitmap(url, 600)
            } catch (_: Exception) {
                null
            }
        }
    }
    var isExporting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Centered Header matching Screenshot 4
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "باركود المكتبة للزبائن",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اطبع الملصق وعلّقه في المكتبة ليتمكن الطلاب من إرسال ملفاتهم فوراً من هواتفهم",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = shop.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = shop.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                // Large white rounded QR container
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val readyBitmap = qrBitmap
                    if (readyBitmap != null) {
                        Image(
                            bitmap = readyBitmap.asImageBitmap(),
                            contentDescription = "باركود QR الخاص بالمكتبة",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = SkyAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Bordered URL box with compact Copy pill on left (RTL end)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF071625).copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            if (cb != null) {
                                cb.setPrimaryClip(ClipData.newPlainText("Shop Link", url))
                                SoundHapticEngine.triggerPop(view)
                                onShowMessage("تم نسخ رابط المكتبة بنجاح")
                            } else {
                                onShowMessage("تعذر الوصول للحافظة")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF14283D),
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.32f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("copy_qr_link_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ الرابط",
                                tint = SkyAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "نسخ",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 2x2 Action Button Grid matching Screenshot 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QrActionDarkButton(
                        label = "طباعة مباشرة",
                        icon = Icons.Rounded.Print,
                        iconTint = SkyAccent,
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            scope.launch {
                                try {
                                    QrAndPrintHelper.printQrPoster(context, shop, onError = onShowMessage)
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "print_qr_poster_button"
                    )
                    QrActionDarkButton(
                        label = "تصدير PNG",
                        icon = Icons.Rounded.Image,
                        iconTint = SkyAccent,
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            scope.launch {
                                QrAndPrintHelper.exportQrPosterPng(context, shop)
                                    .onSuccess { file ->
                                        if (!QrAndPrintHelper.shareFile(context, file, "image/png", "حفظ ومشاركة صورة الباركود")) {
                                            onShowMessage("تعذر فتح نافذة المشاركة على هذا الجهاز")
                                        }
                                    }
                                    .onFailure { onShowMessage("تعذر حفظ الصورة") }
                                isExporting = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "export_qr_png_button"
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QrActionDarkButton(
                        label = "PDF A4",
                        icon = Icons.Rounded.Download,
                        iconTint = TealAccent,
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            scope.launch {
                                QrAndPrintHelper.exportQrPosterPdf(context, shop)
                                    .onSuccess { file ->
                                        if (!QrAndPrintHelper.shareFile(context, file, "application/pdf", "مشاركة ملصق الباركود PDF")) {
                                            onShowMessage("تعذر فتح نافذة المشاركة على هذا الجهاز")
                                        }
                                    }
                                    .onFailure { onShowMessage("تعذر إنشاء ملف PDF") }
                                isExporting = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "export_qr_pdf_button"
                    )
                    CyanGlowButton(
                        text = "مشاركة الملصق",
                        icon = Icons.Rounded.Share,
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            scope.launch {
                                QrAndPrintHelper.exportQrPosterPdf(context, shop)
                                    .onSuccess { file ->
                                        if (!QrAndPrintHelper.shareFile(context, file, "application/pdf", "مشاركة ملصق المكتبة")) {
                                            onShowMessage("تعذر فتح نافذة المشاركة على هذا الجهاز")
                                        }
                                    }
                                    .onFailure {
                                        try {
                                            val shareText = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "أرسل ملفاتك للطباعة في ${shop.name} عبر الرابط:\n$url")
                                            }
                                            context.startActivity(Intent.createChooser(shareText, "مشاركة رابط المكتبة"))
                                        } catch (_: Exception) {
                                            onShowMessage("تعذر فتح نافذة المشاركة على هذا الجهاز")
                                        }
                                    }
                                isExporting = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "share_qr_poster_button"
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Preview Customer Page Link
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            SoundHapticEngine.triggerClick(view)
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) {
                                onShowMessage("تعذر فتح المتصفح على هذا الجهاز")
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("preview_customer_page_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = SkyAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "معاينة صفحة الزبون الآن",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SkyAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun QrActionDarkButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val view = LocalView.current
    Surface(
        onClick = {
            SoundHapticEngine.triggerClick(view)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF13263B).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
