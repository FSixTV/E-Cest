package com.ecest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecest.app.data.model.UserRole
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextSecondary
import com.ecest.app.viewmodel.AppTab
import com.ecest.app.viewmodel.ECestViewModel

@Composable
fun ECestApp(viewModel: ECestViewModel = viewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val stores by viewModel.stores.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val claimedCouponIds by viewModel.claimedCouponIds.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val refunds by viewModel.refunds.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val affiliateLinks by viewModel.affiliateLinks.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedProductId by viewModel.selectedProductId.collectAsStateWithLifecycle()
    val showLoginScreen by viewModel.showLoginScreen.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedStoreCouponId by viewModel.selectedStoreCouponId.collectAsStateWithLifecycle()
    val selectedPlatformCouponId by viewModel.selectedPlatformCouponId.collectAsStateWithLifecycle()
    val checkoutPricing by viewModel.checkoutPricing.collectAsStateWithLifecycle()
    val idempotencyKey by viewModel.idempotencyKey.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val cartTotalQty = cart.sumOf { it.quantity }

    if (showLoginScreen) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = ECestSurface
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                LoginScreen(
                    onBackToGuest = viewModel::closeLogin,
                    onLogin = viewModel::login
                )
            }
        }
        return
    }

    val detailProduct = selectedProductId?.let { id -> products.firstOrNull { it.id == id } }
    if (detailProduct != null) {
        val store = stores.firstOrNull { it.id == detailProduct.storeId }
        val productReviews = reviews.filter { it.productId == detailProduct.id }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = ECestSurface
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                ProductDetailScreen(
                    product = detailProduct,
                    store = store,
                    reviews = productReviews,
                    session = session,
                    canCustomerReview = viewModel.canCurrentCustomerReview(detailProduct.id),
                    onBack = viewModel::closeProductDetail,
                    onAddToCart = { viewModel.addToCart(detailProduct.id, buyNow = false) },
                    onBuyNow = { viewModel.addToCart(detailProduct.id, buyNow = true) },
                    onSubmitReview = { rating, comment ->
                        viewModel.submitCustomerReview(detailProduct.id, rating, comment)
                    }
                )
            }
        }
        return
    }

    Scaffold(
        containerColor = ECestSurface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, ECestBorder)
            ) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            AppTab.HOME -> Icons.Outlined.Storefront
                            AppTab.COUPONS -> Icons.Outlined.ConfirmationNumber
                            AppTab.CART -> Icons.Outlined.ShoppingCart
                            AppTab.ORDERS -> Icons.Outlined.LocalShipping
                            AppTab.ACCOUNT -> if (session != null && session?.role != UserRole.CUSTOMER) {
                                Icons.Outlined.AdminPanelSettings
                            } else {
                                Icons.Outlined.Person
                            }
                        }

                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                if (tab == AppTab.CART && cartTotalQty > 0) {
                                    BadgedBox(badge = { Badge { Text("$cartTotalQty") } }) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ECestPrimary,
                                selectedTextColor = ECestPrimary,
                                indicatorColor = ECestInfoSoft,
                                unselectedIconColor = ECestTextSecondary,
                                unselectedTextColor = ECestTextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (activeTab) {
                AppTab.HOME -> HomeScreen(
                    session = session,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    products = filteredProducts,
                    campaigns = campaigns,
                    syncStatus = syncStatus,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategorySelect = viewModel::selectCategory,
                    onProductClick = viewModel::openProductDetail,
                    onOpenLogin = viewModel::openLogin
                )

                AppTab.COUPONS -> VouchersScreen(
                    session = session,
                    coupons = coupons,
                    claimedIds = claimedCouponIds,
                    onClaimCoupon = viewModel::claimCoupon
                )

                AppTab.CART -> CartCheckoutScreen(
                    cartItems = cart,
                    products = products,
                    coupons = coupons,
                    claimedCouponIds = claimedCouponIds,
                    selectedStoreCouponId = selectedStoreCouponId,
                    selectedPlatformCouponId = selectedPlatformCouponId,
                    pricing = checkoutPricing,
                    idempotencyKey = idempotencyKey,
                    onUpdateQuantity = viewModel::updateCartQuantity,
                    onSelectStoreCoupon = viewModel::selectStoreCoupon,
                    onSelectPlatformCoupon = viewModel::selectPlatformCoupon,
                    onCheckout = viewModel::checkout
                )

                AppTab.ORDERS -> OrdersScreen(
                    session = session,
                    orders = orders,
                    transactions = transactions,
                    refunds = refunds,
                    onOpenProductForReview = viewModel::openProductDetail,
                    onRequestRefund = viewModel::requestRefund
                )

                AppTab.ACCOUNT -> RoleDashboardScreen(
                    session = session,
                    users = users,
                    stores = stores,
                    products = products,
                    coupons = coupons,
                    claimedCouponCount = claimedCouponIds.size,
                    orders = orders,
                    transactions = transactions,
                    refunds = refunds,
                    campaigns = campaigns,
                    affiliateLinks = affiliateLinks,
                    auditLogs = auditLogs,
                    onOpenLogin = viewModel::openLogin,
                    onLogout = viewModel::logout,
                    onToggleUserActive = viewModel::toggleUserActive,
                    onUpdateStoreStatus = viewModel::updateStoreStatus,
                    onUpsertProduct = viewModel::upsertProduct,
                    onUpdateBasicStock = viewModel::updateBasicStock,
                    onDeleteProduct = viewModel::deleteProduct,
                    onCreateCoupon = viewModel::createCoupon,
                    onToggleCouponActive = viewModel::toggleCouponActive,
                    onAddStoreStaff = viewModel::addStoreStaff,
                    onAdvanceShipping = viewModel::advanceShipping,
                    onDecideRefund = viewModel::decideRefund,
                    onCreateCampaign = viewModel::createCampaign,
                    onToggleCampaign = viewModel::toggleCampaign,
                    onPostInfluencerPromo = viewModel::postInfluencerPromo
                )
            }
        }
    }
}
