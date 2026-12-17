package com.ecest.app.security

import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.UserRole
import com.ecest.app.data.model.UserSubRole

/**
 * Centralized Role-Based Access Control (RBAC) policy verifier.
 * Enforced both by UI components and inside ECestRepository mutations.
 */
object AccessControl {

    fun requireAuthenticated(session: AuthSession?): AuthSession {
        return session ?: throw SecurityException("Authentication required. Guest mode cannot perform this action.")
    }

    fun canPurchase(session: AuthSession?): Boolean {
        return session != null && session.role == UserRole.CUSTOMER
    }

    fun canManageUsersAndStores(session: AuthSession?): Boolean {
        return session?.role == UserRole.ADMIN
    }

    fun canManageStoreCatalog(session: AuthSession?, targetStoreId: String): Boolean {
        if (session == null) return false
        if (session.role == UserRole.ADMIN) return true
        return session.role == UserRole.STORE &&
            session.subRole == UserSubRole.STORE_MANAGER &&
            session.storeId == targetStoreId
    }

    fun canDeleteProduct(session: AuthSession?, targetStoreId: String): Boolean {
        return canManageStoreCatalog(session, targetStoreId)
    }

    fun canUpdateBasicStock(session: AuthSession?, targetStoreId: String): Boolean {
        if (session == null) return false
        if (session.role == UserRole.ADMIN) return true
        return session.role == UserRole.STORE &&
            (session.subRole == UserSubRole.STORE_MANAGER || session.subRole == UserSubRole.STORE_STAFF) &&
            session.storeId == targetStoreId
    }

    fun canManageStoreMembers(session: AuthSession?, targetStoreId: String): Boolean {
        if (session == null) return false
        if (session.role == UserRole.ADMIN) return true
        return session.role == UserRole.STORE &&
            session.subRole == UserSubRole.STORE_MANAGER &&
            session.storeId == targetStoreId
    }

    fun canPackOrder(session: AuthSession?, targetStoreId: String): Boolean {
        return canUpdateBasicStock(session, targetStoreId)
    }

    fun canCreateCoupon(session: AuthSession?, scope: CouponScope, targetStoreId: String?): Boolean {
        if (session == null) return false
        if (session.role == UserRole.ADMIN) return true
        return when (scope) {
            CouponScope.PLATFORM -> session.role == UserRole.PR
            CouponScope.STORE -> session.role == UserRole.STORE &&
                session.subRole == UserSubRole.STORE_MANAGER &&
                targetStoreId != null &&
                session.storeId == targetStoreId
        }
    }

    fun canManageCampaigns(session: AuthSession?): Boolean {
        return session != null && (session.role == UserRole.ADMIN || session.role == UserRole.PR)
    }

    fun canAdvanceShipping(session: AuthSession?, nextStatus: OrderStatus): Boolean {
        if (session == null) return false
        if (session.role == UserRole.ADMIN) return true
        return when (nextStatus) {
            OrderStatus.PACKING -> session.role == UserRole.STORE
            OrderStatus.PICKED_UP, OrderStatus.AT_HUB, OrderStatus.IN_TRANSIT ->
                session.role == UserRole.LOGISTIC && session.subRole == UserSubRole.HUB_STAFF
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED, OrderStatus.FAILED_DELIVERY ->
                session.role == UserRole.LOGISTIC && session.subRole == UserSubRole.COURIER
            else -> false
        }
    }

    fun canManageFinance(session: AuthSession?): Boolean {
        return session != null && (session.role == UserRole.ADMIN || session.role == UserRole.FINANCE)
    }

    fun canPostInfluencerPromo(session: AuthSession?): Boolean {
        return session != null && session.role == UserRole.INFLUENCER
    }
}
