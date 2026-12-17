package com.ecest.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.ecest.app.data.model.AppLanguage
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.ShippingEvent
import com.ecest.app.ui.i18n.Strings
import com.ecest.app.ui.theme.ECestThemeColors
import java.util.Locale

fun formatBaht(amount: Double): String = "฿${"%,.2f".format(Locale.US, amount)}"

fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "electronics" -> Icons.Outlined.Headphones
    "home & living" -> Icons.Outlined.Lightbulb
    "fashion" -> Icons.Outlined.Checkroom
    "beauty" -> Icons.Outlined.Spa
    "sports" -> Icons.Outlined.FitnessCenter
    "office" -> Icons.Outlined.Chair
    else -> Icons.Outlined.Inventory2
}

@Composable
fun ProductImage(
    imageUrl: String,
    category: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    iconSize: Dp = 36.dp
) {
    val colors = ECestThemeColors
    val shape = RoundedCornerShape(cornerRadius)
    val placeholder: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = contentDescription,
                tint = colors.primary,
                modifier = Modifier.size(iconSize)
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceMuted),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isBlank()) {
            placeholder()
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { placeholder() },
                error = { placeholder() }
            )
        }
    }
}

@Composable
fun LanguageSwitcherPill(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onHeader: Boolean = false
) {
    val colors = ECestThemeColors
    val containerBg = if (onHeader) Color.White.copy(alpha = 0.16f) else colors.surfaceMuted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerBg,
        border = if (onHeader) null else BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLanguage
                val chipBg = when {
                    selected && onHeader -> Color.White
                    selected -> colors.primary
                    else -> Color.Transparent
                }
                val chipFg = when {
                    selected && onHeader -> colors.headerBg
                    selected -> Color.White
                    onHeader -> Color.White
                    else -> colors.textSecondary
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = chipBg,
                    modifier = Modifier.clickable { onSelectLanguage(lang) }
                ) {
                    Text(
                        text = if (lang == AppLanguage.TH) "TH" else "EN",
                        color = chipFg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeToggleIconButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    tint: Color = Color.White
) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = "Toggle Light/Dark theme",
            tint = tint
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VerifiedBadge(
    label: String,
    isInfluencer: Boolean = false
) {
    val colors = ECestThemeColors
    val bg = if (isInfluencer) colors.accentSoft else colors.successSoft
    val fg = if (isInfluencer) colors.accent else colors.success
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Verified,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ProductGridCard(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ECestThemeColors
    val strings = Strings

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardBg),
        border = BorderStroke(1.dp, colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
            ) {
                ProductImage(
                    imageUrl = product.imageUrl,
                    category = product.category,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 8.dp,
                    iconSize = 38.dp
                )
                StatusPill(
                    text = product.category,
                    backgroundColor = colors.cardBg.copy(alpha = 0.92f),
                    contentColor = colors.secondary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = formatBaht(product.price),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${product.rating} • ${product.soldCount} ${strings.soldLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val stockText = if (product.stock > 0) "${strings.stockLabel}: ${product.stock}" else strings.outOfStock
            val stockColor = if (product.stock > 0) colors.success else colors.danger
            Text(
                text = stockText,
                style = MaterialTheme.typography.labelMedium,
                color = stockColor
            )
        }
    }
}

@Composable
fun ShippingTimelineView(
    currentStatus: OrderStatus,
    history: List<ShippingEvent>
) {
    val colors = ECestThemeColors
    val coreSteps = listOf(
        OrderStatus.PENDING_PAYMENT,
        OrderStatus.PAID,
        OrderStatus.PACKING,
        OrderStatus.PICKED_UP,
        OrderStatus.AT_HUB,
        OrderStatus.IN_TRANSIT,
        OrderStatus.OUT_FOR_DELIVERY,
        OrderStatus.DELIVERED
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            coreSteps.forEach { step ->
                val completed = currentStatus.stepIndex >= step.stepIndex &&
                    currentStatus != OrderStatus.FAILED_DELIVERY
                val dotColor = when {
                    currentStatus == OrderStatus.FAILED_DELIVERY && step == OrderStatus.OUT_FOR_DELIVERY -> colors.danger
                    completed -> colors.primary
                    else -> colors.border
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(dotColor, CircleShape)
                )
            }
        }

        history.reversed().forEach { event ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (event.status == OrderStatus.FAILED_DELIVERY) colors.danger else colors.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = event.status.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = event.timestampLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        text = "${event.location} — ${event.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "Updated by: ${event.updatedBy}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val colors = ECestThemeColors
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> colors.successSoft to colors.success
        OrderStatus.FAILED_DELIVERY -> colors.dangerSoft to colors.danger
        OrderStatus.PENDING_PAYMENT -> colors.accentSoft to colors.accent
        else -> colors.infoSoft to colors.primary
    }
    StatusPill(text = status.label, backgroundColor = bg, contentColor = fg)
}
