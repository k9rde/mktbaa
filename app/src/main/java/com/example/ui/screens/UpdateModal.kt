package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppUpdateInfo
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.update.UpdateDownloadState
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LiveUpdateModal(
    state: UpdateDownloadState,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit
) {
    if (state is UpdateDownloadState.Idle) return

    var dragOffset by remember { mutableFloatStateOf(0f) }

    BackHandler(enabled = true) {
        if (state !is UpdateDownloadState.Downloading) {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020617).copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (state !is UpdateDownloadState.Downloading) onDismiss() }
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .pointerInput(state) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffset > 120f && state !is UpdateDownloadState.Downloading) {
                                onDismiss()
                            }
                            dragOffset = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            dragOffset += dragAmount
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            cornerRadius = 28.dp,
            accentBorder = SkyAccent,
            contentPadding = PaddingValues(20.dp)
        ) {
            when (state) {
                UpdateDownloadState.Checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = SkyAccent)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "جاري التحقق من وجود تحديثات...",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }

                UpdateDownloadState.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealAccent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("التطبيق محدّث لأحدث إصدار", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("الإصدار المثبت حالياً: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    CyanGlowButton(text = "حسناً", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                }

                is UpdateDownloadState.Available -> {
                    UpdateContentLayout(
                        statusLabel = "تحديث جديد متاح الآن",
                        info = state.info,
                        progress = null,
                        downloadedMb = null,
                        totalMb = null
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPillChip(
                            text = "لاحقاً",
                            selected = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(0.4f)
                        )
                        CyanGlowButton(
                            text = "تنزيل التحديث",
                            icon = Icons.Rounded.Download,
                            onClick = { onStartDownload(state.info) },
                            modifier = Modifier.weight(0.6f),
                            testTag = "start_update_download_button"
                        )
                    }
                }

                is UpdateDownloadState.Downloading -> {
                    UpdateContentLayout(
                        statusLabel = "جاري تنزيل التحديث...",
                        info = state.info,
                        progress = state.progress,
                        downloadedMb = state.downloadedMb,
                        totalMb = state.totalMb
                    )
                    Spacer(Modifier.height(16.dp))
                    GlassPillChip(
                        text = "إلغاء التنزيل",
                        selected = true,
                        onClick = onCancelDownload,
                        accentColor = DangerCoral,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cancel_update_download_button"
                    )
                }

                is UpdateDownloadState.ReadyToInstall -> {
                    UpdateContentLayout(
                        statusLabel = "اكتمل التنزيل — جاهز للتثبيت",
                        info = state.info,
                        progress = 1f,
                        downloadedMb = state.info.apkSizeMb.toDoubleOrNull(),
                        totalMb = state.info.apkSizeMb.toDoubleOrNull()
                    )
                    Spacer(Modifier.height(16.dp))
                    CyanGlowButton(
                        text = "تثبيت التحديث الآن",
                        icon = Icons.Rounded.InstallMobile,
                        onClick = { onInstallApk(state.apkFile) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "install_update_button"
                    )
                }

                is UpdateDownloadState.Error -> {
                    Text("تعذر إتمام التحديث", style = MaterialTheme.typography.titleLarge, color = DangerCoral)
                    Spacer(Modifier.height(6.dp))
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPillChip(
                            text = "إغلاق",
                            selected = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(0.45f)
                        )
                        if (state.info != null) {
                            CyanGlowButton(
                                text = "إعادة المحاولة",
                                icon = Icons.Rounded.Refresh,
                                onClick = { onStartDownload(state.info) },
                                modifier = Modifier.weight(0.55f)
                            )
                        }
                    }
                }

                UpdateDownloadState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun UpdateContentLayout(
    statusLabel: String,
    info: AppUpdateInfo,
    progress: Float?,
    downloadedMb: Double?,
    totalMb: Double?
) {
    // Header Card
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.tabaa_icon_foreground_1797598208647),
            contentDescription = "أيقونة مكتبتي",
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, SkyAccent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = SkyAccent
            )
            Text(
                text = "الإصدار المثبت حالياً: \u2066v${BuildConfig.VERSION_NAME}\u2069",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularNumFeature),
                color = TextSecondary
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    // Metadata Chips Row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (info.releaseDate.isNotBlank()) {
            MetaChip(info.releaseDate)
        }
        MetaChip("${info.apkSizeMb} MB")
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            MetaChip("v${BuildConfig.VERSION_NAME} -> v${info.versionName}")
        }
    }

    if (progress != null) {
        Spacer(Modifier.height(14.dp))
        val pct = (progress * 100f).roundToInt().coerceIn(0, 100)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("التقدم", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumFeature),
                color = TealAccent
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = SkyAccent,
            trackColor = SkyAccent.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        if (downloadedMb != null && totalMb != null) {
            Spacer(Modifier.height(6.dp))
            val dlVal = downloadedMb.coerceAtLeast(0.0)
            val totVal = maxOf(totalMb, dlVal)
            val dlText = String.format(Locale.US, "%.1f", dlVal)
            val totText = String.format(Locale.US, "%.1f", totVal)
            Text(
                text = "تم تنزيل \u2066$dlText MB\u2069 | الحجم الكلي: \u2066$totText MB\u2069",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularNumFeature),
                color = TextSecondary
            )
        }
    }

    if (info.releaseNotes.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = "ما تم إضافته أو تحديثه",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        info.releaseNotes.forEach { note ->
            Text(
                text = "• $note",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceElevated.copy(alpha = 0.74f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularNumFeature),
            color = TextPrimary
        )
    }
}
