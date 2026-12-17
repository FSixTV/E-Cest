package com.ecest.app.data.repository

import com.ecest.app.data.model.AffiliateLink
import com.ecest.app.data.model.AuditLogEntry
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Campaign
import com.ecest.app.data.model.CartItem
import com.ecest.app.data.model.CheckoutPricing
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.CouponDiscountType
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.Order
import com.ecest.app.data.model.OrderItem
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.PaymentState
import com.ecest.app.data.model.PaymentTransaction
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.RefundRequest
import com.ecest.app.data.model.RefundStatus
import com.ecest.app.data.model.Review
import com.ecest.app.data.model.ReviewType
import com.ecest.app.data.model.ShippingEvent
import com.ecest.app.data.model.Store
import com.ecest.app.data.model.StoreStatus
import com.ecest.app.data.model.UserAccount
import com.ecest.app.data.model.UserRole
import com.ecest.app.data.model.UserSubRole
import com.ecest.app.data.remote.SupabaseRestClient
import com.ecest.app.security.AccessControl
import com.ecest.app.security.InputSanitizer
import com.ecest.app.security.PasswordHasher
import com.ecest.app.security.SecureSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Arrays
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Single Source of Truth repository backed by reactive StateFlows.
 * Supports Mock Offline Mode (with salted SHA-256 credentials) and optional Supabase sync.
 */
class ECestRepository(
    private val sessionManager: SecureSessionManager,
    private val supabaseClient: SupabaseRestClient = SupabaseRestClient()
) {

    private val _session = MutableStateFlow<AuthSession?>(sessionManager.loadSession())
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private val _users = MutableStateFlow(seedUsers())
    val users: StateFlow<List<UserAccount>> = _users.asStateFlow()

    private val _stores = MutableStateFlow(seedStores())
    val stores: StateFlow<List<Store>> = _stores.asStateFlow()

    private val _products = MutableStateFlow(seedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _coupons = MutableStateFlow(seedCoupons())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _claimedCouponIds = MutableStateFlow<Set<String>>(setOf("cp-store-100", "cp-plat-10"))
    val claimedCouponIds: StateFlow<Set<String>> = _claimedCouponIds.asStateFlow()

    private val _orders = MutableStateFlow(seedOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _transactions = MutableStateFlow(seedTransactions())
    val transactions: StateFlow<List<PaymentTransaction>> = _transactions.asStateFlow()

    private val _refunds = MutableStateFlow(seedRefunds())
    val refunds: StateFlow<List<RefundRequest>> = _refunds.asStateFlow()

    private val _reviews = MutableStateFlow(seedReviews())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _campaigns = MutableStateFlow(seedCampaigns())
    val campaigns: StateFlow<List<Campaign>> = _campaigns.asStateFlow()

    private val _affiliateLinks = MutableStateFlow(seedAffiliateLinks())
    val affiliateLinks: StateFlow<List<AffiliateLink>> = _affiliateLinks.asStateFlow()

    private val _auditLogs = MutableStateFlow(seedAuditLogs())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    val isSupabaseEnabled: Boolean
        get() = supabaseClient.isConfigured

    fun syncSupabaseProductsIfAvailable(): String {
        if (!supabaseClient.isConfigured) {
            return "Offline Mock Mode active (no Supabase keys in local.properties)"
        }
        val result = supabaseClient.fetchProducts()
        return result.fold(
            onSuccess = { remoteProducts ->
                if (remoteProducts.isNotEmpty()) {
                    _products.value = remoteProducts
                    "Synced ${remoteProducts.size} products from Supabase"
                } else {
                    "Supabase connected (empty table, keeping local seed)"
                }
            },
            onFailure = { err ->
                "Supabase unreachable (${err.message}); fallback to local Mock Mode"
            }
        )
    }

    // region Authentication
    fun login(usernameInput: String, passwordChars: CharArray): Result<AuthSession> {
        return try {
            val username = InputSanitizer.validateUsername(usernameInput).getOrElse {
                return Result.failure(it)
            }
            InputSanitizer.validatePassword(passwordChars).getOrElse {
                return Result.failure(it)
            }

            val account = _users.value.firstOrNull { it.username == username }
                ?: return Result.failure(SecurityException("Invalid username or password."))

            if (!account.isActive) {
                return Result.failure(SecurityException("Account is suspended. Contact Platform Admin."))
            }

            val valid = PasswordHasher.verifyPassword(
                input = passwordChars,
                salt = account.passwordSalt,
                expectedHash = account.passwordHash
            )
            if (!valid) {
                return Result.failure(SecurityException("Invalid username or password."))
            }

            val newSession = AuthSession(
                userId = account.id,
                username = account.username,
                displayName = account.displayName,
                role = account.role,
                subRole = account.subRole,
                storeId = account.storeId,
                sessionToken = sessionManager.generateSessionToken()
            )
            sessionManager.saveSession(newSession)
            _session.value = newSession
            logAudit(newSession.username, newSession.role.name, "LOGIN", newSession.username)
            Result.success(newSession)
        } finally {
            Arrays.fill(passwordChars, '\u0000')
        }
    }

    fun logout() {
        val current = _session.value
        if (current != null) {
            logAudit(current.username, current.role.name, "LOGOUT", current.username)
        }
        sessionManager.clearSession()
        _session.value = null
        _cart.value = emptyList()
    }
    // endregion

    // region Cart & 2-Tier Coupon Calculation (Logic-only)
    fun addToCart(productId: String, quantityDelta: Int = 1): Result<Unit> {
        val current = _session.value
        if (!AccessControl.canPurchase(current)) {
            return Result.failure(SecurityException("Customer login required to add items to cart."))
        }
        val product = _products.value.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Product not found."))
        val store = _stores.value.firstOrNull { it.id == product.storeId }
        if (store == null || store.status != StoreStatus.APPROVED) {
            return Result.failure(IllegalStateException("Store is currently unavailable."))
        }
        if (product.stock <= 0) {
            return Result.failure(IllegalStateException("Product is out of stock."))
        }

        _cart.update { existing ->
            val currentQty = existing.firstOrNull { it.productId == productId }?.quantity ?: 0
            val nextQty = (currentQty + quantityDelta).coerceIn(0, product.stock)
            val filtered = existing.filterNot { it.productId == productId }
            if (nextQty > 0) filtered + CartItem(productId, nextQty) else filtered
        }
        return Result.success(Unit)
    }

    fun updateCartQuantity(productId: String, newQty: Int): Result<Unit> {
        val current = _session.value
        if (!AccessControl.canPurchase(current)) {
            return Result.failure(SecurityException("Customer login required."))
        }
        val product = _products.value.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Product not found."))
        _cart.update { list ->
            val clamped = newQty.coerceIn(0, product.stock)
            val filtered = list.filterNot { it.productId == productId }
            if (clamped > 0) filtered + CartItem(productId, clamped) else filtered
        }
        return Result.success(Unit)
    }

    fun claimCoupon(couponId: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (current.role != UserRole.CUSTOMER) {
            return Result.failure(SecurityException("Only customers can claim checkout coupons."))
        }
        val coupon = _coupons.value.firstOrNull { it.id == couponId && it.isActive }
            ?: return Result.failure(IllegalArgumentException("Coupon unavailable."))
        _claimedCouponIds.update { it + coupon.id }
        return Result.success(Unit)
    }

    /**
     * Authoritative 2-tier coupon calculation:
     * 1) Resolve live prices from repository products
     * 2) Verify minimum spend & apply STORE coupon (scoped strictly to that store's items)
     * 3) Verify minimum spend & apply PLATFORM coupon on remaining balance
     * 4) Clamp final total so net amount is never negative
     */
    fun calculateCheckoutPricing(
        cartItems: List<CartItem> = _cart.value,
        storeCouponId: String?,
        platformCouponId: String?
    ): CheckoutPricing {
        val productMap = _products.value.associateBy { it.id }
        var subtotal = 0.0
        val storeSubtotals = mutableMapOf<String, Double>()

        for (item in cartItems) {
            val product = productMap[item.productId] ?: continue
            val validQty = min(item.quantity, product.stock).coerceAtLeast(0)
            val lineTotal = product.price * validQty
            subtotal += lineTotal
            storeSubtotals[product.storeId] = (storeSubtotals[product.storeId] ?: 0.0) + lineTotal
        }
        subtotal = roundCurrency(subtotal)

        val notes = mutableListOf<String>()
        var storeDiscount = 0.0
        var appliedStoreCode: String? = null

        if (storeCouponId != null) {
            val storeCoupon = _coupons.value.firstOrNull {
                it.id == storeCouponId && it.scope == CouponScope.STORE && it.isActive
            }
            if (storeCoupon != null && storeCoupon.storeId != null) {
                val eligibleSubtotal = storeSubtotals[storeCoupon.storeId] ?: 0.0
                if (eligibleSubtotal >= storeCoupon.minSpend && eligibleSubtotal > 0.0) {
                    storeDiscount = computeCouponValue(storeCoupon, eligibleSubtotal)
                    storeDiscount = min(storeDiscount, eligibleSubtotal)
                    appliedStoreCode = storeCoupon.code
                } else {
                    notes.add("Store coupon ${storeCoupon.code} requires ${formatBaht(storeCoupon.minSpend)} from that store.")
                }
            }
        }
        storeDiscount = roundCurrency(storeDiscount)

        val afterStoreDiscount = roundCurrency((subtotal - storeDiscount).coerceAtLeast(0.0))
        var platformDiscount = 0.0
        var appliedPlatformCode: String? = null

        if (platformCouponId != null) {
            val platformCoupon = _coupons.value.firstOrNull {
                it.id == platformCouponId && it.scope == CouponScope.PLATFORM && it.isActive
            }
            if (platformCoupon != null) {
                if (afterStoreDiscount >= platformCoupon.minSpend && afterStoreDiscount > 0.0) {
                    platformDiscount = computeCouponValue(platformCoupon, afterStoreDiscount)
                    platformDiscount = min(platformDiscount, afterStoreDiscount)
                    appliedPlatformCode = platformCoupon.code
                } else {
                    notes.add("Platform coupon ${platformCoupon.code} requires ${formatBaht(platformCoupon.minSpend)} after store discount.")
                }
            }
        }
        platformDiscount = roundCurrency(platformDiscount)

        val finalTotal = roundCurrency((afterStoreDiscount - platformDiscount).coerceAtLeast(0.0))
        return CheckoutPricing(
            subtotal = subtotal,
            storeDiscount = storeDiscount,
            platformDiscount = platformDiscount,
            finalTotal = finalTotal,
            appliedStoreCouponCode = appliedStoreCode,
            appliedPlatformCouponCode = appliedPlatformCode,
            validationNote = notes.firstOrNull()
        )
    }

    private fun computeCouponValue(coupon: Coupon, baseAmount: Double): Double {
        val raw = when (coupon.discountType) {
            CouponDiscountType.FIXED -> coupon.discountValue
            CouponDiscountType.PERCENT -> baseAmount * (coupon.discountValue / 100.0)
        }
        val capped = coupon.maxDiscount?.let { min(raw, it) } ?: raw
        return roundCurrency(capped.coerceAtLeast(0.0))
    }
    // endregion

    // region Secure Idempotent Payment & Order Placement
    fun placeOrderWithPayment(
        idempotencyKey: String,
        cardLast4Input: String,
        paymentLabel: String,
        storeCouponId: String?,
        platformCouponId: String?,
        simulateFailure: Boolean = false
    ): Result<Order> {
        val current = _session.value
        if (!AccessControl.canPurchase(current)) {
            return Result.failure(SecurityException("Only authenticated Customers can place orders."))
        }
        val customer = current!!

        // Idempotency protection: prevent duplicate charge/order on retry
        val existingTx = _transactions.value.firstOrNull { it.idempotencyKey == idempotencyKey }
        if (existingTx != null) {
            val existingOrder = _orders.value.firstOrNull { it.id == existingTx.orderId }
            if (existingOrder != null) {
                return Result.success(existingOrder)
            }
        }

        val last4 = InputSanitizer.sanitizeCardLast4(cardLast4Input).getOrElse {
            return Result.failure(it)
        }
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            return Result.failure(IllegalStateException("Your cart is empty."))
        }

        val productMap = _products.value.associateBy { it.id }
        val storeMap = _stores.value.associateBy { it.id }
        val resolvedItems = mutableListOf<OrderItem>()

        for (cartItem in currentCart) {
            val liveProduct = productMap[cartItem.productId]
                ?: return Result.failure(IllegalStateException("Product ${cartItem.productId} no longer exists."))
            val store = storeMap[liveProduct.storeId]
            if (store == null || store.status != StoreStatus.APPROVED) {
                return Result.failure(IllegalStateException("Store ${liveProduct.storeId} is not active."))
            }
            if (cartItem.quantity <= 0 || cartItem.quantity > liveProduct.stock) {
                return Result.failure(IllegalStateException("Insufficient stock for ${liveProduct.name}."))
            }
            resolvedItems.add(
                OrderItem(
                    productId = liveProduct.id,
                    productName = liveProduct.name,
                    storeId = liveProduct.storeId,
                    unitPrice = liveProduct.price,
                    quantity = cartItem.quantity
                )
            )
        }

        val pricing = calculateCheckoutPricing(currentCart, storeCouponId, platformCouponId)
        val now = nowLabel()
        val orderId = "ORD-${(1000..9999).random()}-${UUID.randomUUID().toString().take(4).uppercase()}"
        val txId = "TX-${UUID.randomUUID().toString().take(8).uppercase()}"
        val tokenRef = "tok_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val maskedMethod = "${InputSanitizer.sanitizeText(paymentLabel, 16)} •••• $last4"

        // Transaction State Machine: INITIATED -> AUTHORIZED -> CAPTURED / FAILED
        var tx = PaymentTransaction(
            id = txId,
            idempotencyKey = idempotencyKey,
            orderId = orderId,
            customerId = customer.userId,
            amount = pricing.finalTotal,
            maskedMethod = maskedMethod,
            tokenRef = tokenRef,
            state = PaymentState.INITIATED,
            createdAtLabel = now
        )
        tx = tx.copy(state = PaymentState.AUTHORIZED)

        if (simulateFailure) {
            val failedTx = tx.copy(state = PaymentState.FAILED)
            _transactions.update { listOf(failedTx) + it }
            logAudit(customer.username, customer.role.name, "PAYMENT_FAILED", orderId)
            return Result.failure(IllegalStateException("Payment authorization declined by gateway."))
        }

        val capturedTx = tx.copy(state = PaymentState.CAPTURED)
        _transactions.update { listOf(capturedTx) + it }

        // Deduct real stock
        _products.update { list ->
            list.map { product ->
                val bought = resolvedItems.firstOrNull { it.productId == product.id }
                if (bought != null) {
                    product.copy(
                        stock = (product.stock - bought.quantity).coerceAtLeast(0),
                        soldCount = product.soldCount + bought.quantity
                    )
                } else {
                    product
                }
            }
        }

        val primaryStoreId = resolvedItems.first().storeId
        val newOrder = Order(
            id = orderId,
            customerId = customer.userId,
            storeId = primaryStoreId,
            items = resolvedItems,
            subtotal = pricing.subtotal,
            storeDiscount = pricing.storeDiscount,
            platformDiscount = pricing.platformDiscount,
            totalAmount = pricing.finalTotal,
            status = OrderStatus.PAID,
            shippingHistory = listOf(
                ShippingEvent(
                    status = OrderStatus.PENDING_PAYMENT,
                    location = "Checkout Gateway",
                    note = "Order created (Idempotency: ${idempotencyKey.take(10)})",
                    updatedBy = customer.username,
                    timestampLabel = now
                ),
                ShippingEvent(
                    status = OrderStatus.PAID,
                    location = "E-Cest Payment Vault",
                    note = "Captured ${formatBaht(pricing.finalTotal)} via $maskedMethod",
                    updatedBy = "PaymentSystem",
                    timestampLabel = now
                )
            ),
            createdAtLabel = now,
            paymentTransactionId = capturedTx.id
        )

        _orders.update { listOf(newOrder) + it }
        _cart.value = emptyList()
        logAudit(customer.username, customer.role.name, "ORDER_PAID", "$orderId (${formatBaht(pricing.finalTotal)})")
        return Result.success(newOrder)
    }
    // endregion

    // region Store & Admin Product / Store Management
    fun upsertProduct(
        productId: String?,
        storeId: String,
        nameInput: String,
        categoryInput: String,
        descriptionInput: String,
        priceInput: String,
        stockInput: String,
        imageUrlInput: String = ""
    ): Result<Product> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageStoreCatalog(current, storeId)) {
            return Result.failure(SecurityException("Only Store Manager or Admin can add/edit catalog products."))
        }

        val name = InputSanitizer.sanitizeText(nameInput, 80)
        val category = InputSanitizer.sanitizeText(categoryInput, 40)
        val description = InputSanitizer.sanitizeText(descriptionInput, 300)
        if (name.length < 3 || category.isBlank()) {
            return Result.failure(IllegalArgumentException("Product name (>=3 chars) and category are required."))
        }
        val price = InputSanitizer.validatePositiveAmount(priceInput, "Price").getOrElse { return Result.failure(it) }
        val stock = InputSanitizer.validateNonNegativeInt(stockInput, "Stock").getOrElse { return Result.failure(it) }
        val imageUrl = InputSanitizer.validateHttpsImageUrl(imageUrlInput).getOrElse { return Result.failure(it) }

        val existing = productId?.let { id -> _products.value.firstOrNull { it.id == id } }
        val saved = if (existing != null) {
            existing.copy(
                name = name,
                category = category,
                description = description,
                price = roundCurrency(price),
                stock = stock,
                imageUrl = imageUrl
            )
        } else {
            Product(
                id = "prod-${UUID.randomUUID().toString().take(6)}",
                storeId = storeId,
                name = name,
                category = category,
                description = description,
                price = roundCurrency(price),
                stock = stock,
                rating = 5.0,
                soldCount = 0,
                imageUrl = imageUrl
            )
        }

        _products.update { list ->
            if (existing != null) list.map { if (it.id == saved.id) saved else it }
            else listOf(saved) + list
        }
        logAudit(current.username, current.role.name, if (existing != null) "EDIT_PRODUCT" else "ADD_PRODUCT", saved.name)
        return Result.success(saved)
    }

    fun updateBasicStock(productId: String, newStockInput: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val product = _products.value.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Product not found."))
        if (!AccessControl.canUpdateBasicStock(current, product.storeId)) {
            return Result.failure(SecurityException("Permission denied to update stock for this store."))
        }
        val stock = InputSanitizer.validateNonNegativeInt(newStockInput, "Stock").getOrElse { return Result.failure(it) }
        _products.update { list ->
            list.map { if (it.id == productId) it.copy(stock = stock) else it }
        }
        logAudit(current.username, "${current.role}/${current.subRole}", "UPDATE_STOCK", "${product.name} -> $stock")
        return Result.success(Unit)
    }

    fun deleteProduct(productId: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val product = _products.value.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Product not found."))
        if (!AccessControl.canDeleteProduct(current, product.storeId)) {
            return Result.failure(SecurityException("Permission denied: Store Staff cannot delete products."))
        }
        _products.update { list -> list.filterNot { it.id == productId } }
        _cart.update { items -> items.filterNot { it.productId == productId } }
        logAudit(current.username, "${current.role}/${current.subRole}", "DELETE_PRODUCT", product.name)
        return Result.success(Unit)
    }

    fun addStoreMember(usernameInput: String, displayNameInput: String, passwordInput: CharArray): Result<UserAccount> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val targetStoreId = current.storeId ?: "user-ecs1"
        if (!AccessControl.canManageStoreMembers(current, targetStoreId)) {
            Arrays.fill(passwordInput, '\u0000')
            return Result.failure(SecurityException("Only Store Manager or Admin can add store members."))
        }
        return try {
            val username = InputSanitizer.validateUsername(usernameInput).getOrElse { return Result.failure(it) }
            val displayName = InputSanitizer.sanitizeText(displayNameInput, 60)
            if (displayName.length < 2) {
                return Result.failure(IllegalArgumentException("Display name is required."))
            }
            InputSanitizer.validatePassword(passwordInput).getOrElse { return Result.failure(it) }
            if (_users.value.any { it.username == username }) {
                return Result.failure(IllegalArgumentException("Username already exists."))
            }
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(passwordInput, salt)
            val created = UserAccount(
                id = "u-${UUID.randomUUID().toString().take(6)}",
                username = username,
                displayName = displayName,
                role = UserRole.STORE,
                subRole = UserSubRole.STORE_STAFF,
                storeId = targetStoreId,
                passwordSalt = salt,
                passwordHash = hash,
                isActive = true
            )
            _users.update { it + created }
            logAudit(current.username, current.role.name, "ADD_STORE_STAFF", username)
            Result.success(created)
        } finally {
            Arrays.fill(passwordInput, '\u0000')
        }
    }

    fun toggleUserActive(userId: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageUsersAndStores(current)) {
            return Result.failure(SecurityException("Admin permission required."))
        }
        if (userId == current.userId) {
            return Result.failure(IllegalArgumentException("Cannot suspend your own active admin account."))
        }
        _users.update { list ->
            list.map { if (it.id == userId) it.copy(isActive = !it.isActive) else it }
        }
        logAudit(current.username, current.role.name, "TOGGLE_USER_STATUS", userId)
        return Result.success(Unit)
    }

    fun updateStoreStatus(storeId: String, status: StoreStatus): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageUsersAndStores(current)) {
            return Result.failure(SecurityException("Admin permission required."))
        }
        _stores.update { list ->
            list.map { if (it.id == storeId) it.copy(status = status) else it }
        }
        logAudit(current.username, current.role.name, "STORE_STATUS_${status.name}", storeId)
        return Result.success(Unit)
    }
    // endregion

    // region Coupons & Campaigns (Store Manager, PR, Admin)
    fun createCoupon(
        codeInput: String,
        scope: CouponScope,
        storeId: String?,
        discountType: CouponDiscountType,
        valueInput: String,
        minSpendInput: String,
        maxDiscountInput: String,
        descriptionInput: String
    ): Result<Coupon> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val resolvedStoreId = if (scope == CouponScope.STORE) (storeId ?: current.storeId) else null
        if (!AccessControl.canCreateCoupon(current, scope, resolvedStoreId)) {
            return Result.failure(SecurityException("Permission denied to create ${scope.name} coupon."))
        }

        val code = InputSanitizer.validateCouponCode(codeInput).getOrElse { return Result.failure(it) }
        if (_coupons.value.any { it.code == code }) {
            return Result.failure(IllegalArgumentException("Coupon code $code already exists."))
        }
        val value = InputSanitizer.validatePositiveAmount(valueInput, "Discount value").getOrElse { return Result.failure(it) }
        if (discountType == CouponDiscountType.PERCENT && value > 90.0) {
            return Result.failure(IllegalArgumentException("Percentage discount cannot exceed 90%."))
        }
        val minSpend = minSpendInput.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val maxDiscount = maxDiscountInput.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
        val desc = InputSanitizer.sanitizeText(descriptionInput, 120).ifBlank { "Special ${scope.name} offer" }

        val created = Coupon(
            id = "cp-${UUID.randomUUID().toString().take(6)}",
            code = code,
            scope = scope,
            storeId = resolvedStoreId,
            discountType = discountType,
            discountValue = roundCurrency(value),
            minSpend = roundCurrency(minSpend),
            maxDiscount = maxDiscount?.let { roundCurrency(it) },
            isActive = true,
            description = desc
        )
        _coupons.update { listOf(created) + it }
        logAudit(current.username, current.role.name, "CREATE_COUPON_${scope.name}", code)
        return Result.success(created)
    }

    fun toggleCouponActive(couponId: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val coupon = _coupons.value.firstOrNull { it.id == couponId }
            ?: return Result.failure(IllegalArgumentException("Coupon not found."))
        if (!AccessControl.canCreateCoupon(current, coupon.scope, coupon.storeId)) {
            return Result.failure(SecurityException("Permission denied to modify this coupon."))
        }
        _coupons.update { list ->
            list.map { if (it.id == couponId) it.copy(isActive = !it.isActive) else it }
        }
        logAudit(current.username, current.role.name, "TOGGLE_COUPON", coupon.code)
        return Result.success(Unit)
    }

    fun createCampaign(titleInput: String, subtitleInput: String, badgeInput: String): Result<Campaign> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageCampaigns(current)) {
            return Result.failure(SecurityException("Only PR or Admin can create campaigns."))
        }
        val title = InputSanitizer.sanitizeText(titleInput, 60)
        val subtitle = InputSanitizer.sanitizeText(subtitleInput, 120)
        val badge = InputSanitizer.sanitizeText(badgeInput, 24).uppercase()
        if (title.length < 3 || badge.isBlank()) {
            return Result.failure(IllegalArgumentException("Campaign title and badge are required."))
        }
        val campaign = Campaign(
            id = "cmp-${UUID.randomUUID().toString().take(6)}",
            title = title,
            subtitle = subtitle,
            badgeText = badge,
            isActive = true
        )
        _campaigns.update { listOf(campaign) + it }
        logAudit(current.username, current.role.name, "CREATE_CAMPAIGN", title)
        return Result.success(campaign)
    }

    fun toggleCampaign(campaignId: String): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageCampaigns(current)) {
            return Result.failure(SecurityException("Only PR or Admin can toggle campaigns."))
        }
        _campaigns.update { list ->
            list.map { if (it.id == campaignId) it.copy(isActive = !it.isActive) else it }
        }
        logAudit(current.username, current.role.name, "TOGGLE_CAMPAIGN", campaignId)
        return Result.success(Unit)
    }
    // endregion

    // region Shipping Timeline (8 Statuses + Sub-role Checks)
    fun advanceOrderShipping(
        orderId: String,
        nextStatus: OrderStatus,
        locationInput: String,
        noteInput: String
    ): Result<Order> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val order = _orders.value.firstOrNull { it.id == orderId }
            ?: return Result.failure(IllegalArgumentException("Order not found."))

        if (nextStatus == OrderStatus.PACKING && !AccessControl.canPackOrder(current, order.storeId)) {
            return Result.failure(SecurityException("Only this store's Staff/Manager or Admin can pack this order."))
        }
        if (!AccessControl.canAdvanceShipping(current, nextStatus)) {
            return Result.failure(SecurityException("Role ${current.role}/${current.subRole} cannot update status to ${nextStatus.label}."))
        }

        if (!isValidShippingTransition(order.status, nextStatus)) {
            return Result.failure(IllegalStateException("Invalid transition from ${order.status.label} to ${nextStatus.label}."))
        }

        val location = InputSanitizer.sanitizeText(locationInput, 60).ifBlank { "E-Cest Facility" }
        val note = InputSanitizer.sanitizeText(noteInput, 140).ifBlank { "Status updated to ${nextStatus.label}" }
        val event = ShippingEvent(
            status = nextStatus,
            location = location,
            note = note,
            updatedBy = "${current.username} (${current.subRole.label})",
            timestampLabel = nowLabel()
        )
        val updated = order.copy(
            status = nextStatus,
            shippingHistory = order.shippingHistory + event
        )
        _orders.update { list -> list.map { if (it.id == orderId) updated else it } }
        logAudit(current.username, "${current.role}/${current.subRole}", "SHIPPING_${nextStatus.name}", orderId)
        return Result.success(updated)
    }

    private fun isValidShippingTransition(current: OrderStatus, next: OrderStatus): Boolean {
        return when (current) {
            OrderStatus.PAID -> next == OrderStatus.PACKING
            OrderStatus.PACKING -> next == OrderStatus.PICKED_UP
            OrderStatus.PICKED_UP -> next == OrderStatus.AT_HUB
            OrderStatus.AT_HUB -> next == OrderStatus.IN_TRANSIT
            OrderStatus.IN_TRANSIT -> next == OrderStatus.OUT_FOR_DELIVERY
            OrderStatus.OUT_FOR_DELIVERY -> next == OrderStatus.DELIVERED || next == OrderStatus.FAILED_DELIVERY
            OrderStatus.FAILED_DELIVERY -> next == OrderStatus.OUT_FOR_DELIVERY || next == OrderStatus.DELIVERED
            else -> false
        }
    }
    // endregion

    // region Finance & Refunds
    fun requestRefund(orderId: String, reasonInput: String): Result<RefundRequest> {
        val current = AccessControl.requireAuthenticated(_session.value)
        val order = _orders.value.firstOrNull { it.id == orderId && it.customerId == current.userId }
            ?: return Result.failure(IllegalArgumentException("Order not found for your account."))
        if (_refunds.value.any { it.orderId == orderId && it.status != RefundStatus.REJECTED }) {
            return Result.failure(IllegalStateException("A refund request already exists for this order."))
        }
        val reason = InputSanitizer.sanitizeText(reasonInput, 180)
        if (reason.length < 5) {
            return Result.failure(IllegalArgumentException("Please provide a brief reason (>= 5 chars)."))
        }
        val req = RefundRequest(
            id = "REF-${UUID.randomUUID().toString().take(6).uppercase()}",
            orderId = order.id,
            transactionId = order.paymentTransactionId,
            customerId = current.userId,
            amount = order.totalAmount,
            reason = reason,
            status = RefundStatus.PENDING,
            createdAtLabel = nowLabel()
        )
        _refunds.update { listOf(req) + it }
        logAudit(current.username, current.role.name, "REQUEST_REFUND", orderId)
        return Result.success(req)
    }

    fun decideRefund(refundId: String, approve: Boolean): Result<Unit> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canManageFinance(current)) {
            return Result.failure(SecurityException("Only Finance or Admin can review refunds."))
        }
        val refund = _refunds.value.firstOrNull { it.id == refundId }
            ?: return Result.failure(IllegalArgumentException("Refund request not found."))
        if (refund.status != RefundStatus.PENDING) {
            return Result.failure(IllegalStateException("Refund has already been processed."))
        }

        val nextRefundStatus = if (approve) RefundStatus.APPROVED else RefundStatus.REJECTED
        _refunds.update { list ->
            list.map {
                if (it.id == refundId) it.copy(status = nextRefundStatus, reviewedBy = current.username) else it
            }
        }
        if (approve) {
            _transactions.update { txs ->
                txs.map {
                    if (it.id == refund.transactionId) it.copy(state = PaymentState.REFUNDED) else it
                }
            }
        }
        logAudit(current.username, current.role.name, "REFUND_${nextRefundStatus.name}", refund.orderId)
        return Result.success(Unit)
    }
    // endregion

    // region Reviews & Influencer Affiliate
    fun canCustomerReviewProduct(customerId: String, productId: String): Boolean {
        return _orders.value.any { order ->
            order.customerId == customerId &&
                order.status == OrderStatus.DELIVERED &&
                order.items.any { it.productId == productId }
        }
    }

    fun submitCustomerReview(productId: String, rating: Int, commentInput: String): Result<Review> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (current.role != UserRole.CUSTOMER) {
            return Result.failure(SecurityException("Only Customers can submit verified purchase reviews."))
        }
        if (!canCustomerReviewProduct(current.userId, productId)) {
            return Result.failure(SecurityException("Verified Purchase required: Order must be DELIVERED before reviewing."))
        }
        val comment = InputSanitizer.sanitizeText(commentInput, 280)
        if (comment.length < 4) {
            return Result.failure(IllegalArgumentException("Review comment must be at least 4 characters."))
        }
        val safeRating = rating.coerceIn(1, 5)
        val review = Review(
            id = "rev-${UUID.randomUUID().toString().take(6)}",
            productId = productId,
            authorId = current.userId,
            authorName = current.displayName,
            rating = safeRating,
            comment = comment,
            reviewType = ReviewType.VERIFIED_PURCHASE,
            categoryTag = "Verified Buyer",
            createdAtLabel = nowLabel()
        )
        _reviews.update { listOf(review) + it }
        recomputeProductRating(productId)
        logAudit(current.username, current.role.name, "POST_REVIEW", productId)
        return Result.success(review)
    }

    fun createAffiliateCodeAndPromoReview(
        productId: String,
        codeInput: String,
        categoryTagInput: String,
        rating: Int,
        commentInput: String
    ): Result<Review> {
        val current = AccessControl.requireAuthenticated(_session.value)
        if (!AccessControl.canPostInfluencerPromo(current)) {
            return Result.failure(SecurityException("Only Influencer accounts can post Verified Influencer promos."))
        }
        val product = _products.value.firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Product not found."))
        val code = InputSanitizer.validateCouponCode(codeInput).getOrElse { return Result.failure(it) }
        val categoryTag = InputSanitizer.sanitizeText(categoryTagInput, 32).ifBlank { product.category }
        val comment = InputSanitizer.sanitizeText(commentInput, 280)
        if (comment.length < 6) {
            return Result.failure(IllegalArgumentException("Promotional review must be at least 6 characters."))
        }

        if (_affiliateLinks.value.none { it.code == code }) {
            val link = AffiliateLink(
                id = "aff-${UUID.randomUUID().toString().take(6)}",
                influencerId = current.userId,
                influencerName = current.displayName,
                code = code,
                productId = product.id,
                productName = product.name,
                clicks = 1,
                conversions = 0
            )
            _affiliateLinks.update { listOf(link) + it }
        }

        val promoReview = Review(
            id = "rev-${UUID.randomUUID().toString().take(6)}",
            productId = product.id,
            authorId = current.userId,
            authorName = current.displayName,
            rating = rating.coerceIn(1, 5),
            comment = comment,
            reviewType = ReviewType.VERIFIED_INFLUENCER,
            categoryTag = categoryTag,
            affiliateCode = code,
            createdAtLabel = nowLabel()
        )
        _reviews.update { listOf(promoReview) + it }
        logAudit(current.username, current.role.name, "POST_INFLUENCER_PROMO", "${product.name} ($code)")
        return Result.success(promoReview)
    }

    private fun recomputeProductRating(productId: String) {
        val productReviews = _reviews.value.filter { it.productId == productId }
        if (productReviews.isEmpty()) return
        val avg = (productReviews.map { it.rating }.average() * 10.0).roundToInt() / 10.0
        _products.update { list ->
            list.map { if (it.id == productId) it.copy(rating = avg) else it }
        }
    }
    // endregion

    private fun logAudit(actorUsername: String, actorRole: String, action: String, target: String) {
        val entry = AuditLogEntry(
            id = "aud-${UUID.randomUUID().toString().take(6)}",
            actorUsername = actorUsername,
            actorRole = actorRole,
            action = action,
            target = target,
            timestampLabel = nowLabel()
        )
        _auditLogs.update { listOf(entry) + it.take(99) }
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    private fun formatBaht(amount: Double): String = "฿${"%,.2f".format(Locale.US, amount)}"

    private fun nowLabel(): String = SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date())

    // region Mock Seed Data (No plaintext passwords persisted)
    private fun createSeedAccount(
        id: String,
        username: String,
        displayName: String,
        role: UserRole,
        subRole: UserSubRole,
        storeId: String?,
        secretChars: CharArray
    ): UserAccount {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(secretChars, salt)
        Arrays.fill(secretChars, '\u0000')
        return UserAccount(
            id = id,
            username = username,
            displayName = displayName,
            role = role,
            subRole = subRole,
            storeId = storeId,
            passwordSalt = salt,
            passwordHash = hash,
            isActive = true
        )
    }

    private fun seedUsers(): List<UserAccount> = listOf(
        createSeedAccount(
            id = "u-admin",
            username = "user-admin",
            displayName = "System Administrator",
            role = UserRole.ADMIN,
            subRole = UserSubRole.NONE,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','r','e','a','l','a','d','m','i','n')
        ),
        createSeedAccount(
            id = "u-cust1",
            username = "user-user",
            displayName = "Napat Customer",
            role = UserRole.CUSTOMER,
            subRole = UserSubRole.NONE,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','f','a','k','e','a','d','m','i','n')
        ),
        createSeedAccount(
            id = "u-ecs1",
            username = "user-ecs1",
            displayName = "ECS Store Manager",
            role = UserRole.STORE,
            subRole = UserSubRole.STORE_MANAGER,
            storeId = "user-ecs1",
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','s','t','o','r','e')
        ),
        createSeedAccount(
            id = "u-staff1",
            username = "user-staff1",
            displayName = "ECS Warehouse Staff",
            role = UserRole.STORE,
            subRole = UserSubRole.STORE_STAFF,
            storeId = "user-ecs1",
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','s','t','a','f','f','1')
        ),
        createSeedAccount(
            id = "u-hub1",
            username = "user-hub1",
            displayName = "Bangkok Hub Operator",
            role = UserRole.LOGISTIC,
            subRole = UserSubRole.HUB_STAFF,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','h','u','b','1')
        ),
        createSeedAccount(
            id = "u-courier1",
            username = "user-courier1",
            displayName = "Somchai Express Courier",
            role = UserRole.LOGISTIC,
            subRole = UserSubRole.COURIER,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','c','o','u','r','i','e','r','1')
        ),
        createSeedAccount(
            id = "u-finance",
            username = "user-finance",
            displayName = "Finance Controller",
            role = UserRole.FINANCE,
            subRole = UserSubRole.NONE,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','f','i','n','a','n','c','e')
        ),
        createSeedAccount(
            id = "u-pr",
            username = "user-pr",
            displayName = "Campaign & PR Lead",
            role = UserRole.PR,
            subRole = UserSubRole.NONE,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','p','r')
        ),
        createSeedAccount(
            id = "u-influencer",
            username = "user-influencer",
            displayName = "Mina Tech Creator",
            role = UserRole.INFLUENCER,
            subRole = UserSubRole.NONE,
            storeId = null,
            secretChars = charArrayOf('p','a','s','s','w','o','r','d','-','i','n','f','l','u','e','n','c','e','r')
        )
    )

    private fun seedStores(): List<Store> = listOf(
        Store(
            id = "user-ecs1",
            name = "ECS Official Store",
            ownerUserId = "u-ecs1",
            status = StoreStatus.APPROVED,
            rating = 4.9
        )
    )

    private fun seedProducts(): List<Product> = listOf(
        Product(
            id = "prod-01",
            storeId = "user-ecs1",
            name = "AeroBuds Pro ANC Wireless Earbuds",
            category = "Electronics",
            description = "Active noise cancelling earbuds with 32h battery and USB-C fast charging.",
            price = 1890.0,
            stock = 28,
            rating = 4.9,
            soldCount = 342,
            imageUrl = "https://images.unsplash.com/photo-1590658268037-6bf12165a8df?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-02",
            storeId = "user-ecs1",
            name = "Nordic Tactile Mechanical Keyboard 75%",
            category = "Electronics",
            description = "Hot-swappable aluminum frame keyboard with PBT keycaps and tri-mode wireless.",
            price = 2590.0,
            stock = 16,
            rating = 4.8,
            soldCount = 189,
            imageUrl = "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-03",
            storeId = "user-ecs1",
            name = "Lumen Desk Bar LED Monitor Light",
            category = "Home & Living",
            description = "Asymmetric anti-glare monitor lamp with stepless dimming and warm/cool dial.",
            price = 890.0,
            stock = 42,
            rating = 4.7,
            soldCount = 510,
            imageUrl = "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-04",
            storeId = "user-ecs1",
            name = "AeroBrew Vacuum Insulated Tumbler 600ml",
            category = "Home & Living",
            description = "316 stainless steel thermal mug keeps drinks cold 18h or hot 10h.",
            price = 450.0,
            stock = 75,
            rating = 4.8,
            soldCount = 620,
            imageUrl = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-05",
            storeId = "user-ecs1",
            name = "UrbanCommute Water-Repellent Backpack",
            category = "Fashion",
            description = "16-inch padded laptop compartment with hidden anti-theft travel pocket.",
            price = 1350.0,
            stock = 22,
            rating = 4.9,
            soldCount = 274,
            imageUrl = "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-06",
            storeId = "user-ecs1",
            name = "PureMist Hyaluronic Hydrating Serum 50ml",
            category = "Beauty",
            description = "Fragrance-free barrier repair serum with 5% panthenol and multi-molecular HA.",
            price = 690.0,
            stock = 54,
            rating = 4.8,
            soldCount = 415,
            imageUrl = "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-07",
            storeId = "user-ecs1",
            name = "GaN 65W Dual USB-C Fast Wall Charger",
            category = "Electronics",
            description = "Compact GaN III power adapter supporting PD 3.0 for laptops and phones.",
            price = 790.0,
            stock = 63,
            rating = 4.9,
            soldCount = 812,
            imageUrl = "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-08",
            storeId = "user-ecs1",
            name = "FlexMat TPE Non-Slip Yoga Mat 8mm",
            category = "Sports",
            description = "High-density dual-layer cushioning mat with alignment lines and carry strap.",
            price = 620.0,
            stock = 37,
            rating = 4.7,
            soldCount = 198,
            imageUrl = "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-09",
            storeId = "user-ecs1",
            name = "BreezeMesh Ergonomic Lumbar Cushion",
            category = "Office",
            description = "Memory foam lower-back support with breathable washable mesh cover.",
            price = 540.0,
            stock = 48,
            rating = 4.6,
            soldCount = 309,
            imageUrl = "https://images.unsplash.com/photo-1580480055273-228ff5388ef8?auto=format&fit=crop&w=600&q=80"
        ),
        Product(
            id = "prod-10",
            storeId = "user-ecs1",
            name = "SmartScale Body Composition Analyzer",
            category = "Sports",
            description = "ITO conductive glass scale with 13 body metrics and high-precision sensors.",
            price = 1190.0,
            stock = 19,
            rating = 4.8,
            soldCount = 247,
            imageUrl = "https://images.unsplash.com/photo-1576678927484-cc907957088c?auto=format&fit=crop&w=600&q=80"
        )
    )

    private fun seedCoupons(): List<Coupon> = listOf(
        Coupon(
            id = "cp-store-100",
            code = "ECS100",
            scope = CouponScope.STORE,
            storeId = "user-ecs1",
            discountType = CouponDiscountType.FIXED,
            discountValue = 100.0,
            minSpend = 500.0,
            description = "Store discount ฿100 off on ECS Official Store (min ฿500)"
        ),
        Coupon(
            id = "cp-store-15p",
            code = "ECS15OFF",
            scope = CouponScope.STORE,
            storeId = "user-ecs1",
            discountType = CouponDiscountType.PERCENT,
            discountValue = 15.0,
            minSpend = 1200.0,
            maxDiscount = 350.0,
            description = "15% off ECS Official Store up to ฿350 (min ฿1,200)"
        ),
        Coupon(
            id = "cp-plat-10",
            code = "ECEST10",
            scope = CouponScope.PLATFORM,
            storeId = null,
            discountType = CouponDiscountType.PERCENT,
            discountValue = 10.0,
            minSpend = 400.0,
            maxDiscount = 250.0,
            description = "Platform 10% off up to ฿250 (min ฿400 after store coupon)"
        ),
        Coupon(
            id = "cp-plat-150",
            code = "WELCOME150",
            scope = CouponScope.PLATFORM,
            storeId = null,
            discountType = CouponDiscountType.FIXED,
            discountValue = 150.0,
            minSpend = 1000.0,
            description = "Platform ฿150 instant discount (min ฿1,000)"
        )
    )

    private fun seedOrders(): List<Order> = listOf(
        Order(
            id = "ORD-9001-DEMO",
            customerId = "u-cust1",
            storeId = "user-ecs1",
            items = listOf(
                OrderItem(
                    productId = "prod-01",
                    productName = "AeroBuds Pro ANC Wireless Earbuds",
                    storeId = "user-ecs1",
                    unitPrice = 1890.0,
                    quantity = 1
                )
            ),
            subtotal = 1890.0,
            storeDiscount = 100.0,
            platformDiscount = 150.0,
            totalAmount = 1640.0,
            status = OrderStatus.DELIVERED,
            shippingHistory = listOf(
                ShippingEvent(OrderStatus.PENDING_PAYMENT, "Checkout", "Order placed", "user-user", "15 Dec 09:10"),
                ShippingEvent(OrderStatus.PAID, "Payment Vault", "Captured ฿1,640.00", "PaymentSystem", "15 Dec 09:11"),
                ShippingEvent(OrderStatus.PACKING, "ECS Store Warehouse", "Parcel packed & sealed", "user-staff1", "15 Dec 10:30"),
                ShippingEvent(OrderStatus.PICKED_UP, "ECS Store Dock", "Picked up by hub shuttle", "user-hub1", "15 Dec 13:00"),
                ShippingEvent(OrderStatus.AT_HUB, "Bangkok Central Hub", "Sorted at Gate B2", "user-hub1", "15 Dec 16:45"),
                ShippingEvent(OrderStatus.IN_TRANSIT, "Linehaul Route 4", "Dispatched to destination branch", "user-hub1", "16 Dec 06:20"),
                ShippingEvent(OrderStatus.OUT_FOR_DELIVERY, "Sathorn District", "Courier on delivery route", "user-courier1", "16 Dec 09:05"),
                ShippingEvent(OrderStatus.DELIVERED, "Customer Address", "Signed by recipient at front desk", "user-courier1", "16 Dec 11:42")
            ),
            createdAtLabel = "15 Dec 09:10",
            paymentTransactionId = "TX-9001DEMO"
        ),
        Order(
            id = "ORD-9002-LIVE",
            customerId = "u-cust1",
            storeId = "user-ecs1",
            items = listOf(
                OrderItem(
                    productId = "prod-07",
                    productName = "GaN 65W Dual USB-C Fast Wall Charger",
                    storeId = "user-ecs1",
                    unitPrice = 790.0,
                    quantity = 1
                )
            ),
            subtotal = 790.0,
            storeDiscount = 100.0,
            platformDiscount = 69.0,
            totalAmount = 621.0,
            status = OrderStatus.PAID,
            shippingHistory = listOf(
                ShippingEvent(OrderStatus.PENDING_PAYMENT, "Checkout", "Order placed", "user-user", "17 Dec 10:00"),
                ShippingEvent(OrderStatus.PAID, "Payment Vault", "Captured ฿621.00", "PaymentSystem", "17 Dec 10:01")
            ),
            createdAtLabel = "17 Dec 10:00",
            paymentTransactionId = "TX-9002LIVE"
        )
    )

    private fun seedTransactions(): List<PaymentTransaction> = listOf(
        PaymentTransaction(
            id = "TX-9001DEMO",
            idempotencyKey = "idem-seed-9001",
            orderId = "ORD-9001-DEMO",
            customerId = "u-cust1",
            amount = 1640.0,
            maskedMethod = "VISA •••• 4242",
            tokenRef = "tok_seed_9001a8bc",
            state = PaymentState.CAPTURED,
            createdAtLabel = "15 Dec 09:11"
        ),
        PaymentTransaction(
            id = "TX-9002LIVE",
            idempotencyKey = "idem-seed-9002",
            orderId = "ORD-9002-LIVE",
            customerId = "u-cust1",
            amount = 621.0,
            maskedMethod = "PromptPay •••• 8891",
            tokenRef = "tok_seed_9002f31d",
            state = PaymentState.CAPTURED,
            createdAtLabel = "17 Dec 10:01"
        )
    )

    private fun seedRefunds(): List<RefundRequest> = listOf(
        RefundRequest(
            id = "REF-7001",
            orderId = "ORD-9001-DEMO",
            transactionId = "TX-9001DEMO",
            customerId = "u-cust1",
            amount = 1640.0,
            reason = "Left earbud charging case lid feels slightly loose.",
            status = RefundStatus.PENDING,
            createdAtLabel = "17 Dec 11:20"
        )
    )

    private fun seedReviews(): List<Review> = listOf(
        Review(
            id = "rev-01",
            productId = "prod-01",
            authorId = "u-influencer",
            authorName = "Mina Tech Creator",
            rating = 5,
            comment = "Clean vocal clarity and impressive ANC for commuting. Use my affiliate code for tech bundle perks!",
            reviewType = ReviewType.VERIFIED_INFLUENCER,
            categoryTag = "Electronics",
            affiliateCode = "MINATECH10",
            createdAtLabel = "16 Dec 14:00"
        ),
        Review(
            id = "rev-02",
            productId = "prod-02",
            authorId = "u-influencer",
            authorName = "Mina Tech Creator",
            rating = 5,
            comment = "Solid aluminum gasket feel with zero ping noise out of the box.",
            reviewType = ReviewType.VERIFIED_INFLUENCER,
            categoryTag = "Electronics",
            affiliateCode = "MINAKEYS",
            createdAtLabel = "16 Dec 16:30"
        )
    )

    private fun seedCampaigns(): List<Campaign> = listOf(
        Campaign(
            id = "cmp-01",
            title = "Payday Tech & Home Deals",
            subtitle = "Stack Store Coupon + Platform Coupon up to ฿500 off",
            badgeText = "PLATFORM DEAL",
            isActive = true
        ),
        Campaign(
            id = "cmp-02",
            title = "Verified Store Guarantee",
            subtitle = "100% authentic catalog from ECS Official Store",
            badgeText = "OFFICIAL",
            isActive = true
        )
    )

    private fun seedAffiliateLinks(): List<AffiliateLink> = listOf(
        AffiliateLink(
            id = "aff-01",
            influencerId = "u-influencer",
            influencerName = "Mina Tech Creator",
            code = "MINATECH10",
            productId = "prod-01",
            productName = "AeroBuds Pro ANC Wireless Earbuds",
            clicks = 428,
            conversions = 39
        )
    )

    private fun seedAuditLogs(): List<AuditLogEntry> = listOf(
        AuditLogEntry(
            id = "aud-01",
            actorUsername = "user-admin",
            actorRole = "ADMIN",
            action = "APPROVE_STORE",
            target = "user-ecs1 (ECS Official Store)",
            timestampLabel = "15 Dec 08:00"
        ),
        AuditLogEntry(
            id = "aud-02",
            actorUsername = "user-pr",
            actorRole = "PR",
            action = "ACTIVATE_CAMPAIGN",
            target = "Payday Tech & Home Deals",
            timestampLabel = "16 Dec 09:00"
        )
    )
    // endregion
}
