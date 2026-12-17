package com.ecest.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.ShippingEvent
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestAccentSoft
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestDanger
import com.ecest.app.ui.theme.ECestDangerSoft
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSecondary
import com.ecest.app.ui.theme.ECestSuccess
import com.ecest.app.ui.theme.ECestSuccessSoft
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary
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
    val bg = if (isInfluencer) ECestAccentSoft else ECestSuccessSoft
    val fg = if (isInfluencer) ECestAccent else ECestSuccess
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
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ECestBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(ECestSurface, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(product.category),
                    contentDescription = product.category,
                    tint = ECestPrimary,
                    modifier = Modifier.size(42.dp)
                )
                StatusPill(
                    text = product.category,
                    backgroundColor = Color.White,
                    contentColor = ECestSecondary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = ECestTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = formatBaht(product.price),
                style = MaterialTheme.typography.titleMedium,
                color = ECestPrimary,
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
                        tint = ECestAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${product.rating} • ${product.soldCount} sold",
                        style = MaterialTheme.typography.bodySmall,
                        color = ECestTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val stockText = if (product.stock > 0) "Stock: ${product.stock}" else "Out of stock"
            val stockColor = if (product.stock > 0) ECestSuccess else ECestDanger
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
        // Compact 8-step progress indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            coreSteps.forEach { step ->
                val completed = currentStatus.stepIndex >= step.stepIndex &&
                    currentStatus != OrderStatus.FAILED_DELIVERY
                val dotColor = when {
                    currentStatus == OrderStatus.FAILED_DELIVERY && step == OrderStatus.OUT_FOR_DELIVERY -> ECestDanger
                    completed -> ECestPrimary
                    else -> ECestBorder
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(dotColor, CircleShape)
                )
            }
        }

        // Event audit trail
        history.reversed().forEach { event ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ECestSurface, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (event.status == OrderStatus.FAILED_DELIVERY) ECestDanger else ECestSecondary,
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
                            color = ECestTextPrimary
                        )
                        Text(
                            text = event.timestampLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = ECestTextSecondary
                        )
                    }
                    Text(
                        text = "${event.location} — ${event.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ECestTextSecondary
                    )
                    Text(
                        text = "Updated by: ${event.updatedBy}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ECestSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> ECestSuccessSoft to ECestSuccess
        OrderStatus.FAILED_DELIVERY -> ECestDangerSoft to ECestDanger
        OrderStatus.PENDING_PAYMENT -> ECestAccentSoft to ECestAccent
        else -> ECestInfoSoft to ECestPrimary
    }
    StatusPill(text = status.label, backgroundColor = bg, contentColor = fg)
}
