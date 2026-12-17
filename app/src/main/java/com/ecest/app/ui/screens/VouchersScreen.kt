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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.CouponDiscountType
import com.ecest.app.data.model.CouponScope
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestAccentSoft
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSuccess
import com.ecest.app.ui.theme.ECestSuccessSoft
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary

@Composable
fun VouchersScreen(
    session: AuthSession?,
    coupons: List<Coupon>,
    claimedIds: Set<String>,
    onClaimCoupon: (String) -> Unit
) {
    val activeCoupons = coupons.filter { it.isActive }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ECestSurface)
    ) {
        Surface(color = ECestPrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "E-Cest Voucher Center",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Stack 1 Store Coupon + 1 Platform Coupon at checkout",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(activeCoupons, key = { it.id }) { coupon ->
                val isClaimed = coupon.id in claimedIds && session != null
                val discountLabel = when (coupon.discountType) {
                    CouponDiscountType.FIXED -> "${formatBaht(coupon.discountValue)} OFF"
                    CouponDiscountType.PERCENT -> "${coupon.discountValue.toInt()}% OFF"
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ECestBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ConfirmationNumber,
                            contentDescription = null,
                            tint = if (coupon.scope == CouponScope.PLATFORM) ECestAccent else ECestPrimary
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = coupon.scope.name,
                                    backgroundColor = if (coupon.scope == CouponScope.PLATFORM) ECestAccentSoft else ECestInfoSoft,
                                    contentColor = if (coupon.scope == CouponScope.PLATFORM) ECestAccent else ECestPrimary
                                )
                                StatusPill(
                                    text = discountLabel,
                                    backgroundColor = ECestSuccessSoft,
                                    contentColor = ECestSuccess
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = coupon.code,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ECestTextPrimary
                            )
                            Text(
                                text = coupon.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestTextSecondary
                            )
                        }

                        if (isClaimed) {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Claimed")
                            }
                        } else {
                            Button(
                                onClick = { onClaimCoupon(coupon.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (session == null) "Sign In" else "Claim")
                            }
                        }
                    }
                }
            }
        }
    }
}
