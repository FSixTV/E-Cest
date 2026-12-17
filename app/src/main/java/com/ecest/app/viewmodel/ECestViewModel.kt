package com.ecest.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecest.app.data.model.AppLanguage
import com.ecest.app.data.model.CheckoutPricing
import com.ecest.app.data.model.CouponDiscountType
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.StoreStatus
import com.ecest.app.data.model.ThemeMode
import com.ecest.app.data.model.UserRole
import com.ecest.app.data.repository.ECestRepository
import com.ecest.app.security.SecureSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab(val label: String) {
    HOME("Marketplace"),
    COUPONS("Vouchers"),
    CART("Cart"),
    ORDERS("Orders"),
    ACCOUNT("Workspace")
}

class ECestViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SecureSessionManager(application)
    private val repository = ECestRepository(sessionManager)

    val session = repository.session
    val users = repository.users
    val stores = repository.stores
    val products = repository.products
    val cart = repository.cart
    val coupons = repository.coupons
    val claimedCouponIds = repository.claimedCouponIds
    val orders = repository.orders
    val transactions = repository.transactions
    val refunds = repository.refunds
    val reviews = repository.reviews
    val campaigns = repository.campaigns
    val affiliateLinks = repository.affiliateLinks
    val auditLogs = repository.auditLogs

    val isSupabaseConfigured: Boolean
        get() = repository.isSupabaseEnabled

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _selectedProductId = MutableStateFlow<String?>(null)
    val selectedProductId: StateFlow<String?> = _selectedProductId.asStateFlow()

    private val _showLoginScreen = MutableStateFlow(false)
    val showLoginScreen: StateFlow<Boolean> = _showLoginScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedStoreCouponId = MutableStateFlow<String?>(null)
    val selectedStoreCouponId: StateFlow<String?> = _selectedStoreCouponId.asStateFlow()

    private val _selectedPlatformCouponId = MutableStateFlow<String?>(null)
    val selectedPlatformCouponId: StateFlow<String?> = _selectedPlatformCouponId.asStateFlow()

    private val _idempotencyKey = MutableStateFlow(newIdempotencyKey())
    val idempotencyKey: StateFlow<String> = _idempotencyKey.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _syncStatus = MutableStateFlow("Mock Mode")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _language = MutableStateFlow(sessionManager.loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(sessionManager.loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val filteredProducts = combine(
        products,
        stores,
        searchQuery,
        selectedCategory
    ) { allProducts, allStores, query, category ->
        val approvedStoreIds = allStores
            .filter { it.status == StoreStatus.APPROVED }
            .map { it.id }
            .toSet()
        val normalizedQuery = query.trim().lowercase()
        allProducts.filter { product ->
            product.storeId in approvedStoreIds &&
                (category == "All" || product.category.equals(category, ignoreCase = true)) &&
                (normalizedQuery.isBlank() ||
                    product.name.lowercase().contains(normalizedQuery) ||
                    product.category.lowercase().contains(normalizedQuery) ||
                    product.description.lowercase().contains(normalizedQuery))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.products.value)

    val checkoutPricing: StateFlow<CheckoutPricing> = combine(
        cart,
        products,
        coupons,
        selectedStoreCouponId,
        selectedPlatformCouponId
    ) { cartItems, _, _, storeCpId, platCpId ->
        repository.calculateCheckoutPricing(cartItems, storeCpId, platCpId)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CheckoutPricing(0.0, 0.0, 0.0, 0.0)
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _syncStatus.value = repository.syncSupabaseProductsIfAvailable()
        }
    }

    fun selectTab(tab: AppTab) {
        if ((tab == AppTab.CART || tab == AppTab.ORDERS) && session.value == null) {
            _showLoginScreen.value = true
            _feedbackMessage.value = "Sign in to access your cart and orders."
            return
        }
        _selectedProductId.value = null
        _showLoginScreen.value = false
        _activeTab.value = tab
    }

    fun openProductDetail(productId: String) {
        _selectedProductId.value = productId
    }

    fun closeProductDetail() {
        _selectedProductId.value = null
    }

    fun openLogin() {
        _showLoginScreen.value = true
    }

    fun closeLogin() {
        _showLoginScreen.value = false
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        sessionManager.saveLanguage(lang)
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        sessionManager.saveThemeMode(mode)
    }

    fun toggleQuickTheme() {
        val next = if (_themeMode.value == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun login(username: String, passwordChars: CharArray) {
        repository.login(username, passwordChars).fold(
            onSuccess = { auth ->
                _showLoginScreen.value = false
                _feedbackMessage.value = "Signed in as ${auth.displayName} (${auth.role.label})"
                if (auth.role != UserRole.CUSTOMER) {
                    _activeTab.value = AppTab.ACCOUNT
                }
            },
            onFailure = { err ->
                _feedbackMessage.value = err.message ?: "Sign-in failed."
            }
        )
    }

    fun logout() {
        repository.logout()
        _selectedStoreCouponId.value = null
        _selectedPlatformCouponId.value = null
        _activeTab.value = AppTab.HOME
        _selectedProductId.value = null
        _feedbackMessage.value = "Signed out. Switched to Guest Mode."
    }

    // Guest-gated customer actions
    fun addToCart(productId: String, buyNow: Boolean = false) {
        val current = session.value
        if (current == null) {
            _selectedProductId.value = null
            _showLoginScreen.value = true
            _feedbackMessage.value = "Guest Mode: Please sign in to shop."
            return
        }
        if (current.role != UserRole.CUSTOMER) {
            _feedbackMessage.value = "Only Customer accounts can purchase items."
            return
        }
        repository.addToCart(productId, 1).fold(
            onSuccess = {
                _idempotencyKey.value = newIdempotencyKey()
                if (buyNow) {
                    _selectedProductId.value = null
                    _activeTab.value = AppTab.CART
                } else {
                    _feedbackMessage.value = "Added to cart."
                }
            },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun updateCartQuantity(productId: String, qty: Int) {
        repository.updateCartQuantity(productId, qty).fold(
            onSuccess = { _idempotencyKey.value = newIdempotencyKey() },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun claimCoupon(couponId: String) {
        if (session.value == null) {
            _showLoginScreen.value = true
            _feedbackMessage.value = "Guest Mode: Sign in to claim vouchers."
            return
        }
        repository.claimCoupon(couponId).fold(
            onSuccess = { _feedbackMessage.value = "Voucher claimed!" },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun selectStoreCoupon(couponId: String?) {
        _selectedStoreCouponId.value = if (_selectedStoreCouponId.value == couponId) null else couponId
    }

    fun selectPlatformCoupon(couponId: String?) {
        _selectedPlatformCouponId.value = if (_selectedPlatformCouponId.value == couponId) null else couponId
    }

    fun checkout(cardLast4: String, paymentLabel: String, simulateFailure: Boolean = false) {
        repository.placeOrderWithPayment(
            idempotencyKey = _idempotencyKey.value,
            cardLast4Input = cardLast4,
            paymentLabel = paymentLabel,
            storeCouponId = _selectedStoreCouponId.value,
            platformCouponId = _selectedPlatformCouponId.value,
            simulateFailure = simulateFailure
        ).fold(
            onSuccess = { order ->
                _idempotencyKey.value = newIdempotencyKey()
                _selectedStoreCouponId.value = null
                _selectedPlatformCouponId.value = null
                _activeTab.value = AppTab.ORDERS
                _feedbackMessage.value = "Payment captured! Order ${order.id} placed."
            },
            onFailure = { err ->
                _feedbackMessage.value = err.message ?: "Checkout failed."
            }
        )
    }

    fun canCurrentCustomerReview(productId: String): Boolean {
        val current = session.value ?: return false
        return current.role == UserRole.CUSTOMER && repository.canCustomerReviewProduct(current.userId, productId)
    }

    fun submitCustomerReview(productId: String, rating: Int, comment: String) {
        if (session.value == null) {
            _selectedProductId.value = null
            _showLoginScreen.value = true
            _feedbackMessage.value = "Guest Mode: Sign in to write a review."
            return
        }
        repository.submitCustomerReview(productId, rating, comment).fold(
            onSuccess = { _feedbackMessage.value = "Verified Purchase review posted." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    // Store & Admin actions
    fun upsertProduct(
        productId: String?,
        storeId: String,
        name: String,
        category: String,
        description: String,
        price: String,
        stock: String,
        imageUrl: String = ""
    ) {
        repository.upsertProduct(productId, storeId, name, category, description, price, stock, imageUrl).fold(
            onSuccess = { _feedbackMessage.value = "Product '${it.name}' saved." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun updateBasicStock(productId: String, newStock: String) {
        repository.updateBasicStock(productId, newStock).fold(
            onSuccess = { _feedbackMessage.value = "Stock updated." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun deleteProduct(productId: String) {
        repository.deleteProduct(productId).fold(
            onSuccess = { _feedbackMessage.value = "Product deleted." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun addStoreStaff(username: String, displayName: String, passwordChars: CharArray) {
        repository.addStoreMember(username, displayName, passwordChars).fold(
            onSuccess = { _feedbackMessage.value = "Added store staff '${it.username}'." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun toggleUserActive(userId: String) {
        repository.toggleUserActive(userId).fold(
            onSuccess = { _feedbackMessage.value = "User status updated." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun updateStoreStatus(storeId: String, status: StoreStatus) {
        repository.updateStoreStatus(storeId, status).fold(
            onSuccess = { _feedbackMessage.value = "Store status set to ${status.name}." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    // Coupon & Campaign actions
    fun createCoupon(
        code: String,
        scope: CouponScope,
        storeId: String?,
        discountType: CouponDiscountType,
        value: String,
        minSpend: String,
        maxDiscount: String,
        description: String
    ) {
        repository.createCoupon(code, scope, storeId, discountType, value, minSpend, maxDiscount, description).fold(
            onSuccess = { _feedbackMessage.value = "Coupon ${it.code} created." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun toggleCouponActive(couponId: String) {
        repository.toggleCouponActive(couponId).fold(
            onSuccess = { _feedbackMessage.value = "Coupon availability updated." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun createCampaign(title: String, subtitle: String, badge: String) {
        repository.createCampaign(title, subtitle, badge).fold(
            onSuccess = { _feedbackMessage.value = "Campaign '${it.title}' launched." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun toggleCampaign(campaignId: String) {
        repository.toggleCampaign(campaignId).fold(
            onSuccess = { _feedbackMessage.value = "Campaign status updated." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    // Shipping & Logistics
    fun advanceShipping(orderId: String, nextStatus: OrderStatus, location: String, note: String) {
        repository.advanceOrderShipping(orderId, nextStatus, location, note).fold(
            onSuccess = { _feedbackMessage.value = "Order ${it.id} -> ${it.status.label}" },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    // Finance & Refunds
    fun requestRefund(orderId: String, reason: String) {
        repository.requestRefund(orderId, reason).fold(
            onSuccess = { _feedbackMessage.value = "Refund request ${it.id} submitted." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    fun decideRefund(refundId: String, approve: Boolean) {
        repository.decideRefund(refundId, approve).fold(
            onSuccess = { _feedbackMessage.value = if (approve) "Refund approved & captured reversed." else "Refund rejected." },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    // Influencer
    fun postInfluencerPromo(
        productId: String,
        affiliateCode: String,
        categoryTag: String,
        rating: Int,
        comment: String
    ) {
        repository.createAffiliateCodeAndPromoReview(productId, affiliateCode, categoryTag, rating, comment).fold(
            onSuccess = { _feedbackMessage.value = "Verified Influencer review posted!" },
            onFailure = { _feedbackMessage.value = it.message }
        )
    }

    private fun newIdempotencyKey(): String = "idem_${UUID.randomUUID()}"
}
