package com.ecest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecest.app.data.model.AuthSession
import com.ecest.app.data.model.Product
import com.ecest.app.data.model.Review
import com.ecest.app.data.model.ReviewType
import com.ecest.app.data.model.Store
import com.ecest.app.ui.components.StatusPill
import com.ecest.app.ui.components.VerifiedBadge
import com.ecest.app.ui.components.categoryIcon
import com.ecest.app.ui.components.formatBaht
import com.ecest.app.ui.theme.ECestAccent
import com.ecest.app.ui.theme.ECestBorder
import com.ecest.app.ui.theme.ECestInfoSoft
import com.ecest.app.ui.theme.ECestPrimary
import com.ecest.app.ui.theme.ECestSecondary
import com.ecest.app.ui.theme.ECestSuccess
import com.ecest.app.ui.theme.ECestSuccessSoft
import com.ecest.app.ui.theme.ECestSurface
import com.ecest.app.ui.theme.ECestTextPrimary
import com.ecest.app.ui.theme.ECestTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    store: Store?,
    reviews: List<Review>,
    session: AuthSession?,
    canCustomerReview: Boolean,
    onBack: () -> Unit,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit,
    onSubmitReview: (Int, String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    Scaffold(
        containerColor = ECestSurface,
        topBar = {
            TopAppBar(
                title = { Text("Product Details", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = ECestTextPrimary
                )
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, ECestBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddToCart,
                        enabled = product.stock > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ECestPrimary)
                    ) {
                        Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (session == null) "Sign In to Add" else "Add to Cart")
                    }
                    Button(
                        onClick = onBuyNow,
                        enabled = product.stock > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
                    ) {
                        Text(if (session == null) "Sign In to Buy" else "Buy Now")
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ECestBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(ECestSurface, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(product.category),
                                contentDescription = product.category,
                                tint = ECestPrimary,
                                modifier = Modifier.size(64.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = product.category,
                                backgroundColor = ECestInfoSoft,
                                contentColor = ECestPrimary
                            )
                            StatusPill(
                                text = if (product.stock > 0) "In Stock: ${product.stock}" else "Out of Stock",
                                backgroundColor = ECestSuccessSoft,
                                contentColor = ECestSuccess
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ECestTextPrimary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = formatBaht(product.price),
                            style = MaterialTheme.typography.headlineSmall,
                            color = ECestPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Star, contentDescription = null, tint = ECestAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${product.rating} rating • ${product.soldCount} sold",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestTextSecondary
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = ECestBorder)

                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ECestTextPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ECestSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sold by ${store?.name ?: product.storeId} (${product.storeId})",
                                style = MaterialTheme.typography.titleSmall,
                                color = ECestSecondary
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ECestBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Customer & Creator Reviews (${reviews.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (session == null) {
                            OutlinedButton(
                                onClick = { onSubmitReview(5, "") },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Sign In to Write a Verified Review")
                            }
                        } else if (canCustomerReview) {
                            Text(
                                text = "Verified Purchase unlocked (order DELIVERED)",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestSuccess
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..5).forEach { star ->
                                    OutlinedButton(
                                        onClick = { rating = star },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (rating >= star) ECestAccent else ECestBorder
                                        )
                                    ) {
                                        Text("$star★", color = if (rating >= star) ECestAccent else ECestTextSecondary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = comment,
                                onValueChange = { comment = it },
                                label = { Text("Share your product feedback") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onSubmitReview(rating, comment)
                                    comment = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ECestPrimary)
                            ) {
                                Text("Post Verified Review")
                            }
                        } else {
                            Text(
                                text = "Only customers with a DELIVERED order for this item can submit a Verified Purchase review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestTextSecondary
                            )
                        }
                    }
                }
            }

            items(reviews, key = { it.id }) { rev ->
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
                            Text(rev.authorName, style = MaterialTheme.typography.titleSmall)
                            VerifiedBadge(
                                label = if (rev.reviewType == ReviewType.VERIFIED_INFLUENCER) {
                                    "Verified Influencer"
                                } else {
                                    "Verified Purchase"
                                },
                                isInfluencer = rev.reviewType == ReviewType.VERIFIED_INFLUENCER
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${"★".repeat(rev.rating)} • ${rev.categoryTag}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ECestAccent
                            )
                            if (!rev.affiliateCode.isNullOrBlank()) {
                                StatusPill(
                                    text = "Code: ${rev.affiliateCode}",
                                    backgroundColor = ECestInfoSoft,
                                    contentColor = ECestPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rev.createdAtLabel, style = MaterialTheme.typography.bodySmall, color = ECestTextSecondary)
                    }
                }
            }
        }
    }
}
