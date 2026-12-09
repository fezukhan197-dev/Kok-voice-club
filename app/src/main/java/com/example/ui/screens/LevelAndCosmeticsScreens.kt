package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.repository.KokRepository
import com.example.ui.components.EquippedMedalsBadgeRow
import com.example.ui.components.GoldenCoinIcon
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldBorder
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

@Composable
fun UserLevelAndMilestonesScreen(
    user: UserEntity?,
    economyConfig: KokEconomyCatalog.EconomyConfig,
    onBack: () -> Unit,
    onClaimMilestone: (level: Int, onClaimed: (KokEconomyCatalog.LevelMilestoneReward) -> Unit) -> Unit,
    onOpenMedalAndFrameCenter: () -> Unit
) {
    if (user == null) return
    val currentLevel = user.computedLevel()
    val claimedSet = remember(user.claimedMilestoneLevels) { user.claimedMilestoneSet() }
    val nextSpTarget = KokEconomyCatalog.nextLevelTargetSp(currentLevel)
    val animatedProgress by animateFloatAsState(
        targetValue = KokEconomyCatalog.levelProgressFraction(user.sp),
        label = "level_screen_progress"
    )
    var celebratedReward by remember { mutableStateOf<KokEconomyCatalog.LevelMilestoneReward?>(null) }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("level_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Text("User Level & Milestones", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
                }
                TextButton(onClick = onOpenMedalAndFrameCenter) {
                    Text("Medals & Frames", color = KokNeonCyan)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Level Shield & SP Progress
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.4.dp, KokGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(KokGradients.royalPurpleGold)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LevelEmblemShield(modifier = Modifier.size(70.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Level $currentLevel / ${KokEconomyCatalog.MAX_LEVEL}",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                        color = KokGoldLight
                                    )
                                    Text(
                                        text = KokEconomyCatalog.levelTitle(currentLevel),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KokNeonCyan
                                    )
                                    Text(
                                        text = "Entry Effect: ${KokEconomyCatalog.entryEffectForLevel(currentLevel)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KokTextSecondary
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Current SP: ${KokRepository.formatMillions(user.sp)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (currentLevel >= KokEconomyCatalog.MAX_LEVEL) {
                                            "1B SP MAX"
                                        } else {
                                            "Target: ${KokRepository.formatMillions(nextSpTarget)} SP"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KokGold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = KokGold,
                                    trackColor = KokDeepNavy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape)
                                )
                            }

                            // Strict SP Transparency Rule Box
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x66060818),
                                border = BorderStroke(1.dp, KokElectricViolet.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Official SP & Level Formula", style = MaterialTheme.typography.labelLarge, color = KokGold)
                                    Text(
                                        text = "• Earn 1 SP per 1 gift coin sent to ANOTHER user's ID.\n• Every 10,000,000 SP unlocks +1 Level (Lv.10 = 100M, Lv.100 = 1B SP).\n• Self-gifts, receiving gifts, recharges, bonuses, milestone coins, referrals & mini-games earn 0 SP.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KokTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "10 Level Milestone Rewards (One-Time Claim • 0 SP)",
                        style = MaterialTheme.typography.titleMedium,
                        color = KokGoldLight
                    )
                }

                items(KokEconomyCatalog.levelMilestones, key = { it.level }) { milestone ->
                    val unlocked = currentLevel >= milestone.level || user.sp >= milestone.requiredSp
                    val claimed = milestone.level in claimedSet
                    val effectiveBonus = economyConfig.bonusForMilestone(milestone.level)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (unlocked && !claimed) KokSurfaceElevated else KokSurfaceCard,
                        border = BorderStroke(
                            width = if (unlocked && !claimed) 1.5.dp else 1.dp,
                            color = when {
                                claimed -> KokSuccessEmerald.copy(alpha = 0.6f)
                                unlocked -> KokGold
                                else -> KokSurfaceBorder
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("milestone_card_lv_${milestone.level}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (unlocked) KokGold.copy(alpha = 0.22f) else KokDeepNavy,
                                        border = BorderStroke(1.dp, if (unlocked) KokGold else KokSurfaceBorder),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Lv${milestone.level}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                color = if (unlocked) KokGoldLight else KokTextMuted
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "${milestone.medalName} Milestone",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Requires ${KokRepository.formatMillions(milestone.requiredSp)} SP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KokNeonCyan
                                        )
                                    }
                                }

                                StatusPill(
                                    text = when {
                                        claimed -> "Claimed"
                                        unlocked -> "Ready!"
                                        else -> "Locked"
                                    },
                                    containerColor = when {
                                        claimed -> KokSuccessEmerald.copy(alpha = 0.22f)
                                        unlocked -> KokGold.copy(alpha = 0.25f)
                                        else -> KokDeepNavy
                                    },
                                    contentColor = when {
                                        claimed -> KokSuccessEmerald
                                        unlocked -> KokGoldLight
                                        else -> KokTextMuted
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GoldenCoinIcon(size = 18.dp)
                                Text(
                                    text = "+${KokRepository.formatMillions(effectiveBonus)} Bonus",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KokGoldLight
                                )
                                Text("•", color = KokTextMuted)
                                Text(
                                    text = "🏅 ${milestone.medalName} • 🖼 ${milestone.frameName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KokTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (unlocked && !claimed) {
                                GradientPrimaryButton(
                                    onClick = {
                                        onClaimMilestone(milestone.level) { reward ->
                                            celebratedReward = reward
                                        }
                                    },
                                    brush = KokGradients.goldShimmer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_milestone_lv_${milestone.level}")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF2B1600), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Claim Level ${milestone.level} Reward",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF2B1600)
                                    )
                                }
                            } else if (!unlocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = KokTextMuted, modifier = Modifier.size(14.dp))
                                    val needed = (milestone.requiredSp - user.sp).coerceAtLeast(0L)
                                    Text(
                                        text = "${KokRepository.formatMillions(needed)} SP remaining to unlock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KokTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    celebratedReward?.let { reward ->
        AlertDialog(
            onDismissRequest = { celebratedReward = null },
            containerColor = KokSurfaceCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = KokGold)
                    Text("Level ${reward.level} Unlocked!", color = KokGoldLight)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Title Unlocked: ${reward.levelTitle}", color = KokNeonCyan, style = MaterialTheme.typography.titleSmall)
                    Text("+${KokRepository.formatMillions(reward.bonusCoins)} Bonus Coins added to your wallet!", color = KokSuccessEmerald)
                    Text("Permanent Medal: ${reward.medalName}", color = Color.White)
                    Text("Permanent Frame: ${reward.frameName}", color = Color.White)
                    Text("Entry Effect: ${reward.entryEffect}", color = KokTextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { celebratedReward = null }) {
                    Text("Celebrate!", color = KokGoldLight)
                }
            }
        )
    }
}

@Composable
fun MedalAndFrameCenterScreen(
    user: UserEntity?,
    initialTab: Int = 0, // 0 = MEDAL, 1 = FRAME
    onBack: () -> Unit,
    onUpdateEquipped: (equippedFrame: String?, equippedMedals: List<String>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (user == null) return
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val unlockedMedals = remember(user.unlockedMedals, user.vipTier) {
        user.unlockedMedalList().toSet()
    }
    val equippedMedals = remember(user.equippedMedals) {
        user.equippedMedalList()
    }
    val unlockedFrames = remember(user.unlockedFrames) {
        user.unlockedFrameList().toSet()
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("cosmetics_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Text("Medal & Frame Center", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
            }

            // Live Equipped Preview Header
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, KokGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(KokGradients.royalPurpleGold)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserAvatarView(
                        username = user.username,
                        avatarUri = user.avatarUri,
                        size = 68.dp,
                        equippedFrame = user.equippedFrame,
                        userLevel = user.computedLevel()
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(user.username, style = MaterialTheme.typography.titleMedium, color = KokGoldLight)
                        Text(
                            text = "Frame: ${KokEconomyCatalog.findFrame(user.equippedFrame)?.name ?: "Default"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KokNeonCyan
                        )
                        if (equippedMedals.isNotEmpty()) {
                            EquippedMedalsBadgeRow(medalIds = equippedMedals)
                        } else {
                            Text("Equip up to 3 unlocked medals", style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = KokDeepNavy,
                contentColor = KokGoldLight
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("MEDAL (${equippedMedals.size}/3)") },
                    modifier = Modifier.testTag("tab_medal_center")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("FRAME (${unlockedFrames.size})") },
                    modifier = Modifier.testTag("tab_frame_center")
                )
            }

            if (selectedTab == 0) {
                val grouped = remember { KokEconomyCatalog.allMedals.groupBy { it.category } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KokEconomyCatalog.MedalCategory.entries.forEach { category ->
                        val itemsInCat = grouped[category].orEmpty()
                        if (itemsInCat.isNotEmpty()) {
                            item(key = "medal_cat_${category.name}") {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KokGoldLight
                                )
                            }
                            items(itemsInCat, key = { it.id }) { medal ->
                                val isUnlocked = medal.id in unlockedMedals
                                val isEquipped = medal.id in equippedMedals
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isEquipped) KokSurfaceElevated else KokSurfaceCard,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isEquipped) KokGold else if (isUnlocked) Color(medal.primaryColorHex).copy(alpha = 0.6f) else KokSurfaceBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(medal.secondaryColorHex).copy(alpha = 0.35f),
                                            border = BorderStroke(1.5.dp, Color(medal.primaryColorHex)),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isUnlocked) Icons.Filled.MilitaryTech else Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = if (isUnlocked) Color(medal.primaryColorHex) else KokTextMuted
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(medal.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(medal.requirementText, style = MaterialTheme.typography.bodySmall, color = KokTextSecondary)
                                        }
                                        if (isUnlocked) {
                                            TextButton(
                                                onClick = {
                                                    val next = if (isEquipped) {
                                                        equippedMedals - medal.id
                                                    } else {
                                                        if (equippedMedals.size >= KokEconomyCatalog.MAX_EQUIPPED_MEDALS) {
                                                            onShowMessage("Max 3 medals can be equipped at once.")
                                                            return@TextButton
                                                        }
                                                        equippedMedals + medal.id
                                                    }
                                                    onUpdateEquipped(user.equippedFrame, next)
                                                }
                                            ) {
                                                Text(
                                                    text = if (isEquipped) "Unequip" else "Equip",
                                                    color = if (isEquipped) KokSuccessEmerald else KokGoldLight,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            StatusPill("Locked", KokDeepNavy, KokTextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val grouped = remember { KokEconomyCatalog.allFrames.groupBy { it.category } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!user.equippedFrame.isNullOrBlank()) {
                        item {
                            TextButton(
                                onClick = { onUpdateEquipped(null, equippedMedals) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Remove Active Frame (Use Default)", color = KokTextSecondary)
                            }
                        }
                    }

                    KokEconomyCatalog.FrameCategory.entries.forEach { category ->
                        val itemsInCat = grouped[category].orEmpty()
                        if (itemsInCat.isNotEmpty()) {
                            item(key = "frame_cat_${category.name}") {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KokGoldLight
                                )
                            }
                            items(itemsInCat, key = { it.id }) { frame ->
                                val isUnlocked = frame.id in unlockedFrames
                                val isEquipped = user.equippedFrame == frame.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isEquipped) KokSurfaceElevated else KokSurfaceCard,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isEquipped) KokGold else if (isUnlocked) Color(frame.ringStartHex).copy(alpha = 0.7f) else KokSurfaceBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        UserAvatarView(
                                            username = user.username,
                                            avatarUri = user.avatarUri,
                                            size = 50.dp,
                                            equippedFrame = frame.id
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(frame.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(frame.requirementText, style = MaterialTheme.typography.bodySmall, color = KokTextSecondary)
                                        }
                                        if (isUnlocked) {
                                            if (isEquipped) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KokSuccessEmerald, modifier = Modifier.size(16.dp))
                                                    Text("Active", color = KokSuccessEmerald, style = MaterialTheme.typography.labelMedium)
                                                }
                                            } else {
                                                GradientPrimaryButton(
                                                    onClick = { onUpdateEquipped(frame.id, equippedMedals) },
                                                    brush = Brush.horizontalGradient(listOf(Color(frame.ringStartHex), Color(frame.ringEndHex))),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                ) {
                                                    Text("Equip", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                                }
                                            }
                                        } else {
                                            StatusPill("Locked", KokDeepNavy, KokTextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
