package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.remote.PaymentOrderEntity
import com.example.data.remote.RechargeOrderCreationResult
import com.example.data.remote.RechargePaymentVerificationResult
import com.example.data.repository.KokRepository
import com.example.ui.components.GoldenCoinIcon
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TreasureChestGraphic
import com.example.ui.components.formatFullDateTime
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
import com.example.ui.theme.KokErrorCoral
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldBorder
import com.example.ui.theme.KokGoldDeep
import com.example.ui.theme.KokGoldLight
import com.example.ui.theme.KokGradients
import com.example.ui.theme.KokNeonCyan
import com.example.ui.theme.KokRoyalBlue
import com.example.ui.theme.KokRoyalPurple
import com.example.ui.theme.KokSuccessEmerald
import com.example.ui.theme.KokSurfaceBorder
import com.example.ui.theme.KokSurfaceCard
import com.example.ui.theme.KokSurfaceElevated
import com.example.ui.theme.KokTextMuted
import com.example.ui.theme.KokTextSecondary
import com.example.ui.theme.KokWarningAmber
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MyWalletScreen(
    user: UserEntity?,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    transactions: List<WalletTransactionEntity>,
    onBack: () -> Unit,
    onOpenRecharge: () -> Unit,
    onOpenSendGifts: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onRedeemInviteCode: (code: String, onDone: (Result<Long>) -> Unit) -> Unit,
    onOpenTransactionHistory: () -> Unit,
    onOpenUserLevel: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (user == null) return
    var showInviteSheet by remember { mutableStateOf(false) }

    val formattedTotal = remember(user.coins) {
        NumberFormat.getNumberInstance(Locale.US).format(user.coins)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KokGradients.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Text("My Wallet", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
                }
                IconButton(
                    onClick = onOpenTransactionHistory,
                    modifier = Modifier.testTag("wallet_history_icon_button")
                ) {
                    Icon(Icons.Filled.History, contentDescription = "Transaction History", tint = KokGold)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Treasury Balance Card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.4.dp, KokGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(KokGradients.treasureGlow)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("TOTAL COINS BALANCE", style = MaterialTheme.typography.labelSmall, color = KokGoldLight)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GoldenCoinIcon(size = 30.dp)
                                        Text(
                                            text = KokRepository.formatMillions(user.coins),
                                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                                            color = KokGoldLight
                                        )
                                    }
                                    Text(
                                        text = "$formattedTotal Coins • Real-time Sync",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KokTextSecondary
                                    )
                                }
                                TreasureChestGraphic(size = 76.dp)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WalletMetricTile(
                                    title = "Available Coins",
                                    value = KokRepository.formatMillions(user.availableCoins),
                                    accent = KokGold,
                                    modifier = Modifier.weight(1f)
                                )
                                WalletMetricTile(
                                    title = "Bonus Coins",
                                    value = KokRepository.formatMillions(user.bonusCoins),
                                    accent = KokSuccessEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WalletMetricTile(
                                    title = "Current SP",
                                    value = "${KokRepository.formatMillions(user.sp)} SP",
                                    accent = KokNeonCyan,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onOpenUserLevel)
                                )
                                WalletMetricTile(
                                    title = "Received Gifts",
                                    value = KokRepository.formatMillions(user.receivedGiftCoins),
                                    accent = Color(0xFFFF80AB),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Primary Recharge & Gift Actions
                item {
                    GradientPrimaryButton(
                        onClick = onOpenRecharge,
                        brush = KokGradients.goldShimmer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_recharge_cta")
                    ) {
                        Icon(Icons.Filled.AddCard, contentDescription = null, tint = Color(0xFF2B1600), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recharge Coins (₹130 – ₹6,500)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF2B1600)
                        )
                    }
                }

                // Wallet Actions Grid (Send Gifts, Daily Bonus, Invite Friends, History)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WalletActionTile(
                                icon = Icons.Filled.CardGiftcard,
                                title = "Send Gifts",
                                subtitle = "Earn 1 SP / coin",
                                accent = KokElectricViolet,
                                onClick = onOpenSendGifts,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_send_gifts_tile")
                            )
                            WalletActionTile(
                                icon = Icons.Filled.Redeem,
                                title = "Daily Bonus",
                                subtitle = "+${KokRepository.formatMillions(economyConfig.dailyBonusCoins)} Bonus",
                                accent = KokSuccessEmerald,
                                onClick = onClaimDailyBonus,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_daily_bonus_tile")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WalletActionTile(
                                icon = Icons.Filled.GroupAdd,
                                title = "Invite Friends",
                                subtitle = "Earn Referral Bonus",
                                accent = KokNeonCyan,
                                onClick = { showInviteSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_invite_friends_tile")
                            )
                            WalletActionTile(
                                icon = Icons.Filled.History,
                                title = "Transactions",
                                subtitle = "${transactions.size} Records",
                                accent = KokGold,
                                onClick = onOpenTransactionHistory,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_transactions_tile")
                            )
                        }
                    }
                }

                // Recent Wallet Activity Preview
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Wallet Activity", style = MaterialTheme.typography.titleMedium, color = KokGoldLight)
                        TextButton(onClick = onOpenTransactionHistory) {
                            Text("View All", color = KokNeonCyan)
                        }
                    }
                }

                if (transactions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = KokSurfaceCard,
                            border = BorderStroke(1.dp, KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No transactions yet. Claim your daily bonus or recharge coins to get started!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KokTextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(transactions.take(6), key = { "${it.id}_${it.txId}" }) { tx ->
                        WalletTransactionRowCard(tx = tx)
                    }
                }
            }
        }
    }

    if (showInviteSheet) {
        InviteFriendsBottomSheet(
            user = user,
            myInviteCode = "KOK-${user.displayIdBadge()}",
            onDismiss = { showInviteSheet = false },
            onRedeemInviteCode = onRedeemInviteCode,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun WalletMetricTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x66090B1C),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            }
        }
    }
}

@Composable
fun RechargeCoinsScreen(
    user: UserEntity?,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    paymentOrders: List<PaymentOrderEntity>,
    onBack: () -> Unit,
    onInitiateRecharge: (
        pack: KokEconomyCatalog.RechargePackage,
        paymentMethod: String,
        onResult: (Result<RechargeOrderCreationResult>) -> Unit
    ) -> Unit,
    onVerifyPayment: (
        orderId: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String,
        upiReference: String,
        onResult: (Result<RechargePaymentVerificationResult>) -> Unit
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val packages = remember(economyConfig) {
        economyConfig.rechargePackages.filter { it.enabled }
    }
    var selectedPackage by remember { mutableStateOf<KokEconomyCatalog.RechargePackage?>(null) }
    var selectedMethod by remember { mutableStateOf("UPI_GATEWAY") }
    var activeOrder by remember { mutableStateOf<RechargeOrderCreationResult?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var paymentRefInput by remember { mutableStateOf("") }
    var gatewayPaymentIdInput by remember { mutableStateOf("") }
    var gatewaySignatureInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KokGradients.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recharge_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Text("Recharge Coins", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
                }
                user?.let {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = KokSurfaceElevated,
                        border = BorderStroke(1.dp, KokGoldBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            GoldenCoinIcon(size = 16.dp)
                            Text(KokRepository.formatMillions(it.coins), color = KokGoldLight, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, KokGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .background(KokGradients.royalPurpleGold)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = KokSuccessEmerald, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Official Verified Recharge Packages", style = MaterialTheme.typography.titleSmall, color = KokGoldLight)
                                Text(
                                    text = "Coins are credited ONLY after verified server payment confirmation. Duplicate credits are blocked automatically. (Recharges earn 0 SP.)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KokTextSecondary
                                )
                            }
                        }
                    }
                }

                items(packages, key = { it.id }) { pack ->
                    val isPopular = pack.tag == "Popular"
                    val isBestValue = pack.tag == "Best Value"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = KokSurfaceCard,
                        border = BorderStroke(
                            width = if (pack.tag != null) 1.5.dp else 1.dp,
                            color = when {
                                isBestValue -> KokGold
                                isPopular -> KokElectricViolet
                                else -> KokSurfaceBorder
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recharge_package_${pack.priceInr}")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GoldenCoinIcon(size = 44.dp)

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${KokRepository.formatMillions(pack.coins)} Coins",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = KokGoldLight
                                    )
                                    pack.tag?.let { badge ->
                                        StatusPill(
                                            text = badge,
                                            containerColor = if (isBestValue) KokGold.copy(alpha = 0.25f) else KokElectricViolet.copy(alpha = 0.35f),
                                            contentColor = if (isBestValue) KokGoldLight else KokNeonCyan
                                        )
                                    }
                                }
                                Text(
                                    text = "${pack.label} • ₹${NumberFormat.getNumberInstance(Locale.US).format(pack.priceInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KokTextSecondary
                                )
                            }

                            Surface(
                                onClick = { selectedPackage = pack },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KokGradients.goldShimmer)
                                    .testTag("buy_now_${pack.priceInr}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "₹${pack.priceInr}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF2B1600)
                                    )
                                    Text(
                                        text = "Buy Now",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF4A2500)
                                    )
                                }
                            }
                        }
                    }
                }

                if (paymentOrders.isNotEmpty()) {
                    item {
                        Text("Recent Payment Orders", style = MaterialTheme.typography.titleMedium, color = KokGoldLight)
                    }
                    items(paymentOrders.take(10), key = { it.orderId }) { order ->
                        val statusColor = when (order.status) {
                            KokEconomyCatalog.TxStatus.SUCCESS -> KokSuccessEmerald
                            KokEconomyCatalog.TxStatus.FAILED -> KokErrorCoral
                            else -> KokWarningAmber
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceCard,
                            border = BorderStroke(1.dp, KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "₹${order.amountInr} • ${KokRepository.formatMillions(order.coins)} Coins",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Order: ${order.orderId} • ${formatFullDateTime(order.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KokTextMuted
                                    )
                                    if (order.failureReason.isNotBlank()) {
                                        Text(order.failureReason, style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                                    }
                                }
                                StatusPill(
                                    text = order.status,
                                    containerColor = statusColor.copy(alpha = 0.2f),
                                    contentColor = statusColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Checkout Method & Server Order Initiation Dialog
    selectedPackage?.let { pack ->
        AlertDialog(
            onDismissRequest = { if (!isProcessing) selectedPackage = null },
            containerColor = KokSurfaceCard,
            title = {
                Text(
                    text = "Secure Checkout • ₹${pack.priceInr}",
                    color = KokGoldLight
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Package: ${KokRepository.formatMillions(pack.coins)} Available Coins",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text("Select Payment Method:", style = MaterialTheme.typography.labelMedium, color = KokTextSecondary)

                    listOf(
                        "UPI_GATEWAY" to "UPI App (GPay / PhonePe / Paytm)",
                        "RAZORPAY_CHECKOUT" to "Razorpay Verified Gateway",
                        "BANK_CARD" to "Debit / Credit Card Gateway"
                    ).forEach { (code, label) ->
                        val chosen = selectedMethod == code
                        Surface(
                            onClick = { if (!isProcessing) selectedMethod = code },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) KokRoyalPurple.copy(alpha = 0.45f) else KokSurfaceElevated,
                            border = BorderStroke(1.dp, if (chosen) KokGold else KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (chosen) KokGoldLight else Color.White,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (isProcessing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = KokGold)
                            Text("Creating verified payment order...", color = KokNeonCyan, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isProcessing,
                    onClick = {
                        isProcessing = true
                        onInitiateRecharge(pack, selectedMethod) { res ->
                            isProcessing = false
                            res.onSuccess { orderRes ->
                                selectedPackage = null
                                activeOrder = orderRes
                                onShowMessage(orderRes.message)
                            }.onFailure { err ->
                                onShowMessage(err.message ?: "Unable to start payment.")
                            }
                        }
                    }
                ) {
                    Text("Proceed to Pay ₹${pack.priceInr}", color = KokGoldLight)
                }
            },
            dismissButton = {
                TextButton(enabled = !isProcessing, onClick = { selectedPackage = null }) {
                    Text("Cancel", color = KokTextSecondary)
                }
            }
        )
    }

    // Active Order Verification Modal
    activeOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { if (!isProcessing) activeOrder = null },
            containerColor = KokSurfaceCard,
            title = {
                Text(
                    text = "Order ${order.status} • ₹${order.amountInr}",
                    color = KokGoldLight
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Order ID: ${order.orderId}", style = MaterialTheme.typography.labelMedium, color = KokNeonCyan)
                    Text("Tx ID: ${order.txId}", style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                    Text(order.message, style = MaterialTheme.typography.bodySmall, color = Color.White)

                    if (order.upiDeepLink.isNotBlank()) {
                        GradientPrimaryButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(order.upiDeepLink)))
                                }.onFailure {
                                    onShowMessage("No UPI app detected on this device.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open UPI Payment App")
                        }
                    }

                    if (order.gatewayConfigured) {
                        OutlinedTextField(
                            value = gatewayPaymentIdInput,
                            onValueChange = { gatewayPaymentIdInput = it },
                            label = { Text("Gateway Payment ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = gatewaySignatureInput,
                            onValueChange = { gatewaySignatureInput = it },
                            label = { Text("Gateway Signature (HMAC)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = paymentRefInput,
                            onValueChange = { paymentRefInput = it },
                            label = { Text("UPI Reference / UTR (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KokWarningAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, KokWarningAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = KokWarningAmber, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "No client-side fake credit is permitted. Configure payment merchant keys or await verified approval.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KokWarningAmber
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (order.gatewayConfigured) {
                    TextButton(
                        enabled = !isProcessing,
                        onClick = {
                            isProcessing = true
                            onVerifyPayment(
                                order.orderId,
                                order.gatewayOrderId,
                                gatewayPaymentIdInput.trim(),
                                gatewaySignatureInput.trim(),
                                paymentRefInput.trim()
                            ) { res ->
                                isProcessing = false
                                res.onSuccess {
                                    activeOrder = null
                                    gatewayPaymentIdInput = ""
                                    gatewaySignatureInput = ""
                                    paymentRefInput = ""
                                }
                            }
                        }
                    ) {
                        Text("Verify Payment", color = KokSuccessEmerald)
                    }
                } else {
                    TextButton(onClick = { activeOrder = null }) {
                        Text("Done", color = KokGoldLight)
                    }
                }
            },
            dismissButton = {
                if (order.gatewayConfigured) {
                    TextButton(enabled = !isProcessing, onClick = { activeOrder = null }) {
                        Text("Close", color = KokTextSecondary)
                    }
                }
            }
        )
    }
}
