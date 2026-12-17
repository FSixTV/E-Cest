package com.ecest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.CartItem
import com.ecest.app.data.model.CheckoutPricing
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.Product
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestDanger
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSecondary
import com.ecest.app.ui.theme.ECestSuccess
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    products: List<Product>,
    coupons: List<Coupon>,
    claimedCouponIds: Set<String>,
    selectedStoreCouponId: String?,
    selectedPlatformCouponId: String?,
    pricing: CheckoutPricing,
    idempotencyKey: String,
    onUpdateQuantity: (String, Int) -> Unit,
    onSelectStoreCoupon: (String?) -> Unit,
    onSelectPlatformCoupon: (String?) -> Unit,
    onCheckout: (String, String, Boolean) -> Unit
) {
    val productMap = products.associateBy { it.id }
    val storeCoupons = coupons.filter { it.isActive && it.scope == CouponScope.STORE && it.id in claimedCouponIds }
    val platformCoupons = coupons.filter { it.isActive && it.scope == CouponScope.PLATFORM && it.id in claimedCouponIds }

    var paymentMethod by remember { mutableStateOf("VISA") }
    var cardLast4 by remember { mutableStateOf("4242") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ECestSurface)
    ) {
        Surface(color = ECestPrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Cart & Secure Checkout", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    text = "Live repository pricing • 2-Tier coupons • Idempotent payment",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        if (cartItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Your cart is empty", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Browse products in Marketplace and tap Add to Cart.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ECestTextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(cartItems, key = { it.productId }) { item ->
                    val product = productMap[item.productId]
                    if (product != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ECestBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${formatBaht(product.price)} • Stock: ${product.stock}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ECestSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateQuantity(product.id, item.quantity - 1) }) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "${item.quantity}",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { onUpdateQuantity(product.id, item.quantity + 1) },
                                        enabled = item.quantity < product.stock
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2-Tier Coupon Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ECestBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("2-Tier Voucher Stack", style = MaterialTheme.typography.titleMedium)

                            Text("Tier 1: Store Coupon", style = MaterialTheme.typography.titleSmall, color = ECestSecondary)
                            if (storeCoupons.isEmpty()) {
                                Text("No claimed store coupons.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(storeCoupons, key = { it.id }) { cp ->
                                        val selected = cp.id == selectedStoreCouponId
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectStoreCoupon(cp.id) },
                                            label = { Text("${cp.code} (min ฿${cp.minSpend.toInt()})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ECestPrimary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            Text("Tier 2: Platform Coupon", style = MaterialTheme.typography.titleSmall, color = ECestAccent)
                            if (platformCoupons.isEmpty()) {
                                Text("No claimed platform coupons.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(platformCoupons, key = { it.id }) { cp ->
                                        val selected = cp.id == selectedPlatformCouponId
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectPlatformCoupon(cp.id) },
                                            label = { Text("${cp.code} (min ฿${cp.minSpend.toInt()})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ECestAccent,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            if (!pricing.validationNote.isNullOrBlank()) {
                                Text(
                                    text = pricing.validationNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ECestDanger
                                )
                            }
                        }
                    }
                }

                // Tokenized Payment Method (Never raw PAN/CVV)
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ECestBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = ECestPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tokenized Payment Vault", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Raw card numbers & CVV are never stored. Only masked last-4 and gateway token are recorded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestTextSecondary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("VISA", "Mastercard", "PromptPay").forEach { method ->
                                    FilterChip(
                                        selected = paymentMethod == method,
                                        onClick = { paymentMethod = method },
                                        label = { Text(method) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = cardLast4,
                                onValueChange = { cardLast4 = it.filter(Char::isDigit).take(4) },
                                label = { Text("Masked Reference (Last 4 digits)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Idempotency Key: ${idempotencyKey.take(22)}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestTextSecondary
                            )
                        }
                    }
                }

                // Pricing Breakdown & Pay Button
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ECestBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryRow("Subtotal (Live Repo Price)", formatBaht(pricing.subtotal), ECestTextPrimary)
                            SummaryRow(
                                "Store Coupon ${pricing.appliedStoreCouponCode?.let { "($it)" } ?: ""}",
                                "-${formatBaht(pricing.storeDiscount)}",
                                ECestSuccess
                            )
                            SummaryRow(
                                "Platform Coupon ${pricing.appliedPlatformCouponCode?.let { "($it)" } ?: ""}",
                                "-${formatBaht(pricing.platformDiscount)}",
                                ECestSuccess
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ECestBorder)
                            SummaryRow("Net Payable", formatBaht(pricing.finalTotal), ECestPrimary, bold = true)

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onCheckout(cardLast4, paymentMethod, false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pay ${formatBaht(pricing.finalTotal)} Safely")
                            }

                            OutlinedButton(
                                onClick = { onCheckout(cardLast4, paymentMethod, true) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ECestDanger)
                            ) {
                                Text("Test Payment Failure State", color = ECestDanger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = ECestTextPrimary
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
