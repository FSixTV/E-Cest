package com.ecest.app.data.model

enum class UserRole(val label: String) {
    ADMIN("Platform Admin"),
    CUSTOMER("Customer"),
    STORE("Store"),
    LOGISTIC("Logistic"),
    FINANCE("Finance"),
    PR("PR & Promotions"),
    INFLUENCER("Influencer")
}

enum class UserSubRole(val label: String) {
    NONE("Standard"),
    STORE_MANAGER("Store Manager"),
    STORE_STAFF("Store Staff"),
    HUB_STAFF("Hub Staff"),
    COURIER("Courier")
}

data class UserAccount(
    val id: String,
    val username: String,
    val displayName: String,
    val role: UserRole,
    val subRole: UserSubRole = UserSubRole.NONE,
    val storeId: String? = null,
    val passwordSalt: String,
    val passwordHash: String,
    val isActive: Boolean = true
)

data class AuthSession(
    val userId: String,
    val username: String,
    val displayName: String,
    val role: UserRole,
    val subRole: UserSubRole,
    val storeId: String?,
    val sessionToken: String
)

enum class StoreStatus {
    APPROVED,
    PENDING,
    SUSPENDED
}

data class Store(
    val id: String,
    val name: String,
    val ownerUserId: String,
    val status: StoreStatus,
    val rating: Double
)

data class Product(
    val id: String,
    val storeId: String,
    val name: String,
    val category: String,
    val description: String,
    val price: Double,
    val stock: Int,
    val rating: Double,
    val soldCount: Int,
    val imageUrl: String = ""
)

enum class AppLanguage(val code: String, val label: String) {
    TH("th", "ไทย"),
    EN("en", "EN")
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

data class CartItem(
    val productId: String,
    val quantity: Int
)

enum class CouponScope {
    STORE,
    PLATFORM
}

enum class CouponDiscountType {
    FIXED,
    PERCENT
}

data class Coupon(
    val id: String,
    val code: String,
    val scope: CouponScope,
    val storeId: String? = null,
    val discountType: CouponDiscountType,
    val discountValue: Double,
    val minSpend: Double,
    val maxDiscount: Double? = null,
    val isActive: Boolean = true,
    val description: String
)

data class CheckoutPricing(
    val subtotal: Double,
    val storeDiscount: Double,
    val platformDiscount: Double,
    val finalTotal: Double,
    val appliedStoreCouponCode: String? = null,
    val appliedPlatformCouponCode: String? = null,
    val validationNote: String? = null
)

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PENDING_PAYMENT("Pending Payment", 0),
    PAID("Paid", 1),
    PACKING("Packing", 2),
    PICKED_UP("Picked Up", 3),
    AT_HUB("At Hub", 4),
    IN_TRANSIT("In Transit", 5),
    OUT_FOR_DELIVERY("Out for Delivery", 6),
    DELIVERED("Delivered", 7),
    FAILED_DELIVERY("Delivery Failed", 6)
}

data class ShippingEvent(
    val status: OrderStatus,
    val location: String,
    val note: String,
    val updatedBy: String,
    val timestampLabel: String
)

data class OrderItem(
    val productId: String,
    val productName: String,
    val storeId: String,
    val unitPrice: Double,
    val quantity: Int
)

data class Order(
    val id: String,
    val customerId: String,
    val storeId: String,
    val items: List<OrderItem>,
    val subtotal: Double,
    val storeDiscount: Double,
    val platformDiscount: Double,
    val totalAmount: Double,
    val status: OrderStatus,
    val shippingHistory: List<ShippingEvent>,
    val createdAtLabel: String,
    val paymentTransactionId: String
)

enum class PaymentState {
    INITIATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    REFUNDED
}

data class PaymentTransaction(
    val id: String,
    val idempotencyKey: String,
    val orderId: String,
    val customerId: String,
    val amount: Double,
    val maskedMethod: String,
    val tokenRef: String,
    val state: PaymentState,
    val createdAtLabel: String
)

enum class RefundStatus {
    PENDING,
    APPROVED,
    REJECTED
}

data class RefundRequest(
    val id: String,
    val orderId: String,
    val transactionId: String,
    val customerId: String,
    val amount: Double,
    val reason: String,
    val status: RefundStatus,
    val reviewedBy: String? = null,
    val createdAtLabel: String
)

enum class ReviewType {
    VERIFIED_PURCHASE,
    VERIFIED_INFLUENCER
}

data class Review(
    val id: String,
    val productId: String,
    val authorId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val reviewType: ReviewType,
    val categoryTag: String,
    val affiliateCode: String? = null,
    val createdAtLabel: String
)

data class Campaign(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val isActive: Boolean = true
)

data class AffiliateLink(
    val id: String,
    val influencerId: String,
    val influencerName: String,
    val code: String,
    val productId: String,
    val productName: String,
    val clicks: Int,
    val conversions: Int
)

data class AuditLogEntry(
    val id: String,
    val actorUsername: String,
    val actorRole: String,
    val action: String,
    val target: String,
    val timestampLabel: String
)
