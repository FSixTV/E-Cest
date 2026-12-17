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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Order
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.PaymentTransaction
import com.ecest.app.data.model.RefundRequest
import com.ecest.app.ui.components.OrderStatusBadge
import com.ecest.app.ui.components.ShippingTimelineView
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestAccentSoft
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary

@Composable
fun OrdersScreen(
    session: AuthSession?,
    orders: List<Order>,
    transactions: List<PaymentTransaction>,
    refunds: List<RefundRequest>,
    onOpenProductForReview: (String) -> Unit,
    onRequestRefund: (String, String) -> Unit
) {
    val myOrders = if (session == null) emptyList() else orders.filter { it.customerId == session.userId }
    val txMap = transactions.associateBy { it.id }

    var refundOrderId by remember { mutableStateOf<String?>(null) }
    var refundReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ECestSurface)
    ) {
        Surface(color = ECestPrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("My Orders & Tracking", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    text = "8-stage parcel timeline • Verified purchase reviews",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        if (myOrders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No orders yet", style = MaterialTheme.typography.titleMedium)
                Text("Completed checkouts appear here with live tracking.", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(myOrders, key = { it.id }) { order ->
                    val tx = txMap[order.paymentTransactionId]
                    val existingRefund = refunds.firstOrNull { it.orderId == order.id }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ECestBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.id, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OrderStatusBadge(order.status)
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            order.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.quantity}x ${item.productName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(formatBaht(item.unitPrice * item.quantity), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (order.status == OrderStatus.DELIVERED) {
                                    TextButton(onClick = { onOpenProductForReview(item.productId) }) {
                                        Text("Write Verified Review")
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ECestBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Paid Total", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = formatBaht(order.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ECestPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (tx != null) {
                                Text(
                                    text = "Payment: ${tx.maskedMethod} • State: ${tx.state.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ECestTextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text("Shipping Timeline", style = MaterialTheme.typography.titleSmall, color = ECestTextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            ShippingTimelineView(order.status, order.shippingHistory)

                            Spacer(modifier = Modifier.height(10.dp))

                            if (existingRefund != null) {
                                StatusPill(
                                    text = "Refund ${existingRefund.status.name}: ${existingRefund.reason}",
                                    backgroundColor = ECestAccentSoft,
                                    contentColor = ECestAccent
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { refundOrderId = order.id },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Request Refund")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (refundOrderId != null) {
        AlertDialog(
            onDismissRequest = { refundOrderId = null },
            title = { Text("Request Refund") },
            text = {
                OutlinedTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it },
                    label = { Text("Reason for refund") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestRefund(refundOrderId!!, refundReason)
                        refundOrderId = null
                        refundReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { refundOrderId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
