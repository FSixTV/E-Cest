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
import com.ecest.app.ui.i18n.Strings
import com.ecest.app.ui.theme.ECestThemeColors

@Composable
fun OrdersScreen(
    session: AuthSession?,
    orders: List<Order>,
    transactions: List<PaymentTransaction>,
    refunds: List<RefundRequest>,
    onOpenProductForReview: (String) -> Unit,
    onRequestRefund: (String, String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    val myOrders = if (session == null) emptyList() else orders.filter { it.customerId == session.userId }
    val txMap = transactions.associateBy { it.id }

    var refundOrderId by remember { mutableStateOf<String?>(null) }
    var refundReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Surface(color = colors.headerBg, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(strings.ordersTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    text = strings.ordersSubtitle,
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
                Text(strings.noOrdersTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(strings.noOrdersHint, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                        color = colors.cardBg,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.id, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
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
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(formatBaht(item.unitPrice * item.quantity), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                }
                                if (order.status == OrderStatus.DELIVERED) {
                                    TextButton(onClick = { onOpenProductForReview(item.productId) }) {
                                        Text(strings.writeVerifiedReview)
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.paidTotalLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = formatBaht(order.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (tx != null) {
                                Text(
                                    text = "Payment: ${tx.maskedMethod} • State: ${tx.state.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(strings.shippingTimelineTitle, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            ShippingTimelineView(order.status, order.shippingHistory)

                            Spacer(modifier = Modifier.height(10.dp))

                            if (existingRefund != null) {
                                StatusPill(
                                    text = "Refund ${existingRefund.status.name}: ${existingRefund.reason}",
                                    backgroundColor = colors.accentSoft,
                                    contentColor = colors.accent
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { refundOrderId = order.id },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(strings.requestRefund)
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
            title = { Text(strings.requestRefund) },
            text = {
                OutlinedTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it },
                    label = { Text(strings.refundReasonLabel) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text(strings.submit)
                }
            },
            dismissButton = {
                TextButton(onClick = { refundOrderId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
