package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.OrderStatus
import com.example.data.PrintOrder
import com.example.data.Shop
import com.example.data.UiState
import com.example.ui.components.CyanGlowButton
import com.example.ui.components.GlassEmptyStateCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassShimmerCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoundHapticEngine
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DialogSurfaceDark
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusPickedUp
import com.example.ui.theme.StatusPrinting
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusReceived
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TabularNumFeature
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    shop: Shop,
    ordersState: UiState<List<PrintOrder>>,
    isOnline: Boolean,
    onAdvanceStatus: (PrintOrder, OrderStatus) -> Unit,
    onPrintOrder: (PrintOrder) -> Unit,
    onAddWalkInOrder: (
        customerName: String,
        customerPhone: String,
        fileName: String,
        pageCount: Int,
        colorMode: String,
        duplexMode: String,
        copies: Int,
        binding: Boolean,
        notes: String?
    ) -> Unit,
    onResetOrders: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val view = LocalView.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Shop Banner
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (shop.acceptingOrders) TealAccent else DangerCoral)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (shop.acceptingOrders) "يستقبل • التالي #${shop.nextOrderNumber}" else "متوقف مؤقتاً",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularNumFeature),
                            color = if (shop.acceptingOrders) TealAccent else DangerCoral,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            SoundHapticEngine.triggerClick(view)
                            showResetDialog = true
                        },
                        shape = CircleShape,
                        color = DangerCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("reset_orders_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "تصفير الطلبات وإعادة التسلسل",
                                tint = DangerCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    GlassPillChip(
                        text = "+ طلب",
                        selected = true,
                        onClick = { showAddDialog = true },
                        accentColor = TealAccent,
                        testTag = "add_walkin_order_button"
                    )
                }
            }

            AnimatedVisibility(visible = !isOnline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StatusPrinting.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = StatusPrinting,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "وضع عدم الاتصال — ستتزامن التعديلات فور عودة الإنترنت",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusPrinting
                    )
                }
            }
        }

        // Glass-Pill Filter Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPillChip(
                text = "الكل",
                selected = selectedFilter == null,
                onClick = { selectedFilter = null },
                testTag = "filter_all"
            )
            OrderStatus.entries.forEach { status ->
                GlassPillChip(
                    text = status.arabicLabel,
                    selected = selectedFilter == status,
                    onClick = { selectedFilter = status },
                    accentColor = statusColor(status),
                    testTag = "filter_${status.wireValue}"
                )
            }
        }

        // Orders List
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { isRefreshing = false },
            modifier = Modifier.weight(1f)
        ) {
            when (ordersState) {
                UiState.Loading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(3) { GlassShimmerCard() }
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        GlassEmptyStateCard(
                            icon = Icons.Rounded.Description,
                            title = "تعذر تحميل الطلبات",
                            subtitle = ordersState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(ordersState.data, selectedFilter) {
                        if (selectedFilter == null) ordersState.data
                        else ordersState.data.filter { it.orderStatus == selectedFilter }
                    }
                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            GlassEmptyStateCard(
                                icon = Icons.Rounded.Print,
                                title = "لا توجد طلبات حالياً",
                                subtitle = "عندما يمسح الطالب باركود المكتبة ويرسل ملفه سيظهر الطلب هنا فوراً مع إشعار صوتي.",
                                actionLabel = "إضافة طلب تجريبي / يدوي",
                                onAction = { showAddDialog = true }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { order ->
                                OrderGlassCard(
                                    order = order,
                                    onAdvance = { next -> onAdvanceStatus(order, next) },
                                    onPrint = { onPrintOrder(order) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWalkInOrderDialog(
            shop = shop,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, phone, file, pages, color, duplex, copies, binding, notes ->
                showAddDialog = false
                onAddWalkInOrder(name, phone, file, pages, color, duplex, copies, binding, notes)
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = DialogSurfaceDark,
            title = {
                Text(
                    text = "تصفير الطلبات والتسلسل؟",
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "سيتم حذف جميع الطلبات الحالية وإرجاع تسلسل الطلبات إلى #1. يمكنك استخدام هذا الإجراء في أي وقت لبدء يوم أو دفعة جديدة.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SoundHapticEngine.triggerPop(view)
                        showResetDialog = false
                        onResetOrders()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_reset_orders_button")
                ) {
                    Text("نعم، تصفير الكل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_reset_orders_button")
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun OrderGlassCard(
    order: PrintOrder,
    onAdvance: (OrderStatus) -> Unit,
    onPrint: () -> Unit
) {
    val status = order.orderStatus
    val accent = statusColor(status)
    val timeText = remember(order.createdAt) {
        val date = order.createdAt?.toDate()
        if (date != null) SimpleDateFormat("hh:mm a", Locale("en")).format(date) else "الآن"
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.orderNumber}"),
        cornerRadius = 24.dp,
        accentBorder = accent
    ) {
        // Header Row: Order Number + Status Badge + Price
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "#${order.orderNumber}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TabularNumFeature
                            ),
                            color = accent
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${order.customerPhone} • $timeText",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularNumFeature),
                            color = TextSecondary
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(TealAccent.copy(alpha = 0.16f))
                        .border(1.dp, TealAccent.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${order.totalPrice.toInt()} د.ع",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TabularNumFeature
                        ),
                        color = TealAccent
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = status.arabicLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // File + Format Pill
        val typeBadge = fileTypeLabel(order.fileType)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceElevated.copy(alpha = 0.65f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = SkyAccent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = order.fileName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SkyAccent.copy(alpha = 0.18f))
                    .border(1.dp, SkyAccent.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = typeBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SkyAccent
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpecBadge("${order.pageCount} صفحة", Icons.Rounded.Description)
            SpecBadge(if (order.isColor) "ملون" else "عادي (أبيض/أسود)", Icons.Rounded.Palette)
            SpecBadge(if (order.isDuplex) "وجهين" else "وجه واحد", Icons.Rounded.ContentCopy)
            SpecBadge("${order.copies} نسخة", Icons.Rounded.Add)
            if (order.binding) SpecBadge("مع غلاف تجليد", Icons.Rounded.Book)
        }

        if (!order.pageRange.isNullOrBlank() || !order.notes.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = listOfNotNull(
                    order.pageRange?.let { "الصفحات: $it" },
                    order.notes?.let { "ملاحظة: $it" }
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Spacer(Modifier.height(12.dp))
        // 4-step progress strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OrderStatus.entries.forEach { step ->
                val reached = step.stepIndex <= status.stepIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (reached) accent else SkyAccent.copy(alpha = 0.14f))
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassPillChip(
                text = "طباعة",
                selected = true,
                onClick = onPrint,
                accentColor = SkyAccent,
                modifier = Modifier.weight(0.42f),
                testTag = "print_order_${order.orderNumber}"
            )
            val next = status.nextStatus()
            if (next != null) {
                CyanGlowButton(
                    text = "تغيير: ${next.arabicLabel}",
                    icon = Icons.Rounded.ArrowForward,
                    onClick = { onAdvance(next) },
                    modifier = Modifier.weight(0.58f),
                    testTag = "advance_order_${order.orderNumber}"
                )
            } else {
                Row(
                    modifier = Modifier.weight(0.58f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "مكتمل الاستلام",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecBadge(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfaceElevated.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularNumFeature),
            color = TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun AddWalkInOrderDialog(
    shop: Shop,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String, Int, Boolean, String?) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("ملزمة_الرياضيات.pdf") }
    var pagesText by remember { mutableStateOf("20") }
    var copiesText by remember { mutableStateOf("1") }
    var isColor by remember { mutableStateOf(false) }
    var isDuplex by remember { mutableStateOf(true) }
    var binding by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val pages = pagesText.toIntOrNull()?.coerceIn(1, 5000) ?: 1
    val copies = copiesText.toIntOrNull()?.coerceIn(1, 500) ?: 1
    val price = shop.computeTotalPrice(
        pageCount = pages,
        colorMode = if (isColor) "color" else "bw",
        duplexMode = if (isDuplex) "double" else "single",
        copies = copies,
        binding = binding
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceDark,
        title = { Text("إضافة طلب طباعة جديد", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(customerName, { customerName = it }, "اسم الطالب", "أحمد محمد")
                GlassTextField(customerPhone, { customerPhone = it }, "رقم الهاتف", "07701234567", keyboardType = KeyboardType.Phone)
                GlassTextField(fileName, { fileName = it }, "اسم الملف")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        GlassTextField(pagesText, { pagesText = it.filter(Char::isDigit) }, "الصفحات", keyboardType = KeyboardType.Number)
                    }
                    Box(Modifier.weight(1f)) {
                        GlassTextField(copiesText, { copiesText = it.filter(Char::isDigit) }, "النسخ", keyboardType = KeyboardType.Number)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("طباعة ملونة", color = TextPrimary)
                    Switch(
                        checked = isColor,
                        onCheckedChange = { isColor = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFE0F7FF).copy(alpha = 0.92f),
                            checkedTrackColor = SkyAccent,
                            uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                            uncheckedTrackColor = SurfaceElevated
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("طباعة على الوجهين", color = TextPrimary)
                    Switch(
                        checked = isDuplex,
                        onCheckedChange = { isDuplex = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFE0F7FF).copy(alpha = 0.92f),
                            checkedTrackColor = SkyAccent,
                            uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                            uncheckedTrackColor = SurfaceElevated
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تجليد سلكي", color = TextPrimary)
                    Switch(
                        checked = binding,
                        onCheckedChange = { binding = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFE0F7FF).copy(alpha = 0.92f),
                            checkedTrackColor = TealAccent,
                            uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                            uncheckedTrackColor = SurfaceElevated
                        )
                    )
                }
                GlassTextField(notes, { notes = it }, "ملاحظة (اختياري)")
                Text(
                    text = "السعر المحسوب: ${price.toInt()} د.ع",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularNumFeature),
                    color = TealAccent
                )
            }
        },
        confirmButton = {
            CyanGlowButton(
                text = "إرسال الطلب",
                onClick = {
                    onConfirm(
                        customerName,
                        customerPhone,
                        fileName,
                        pages,
                        if (isColor) "color" else "bw",
                        if (isDuplex) "double" else "single",
                        copies,
                        binding,
                        notes.takeIf { it.isNotBlank() }
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

private fun statusColor(status: OrderStatus): Color = when (status) {
    OrderStatus.RECEIVED -> StatusReceived
    OrderStatus.PRINTING -> StatusPrinting
    OrderStatus.READY -> StatusReady
    OrderStatus.PICKED_UP -> StatusPickedUp
}

private fun fileTypeLabel(fileType: String): String = when (fileType.lowercase()) {
    "pdf" -> "PDF"
    "docx" -> "Word"
    "excel" -> "Excel"
    "ppt" -> "PowerPoint"
    "image" -> "صورة"
    else -> "ملف"
}
