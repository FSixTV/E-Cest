package com.ecest.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.AffiliateLink
import com.ecest.app.data.model.AuditLogEntry
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Campaign
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.CouponDiscountType
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.Order
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.PaymentTransaction
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.RefundRequest
import com.ecest.app.data.model.Store
import com.ecest.app.data.model.StoreStatus
import com.ecest.app.data.model.UserAccount
import com.ecest.app.data.model.UserRole
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextSecondary

@Composable
fun RoleDashboardScreen(
    session: AuthSession?,
    users: List<UserAccount>,
    stores: List<Store>,
    products: List<Product>,
    coupons: List<Coupon>,
    claimedCouponCount: Int,
    orders: List<Order>,
    transactions: List<PaymentTransaction>,
    refunds: List<RefundRequest>,
    campaigns: List<Campaign>,
    affiliateLinks: List<AffiliateLink>,
    auditLogs: List<AuditLogEntry>,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onToggleUserActive: (String) -> Unit,
    onUpdateStoreStatus: (String, StoreStatus) -> Unit,
    onUpsertProduct: (String?, String, String, String, String, String, String) -> Unit,
    onUpdateBasicStock: (String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onCreateCoupon: (String, CouponScope, String?, CouponDiscountType, String, String, String, String) -> Unit,
    onToggleCouponActive: (String) -> Unit,
    onAddStoreStaff: (String, String, CharArray) -> Unit,
    onAdvanceShipping: (String, OrderStatus, String, String) -> Unit,
    onDecideRefund: (String, Boolean) -> Unit,
    onCreateCampaign: (String, String, String) -> Unit,
    onToggleCampaign: (String) -> Unit,
    onPostInfluencerPromo: (String, String, String, Int, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ECestSurface)
    ) {
        Surface(color = ECestPrimary, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session == null) "Account & Role Workspace" else session.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = if (session == null) {
                            "Guest Mode — Sign in for Customer or Staff workspace"
                        } else {
                            "${session.role.label} • ${session.subRole.label} (${session.username})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (session != null) {
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign Out")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        if (session == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = ECestPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Text("You are browsing in Guest Mode", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sign in to access Customer checkout or Store, Logistic, Finance, PR, Influencer, and Admin tools.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ECestTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onOpenLogin,
                    colors = ButtonDefaults.buttonColors(containerColor = ECestAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Sign In Now")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    when (session.role) {
                        UserRole.ADMIN -> AdminDashboardSection(
                            users = users,
                            stores = stores,
                            products = products,
                            coupons = coupons,
                            auditLogs = auditLogs,
                            onToggleUserActive = onToggleUserActive,
                            onUpdateStoreStatus = onUpdateStoreStatus,
                            onDeleteProduct = onDeleteProduct,
                            onToggleCoupon = onToggleCouponActive
                        )

                        UserRole.CUSTOMER -> {
                            val myOrderCount = orders.count { it.customerId == session.userId }
                            DashboardCard {
                                Text("Customer Account Overview", style = MaterialTheme.typography.titleMedium, color = ECestPrimary)
                                StatusPill("Verified Shopper", ECestInfoSoft, ECestPrimary)
                                Text("Orders placed: $myOrderCount", style = MaterialTheme.typography.bodyMedium)
                                Text("Claimed vouchers: $claimedCouponCount", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Use Marketplace to shop, Vouchers to claim coupons, and Orders to track 8-step shipping or post Verified Purchase reviews.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ECestTextSecondary
                                )
                            }
                        }

                        UserRole.STORE -> StoreDashboardSection(
                            session = session,
                            products = products,
                            orders = orders,
                            coupons = coupons,
                            users = users,
                            onUpsertProduct = onUpsertProduct,
                            onUpdateBasicStock = onUpdateBasicStock,
                            onDeleteProduct = onDeleteProduct,
                            onCreateStoreCoupon = { code, type, value, minSpend, maxDiscount, desc ->
                                onCreateCoupon(code, CouponScope.STORE, session.storeId, type, value, minSpend, maxDiscount, desc)
                            },
                            onAddStoreStaff = onAddStoreStaff,
                            onPackOrder = { orderId ->
                                onAdvanceShipping(orderId, OrderStatus.PACKING, "ECS Store Warehouse", "Parcel packed and sealed")
                            }
                        )

                        UserRole.LOGISTIC -> LogisticDashboardSection(
                            session = session,
                            orders = orders,
                            onAdvanceShipping = onAdvanceShipping
                        )

                        UserRole.FINANCE -> FinanceDashboardSection(
                            transactions = transactions,
                            refunds = refunds,
                            orders = orders,
                            onDecideRefund = onDecideRefund
                        )

                        UserRole.PR -> PrDashboardSection(
                            coupons = coupons,
                            campaigns = campaigns,
                            onCreatePlatformCoupon = { code, type, value, minSpend, maxDiscount, desc ->
                                onCreateCoupon(code, CouponScope.PLATFORM, null, type, value, minSpend, maxDiscount, desc)
                            },
                            onToggleCoupon = onToggleCouponActive,
                            onCreateCampaign = onCreateCampaign,
                            onToggleCampaign = onToggleCampaign
                        )

                        UserRole.INFLUENCER -> InfluencerDashboardSection(
                            session = session,
                            products = products,
                            affiliateLinks = affiliateLinks,
                            onPostPromo = onPostInfluencerPromo
                        )
                    }
                }
            }
        }
    }
}
