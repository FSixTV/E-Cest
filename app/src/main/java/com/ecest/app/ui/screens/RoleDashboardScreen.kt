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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.ecest.app.data.model.AppLanguage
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
import com.ecest.app.data.model.ThemeMode
import com.ecest.app.data.model.UserAccount
import com.ecest.app.data.model.UserRole
import com.ecest.app.ui.components.LanguageSwitcherPill
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.i18n.Strings
import com.ecest.app.ui.theme.ECestThemeColors

@Composable
fun RoleDashboardScreen(
    session: AuthSession?,
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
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
    onUpsertProduct: (String?, String, String, String, String, String, String, String) -> Unit,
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
    val colors = ECestThemeColors
    val strings = Strings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Surface(color = colors.headerBg, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session == null) strings.profileSettingsTitle else session.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = if (session == null) {
                            strings.guestBrowseSubtitle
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
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = strings.signOut)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Preferences Card: Language (TH | EN) & Theme (Light / Dark / System)
            item {
                DashboardCard {
                    Text(
                        text = strings.appearanceLanguageSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.languageSettingLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        LanguageSwitcherPill(
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onHeader = false
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.themeSettingLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeOptions = listOf(
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.SYSTEM to strings.themeSystem
                        )
                        themeOptions.forEach { (mode, label) ->
                            val selected = themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectThemeMode(mode) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (session == null) {
                item {
                    DashboardCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = colors.primary)
                            Text(strings.guestModeBannerTitle, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.guestModeBannerDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.signInNow)
                        }
                    }
                }
            } else {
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
                            onUpsertProduct = onUpsertProduct,
                            onDeleteProduct = onDeleteProduct,
                            onToggleCoupon = onToggleCouponActive
                        )

                        UserRole.CUSTOMER -> {
                            val myOrderCount = orders.count { it.customerId == session.userId }
                            DashboardCard {
                                Text(strings.roleCustomerHeader, style = MaterialTheme.typography.titleMedium, color = colors.primary)
                                StatusPill("Verified Shopper", colors.infoSoft, colors.primary)
                                Text("Orders placed: $myOrderCount", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("Claimed vouchers: $claimedCouponCount", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(
                                    "Use Marketplace to shop, Vouchers to claim coupons, and Orders to track 8-step shipping or post Verified Purchase reviews.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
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
