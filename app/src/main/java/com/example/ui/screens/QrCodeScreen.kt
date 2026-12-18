package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.Shop
import com.example.printing.QrAndPrintHelper
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoundHapticEngine
import androidx.compose.foundation.border
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun QrCodeScreen(
    shop: Shop,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val url = shop.customerPortalUrl()
    val qrBitmap: Bitmap = remember(url) {
        QrAndPrintHelper.generateQrBitmap(url, 720)
    }
    var isExporting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            accentBorder = SkyAccent,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = shop.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "امسح الرمز لرفع ملفاتك والطباعة فوراً",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyAccent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White)
                        .border(2.dp, SkyAccent.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "باركود QR الخاص بالمكتبة",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceElevated.copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = url,
                            style = MaterialTheme.typography.labelMedium,
                            color = TealAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Shop Link", url))
                            SoundHapticEngine.triggerPop(context = context)
                            onShowMessage("تم نسخ رابط المكتبة بنجاح")
                        },
                        modifier = Modifier.testTag("copy_qr_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ الرابط",
                            tint = SkyAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        CyanGlowButton(
            text = "حفظ ومشاركة كملف PDF للتعليق",
            icon = Icons.Rounded.PictureAsPdf,
            enabled = !isExporting,
            onClick = {
                isExporting = true
                scope.launch {
                    QrAndPrintHelper.exportQrPosterPdf(context, shop)
                        .onSuccess { file ->
                            QrAndPrintHelper.shareFile(context, file, "application/pdf", "مشاركة ملصق الباركود PDF")
                        }
                        .onFailure {
                            onShowMessage("تعذر إنشاء ملف PDF")
                        }
                    isExporting = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "export_qr_pdf_button"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPillChip(
                text = "حفظ كصورة PNG",
                selected = true,
                onClick = {
                    scope.launch {
                        QrAndPrintHelper.exportQrPosterPng(context, shop)
                            .onSuccess { file ->
                                QrAndPrintHelper.shareFile(context, file, "image/png", "حفظ ومشاركة صورة الباركود")
                            }
                            .onFailure { onShowMessage("تعذر حفظ الصورة") }
                    }
                },
                accentColor = TealAccent,
                modifier = Modifier.weight(1f),
                testTag = "export_qr_png_button"
            )

            GlassPillChip(
                text = "طباعة الملصق",
                selected = false,
                onClick = {
                    QrAndPrintHelper.printQrPoster(context, shop)
                },
                accentColor = SkyAccent,
                modifier = Modifier.weight(1f),
                testTag = "print_qr_poster_button"
            )
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = SkyAccent)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "نصيحة للعرض",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "اطبع ملصق الـ PDF بحجم A4 وعلّقه على باب المكتبة وطاولة الاستقبال؛ الزبون يمسح الرمز بكاميرا الهاتف ويرسل ملفه خلال ثوانٍ.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
