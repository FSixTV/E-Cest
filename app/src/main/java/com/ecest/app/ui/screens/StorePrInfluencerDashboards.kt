package com.ecest.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.AffiliateLink
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Campaign
import com.ecest.app.data.model.Coupon
import com.ecest.app.data.model.CouponDiscountType
import com.ecest.app.data.model.CouponScope
import com.ecest.app.data.model.Order
import com.ecest.app.data.model.OrderStatus
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.UserAccount
import com.ecest.app.data.model.UserSubRole
import com.ecest.app.ui.components.OrderStatusBadge
import com.ecest.app.ui.components.ProductImage
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.VerifiedBadge
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.i18n.Strings
import com.ecest.app.ui.theme.ECestThemeColors

@Composable
fun StoreDashboardSection(
    session: AuthSession,
    products: List<Product>,
    orders: List<Order>,
    coupons: List<Coupon>,
    users: List<UserAccount>,
    onUpsertProduct: (String?, String, String, String, String, String, String, String) -> Unit,
    onUpdateBasicStock: (String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onCreateStoreCoupon: (String, CouponDiscountType, String, String, String, String) -> Unit,
    onAddStoreStaff: (String, String, CharArray) -> Unit,
    onPackOrder: (String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    val storeId = session.storeId ?: "user-ecs1"
    val isManager = session.subRole == UserSubRole.STORE_MANAGER
    val storeProducts = products.filter { it.storeId == storeId }
    val storeOrders = orders.filter { it.storeId == storeId }
    val storeCoupons = coupons.filter { it.scope == CouponScope.STORE && it.storeId == storeId }
    val storeMembers = users.filter { it.storeId == storeId }

    var editingId by remember { mutableStateOf<String?>(null) }
    var pName by remember { mutableStateOf("") }
    var pCategory by remember { mutableStateOf("Electronics") }
    var pDesc by remember { mutableStateOf("") }
    var pPrice by remember { mutableStateOf("") }
    var pStock by remember { mutableStateOf("") }
    var pImageUrl by remember { mutableStateOf("") }

    var cpCode by remember { mutableStateOf("") }
    var cpValue by remember { mutableStateOf("") }
    var cpMinSpend by remember { mutableStateOf("500") }
    var cpType by remember { mutableStateOf(CouponDiscountType.FIXED) }

    var staffUser by remember { mutableStateOf("") }
    var staffName by remember { mutableStateOf("") }
    var staffPass by remember { mutableStateOf("") }

    val totalRevenue = storeOrders.sumOf { it.totalAmount }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Text(
                text = if (isManager) "${strings.roleStoreManagerHeader} ($storeId)" else "${strings.roleStoreStaffHeader} ($storeId)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary
            )
            Text(
                text = if (isManager) {
                    "Full access: Add/Edit/Delete products, price/stock, store coupons, staff, sales (${formatBaht(totalRevenue)})"
                } else {
                    "Staff access: View orders, pack parcels, basic stock updates only (Catalog delete & coupons restricted)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        // Orders to Pack (Both Manager & Staff)
        Text("Store Orders (${storeOrders.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        storeOrders.forEach { order ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${order.id} • ${formatBaht(order.totalAmount)}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    OrderStatusBadge(order.status)
                }
                order.items.forEach { item ->
                    Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                if (order.status == OrderStatus.PAID) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { onPackOrder(order.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                    ) {
                        Text("Pack Parcel (Mark PACKING)")
                    }
                }
            }
        }

        // Manager-only Product Create / Edit Form
        if (isManager) {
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
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpsertProduct(editingId, storeId, pName, pCategory, pDesc, pPrice, pStock, pImageUrl)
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
        }

        // Store Products List
        Text("${strings.storeInventoryTitle} (${storeProducts.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        storeProducts.forEach { product ->
            var quickStock by remember(product.id, product.stock) { mutableStateOf(product.stock.toString()) }
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImage(
                        imageUrl = product.imageUrl,
                        category = product.category,
                        contentDescription = product.name,
                        modifier = Modifier.size(56.dp),
                        cornerRadius = 8.dp,
                        iconSize = 24.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            text = "${formatBaht(product.price)} • ${product.category} • ${strings.soldLabel} ${product.soldCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondary
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickStock,
                        onValueChange = { quickStock = it.filter(Char::isDigit) },
                        label = { Text(strings.productStockLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateBasicStock(product.id, quickStock) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.secondary)
                    ) {
                        Text(strings.setStockBtn)
                    }
                }
                if (isManager) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            editingId = product.id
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
                            Text("Delete", color = colors.danger)
                        }
                    }
                }
            }
        }

        // Manager-only Coupons & Staff
        if (isManager) {
            DashboardCard {
                Text("Create Store Coupon", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = cpType == CouponDiscountType.FIXED,
                        onClick = { cpType = CouponDiscountType.FIXED },
                        label = { Text("Fixed ฿") }
                    )
                    FilterChip(
                        selected = cpType == CouponDiscountType.PERCENT,
                        onClick = { cpType = CouponDiscountType.PERCENT },
                        label = { Text("Percent %") }
                    )
                }
                OutlinedTextField(value = cpCode, onValueChange = { cpCode = it }, label = { Text("Code (e.g. ECS200)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cpValue, onValueChange = { cpValue = it }, label = { Text("Discount") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cpMinSpend, onValueChange = { cpMinSpend = it }, label = { Text("Min Spend") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onCreateStoreCoupon(cpCode, cpType, cpValue, cpMinSpend, "300", "Store voucher $cpCode")
                        cpCode = ""
                        cpValue = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text("Create Store Voucher")
                }
                storeCoupons.forEach { cp ->
                    Text("• ${cp.code}: ${cp.description}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }

            DashboardCard {
                Text("Store Members (${storeMembers.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                storeMembers.forEach { member ->
                    Text("• ${member.displayName} (${member.username}) — ${member.subRole.label}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = staffUser, onValueChange = { staffUser = it }, label = { Text("New Staff Username") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("Staff Display Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = staffPass,
                    onValueChange = { staffPass = it },
                    label = { Text("Staff Password (>= 8 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddStoreStaff(staffUser, staffName, staffPass.toCharArray())
                        staffUser = ""
                        staffName = ""
                        staffPass = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text("Add Store Staff")
                }
            }
        }
    }
}

@Composable
fun PrDashboardSection(
    coupons: List<Coupon>,
    campaigns: List<Campaign>,
    onCreatePlatformCoupon: (String, CouponDiscountType, String, String, String, String) -> Unit,
    onToggleCoupon: (String) -> Unit,
    onCreateCampaign: (String, String, String) -> Unit,
    onToggleCampaign: (String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    val platformCoupons = coupons.filter { it.scope == CouponScope.PLATFORM }
    var code by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var minSpend by remember { mutableStateOf("500") }
    var type by remember { mutableStateOf(CouponDiscountType.PERCENT) }

    var cmpTitle by remember { mutableStateOf("") }
    var cmpSubtitle by remember { mutableStateOf("") }
    var cmpBadge by remember { mutableStateOf("FLASH SALE") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(strings.rolePrHeader, style = MaterialTheme.typography.titleMedium, color = colors.primary)
        DashboardCard {
            Text("Create Platform Coupon", style = MaterialTheme.typography.titleMedium, color = colors.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == CouponDiscountType.PERCENT,
                    onClick = { type = CouponDiscountType.PERCENT },
                    label = { Text("Percent %") }
                )
                FilterChip(
                    selected = type == CouponDiscountType.FIXED,
                    onClick = { type = CouponDiscountType.FIXED },
                    label = { Text("Fixed ฿") }
                )
            }
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Platform Code") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = minSpend, onValueChange = { minSpend = it }, label = { Text("Min Spend") }, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onCreatePlatformCoupon(code, type, value, minSpend, "300", "Platform campaign voucher $code")
                    code = ""
                    value = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Text("Publish Platform Coupon")
            }
        }

        platformCoupons.forEach { cp ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cp.code, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(cp.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    OutlinedButton(onClick = { onToggleCoupon(cp.id) }) {
                        Text(if (cp.isActive) "Disable" else "Enable")
                    }
                }
            }
        }

        DashboardCard {
            Text("Promotional Campaigns", style = MaterialTheme.typography.titleMedium, color = colors.primary)
            OutlinedTextField(value = cmpTitle, onValueChange = { cmpTitle = it }, label = { Text("Campaign Title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cmpSubtitle, onValueChange = { cmpSubtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cmpBadge, onValueChange = { cmpBadge = it }, label = { Text("Badge Label") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onCreateCampaign(cmpTitle, cmpSubtitle, cmpBadge)
                    cmpTitle = ""
                    cmpSubtitle = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) {
                Text("Launch Campaign")
            }
        }

        campaigns.forEach { cmp ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(cmp.badgeText, colors.accentSoft, colors.accent)
                        Text(cmp.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(cmp.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    OutlinedButton(onClick = { onToggleCampaign(cmp.id) }) {
                        Text(if (cmp.isActive) "Pause" else "Activate")
                    }
                }
            }
        }
    }
}

@Composable
fun InfluencerDashboardSection(
    session: AuthSession,
    products: List<Product>,
    affiliateLinks: List<AffiliateLink>,
    onPostPromo: (String, String, String, Int, String) -> Unit
) {
    val colors = ECestThemeColors
    val strings = Strings
    var selectedProductId by remember { mutableStateOf(products.firstOrNull()?.id ?: "prod-01") }
    var affCode by remember { mutableStateOf("CREATOR15") }
    var categoryTag by remember { mutableStateOf("Electronics") }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    val myLinks = affiliateLinks.filter { it.influencerId == session.userId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.roleInfluencerHeader, style = MaterialTheme.typography.titleMedium, color = colors.primary)
                VerifiedBadge(label = strings.verifiedInfluencerBadge, isInfluencer = true)
            }
            Text("Tag a product, attach an Affiliate Code, and publish a promotional review.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

            Text("Select Tagged Product:", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            products.take(4).forEach { prod ->
                FilterChip(
                    selected = selectedProductId == prod.id,
                    onClick = {
                        selectedProductId = prod.id
                        categoryTag = prod.category
                    },
                    label = { Text(prod.name, maxLines = 1) }
                )
            }

            OutlinedTextField(value = affCode, onValueChange = { affCode = it }, label = { Text("Affiliate Code") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = categoryTag, onValueChange = { categoryTag = it }, label = { Text("Category Tag") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Promotional Review") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    onPostPromo(selectedProductId, affCode, categoryTag, rating, comment)
                    comment = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Text("Publish Verified Influencer Review")
            }
        }

        Text("My Affiliate Codes (${myLinks.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        myLinks.forEach { link ->
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(link.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                    StatusPill("${link.clicks} clicks • ${link.conversions} orders", colors.infoSoft, colors.primary)
                }
                Text(link.productName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}
