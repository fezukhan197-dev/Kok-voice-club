package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RoomEntity
import com.example.data.local.RoomMemberEntity
import com.example.data.local.UserEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.remote.GiftHistoryEntity
import com.example.data.repository.GiftSendResult
import com.example.data.repository.KokRepository
import com.example.ui.components.GoldenCoinIcon
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatarView
import com.example.ui.components.formatFullDateTime
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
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
import com.example.ui.theme.KokSurfaceElevated
import com.example.ui.theme.KokTextMuted
import com.example.ui.theme.KokTextSecondary
import com.example.ui.theme.KokWarningAmber
import kotlinx.coroutines.launch

data class GiftCatalogItem(
    val id: String,
    val name: String,
    val priceCoins: Long,
    val icon: ImageVector,
    val accent: Color,
    val category: GiftCategoryTab = GiftCategoryTab.GIFT,
    val badge: GiftCornerBadge = GiftCornerBadge.NONE,
    val isGetAction: Boolean = false
)

val kokGiftCatalog = listOf(
    // Gift Tab
    GiftCatalogItem("recharge_benefits", "Recharge Benefits", 1_000L, Icons.Filled.MonetizationOn, Color(0xFFFFC107), GiftCategoryTab.GIFT, isGetAction = true),
    GiftCatalogItem("fireworks", "Fireworks", 20_000L, Icons.Filled.Flare, Color(0xFFE040FB), GiftCategoryTab.GIFT, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("flute", "Flute", 4_000L, Icons.Filled.MusicNote, Color(0xFFFFD54F), GiftCategoryTab.GIFT),
    GiftCatalogItem("astral_arrow", "Astral Arrow", 1_000_000L, Icons.Filled.Bolt, Color(0xFFFF80AB), GiftCategoryTab.GIFT, GiftCornerBadge.NEW_TAG),
    GiftCatalogItem("royal_knights", "Royal Knights", 3_000_000L, Icons.Filled.Shield, Color(0xFFFF5252), GiftCategoryTab.GIFT),
    GiftCatalogItem("golden_lotus", "Golden Lotus", 10_000L, Icons.Filled.LocalFlorist, Color(0xFFFFCA28), GiftCategoryTab.GIFT),
    GiftCatalogItem("knights_gift", "Knight's Gift", 2_000_000L, Icons.Filled.CardGiftcard, Color(0xFFFFAB40), GiftCategoryTab.GIFT),
    GiftCatalogItem("diya", "Diya", 1_000_000L, Icons.Filled.Whatshot, Color(0xFFFFB74D), GiftCategoryTab.GIFT),

    // Lucky Tab
    GiftCatalogItem("lucky_gold_coin", "Lucky Gold Coin", 500L, Icons.Filled.MonetizationOn, Color(0xFFFFD54F), GiftCategoryTab.LUCKY, GiftCornerBadge.DIAMOND),
    GiftCatalogItem("golden_dice", "Golden Dice", 2_000L, Icons.Filled.Casino, Color(0xFF40C4FF), GiftCategoryTab.LUCKY, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("jeweled_chalice", "Jeweled Chalice", 40_000L, Icons.Filled.WineBar, Color(0xFFFFC107), GiftCategoryTab.LUCKY, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("pirate_chest", "Pirate Treasure", 400_000L, Icons.Filled.AutoAwesome, Color(0xFFFFAB00), GiftCategoryTab.LUCKY, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("captains_spyglass", "Captain's Spyglass", 100_000L, Icons.Filled.Explore, Color(0xFF80D8FF), GiftCategoryTab.LUCKY, GiftCornerBadge.NEW_TAG),
    GiftCatalogItem("captains_tricorn", "Captain's Tricorn", 25_000L, Icons.Filled.WorkspacePremium, Color(0xFFFF8A65), GiftCategoryTab.LUCKY, GiftCornerBadge.DIAMOND),
    GiftCatalogItem("mariners_compass", "Mariner's Compass", 20_000L, Icons.Filled.Explore, Color(0xFF64FFDA), GiftCategoryTab.LUCKY, GiftCornerBadge.DIAMOND),
    GiftCatalogItem("ship_bottle", "Ship in a Bottle", 200_000L, Icons.Filled.DirectionsBoat, Color(0xFF4FC3F7), GiftCategoryTab.LUCKY, GiftCornerBadge.JACKPOT),

    // Lucky firut Tab
    GiftCatalogItem("fruit_cherry", "Lucky Cherry", 10_000L, Icons.Filled.LocalFlorist, Color(0xFFFF5252), GiftCategoryTab.LUCKY_FRUIT, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("fruit_watermelon", "Golden Melon", 50_000L, Icons.Filled.Stars, Color(0xFF69F0AE), GiftCategoryTab.LUCKY_FRUIT, GiftCornerBadge.JACKPOT),
    GiftCatalogItem("fruit_crown_apple", "Jackpot Apple", 100_000L, Icons.Filled.WorkspacePremium, Color(0xFFFFD740), GiftCategoryTab.LUCKY_FRUIT, GiftCornerBadge.NEW_TAG),
    GiftCatalogItem("fruit_burger", "Chef Feast", 250_000L, Icons.Filled.AutoAwesome, Color(0xFFFFAB40), GiftCategoryTab.LUCKY_FRUIT, GiftCornerBadge.DIAMOND),

    // Relationship Tab
    GiftCatalogItem("pink_rose", "Pink Rose", 600_000L, Icons.Filled.LocalFlorist, Color(0xFFFF4081), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("love_first_sight", "Love at First Sight", 4_000_000L, Icons.Filled.Favorite, Color(0xFFFF80AB), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("rose_romance", "Rose Romance", 1_500_000L, Icons.Filled.LocalFlorist, Color(0xFFFFCC80), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("swan_lake", "Crystal Swan Lake", 3_000_000L, Icons.Filled.Castle, Color(0xFFF48FB1), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("music_box", "music box", 1_000_000L, Icons.Filled.MusicNote, Color(0xFFCE93D8), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("blooming_love", "Blooming Love", 2_000_000L, Icons.Filled.Favorite, Color(0xFFFFAB91), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("castle_gift_box", "castle gift box", 3_000_000L, Icons.Filled.Castle, Color(0xFFF06292), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),
    GiftCatalogItem("love_fireworks", "love fireworks", 400_000L, Icons.Filled.Flare, Color(0xFFFF4081), GiftCategoryTab.RELATIONSHIP, GiftCornerBadge.HEART),

    // Nation Tab
    GiftCatalogItem("nation_india", "Taj Crown", 500_000L, Icons.Filled.Castle, Color(0xFFFF9800), GiftCategoryTab.NATION, GiftCornerBadge.CROWN),
    GiftCatalogItem("nation_desert", "Arabian Falcon", 800_000L, Icons.Filled.Public, Color(0xFF4CAF50), GiftCategoryTab.NATION, GiftCornerBadge.CROWN),
    GiftCatalogItem("nation_lantern", "Royal Lantern", 300_000L, Icons.Filled.Whatshot, Color(0xFF26C6DA), GiftCategoryTab.NATION),
    GiftCatalogItem("nation_drum", "Festival Drum", 150_000L, Icons.Filled.MusicNote, Color(0xFFFFD54F), GiftCategoryTab.NATION),

    // Aristocracy Tab
    GiftCatalogItem("kok_carnival", "KOK carnival", 1_000_000L, Icons.Filled.AutoAwesome, Color(0xFFFFD54F), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("kok_rocket", "KOK rocket", 1_200_000L, Icons.Filled.RocketLaunch, Color(0xFFFF8A65), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("glory_uniform", "glory uniform", 400_000L, Icons.Filled.Shield, Color(0xFFFFCA28), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("fireworks_castle", "fireworks castle", 600_000L, Icons.Filled.Castle, Color(0xFFB388FF), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("annual_trophy", "annual trophy", 800_000L, Icons.Filled.WorkspacePremium, Color(0xFFFFB300), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("pk_king", "PK king", 1_000_000L, Icons.Filled.Bolt, Color(0xFF40C4FF), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("scepter", "scepter", 400_000L, Icons.Filled.Stars, Color(0xFFFFE57F), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN),
    GiftCatalogItem("glory_trophy", "glory trophy", 600_000L, Icons.Filled.WorkspacePremium, Color(0xFFFFD54F), GiftCategoryTab.ARISTOCRACY, GiftCornerBadge.CROWN)
)

@Composable
fun SendGiftsScreen(
    currentUser: UserEntity?,
    otherUsers: List<UserEntity>,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    giftHistory: List<GiftHistoryEntity>,
    onBack: () -> Unit,
    onSendGift: (giftId: String, giftName: String, unitCostCoins: Long, quantity: Int, recipientQuery: String, onResult: (GiftSendResult) -> Unit) -> Unit
) {
    if (currentUser == null) return
    var celebrationBanner by remember { mutableStateOf<String?>(null) }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("send_gifts_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Text("Send Gifts & SP", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
                }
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
                        Text(KokRepository.formatMillions(currentUser.coins), color = KokGoldLight, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            celebrationBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KokRoyalPurple.copy(alpha = 0.7f),
                    border = BorderStroke(1.2.dp, KokGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelLarge,
                        color = KokGoldLight,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            GiftComposerAndHistoryBody(
                currentUserCoins = currentUser.coins,
                currentUserId = currentUser.userId,
                economyConfig = economyConfig,
                members = emptyList(),
                otherUsers = otherUsers,
                giftHistory = giftHistory,
                rocketLevel = null,
                rocketFraction = null,
                allowAllEligible = false,
                onSendGift = { gift, unitCost, qty, recipient ->
                    onSendGift(gift.id, gift.name, unitCost, qty, recipient) { res ->
                        celebrationBanner = "Sent ${res.giftName} ×${res.quantity} to ${res.recipientLabel}! +${KokRepository.formatMillions(res.spEarned)} SP • Lv.${res.newLevel}"
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftBoxBottomSheet(
    room: RoomEntity,
    currentUserId: String,
    currentUserCoins: Long,
    members: List<RoomMemberEntity>,
    otherUsers: List<UserEntity>,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    giftHistory: List<GiftHistoryEntity>,
    onDismiss: () -> Unit,
    onSendGift: (gift: GiftCatalogItem, unitCostCoins: Long, quantity: Int, recipientQueryOrMode: String) -> Unit
) {
    val nextMilestone = RoomEntity.ROCKET_MILESTONES.firstOrNull { it > room.rocketCoins }
        ?: RoomEntity.ROCKET_MILESTONES.last()
    val rocketFraction = (room.rocketCoins.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)

    val giftSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = giftSheetState,
        containerColor = Color(0xFF0A0B18),
        dragHandle = null
    ) {
        GiftComposerAndHistoryBody(
            currentUserCoins = currentUserCoins,
            currentUserId = currentUserId,
            economyConfig = economyConfig,
            members = members,
            otherUsers = otherUsers,
            giftHistory = giftHistory,
            rocketLevel = room.rocketLevel,
            rocketFraction = rocketFraction,
            allowAllEligible = true,
            onSendGift = { gift, unitCost, qty, recipient ->
                coroutineScope.launch {
                    try {
                        giftSheetState.hide()
                    } finally {
                        onSendGift(gift, unitCost, qty, recipient)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp)
        )
    }
}

@Composable
private fun GiftComposerAndHistoryBody(
    currentUserCoins: Long,
    currentUserId: String,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    members: List<RoomMemberEntity>,
    otherUsers: List<UserEntity>,
    giftHistory: List<GiftHistoryEntity>,
    rocketLevel: Int?,
    rocketFraction: Float?,
    allowAllEligible: Boolean,
    onSendGift: (gift: GiftCatalogItem, unitCostCoins: Long, quantity: Int, recipientQueryOrMode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var topMode by remember { mutableIntStateOf(0) } // 0 = Send Gifts, 1 = Gift History
    var selectedCategory by remember { mutableStateOf(GiftCategoryTab.GIFT) }
    val filteredGifts = remember(selectedCategory) {
        kokGiftCatalog.filter { it.category == selectedCategory }
    }
    var selectedGift by remember { mutableStateOf(kokGiftCatalog.first()) }
    var selectedCombo by remember { mutableIntStateOf(KokEconomyCatalog.GIFT_COMBO_OPTIONS.first()) }
    var customRecipientIdInput by remember { mutableStateOf("") }
    var selectedChipTarget by remember {
        mutableStateOf(
            if (allowAllEligible) "ALL_ELIGIBLE"
            else otherUsers.firstOrNull { it.userId != currentUserId }?.displayIdBadge().orEmpty()
        )
    }

    val effectiveRecipient = customRecipientIdInput.trim().ifBlank { selectedChipTarget }
    val unitCost = economyConfig.giftPrice(selectedGift.id, selectedGift.priceCoins)
    val recipientMultiplier = if (effectiveRecipient == "ALL_ELIGIBLE") {
        members.count { it.userId != currentUserId }.coerceAtLeast(1)
    } else {
        1
    }
    val estimatedTotal = unitCost * selectedCombo.toLong() * recipientMultiplier.toLong()
    val canAfford = effectiveRecipient.isNotBlank() && currentUserCoins >= estimatedTotal

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mode Switcher: Send Gifts vs Gift History + Rocket Level
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { topMode = 0 },
                    shape = RoundedCornerShape(50),
                    color = if (topMode == 0) KokRoyalPurple else KokDeepNavy,
                    border = BorderStroke(1.dp, if (topMode == 0) KokGold else KokSurfaceBorder)
                ) {
                    Text(
                        text = "Send Gifts",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (topMode == 0) KokGoldLight else KokTextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    onClick = { topMode = 1 },
                    shape = RoundedCornerShape(50),
                    color = if (topMode == 1) KokRoyalPurple else KokDeepNavy,
                    border = BorderStroke(1.dp, if (topMode == 1) KokGold else KokSurfaceBorder),
                    modifier = Modifier.testTag("gift_history_tab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = KokGold, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Gift History (${giftHistory.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (topMode == 1) KokGoldLight else KokTextSecondary
                        )
                    }
                }
            }

            if (rocketLevel != null && rocketFraction != null) {
                Text(
                    text = "🚀 Lv.$rocketLevel (${(rocketFraction * 100).toInt()}%)",
                    fontSize = 11.5.sp,
                    color = KokNeonCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (topMode == 1) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (giftHistory.isEmpty()) {
                    item {
                        Text(
                            text = "No gift history recorded yet.",
                            color = KokTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(giftHistory, key = { it.id }) { item ->
                        val isSender = item.senderId == currentUserId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceCard,
                            border = BorderStroke(1.dp, KokGoldBorder.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.giftName} ×${item.quantity}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KokGoldLight
                                    )
                                    Text(
                                        text = "${if (isSender) "-" else "+"}${KokRepository.formatMillions(item.totalCoins)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSender) KokErrorCoral else KokSuccessEmerald
                                    )
                                }
                                Text(
                                    text = "${item.senderName} (${item.senderDisplayId}) → ${item.recipientName} (${item.recipientDisplayId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KokTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatFullDateTime(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KokTextMuted
                                    )
                                    StatusPill(
                                        text = if (item.spEarned > 0L && isSender) "+${KokRepository.formatMillions(item.spEarned)} SP" else "0 SP",
                                        containerColor = KokRoyalPurple.copy(alpha = 0.4f),
                                        contentColor = if (item.spEarned > 0L && isSender) KokNeonCyan else KokTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        // Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GiftCategoryTab.entries.forEach { tab ->
                val isActive = selectedCategory == tab
                Text(
                    text = tab.label,
                    fontSize = if (isActive) 15.sp else 13.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) KokGoldLight else KokTextMuted,
                    modifier = Modifier
                        .clickable {
                            selectedCategory = tab
                            kokGiftCatalog.firstOrNull { it.category == tab }?.let {
                                selectedGift = it
                            }
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }

        // Recipient Selection (All Eligible + Room/Friends Chips + Manual User ID input)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (allowAllEligible) {
                    val chosenAll = customRecipientIdInput.isBlank() && selectedChipTarget == "ALL_ELIGIBLE"
                    Surface(
                        onClick = { customRecipientIdInput = ""; selectedChipTarget = "ALL_ELIGIBLE" },
                        shape = RoundedCornerShape(50),
                        color = if (chosenAll) KokRoyalPurple else KokDeepNavy,
                        border = BorderStroke(1.dp, if (chosenAll) KokGold else KokSurfaceBorder)
                    ) {
                        Text(
                            text = "All Eligible",
                            fontSize = 11.sp,
                            color = if (chosenAll) KokGoldLight else KokTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                members.filter { it.userId != currentUserId }.forEach { m ->
                    val chosen = customRecipientIdInput.isBlank() && selectedChipTarget == m.userId
                    Surface(
                        onClick = { customRecipientIdInput = ""; selectedChipTarget = m.userId },
                        shape = RoundedCornerShape(50),
                        color = if (chosen) KokRoyalPurple else KokDeepNavy,
                        border = BorderStroke(1.dp, if (chosen) KokGold else KokSurfaceBorder)
                    ) {
                        Text(
                            text = "${m.username} (${m.displayIdBadge()})",
                            fontSize = 11.sp,
                            color = if (chosen) KokGoldLight else KokTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                otherUsers.filter { it.userId != currentUserId }.take(6).forEach { u ->
                    val chosen = customRecipientIdInput.isBlank() && selectedChipTarget == u.displayIdBadge()
                    Surface(
                        onClick = { customRecipientIdInput = ""; selectedChipTarget = u.displayIdBadge() },
                        shape = RoundedCornerShape(50),
                        color = if (chosen) KokRoyalPurple else KokDeepNavy,
                        border = BorderStroke(1.dp, if (chosen) KokGold else KokSurfaceBorder)
                    ) {
                        Text(
                            text = "${u.username} (${u.displayIdBadge()})",
                            fontSize = 11.sp,
                            color = if (chosen) KokGoldLight else KokTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customRecipientIdInput,
                onValueChange = { customRecipientIdInput = it },
                placeholder = { Text("Or type Recipient User ID (other user = +1 SP/coin)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gift_recipient_id_input")
            )
        }

        // 4-Column Gift Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
        ) {
            items(filteredGifts, key = { it.id }) { gift ->
                val isSelected = selectedGift.id == gift.id
                val price = economyConfig.giftPrice(gift.id, gift.priceCoins)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) {
                                Brush.verticalGradient(listOf(KokRoyalPurple.copy(alpha = 0.6f), KokDeepNavy))
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { selectedGift = gift }
                        .testTag("gift_item_${gift.id}")
                ) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        border = if (isSelected) BorderStroke(1.2.dp, KokGold) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GiftArtworkThumbnail(
                                giftId = gift.id,
                                fallbackIcon = gift.icon,
                                accent = gift.accent,
                                category = gift.category
                            )
                            Text(
                                text = gift.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = KokGold,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = KokRepository.formatMillions(price),
                                    fontSize = 10.sp,
                                    color = KokGoldLight,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Required Combo Selector: 1, 7, 77, 777, 7777
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Combo:", fontSize = 11.5.sp, color = KokTextSecondary, fontWeight = FontWeight.SemiBold)
            KokEconomyCatalog.GIFT_COMBO_OPTIONS.forEach { combo ->
                val activeCombo = selectedCombo == combo
                Surface(
                    onClick = { selectedCombo = combo },
                    shape = RoundedCornerShape(50),
                    color = if (activeCombo) KokGold else KokSurfaceElevated,
                    border = BorderStroke(1.dp, if (activeCombo) KokGoldLight else KokSurfaceBorder),
                    modifier = Modifier.testTag("gift_combo_$combo")
                ) {
                    Text(
                        text = "x$combo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeCombo) Color(0xFF2B1600) else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom Footer Bar: Coin Balance + SP Preview + Send CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GoldenCoinIcon(size = 22.dp)
                Column {
                    Text(
                        text = KokRepository.formatMillions(currentUserCoins),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KokGoldLight
                    )
                    Text(
                        text = "Cost: ${KokRepository.formatMillions(estimatedTotal)}",
                        fontSize = 10.5.sp,
                        color = KokNeonCyan
                    )
                }
            }

            GradientPrimaryButton(
                enabled = canAfford,
                brush = KokGradients.goldShimmer,
                onClick = {
                    if (canAfford) {
                        onSendGift(selectedGift, unitCost, selectedCombo, effectiveRecipient)
                    }
                },
                modifier = Modifier.testTag("send_gift_confirm_button")
            ) {
                Text(
                    text = when {
                        effectiveRecipient.isBlank() -> "Enter Target ID"
                        canAfford -> "Send x$selectedCombo"
                        else -> "Low Coins"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (canAfford) Color(0xFF2B1600) else Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun GameRewardDialog(
    currentCoins: Long,
    onDismiss: () -> Unit,
    onClaimGameReward: (title: String, coinsWon: Long) -> Unit,
    onShareIcebreaker: (String) -> Unit
) {
    val rewardPool = remember {
        listOf(
            1_000_000L to "Lucky Mic Spin (+1M Bonus)",
            2_000_000L to "Neon Star Chest (+2M Bonus)",
            3_000_000L to "Rocket Fuel Jackpot (+3M Bonus)",
            5_000_000L to "Royal Diamond Win (+5M Bonus)"
        )
    }
    val prompts = remember {
        listOf(
            "Icebreaker: What song have you had on repeat all week?",
            "Voice Challenge: Tell a 15-second story without saying 'and'!",
            "Rapid Fire: Headphones or Studio Speakers?"
        )
    }
    var spinCount by remember { mutableIntStateOf(0) }
    var lastRewardText by remember { mutableStateOf("Tap Spin & Win to earn Bonus Coins! (0 SP)") }
    var lastRewardCoins by remember { mutableLongStateOf(0L) }
    val spinRotation by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = tween(durationMillis = 550),
        label = "reward_wheel_spin"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KokSurfaceCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, tint = KokGold)
                Text("Game Reward Hub")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KokSurfaceElevated,
                    border = BorderStroke(1.dp, KokGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wallet Balance", style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                            Text(
                                text = "${KokRepository.formatMillions(currentCoins)} Coins",
                                style = MaterialTheme.typography.titleMedium,
                                color = KokGoldLight
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Stars,
                            contentDescription = null,
                            tint = KokNeonCyan,
                            modifier = Modifier
                                .size(34.dp)
                                .rotate(spinRotation)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KokDeepNavy,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (lastRewardCoins > 0) "+${KokRepository.formatMillions(lastRewardCoins)} Won!" else "Spin Lucky Reward",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (lastRewardCoins > 0) KokSuccessEmerald else KokNeonCyan
                        )
                        Text(
                            text = lastRewardText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KokTextSecondary
                        )
                    }
                }

                GradientPrimaryButton(
                    onClick = {
                        spinCount += 1
                        val (coins, title) = rewardPool.random()
                        lastRewardCoins = coins
                        lastRewardText = title
                        onClaimGameReward(title, coins)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spin_game_reward_button")
                ) {
                    Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Spin & Win Coins", style = MaterialTheme.typography.labelLarge)
                }

                Surface(
                    onClick = { onShareIcebreaker("[Game Prompt] ${prompts.random()}") },
                    shape = RoundedCornerShape(12.dp),
                    color = KokSurfaceElevated,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Drop Voice Icebreaker in Chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = KokNeonCyan,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = KokNeonCyan)
            }
        }
    )
}

@Composable
fun MemberActionDialog(
    target: RoomMemberEntity,
    isCurrentUserAdmin: Boolean,
    isCurrentUserOwner: Boolean,
    onDismiss: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onToggleHostMute: (String) -> Unit,
    onToggleAdminRole: (String) -> Unit,
    onKickMember: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KokSurfaceCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatarView(
                    username = target.username,
                    avatarUri = target.avatarUri,
                    size = 44.dp,
                    equippedFrame = target.equippedFrame
                )
                Column {
                    Text(target.username, style = MaterialTheme.typography.titleLarge)
                    Text("ID: ${target.displayIdBadge()} • Lv.${target.userLevel} • ${target.role}", style = MaterialTheme.typography.labelSmall, color = KokNeonCyan)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenUserProfile(target.userId)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = KokSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "View Profile",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                if (isCurrentUserAdmin && target.role != RoomMemberEntity.ROLE_OWNER) {
                    Surface(
                        onClick = {
                            onToggleHostMute(target.userId)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = KokSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.MicOff, contentDescription = null, tint = KokWarningAmber)
                            Text(
                                text = if (target.isMutedByHost) "Allow Member Mic" else "Mute Member",
                                color = Color.White
                            )
                        }
                    }

                    if (isCurrentUserOwner) {
                        Surface(
                            onClick = {
                                onToggleAdminRole(target.userId)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = KokSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = KokNeonCyan)
                                Text(
                                    text = if (target.role == RoomMemberEntity.ROLE_ADMIN) "Remove Room Admin" else "Make Room Admin",
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            onKickMember(target.userId)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = KokErrorCoral.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.PersonRemove, contentDescription = null, tint = KokErrorCoral)
                            Text("Remove from Room", color = KokErrorCoral)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KokTextSecondary)
            }
        }
    )
}

@Composable
fun InviteFriendsDialog(
    roomName: String,
    otherUsers: List<UserEntity>,
    onDismiss: () -> Unit,
    onInviteUser: (String) -> Unit
) {
    var inviteIdInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KokSurfaceCard,
        title = { Text("Invite to $roomName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = inviteIdInput,
                    onValueChange = { inviteIdInput = it },
                    label = { Text("Enter User ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (otherUsers.isNotEmpty()) {
                    Text("Registered Users", style = MaterialTheme.typography.labelMedium, color = KokTextSecondary)
                    otherUsers.take(5).forEach { user ->
                        Surface(
                            onClick = {
                                onInviteUser(user.userId)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = KokSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UserAvatarView(
                                    username = user.username,
                                    avatarUri = user.avatarUri,
                                    size = 34.dp,
                                    equippedFrame = user.equippedFrame
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.username, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text("ID: ${user.displayIdBadge()}", style = MaterialTheme.typography.labelSmall, color = KokNeonCyan)
                                }
                                Text("Invite", color = KokNeonCyan, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (inviteIdInput.isNotBlank()) {
                        onInviteUser(inviteIdInput.trim())
                        onDismiss()
                    }
                }
            ) {
                Text("Send Invite", color = KokNeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KokTextSecondary)
            }
        }
    )
}
