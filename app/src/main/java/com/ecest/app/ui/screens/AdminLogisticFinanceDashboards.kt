package com.ecest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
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
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestAccentSoft
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestDanger
import com.ecest.app.ui.theme.ECestDangerSoft
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSecondary
import com.ecest.app.ui.theme.ECestSuccess
import com.ecest.app.ui.theme.ECestSuccessSoft
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary

@Composable
fun AdminDashboardSection(
    users: List<UserAccount>,
    stores: List<Store>,
    products: List<Product>,
    coupons: List<Coupon>,
    auditLogs: List<AuditLogEntry>,
    onToggleUserActive: (String) -> Unit,
    onUpdateStoreStatus: (String, StoreStatus) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onToggleCoupon: (String) -> Unit
) {
    var section by remember { mutableStateOf("Users") }
    val tabs = listOf("Users", "Stores", "Catalog", "Coupons", "Audit Log")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            Text("${user.displayName} (${user.username})", style = MaterialTheme.typography.titleSmall)
                            Text("${user.role.label} • ${user.subRole.label}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { onToggleUserActive(user.id) }) {
                            Text(
                                text = if (user.isActive) "Suspend" else "Activate",
                                color = if (user.isActive) ECestDanger else ECestSuccess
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
                            Text("${store.name} (${store.id})", style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                text = store.status.name,
                                backgroundColor = if (store.status == StoreStatus.APPROVED) ECestSuccessSoft else ECestDangerSoft,
                                contentColor = if (store.status == StoreStatus.APPROVED) ECestSuccess else ECestDanger
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateStoreStatus(store.id, StoreStatus.APPROVED) },
                                colors = ButtonDefaults.buttonColors(containerColor = ECestSuccess)
                            ) {
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStoreStatus(store.id, StoreStatus.SUSPENDED) }
                            ) {
                                Text("Suspend", color = ECestDanger)
                            }
                        }
                    }
                }
            }

            "Catalog" -> products.forEach { product ->
                DashboardCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${formatBaht(product.price)} • Stock ${product.stock} • Store ${product.storeId}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = { onDeleteProduct(product.id) }) {
                            Text("Remove", color = ECestDanger)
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
                            Text("${coupon.code} (${coupon.scope.name})", style = MaterialTheme.typography.titleSmall)
                            Text(coupon.description, style = MaterialTheme.typography.bodySmall)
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
                        Text(log.action, style = MaterialTheme.typography.titleSmall, color = ECestPrimary)
                        Text(log.timestampLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${log.actorUsername} (${log.actorRole}) -> ${log.target}", style = MaterialTheme.typography.bodySmall)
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
    val isHubStaff = session.subRole == UserSubRole.HUB_STAFF
    val isCourier = session.subRole == UserSubRole.COURIER

    var locationInput by remember {
        mutableStateOf(if (isHubStaff) "Bangkok Central Hub" else "District Delivery Route")
    }
    var noteInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Text(
                text = if (isHubStaff) "Hub Operations (HUB_STAFF)" else "Last-Mile Courier (COURIER)",
                style = MaterialTheme.typography.titleMedium,
                color = ECestPrimary
            )
            Text(
                text = if (isHubStaff) {
                    "Allowed transitions: PACKING -> PICKED_UP -> AT_HUB -> IN_TRANSIT"
                } else {
                    "Allowed transitions: IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED / FAILED_DELIVERY"
                },
                style = MaterialTheme.typography.bodySmall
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
                        Text(order.id, style = MaterialTheme.typography.titleSmall)
                        Text("${order.items.size} item(s) • ${formatBaht(order.totalAmount)}", style = MaterialTheme.typography.bodySmall)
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
                            colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
                        ) {
                            Text("Mark ${nextStatus.label}")
                        }
                    } else {
                        Text("No hub action for ${order.status.label}.", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (isCourier) {
                    when (order.status) {
                        OrderStatus.IN_TRANSIT, OrderStatus.FAILED_DELIVERY -> {
                            Button(
                                onClick = {
                                    onAdvanceShipping(order.id, OrderStatus.OUT_FOR_DELIVERY, locationInput, noteInput)
                                    noteInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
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
                                    colors = ButtonDefaults.buttonColors(containerColor = ECestSuccess)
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
                                    Text("Failed Delivery", color = ECestDanger)
                                }
                            }
                        }

                        else -> Text("No courier action for ${order.status.label}.", style = MaterialTheme.typography.bodySmall)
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
    val grossCaptured = transactions.filter { it.state == PaymentState.CAPTURED }.sumOf { it.amount }
    val totalRefunded = transactions.filter { it.state == PaymentState.REFUNDED }.sumOf { it.amount }
    val platformFee = grossCaptured * 0.05
    val storeSettlement = (grossCaptured - platformFee).coerceAtLeast(0.0)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Text("Store Settlement Summary", style = MaterialTheme.typography.titleMedium, color = ECestPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Captured Revenue: ${formatBaht(grossCaptured)}", style = MaterialTheme.typography.bodyMedium)
            Text("Refunded Total: ${formatBaht(totalRefunded)}", style = MaterialTheme.typography.bodyMedium, color = ECestDanger)
            Text("Platform Fee (5%): ${formatBaht(platformFee)}", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Net Payout to Store (user-ecs1): ${formatBaht(storeSettlement)}",
                style = MaterialTheme.typography.titleSmall,
                color = ECestSuccess,
                fontWeight = FontWeight.Bold
            )
            Text("Total Orders Tracked: ${orders.size}", style = MaterialTheme.typography.bodySmall)
        }

        Text("Refund Queue (${refunds.size})", style = MaterialTheme.typography.titleMedium)
        refunds.forEach { ref ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${ref.id} • ${ref.orderId}", style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        text = ref.status.name,
                        backgroundColor = when (ref.status) {
                            RefundStatus.APPROVED -> ECestSuccessSoft
                            RefundStatus.REJECTED -> ECestDangerSoft
                            RefundStatus.PENDING -> ECestAccentSoft
                        },
                        contentColor = when (ref.status) {
                            RefundStatus.APPROVED -> ECestSuccess
                            RefundStatus.REJECTED -> ECestDanger
                            RefundStatus.PENDING -> ECestAccent
                        }
                    )
                }
                Text("Amount: ${formatBaht(ref.amount)} • ${ref.reason}", style = MaterialTheme.typography.bodySmall)
                if (ref.status == RefundStatus.PENDING) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDecideRefund(ref.id, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = ECestSuccess)
                        ) {
                            Text("Approve Refund")
                        }
                        OutlinedButton(onClick = { onDecideRefund(ref.id, false) }) {
                            Text("Reject", color = ECestDanger)
                        }
                    }
                }
            }
        }

        Text("Payment Ledger (${transactions.size})", style = MaterialTheme.typography.titleMedium)
        transactions.forEach { tx ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${tx.id} (${tx.orderId})", style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        text = tx.state.name,
                        backgroundColor = ECestInfoSoft,
                        contentColor = ECestPrimary
                    )
                }
                Text(
                    text = "${formatBaht(tx.amount)} • ${tx.maskedMethod} • ${tx.tokenRef}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ECestTextSecondary
                )
                Text("Idempotency: ${tx.idempotencyKey}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DashboardCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ECestBorder),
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
