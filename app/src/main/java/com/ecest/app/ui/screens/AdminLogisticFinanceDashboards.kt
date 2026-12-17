package com.ecest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.AuditLogEntry
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.Order
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.PaymentState
import com.ecest.app.data.model.PaymentTransaction
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.RefundRequest
import com.ecest.app.data.model.RefundStatus
import com.ecest.app.data.model.Store
import com.ecest.app.data.model.StoreStatus
import com.ecest.app.data.model.UserAccount
import com.ecest.app.data.model.UserSubRole
import com.ecest.app.ui.components.OrderStatusBadge
import com.ecest.app.ui.components.ProductImage
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.i18n.Strings
import com.ecest.app.ui.theme.ECestThemeColors

@Composable
fun AdminDashboardSection(
    users: List<UserAccount>,
    stores: List<Store>,
    products: List<Product>,
    coupons: List<Coupon>,
    auditLogs: List<AuditLogEntry>,
    onToggleUserActive: (String) -> Unit,
    onUpdateStoreStatus: (String, StoreStatus) -> Unit,
    onUpsertProduct: (String?, String, String, String, String, String, String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onToggleCoupon: (String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    var section by remember { mutableStateOf("Users") }
    val tabs = listOf("Users", "Stores", "Catalog", "Coupons", "Audit Log")

    var editingId by remember { mutableStateOf<String?>(null) }
    var pStoreId by remember { mutableStateOf("user-ecs1") }
    var pName by remember { mutableStateOf("") }
    var pCategory by remember { mutableStateOf("Electronics") }
    var pDesc by remember { mutableStateOf("") }
    var pPrice by remember { mutableStateOf("") }
    var pStock by remember { mutableStateOf("") }
    var pImageUrl by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(strings.roleAdminHeader, style = MaterialTheme.typography.titleMedium, color = colors.primary)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.take(3).forEach { tab ->
                FilterChip(
                    selected = section == tab,
                    onClick = { section = tab },
                    label = { Text(tab) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.drop(3).forEach { tab ->
                FilterChip(
                    selected = section == tab,
                    onClick = { section = tab },
                    label = { Text(tab) }
                )
            }
        }

        when (section) {
            "Users" -> users.forEach { user ->
                DashboardCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${user.displayName} (${user.username})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("${user.role.label} • ${user.subRole.label}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        OutlinedButton(onClick = { onToggleUserActive(user.id) }) {
                            Text(
                                text = if (user.isActive) "Suspend" else "Activate",
                                color = if (user.isActive) colors.danger else colors.success
                            )
                        }
                    }
                }
            }

            "Stores" -> stores.forEach { store ->
                DashboardCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${store.name} (${store.id})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            StatusPill(
                                text = store.status.name,
                                backgroundColor = if (store.status == StoreStatus.APPROVED) colors.successSoft else colors.dangerSoft,
                                contentColor = if (store.status == StoreStatus.APPROVED) colors.success else colors.danger
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateStoreStatus(store.id, StoreStatus.APPROVED) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                            ) {
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStoreStatus(store.id, StoreStatus.SUSPENDED) }
                            ) {
                                Text("Suspend", color = colors.danger)
                            }
                        }
                    }
                }
            }

            "Catalog" -> {
                DashboardCard {
                    Text(
                        text = if (editingId == null) strings.addProductTitle else "${strings.editProductTitle} ($editingId)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text(strings.productNameLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pCategory, onValueChange = { pCategory = it }, label = { Text(strings.productCategoryLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pDesc, onValueChange = { pDesc = it }, label = { Text(strings.productDescLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pImageUrl,
                        onValueChange = { pImageUrl = it },
                        label = { Text(strings.productImageUrlLabel) },
                        placeholder = { Text("https://images.unsplash.com/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text(strings.productPriceLabel) }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pStock, onValueChange = { pStock = it }, label = { Text(strings.productStockLabel) }, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onUpsertProduct(editingId, pStoreId, pName, pCategory, pDesc, pPrice, pStock, pImageUrl)
                                editingId = null
                                pName = ""
                                pDesc = ""
                                pPrice = ""
                                pStock = ""
                                pImageUrl = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                        ) {
                            Text(if (editingId == null) strings.addProductBtn else strings.saveChanges)
                        }
                        if (editingId != null) {
                            OutlinedButton(onClick = {
                                editingId = null
                                pName = ""
                                pDesc = ""
                                pPrice = ""
                                pStock = ""
                                pImageUrl = ""
                            }) {
                                Text(strings.cancel)
                            }
                        }
                    }
                }

                products.forEach { product ->
                    DashboardCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductImage(
                                imageUrl = product.imageUrl,
                                category = product.category,
                                contentDescription = product.name,
                                modifier = Modifier.size(54.dp),
                                cornerRadius = 8.dp,
                                iconSize = 24.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    "${formatBaht(product.price)} • ${strings.stockLabel} ${product.stock} • ${product.storeId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                editingId = product.id
                                pStoreId = product.storeId
                                pName = product.name
                                pCategory = product.category
                                pDesc = product.description
                                pPrice = product.price.toString()
                                pStock = product.stock.toString()
                                pImageUrl = product.imageUrl
                            }) {
                                Text("Edit")
                            }
                            OutlinedButton(onClick = { onDeleteProduct(product.id) }) {
                                Text("Remove", color = colors.danger)
                            }
                        }
                    }
                }
            }

            "Coupons" -> coupons.forEach { coupon ->
                DashboardCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${coupon.code} (${coupon.scope.name})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        OutlinedButton(onClick = { onToggleCoupon(coupon.id) }) {
                            Text(if (coupon.isActive) "Disable" else "Enable")
                        }
                    }
                }
            }

            "Audit Log" -> auditLogs.forEach { log ->
                DashboardCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.titleSmall, color = colors.primary)
                        Text(log.timestampLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("${log.actorUsername} (${log.actorRole}) -> ${log.target}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
fun LogisticDashboardSection(
    session: AuthSession,
    orders: List<Order>,
    onAdvanceShipping: (String, OrderStatus, String, String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    val isHubStaff = session.subRole == UserSubRole.HUB_STAFF
    val isCourier = session.subRole == UserSubRole.COURIER

    var locationInput by remember {
        mutableStateOf(if (isHubStaff) "Bangkok Central Hub" else "District Delivery Route")
    }
    var noteInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Text(
                text = if (isHubStaff) strings.roleHubStaffHeader else strings.roleCourierHeader,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary
            )
            Text(
                text = if (isHubStaff) {
                    "Allowed transitions: PACKING -> PICKED_UP -> AT_HUB -> IN_TRANSIT"
                } else {
                    "Allowed transitions: IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED / FAILED_DELIVERY"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = locationInput,
                onValueChange = { locationInput = it },
                label = { Text("Current Hub / Location") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Dispatch / Delivery Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        orders.forEach { order ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(order.id, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("${order.items.size} item(s) • ${formatBaht(order.totalAmount)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    OrderStatusBadge(order.status)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isHubStaff) {
                    val nextStatus = when (order.status) {
                        OrderStatus.PACKING -> OrderStatus.PICKED_UP
                        OrderStatus.PICKED_UP -> OrderStatus.AT_HUB
                        OrderStatus.AT_HUB -> OrderStatus.IN_TRANSIT
                        else -> null
                    }
                    if (nextStatus != null) {
                        Button(
                            onClick = {
                                onAdvanceShipping(order.id, nextStatus, locationInput, noteInput)
                                noteInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                        ) {
                            Text("Mark ${nextStatus.label}")
                        }
                    } else {
                        Text("No hub action for ${order.status.label}.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                } else if (isCourier) {
                    when (order.status) {
                        OrderStatus.IN_TRANSIT, OrderStatus.FAILED_DELIVERY -> {
                            Button(
                                onClick = {
                                    onAdvanceShipping(order.id, OrderStatus.OUT_FOR_DELIVERY, locationInput, noteInput)
                                    noteInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                            ) {
                                Text("Start Out for Delivery")
                            }
                        }

                        OrderStatus.OUT_FOR_DELIVERY -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onAdvanceShipping(order.id, OrderStatus.DELIVERED, locationInput, noteInput)
                                        noteInput = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                                ) {
                                    Text("Mark Delivered")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onAdvanceShipping(
                                            order.id,
                                            OrderStatus.FAILED_DELIVERY,
                                            locationInput,
                                            noteInput.ifBlank { "Recipient unavailable" }
                                        )
                                        noteInput = ""
                                    }
                                ) {
                                    Text("Failed Delivery", color = colors.danger)
                                }
                            }
                        }

                        else -> Text("No courier action for ${order.status.label}.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun FinanceDashboardSection(
    transactions: List<PaymentTransaction>,
    refunds: List<RefundRequest>,
    orders: List<Order>,
    onDecideRefund: (String, Boolean) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    val grossCaptured = transactions.filter { it.state == PaymentState.CAPTURED }.sumOf { it.amount }
    val totalRefunded = transactions.filter { it.state == PaymentState.REFUNDED }.sumOf { it.amount }
    val platformFee = grossCaptured * 0.05
    val storeSettlement = (grossCaptured - platformFee).coerceAtLeast(0.0)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Text(strings.roleFinanceHeader, style = MaterialTheme.typography.titleMedium, color = colors.primary)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Captured Revenue: ${formatBaht(grossCaptured)}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text("Refunded Total: ${formatBaht(totalRefunded)}", style = MaterialTheme.typography.bodyMedium, color = colors.danger)
            Text("Platform Fee (5%): ${formatBaht(platformFee)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text(
                text = "Net Payout to Store (user-ecs1): ${formatBaht(storeSettlement)}",
                style = MaterialTheme.typography.titleSmall,
                color = colors.success,
                fontWeight = FontWeight.Bold
            )
            Text("Total Orders Tracked: ${orders.size}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        Text("Refund Queue (${refunds.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        refunds.forEach { ref ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${ref.id} • ${ref.orderId}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    StatusPill(
                        text = ref.status.name,
                        backgroundColor = when (ref.status) {
                            RefundStatus.APPROVED -> colors.successSoft
                            RefundStatus.REJECTED -> colors.dangerSoft
                            RefundStatus.PENDING -> colors.accentSoft
                        },
                        contentColor = when (ref.status) {
                            RefundStatus.APPROVED -> colors.success
                            RefundStatus.REJECTED -> colors.danger
                            RefundStatus.PENDING -> colors.accent
                        }
                    )
                }
                Text("Amount: ${formatBaht(ref.amount)} • ${ref.reason}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                if (ref.status == RefundStatus.PENDING) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDecideRefund(ref.id, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                        ) {
                            Text("Approve Refund")
                        }
                        OutlinedButton(onClick = { onDecideRefund(ref.id, false) }) {
                            Text("Reject", color = colors.danger)
                        }
                    }
                }
            }
        }

        Text("Payment Ledger (${transactions.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        transactions.forEach { tx ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${tx.id} (${tx.orderId})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    StatusPill(
                        text = tx.state.name,
                        backgroundColor = colors.infoSoft,
                        contentColor = colors.primary
                    )
                }
                Text(
                    text = "${formatBaht(tx.amount)} • ${tx.maskedMethod} • ${tx.tokenRef}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text("Idempotency: ${tx.idempotencyKey}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun DashboardCard(content: @Composable () -> Unit) {
    val colors = ECestThemeColors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.cardBg,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            content()
        }
    }
}
