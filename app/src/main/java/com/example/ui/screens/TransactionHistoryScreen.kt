package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WalletTransactionEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.repository.KokRepository
import com.example.ui.components.StatusPill
import com.example.ui.components.formatFullDateTime
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokErrorCoral
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldBorder
import com.example.ui.theme.KokGoldLight
import com.example.ui.theme.KokGradients
import com.example.ui.theme.KokNeonCyan
import com.example.ui.theme.KokRoyalPurple
import com.example.ui.theme.KokSuccessEmerald
import com.example.ui.theme.KokSurfaceBorder
import com.example.ui.theme.KokSurfaceCard
import com.example.ui.theme.KokTextMuted
import com.example.ui.theme.KokTextSecondary
import com.example.ui.theme.KokWarningAmber
import kotlin.math.abs

private enum class TxFilterCategory(val label: String, val txTypeFilter: String?) {
    ALL("All", null),
    RECHARGE("Recharge", KokEconomyCatalog.TxType.RECHARGE),
    GIFTS_SENT("Gifts Sent", KokEconomyCatalog.TxType.GIFT_SENT),
    GIFTS_RECEIVED("Gifts Received", KokEconomyCatalog.TxType.GIFT_RECEIVED),
    BONUS("Bonus Coins", KokEconomyCatalog.TxType.BONUS),
    LEVEL_REWARDS("Level Rewards", KokEconomyCatalog.TxType.LEVEL_REWARD),
    REFERRAL("Referral Rewards", KokEconomyCatalog.TxType.REFERRAL_REWARD)
}

@Composable
fun TransactionHistoryScreen(
    transactions: List<WalletTransactionEntity>,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(TxFilterCategory.ALL) }

    val filtered = remember(transactions, selectedFilter) {
        val type = selectedFilter.txTypeFilter
        if (type == null) transactions
        else transactions.filter { it.txType == type }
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tx_history_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Text("Transaction History", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxFilterCategory.entries.forEach { cat ->
                    val chosen = selectedFilter == cat
                    Surface(
                        onClick = { selectedFilter = cat },
                        shape = RoundedCornerShape(50),
                        color = if (chosen) KokRoyalPurple else KokDeepNavy,
                        border = BorderStroke(1.dp, if (chosen) KokGold else KokSurfaceBorder),
                        modifier = Modifier.testTag("tx_filter_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (chosen) KokGoldLight else KokTextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = KokSurfaceCard,
                            border = BorderStroke(1.dp, KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No ${selectedFilter.label.lowercase()} records found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KokTextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filtered, key = { "${it.id}_${it.txId}_${it.timestamp}" }) { tx ->
                        WalletTransactionRowCard(tx = tx)
                    }
                }
            }
        }
    }
}

@Composable
fun WalletTransactionRowCard(tx: WalletTransactionEntity) {
    val positive = tx.amount >= 0L
    val statusColor = when (tx.status) {
        KokEconomyCatalog.TxStatus.SUCCESS -> KokSuccessEmerald
        KokEconomyCatalog.TxStatus.FAILED -> KokErrorCoral
        else -> KokWarningAmber
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.dp, KokGoldBorder.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${if (positive) "+" else "-"}${KokRepository.formatMillions(abs(tx.amount))}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (tx.amount == 0L) KokWarningAmber else if (positive) KokSuccessEmerald else KokErrorCoral
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tx.txType} • ${formatFullDateTime(tx.timestamp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KokTextSecondary
                )
                StatusPill(
                    text = tx.status,
                    containerColor = statusColor.copy(alpha = 0.22f),
                    contentColor = statusColor
                )
            }

            val txIdentifier = tx.txId.ifBlank { "TX-${tx.id}" }
            val parties = buildString {
                if (tx.senderId.isNotBlank() || tx.receiverId.isNotBlank()) {
                    append("${tx.senderId.ifBlank { "-" }} → ${tx.receiverId.ifBlank { "-" }}")
                }
                if (tx.paymentMethod.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(tx.paymentMethod)
                }
            }
            Text(
                text = "ID: $txIdentifier" + if (parties.isNotBlank()) " • $parties" else "",
                style = MaterialTheme.typography.labelSmall,
                color = KokNeonCyan
            )
        }
    }
}
