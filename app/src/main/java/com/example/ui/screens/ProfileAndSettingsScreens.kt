package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterFrames
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.local.FriendRelationEntity
import com.example.data.local.RoomEntity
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
import com.example.ui.theme.KokErrorCoral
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
import com.example.ui.theme.KokWarningAmber
import com.example.util.MediaStorageHelper

@Composable
fun ProfileScreen(
    user: UserEntity?,
    myRooms: List<RoomEntity>,
    joinedRooms: List<RoomEntity>,
    relations: List<FriendRelationEntity>,
    otherUsers: List<UserEntity>,
    unreadNotificationCount: Int,
    onUpdateOnlineStatus: (String) -> Unit,
    onUpdateProfile: (username: String, bio: String, avatarUri: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
    onPurchaseVip: (targetTier: String, costCoins: Long) -> Unit,
    onRedeemInviteCode: (code: String, onDone: (Result<Long>) -> Unit) -> Unit,
    onRespondFriendRequest: (relationId: String, accept: Boolean) -> Unit,
    onJoinRoom: (RoomEntity) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenUserLevel: () -> Unit,
    onOpenMedalCenter: () -> Unit,
    onOpenFrameCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (user == null) return
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showInviteSheet by remember { mutableStateOf(false) }
    var activeFeatureSheet by remember { mutableStateOf<ProfileFeatureSheetType?>(null) }
    var selectedLanguage by remember { mutableStateOf("English") }
    var selectedNameplate by remember { mutableStateOf("India Royal Gold") }
    var showRoomsAndPermissions by remember { mutableStateOf(false) }

    val pendingIncoming = remember(relations, user.userId) {
        relations.filter {
            it.receiverId == user.userId && it.status == FriendRelationEntity.STATUS_PENDING
        }
    }
    val acceptedFriendsCount = remember(relations) {
        relations.count { it.status == FriendRelationEntity.STATUS_ACCEPTED }
    }
    val usersById = remember(otherUsers) { otherUsers.associateBy { it.userId } }

    val currentLevel = user.computedLevel()
    val nextSpTarget = KokEconomyCatalog.nextLevelTargetSp(currentLevel)
    val levelProgressTarget = KokEconomyCatalog.levelProgressFraction(user.sp)
    val animatedLevelProgress by animateFloatAsState(
        targetValue = levelProgressTarget,
        label = "profile_level_progress"
    )
    val equippedMedals = remember(user.equippedMedals) { user.equippedMedalList() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KokGradients.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Royal Purple & Golden Profile Header
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, KokGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(KokGradients.royalPurpleGold)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showEditDialog = true }
                                    .testTag("edit_profile_button")
                            ) {
                                UserAvatarView(
                                    username = user.username,
                                    avatarUri = user.avatarUri,
                                    size = 78.dp,
                                    onlineStatus = user.onlineStatus,
                                    equippedFrame = user.equippedFrame,
                                    userLevel = currentLevel
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = user.username,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = KokGoldLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusPill(
                                        text = "Lv.$currentLevel",
                                        containerColor = KokElectricViolet.copy(alpha = 0.45f),
                                        contentColor = KokGoldLight
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val badge = user.displayIdBadge()
                                            cm.setPrimaryClip(ClipData.newPlainText("KOK User ID", badge))
                                            onShowMessage("Copied Unique ID $badge")
                                        }
                                        .padding(vertical = 2.dp)
                                        .testTag("copy_user_id_button")
                                ) {
                                    Text(
                                        text = "ID: ${user.displayIdBadge()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KokNeonCyan
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy User ID",
                                        tint = KokNeonCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val isSvip = user.vipTier == UserEntity.VIP_SVIP
                                    val isVip = user.vipTier == UserEntity.VIP_GOLD
                                    StatusPill(
                                        text = when {
                                            isSvip -> "👑 SVIP"
                                            isVip -> "💎 VIP"
                                            else -> "Member"
                                        },
                                        containerColor = when {
                                            isSvip -> KokGold.copy(alpha = 0.28f)
                                            isVip -> KokElectricViolet.copy(alpha = 0.35f)
                                            else -> Color.White.copy(alpha = 0.12f)
                                        },
                                        contentColor = if (isSvip) KokGoldLight else Color.White
                                    )
                                    StatusPill(
                                        text = KokEconomyCatalog.levelTitle(currentLevel),
                                        containerColor = KokRoyalBlue.copy(alpha = 0.28f),
                                        contentColor = Color.White
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Row {
                                    IconButton(
                                        onClick = onOpenNotifications,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("profile_notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotificationCount > 0) {
                                                    Badge(containerColor = KokErrorCoral) {
                                                        Text(unreadNotificationCount.toString(), color = Color.White)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Notifications,
                                                contentDescription = stringResource(R.string.cd_notifications),
                                                tint = KokGoldLight,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit Profile",
                                            tint = KokGoldLight,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (equippedMedals.isNotEmpty()) {
                            EquippedMedalsBadgeRow(medalIds = equippedMedals)
                        }

                        // Coin Balance & SP / Level Progress Summary
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = KokObsidianOverlay,
                            border = BorderStroke(1.dp, KokGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clickable(onClick = onOpenWallet)
                                            .testTag("profile_coin_balance_badge")
                                    ) {
                                        GoldenCoinIcon(size = 24.dp)
                                        Column {
                                            Text("Total Coin Balance", style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                                            Text(
                                                text = "${KokRepository.formatMillions(user.coins)} Coins",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = KokGoldLight
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier
                                            .clickable(onClick = onOpenUserLevel)
                                            .testTag("profile_sp_badge")
                                    ) {
                                        Text("Current SP", style = MaterialTheme.typography.labelSmall, color = KokTextSecondary)
                                        Text(
                                            text = "${KokRepository.formatMillions(user.sp)} SP",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = KokNeonCyan
                                        )
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenUserLevel)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Level $currentLevel / ${KokEconomyCatalog.MAX_LEVEL}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = KokGold
                                        )
                                        Text(
                                            text = if (currentLevel >= KokEconomyCatalog.MAX_LEVEL) {
                                                "MAX LEVEL REACHED"
                                            } else {
                                                "Next Lv.${currentLevel + 1} at ${KokRepository.formatMillions(nextSpTarget)} SP"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KokTextSecondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedLevelProgress },
                                        color = KokGold,
                                        trackColor = KokDeepNavy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            ProfileStatItem(count = acceptedFriendsCount.coerceAtLeast(user.followingCount).toString(), label = "Following")
                            ProfileStatItem(count = acceptedFriendsCount.coerceAtLeast(user.followersCount).toString(), label = "Fans")
                            ProfileStatItem(count = KokRepository.formatMillions(user.sentGiftCoins), label = "Sent Gifts")
                        }
                    }
                }
            }

            // 2. 4-Button Royal Action Grid: Wallet, User Level, Medal, Frame
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.dp, KokGoldBorder.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileQuickGridTile(
                            icon = Icons.Filled.AccountBalanceWallet,
                            iconTint = KokGold,
                            label = "Wallet",
                            onClick = onOpenWallet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_wallet_card")
                        )
                        ProfileQuickGridTile(
                            icon = Icons.Filled.EmojiEvents,
                            iconTint = KokNeonCyan,
                            label = "User Level",
                            onClick = onOpenUserLevel,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_user_level_card")
                        )
                        ProfileQuickGridTile(
                            icon = Icons.Filled.MilitaryTech,
                            iconTint = Color(0xFFFFB74D),
                            label = "Medal",
                            onClick = onOpenMedalCenter,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_medal_card")
                        )
                        ProfileQuickGridTile(
                            icon = Icons.Filled.FilterFrames,
                            iconTint = KokElectricViolet,
                            label = "Frame",
                            onClick = onOpenFrameCenter,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_frame_card")
                        )
                    }
                }
            }

            // 3. Premium SVIP & Level Banners
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { activeFeatureSheet = ProfileFeatureSheetType.SVIP },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, KokGold),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF4B280D), Color(0xFF8C5A1E), Color(0xFF2B1707)))
                            )
                            .testTag("profile_vip_svip_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = KokGoldLight, modifier = Modifier.size(18.dp))
                                Text("VIP & SVIP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = KokGoldLight)
                            }
                            Text(
                                text = if (user.vipTier == UserEntity.VIP_NONE) "Unlock Privileges" else "${user.vipTier} Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE5B4)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenUserLevel,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, KokElectricViolet),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF2D1964), Color(0xFF1A2A66)))
                            )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = KokNeonCyan, modifier = Modifier.size(18.dp))
                                Text("Lv.$currentLevel Rewards", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            }
                            Text(
                                text = "10 Milestone Chests",
                                style = MaterialTheme.typography.labelSmall,
                                color = KokNeonCyan
                            )
                        }
                    }
                }
            }

            // 4. Primary Navigation Menu Rows (Invite User, Custom Center, Settings, Customer Service)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        ProfileMenuActionRow(
                            icon = Icons.Filled.BookmarkAdd,
                            iconTint = KokGold,
                            title = "Invite User",
                            trailingBadge = "1B Bonus",
                            onClick = { showInviteSheet = true },
                            modifier = Modifier.testTag("profile_invite_friends_card")
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.ShoppingBag,
                            iconTint = KokElectricViolet,
                            title = "Custom Center",
                            trailingBadge = "Frames • VIP • Props",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.CUSTOM_CENTER },
                            modifier = Modifier.testTag("profile_custom_center_button")
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.Settings,
                            iconTint = KokNeonCyan,
                            title = "Settings",
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("profile_settings_button")
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.HeadsetMic,
                            iconTint = KokSuccessEmerald,
                            title = "Customer Service",
                            trailingBadge = "Support",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.CUSTOMER_SERVICE },
                            modifier = Modifier.testTag("profile_customer_service_button")
                        )

                        HorizontalDivider(
                            color = KokSurfaceBorder.copy(alpha = 0.55f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        ProfileMenuActionRow(
                            icon = Icons.Filled.Favorite,
                            iconTint = Color(0xFFFF6B9D),
                            title = "Love House & CP Level",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.LOVE_HOUSE }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.Groups,
                            iconTint = Color(0xFFFF9F43),
                            title = "KOK Family & Clan",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.FAMILY }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.AccountBalance,
                            iconTint = KokGold,
                            title = "Collection Hall",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.COLLECTION_HALL }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.Shield,
                            iconTint = KokRoyalBlue,
                            title = "Nameplate",
                            trailingBadge = selectedNameplate,
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.NAMEPLATE }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.Language,
                            iconTint = KokTextSecondary,
                            title = "Language",
                            trailingBadge = selectedLanguage,
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.LANGUAGE }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.RateReview,
                            iconTint = KokTextSecondary,
                            title = "Feedback",
                            onClick = { activeFeatureSheet = ProfileFeatureSheetType.FEEDBACK }
                        )
                    }
                }
            }

            // 5. Pending Friend Requests
            if (pendingIncoming.isNotEmpty()) {
                item {
                    Text(
                        text = "Friend Requests (${pendingIncoming.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = KokGoldLight
                    )
                }
                items(pendingIncoming, key = { it.relationId }) { req ->
                    val sender = usersById[req.requesterId]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KokSurfaceCard,
                        border = BorderStroke(1.dp, KokSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatarView(
                                username = sender?.username ?: req.requesterId,
                                avatarUri = sender?.avatarUri,
                                size = 44.dp,
                                equippedFrame = sender?.equippedFrame
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sender?.username ?: "User ${req.requesterId}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "ID: ${sender?.displayIdBadge() ?: req.requesterId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KokNeonCyan
                                )
                            }
                            IconButton(
                                onClick = { onRespondFriendRequest(req.relationId, false) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(KokErrorCoral.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Decline", tint = KokErrorCoral)
                            }
                            IconButton(
                                onClick = { onRespondFriendRequest(req.relationId, true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(KokSuccessEmerald.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "Accept", tint = KokSuccessEmerald)
                            }
                        }
                    }
                }
            }

            // 6. My Rooms, Online Status & Permissions Accordion
            item {
                Surface(
                    onClick = { showRoomsAndPermissions = !showRoomsAndPermissions },
                    shape = RoundedCornerShape(16.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "My Rooms (${myRooms.size}) • Joined (${joinedRooms.size}) • Status & Permissions",
                            style = MaterialTheme.typography.labelLarge,
                            color = KokTextSecondary
                        )
                        Icon(
                            imageVector = if (showRoomsAndPermissions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Rooms and Permissions",
                            tint = KokTextSecondary
                        )
                    }
                }
            }

            if (showRoomsAndPermissions) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            UserEntity.STATUS_ONLINE to "Online",
                            UserEntity.STATUS_BUSY to "Busy",
                            UserEntity.STATUS_OFFLINE to "Invisible"
                        ).forEach { (status, label) ->
                            val selected = user.onlineStatus == status
                            Surface(
                                onClick = { onUpdateOnlineStatus(status) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) KokRoyalBlue else KokDeepNavy,
                                border = BorderStroke(1.dp, if (selected) KokNeonCyan else KokSurfaceBorder)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else KokTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                items(myRooms, key = { "my_${it.roomId}" }) { room ->
                    ProfileRoomRow(
                        room = room,
                        canDelete = true,
                        onJoin = { onJoinRoom(room) },
                        onDelete = { onDeleteRoom(room.roomId) }
                    )
                }

                items(joinedRooms, key = { "joined_${it.roomId}" }) { room ->
                    ProfileRoomRow(
                        room = room,
                        canDelete = false,
                        onJoin = { onJoinRoom(room) },
                        onDelete = {}
                    )
                }

                item {
                    ProfileAppPermissionsCard(
                        onOpenSettings = onOpenSettings,
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newBio, newAvatar ->
                onUpdateProfile(newName, newBio, newAvatar) { res ->
                    res.onSuccess {
                        showEditDialog = false
                        onShowMessage("Profile updated!")
                    }.onFailure {
                        onShowMessage(it.message ?: "Could not update profile.")
                    }
                }
            }
        )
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

    activeFeatureSheet?.let { sheetType ->
        ProfileFeatureDetailSheet(
            sheetType = sheetType,
            user = user,
            currentLanguage = selectedLanguage,
            activeNameplate = selectedNameplate,
            onSelectLanguage = { selectedLanguage = it },
            onSelectNameplate = { selectedNameplate = it },
            onPurchaseVip = onPurchaseVip,
            onOpenMedalCenter = {
                activeFeatureSheet = null
                onOpenMedalCenter()
            },
            onOpenFrameCenter = {
                activeFeatureSheet = null
                onOpenFrameCenter()
            },
            onOpenUserLevel = {
                activeFeatureSheet = null
                onOpenUserLevel()
            },
            onShowMessage = onShowMessage,
            onDismiss = { activeFeatureSheet = null }
        )
    }
}

private val KokObsidianOverlay = Color(0x66060818)

@Composable
private fun ProfileQuickGridTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, iconTint.copy(alpha = 0.55f)),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMenuActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingBadge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        if (!trailingBadge.isNullOrBlank()) {
            StatusPill(
                text = trailingBadge,
                containerColor = KokRoyalPurple.copy(alpha = 0.55f),
                contentColor = KokGoldLight
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = KokTextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KokTextSecondary
        )
    }
}

@Composable
private fun ProfileRoomRow(
    room: RoomEntity,
    canDelete: Boolean,
    onJoin: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.dp, KokSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onJoin)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(room.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${room.roomId} • ${room.onlineCount} online", style = MaterialTheme.typography.labelSmall, color = KokNeonCyan)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onJoin) {
                    Text("Enter", color = KokNeonCyan)
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete room", tint = KokErrorCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    val context = LocalContext.current
    var username by remember { mutableStateOf(user.username) }
    var bio by remember { mutableStateOf(user.bio) }
    var avatarUri by remember { mutableStateOf(user.avatarUri) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarUri = MediaStorageHelper.persistPickedImage(context, uri, prefix = "avatar")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KokSurfaceCard,
        title = { Text("Edit Profile", color = KokGoldLight) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    UserAvatarView(
                        username = username.ifBlank { "K" },
                        avatarUri = avatarUri,
                        size = 76.dp,
                        equippedFrame = user.equippedFrame
                    )
                    Surface(
                        shape = CircleShape,
                        color = KokRoyalBlue,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(username, bio, avatarUri) }) {
                Text("Save", color = KokGoldLight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KokTextSecondary)
            }
        }
    )
}

@Composable
fun UserProfileDetailScreen(
    targetUser: UserEntity?,
    currentUserId: String,
    relations: List<FriendRelationEntity>,
    onBack: () -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onStartChat: (String) -> Unit
) {
    val relation = remember(relations, currentUserId, targetUser?.userId) {
        if (targetUser == null) null
        else relations.firstOrNull {
            (it.requesterId == currentUserId && it.receiverId == targetUser.userId) ||
                (it.requesterId == targetUser.userId && it.receiverId == currentUserId)
        }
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
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Text("User Profile", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }

            if (targetUser == null) {
                Text("User not found.", color = KokTextMuted)
            } else {
                val targetLevel = targetUser.computedLevel()
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.2.dp, KokGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatarView(
                            username = targetUser.username,
                            avatarUri = targetUser.avatarUri,
                            size = 96.dp,
                            onlineStatus = targetUser.onlineStatus,
                            equippedFrame = targetUser.equippedFrame,
                            userLevel = targetLevel
                        )
                        Text(targetUser.username, style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = "ID: ${targetUser.displayIdBadge()}",
                                containerColor = KokSurfaceElevated,
                                contentColor = KokNeonCyan
                            )
                            StatusPill(
                                text = "Lv.$targetLevel • ${KokEconomyCatalog.levelTitle(targetLevel)}",
                                containerColor = KokRoyalPurple.copy(alpha = 0.6f),
                                contentColor = KokGoldLight
                            )
                        }
                        if (targetUser.equippedMedalList().isNotEmpty()) {
                            EquippedMedalsBadgeRow(medalIds = targetUser.equippedMedalList())
                        }
                        Text(
                            text = targetUser.bio.ifBlank { "KOK Voice Chat member" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = KokTextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatItem(targetUser.followersCount.toString(), "Followers")
                            ProfileStatItem(targetUser.followingCount.toString(), "Following")
                        }

                        if (targetUser.userId != currentUserId) {
                            val isFriend = relation?.status == FriendRelationEntity.STATUS_ACCEPTED
                            val isPending = relation?.status == FriendRelationEntity.STATUS_PENDING
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = { if (!isFriend && !isPending) onSendFriendRequest(targetUser.userId) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isFriend) KokSuccessEmerald.copy(alpha = 0.2f) else KokSurfaceElevated,
                                    border = BorderStroke(1.dp, if (isFriend) KokSuccessEmerald else KokSurfaceBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isFriend) Icons.Filled.Check else Icons.Filled.PersonAdd,
                                            contentDescription = null,
                                            tint = if (isFriend) KokSuccessEmerald else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when {
                                                isFriend -> "Friends"
                                                isPending -> "Pending"
                                                else -> "Add Friend"
                                            },
                                            color = if (isFriend) KokSuccessEmerald else Color.White
                                        )
                                    }
                                }

                                GradientPrimaryButton(
                                    onClick = { onStartChat(targetUser.userId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    user: UserEntity?,
    noiseGateEnabled: Boolean,
    highQualityAudioEnabled: Boolean,
    systemNotificationsEnabled: Boolean,
    onToggleNoiseGate: (Boolean) -> Unit,
    onToggleHighQualityAudio: (Boolean) -> Unit,
    onToggleSystemNotifications: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleSystemNotifications(granted)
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
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Text("Settings & Account", style = MaterialTheme.typography.headlineMedium, color = KokGoldLight)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Voice & Audio", style = MaterialTheme.typography.titleMedium, color = KokGold)
                        SettingSwitchRow(
                            title = "Voice Noise Gate",
                            subtitle = "Filter low ambient noise during mic capture",
                            checked = noiseGateEnabled,
                            onCheckedChange = onToggleNoiseGate
                        )
                        SettingSwitchRow(
                            title = "Studio Voice Processing",
                            subtitle = "Optimize voice communication routing",
                            checked = highQualityAudioEnabled,
                            onCheckedChange = onToggleHighQualityAudio
                        )
                        SettingSwitchRow(
                            title = "System Notifications",
                            subtitle = "Show alerts for messages, invites & friend requests",
                            checked = systemNotificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleSystemNotifications(enable)
                                }
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = KokSurfaceCard,
                    border = BorderStroke(1.dp, KokSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account Management", style = MaterialTheme.typography.titleMedium, color = KokGold)
                        if (user != null) {
                            val handleLabel = user.phoneNumber ?: user.email.removePrefix("fb:")
                            Text(
                                text = "${user.authProviderLabel()}: ${user.username} ($handleLabel)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KokTextSecondary
                            )
                            Text(
                                text = "Unique ID: ${user.displayIdBadge()} • Level ${user.computedLevel()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = KokNeonCyan
                            )
                        }

                        Surface(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = KokWarningAmber)
                                Text("Sign Out / Switch Account", color = KokWarningAmber, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Surface(
                            onClick = { showDeleteConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            color = KokErrorCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, KokErrorCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = KokErrorCoral)
                                Text("Delete Account", color = KokErrorCoral, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = KokSurfaceCard,
            title = { Text("Delete Account?") },
            text = { Text("This permanently deletes your KOK Voice Chat account and profile data.", color = KokTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) {
                    Text("Delete", color = KokErrorCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = KokTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KokTextMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
