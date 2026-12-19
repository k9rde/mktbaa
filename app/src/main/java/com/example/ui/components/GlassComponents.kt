package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Shop
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DeepCanvasBottom
import com.example.ui.theme.DeepCanvasMid
import com.example.ui.theme.DeepCanvasTop
import com.example.ui.theme.GlassShadowAmbient
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.InstagramViolet
import com.example.ui.theme.LocalGlassOpacity
import com.example.ui.theme.PrismIndigoOrb
import com.example.ui.theme.PrismMintOrb
import com.example.ui.theme.PrismSkyOrb
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dark Liquid Glass gradient canvas (#050B16 -> #091B2C) with subtle cyan/teal ambient glow orbs.
 */
@Composable
fun DarkLiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepCanvasTop, DeepCanvasMid, DeepCanvasBottom)
                )
            )
            .drawBehind {
                // Top-right glowing cyan ambient orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PrismSkyOrb.copy(alpha = 0.19f), Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.08f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.86f, size.height * 0.08f)
                )
                // Upper-left deep azure ambient bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PrismIndigoOrb.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.28f),
                        radius = size.width * 0.64f
                    ),
                    radius = size.width * 0.64f,
                    center = Offset(size.width * 0.14f, size.height * 0.28f)
                )
                // Bottom-left glowing teal ambient orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PrismMintOrb.copy(alpha = 0.17f), Color.Transparent),
                        center = Offset(size.width * 0.20f, size.height * 0.84f),
                        radius = size.width * 0.76f
                    ),
                    radius = size.width * 0.76f,
                    center = Offset(size.width * 0.20f, size.height * 0.84f)
                )
            },
        content = content
    )
}

@Composable
fun IosLiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) = DarkLiquidGlassBackground(modifier = modifier, content = content)

/**
 * 20dp–28dp Dark Liquid Glass card with 1dp specular border, adjustable glass opacity, and inner glow.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val opacity = LocalGlassOpacity.current
    val shape = RoundedCornerShape(cornerRadius)
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dark_glass_scale"
    )

    val topAlpha = (opacity + 0.18f).coerceIn(0.24f, 0.92f)
    val midAlpha = opacity.coerceIn(0.18f, 0.84f)
    val botAlpha = (opacity + 0.08f).coerceIn(0.20f, 0.88f)

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF132A45).copy(alpha = topAlpha),
            SurfaceElevated.copy(alpha = midAlpha),
            DeepCanvasBottom.copy(alpha = botAlpha)
        )
    )

    val rimBrush = if (accentBorder != null) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                accentBorder.copy(alpha = 0.58f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                SkyAccent.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = GlassShadowAmbient,
                spotColor = (accentBorder ?: SkyAccent).copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = SkyAccent),
                        onClick = {
                            SoundHapticEngine.triggerClick(view)
                            onClick()
                        }
                    )
                } else Modifier
            )
    ) {
        // Specular top edge sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.36f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * #38BDF8 -> #2DD4BF pill CTA button with dark high-contrast text and soft outer glow.
 */
@Composable
fun CyanGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val view = LocalView.current
    val shape = CircleShape
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(SkyAccent, CyanGlow))
    } else {
        Brush.horizontalGradient(listOf(SkyAccent.copy(alpha = 0.35f), CyanGlow.copy(alpha = 0.35f)))
    }

    Button(
        onClick = {
            SoundHapticEngine.triggerPop(view)
            onClick()
        },
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = DarkOnAccent,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = DarkOnAccent.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = SkyAccent.copy(alpha = 0.45f),
                        spotColor = TealAccent.copy(alpha = 0.45f)
                    )
                } else Modifier
            )
            .background(brush, shape)
            .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DarkOnAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = DarkOnAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = SkyAccent,
    testTag: String? = null
) {
    val view = LocalView.current
    val opacity = LocalGlassOpacity.current
    val shape = CircleShape
    Surface(
        onClick = {
            SoundHapticEngine.triggerClick(view)
            onClick()
        },
        shape = shape,
        color = if (selected) {
            accentColor.copy(alpha = 0.22f)
        } else {
            SurfaceElevated.copy(alpha = (opacity + 0.14f).coerceIn(0.32f, 0.80f))
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.18f)
        ),
        shadowElevation = if (selected) 6.dp else 1.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) accentColor else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0E2A42).copy(alpha = 0.85f))
                    .border(1.dp, SkyAccent.copy(alpha = 0.28f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SkyAccent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(22.dp))
                CyanGlowButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ShopLogoThumbnail(
    logoUrl: String?,
    size: Dp = 44.dp,
    cornerRadius: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(logoUrl) {
        if (!logoUrl.isNullOrBlank() && logoUrl.startsWith("data:image")) {
            try {
                val base64 = logoUrl.substringAfter("base64,", "")
                if (base64.isNotEmpty()) {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } catch (_: Exception) {
                null
            }
        } else null
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = SkyAccent.copy(alpha = 0.30f),
                spotColor = TealAccent.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(Color(0xFF0A2033))
            .border(1.dp, SkyAccent.copy(alpha = 0.42f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "شعار المكتبة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.tabaa_icon_foreground_1797598208647),
                contentDescription = "شعار مكتبتي",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PersistentShopHeaderBar(
    shop: Shop,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val opacity = LocalGlassOpacity.current
    val shape = RoundedCornerShape(22.dp)
    val statusLine = when {
        !isOnline -> "غير متصل • محفوظ محلياً"
        shop.acceptingOrders -> "مفتوح • مزامنة سحابية"
        else -> "مغلق مؤقتاً • مزامنة سحابية"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF081728).copy(alpha = (opacity + 0.36f).coerceIn(0.60f, 0.90f)),
                        Color(0xFF0B1F33).copy(alpha = (opacity + 0.32f).coerceIn(0.56f, 0.88f))
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShopLogoThumbnail(logoUrl = shop.logoUrl, size = 44.dp, cornerRadius = 13.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shop.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusLine,
                style = MaterialTheme.typography.labelMedium,
                color = if (!isOnline) Color(0xFFFBBF24) else if (shop.acceptingOrders) TextSecondary else DangerCoral,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LabeledGlassInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    labelIcon: ImageVector? = null,
    labelIconTint: Color = SkyAccent,
    required: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    ltrText: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            if (labelIcon != null) {
                Icon(
                    imageVector = labelIcon,
                    contentDescription = null,
                    tint = labelIconTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            if (required) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "*",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DangerCoral
                )
            }
        }
        val fieldContent: @Composable () -> Unit = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = TextSecondary.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = singleLine,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF061322).copy(alpha = 0.90f),
                    unfocusedContainerColor = Color(0xFF061322).copy(alpha = 0.72f),
                    focusedBorderColor = SkyAccent.copy(alpha = 0.85f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = SkyAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            )
        }
        if (ltrText) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                fieldContent()
            }
        } else {
            fieldContent()
        }
    }
}

@Composable
fun GlassShimmerCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    LiquidGlassCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(18.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SkyAccent.copy(alpha = alpha * 0.45f))
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = alpha * 0.25f))
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(CircleShape)
                .background(TealAccent.copy(alpha = alpha * 0.30f))
        )
    }
}

@Composable
fun CelebrationParticlesOverlay(
    visible: Boolean,
    bannerText: String,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(2300)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(tween(260))
    ) {
        val transition = rememberInfiniteTransition(label = "particles")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
            label = "particle_progress"
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height * 0.28f
                val colors = listOf(SkyAccent, TealAccent, Color(0xFFFBBF24), Color(0xFFF472B6))
                for (i in 0 until 28) {
                    val angle = (i * 137.5f) * (Math.PI / 180.0)
                    val radius = (40f + (i % 7) * 38f) * (0.35f + progress)
                    val x = centerX + (cos(angle) * radius).toFloat()
                    val y = centerY + (sin(angle) * radius).toFloat()
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = (1f - progress * 0.75f).coerceIn(0f, 1f)),
                        radius = 4f + (i % 4) * 2.5f,
                        center = Offset(x, y)
                    )
                }
            }

            LiquidGlassCard(
                modifier = Modifier
                    .padding(top = 64.dp, start = 24.dp, end = 24.dp)
                    .fillMaxWidth(),
                cornerRadius = 24.dp,
                accentBorder = TealAccent,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ContactDeveloperCard(
    onOpenWhatsApp: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "للتواصل مع المطور",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SkyAccent
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "k9rde",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary.copy(alpha = 0.72f)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        // Left = WhatsApp (Play Store style), Right = Instagram (Play Store style)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            SoundHapticEngine.triggerPop(view)
                            onOpenWhatsApp()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("contact_whatsapp_button")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_whatsapp_store),
                        contentDescription = "تواصل عبر واتساب",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = WhatsAppGreen.copy(alpha = 0.45f),
                                spotColor = WhatsAppGreen.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, WhatsAppGreen.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "WhatsApp",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = WhatsAppGreen,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(22.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            SoundHapticEngine.triggerPop(view)
                            onOpenInstagram()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("contact_instagram_button")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_instagram_store),
                        contentDescription = "تواصل عبر انستغرام",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = InstagramPink.copy(alpha = 0.45f),
                                spotColor = InstagramViolet.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                1.dp,
                                Brush.linearGradient(listOf(InstagramPink.copy(alpha = 0.6f), InstagramViolet.copy(alpha = 0.6f))),
                                RoundedCornerShape(18.dp)
                            )
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Instagram",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InstagramPink,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "+9647746088000 • @0nusn",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

