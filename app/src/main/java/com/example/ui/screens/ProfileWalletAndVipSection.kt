package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.UserEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.repository.KokRepository
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
import com.example.ui.theme.KokErrorCoral
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldLight
import com.example.ui.theme.KokNeonCyan
import com.example.ui.theme.KokRoyalBlue
import com.example.ui.theme.KokSuccessEmerald
import com.example.ui.theme.KokSurfaceBorder
import com.example.ui.theme.KokSurfaceCard
import com.example.ui.theme.KokSurfaceElevated
import com.example.ui.theme.KokTextSecondary
import com.example.ui.theme.KokWarningAmber

data class WalletCoinPackage(
    val id: String,
    val priceInr: Int,
    val coins: Long,
    val badge: String
)

val kokWalletPackages: List<WalletCoinPackage> = KokEconomyCatalog.defaultRechargePackages.map {
    WalletCoinPackage(
        id = it.id,
        priceInr = it.priceInr,
        coins = it.coins,
        badge = it.tag ?: it.label
    )
}

@Composable
fun ProfileVipSetupCard(
    user: UserEntity,
    onPurchaseVip: (targetTier: String, costCoins: Long) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.2.dp, KokGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_vip_svip_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = "VIP & SVIP", tint = KokGold)
                    Text("VIP & SVIP Membership", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                StatusPill(
                    text = if (user.vipTier == UserEntity.VIP_NONE) "Standard" else user.vipTier,
                    containerColor = KokElectricViolet.copy(alpha = 0.28f),
                    contentColor = if (user.vipTier == UserEntity.VIP_SVIP) KokGoldLight else KokNeonCyan
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VipTierOptionTile(
                    title = "VIP",
                    priceLabel = "10M Coins",
                    perk = "Violet Seat Frame + Guardian Medal",
                    active = user.vipTier == UserEntity.VIP_GOLD,
                    accent = KokElectricViolet,
                    onClick = { onPurchaseVip(UserEntity.VIP_GOLD, 10_000_000L) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vip_tier_button")
                )
                VipTierOptionTile(
                    title = "SVIP",
                    priceLabel = "25M Coins",
                    perk = "Imperial Gold Frame + Sovereign Medal",
                    active = user.vipTier == UserEntity.VIP_SVIP,
                    accent = KokGold,
                    onClick = { onPurchaseVip(UserEntity.VIP_SVIP, 25_000_000L) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("svip_tier_button")
                )
            }
        }
    }
}

@Composable
private fun VipTierOptionTile(
    title: String,
    priceLabel: String,
    perk: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (!active) onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.22f) else KokSurfaceElevated,
        border = BorderStroke(1.2.dp, if (active) accent else KokSurfaceBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
                Text(
                    text = if (active) "Active" else priceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) KokSuccessEmerald else Color.White
                )
            }
            Text(perk, style = MaterialTheme.typography.bodySmall, color = KokTextSecondary)
        }
    }
}

@Composable
fun ProfileInviteFriendsCard(
    user: UserEntity,
    onRedeemInviteCode: (code: String, onDone: (Result<Long>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var showInviteSheet by remember { mutableStateOf(false) }
    val inviteCode = "KOK-${user.displayIdBadge()}"

    Surface(
        onClick = { showInviteSheet = true },
        shape = RoundedCornerShape(20.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.dp, KokNeonCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_invite_friends_card")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = KokNeonCyan.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = "Invite Friends", tint = KokNeonCyan)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Invite Friends", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = "Code: $inviteCode • New users get 1B Bonus coins!",
                    style = MaterialTheme.typography.bodySmall,
                    color = KokTextSecondary
                )
            }
            StatusPill(
                text = "Open",
                containerColor = KokNeonCyan.copy(alpha = 0.2f),
                contentColor = KokNeonCyan
            )
        }
    }

    if (showInviteSheet) {
        InviteFriendsBottomSheet(
            user = user,
            myInviteCode = inviteCode,
            onDismiss = { showInviteSheet = false },
            onRedeemInviteCode = onRedeemInviteCode,
            onShowMessage = onShowMessage
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteFriendsBottomSheet(
    user: UserEntity,
    myInviteCode: String,
    onDismiss: () -> Unit,
    onRedeemInviteCode: (code: String, onDone: (Result<Long>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KokSurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Invite Friends & Bonus", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = KokSurfaceElevated,
                border = BorderStroke(1.dp, KokElectricViolet.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Enter Invite Code", style = MaterialTheme.typography.titleSmall, color = KokNeonCyan)
                    if (!user.redeemedInviteCode.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KokSuccessEmerald)
                            Text(
                                text = "Invite code ${user.redeemedInviteCode} already applied! (Bonus credited)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KokSuccessEmerald
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it; codeError = null },
                            label = { Text("Enter friend's invite code (e.g. KOK-12345678)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onRedeemInviteCode(codeInput) { res ->
                                        res.onFailure { codeError = it.message }
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enter_invite_code_input")
                        )
                        if (!codeError.isNullOrBlank()) {
                            Text(codeError.orEmpty(), color = KokErrorCoral, style = MaterialTheme.typography.bodySmall)
                        }
                        GradientPrimaryButton(
                            onClick = {
                                onRedeemInviteCode(codeInput) { res ->
                                    res.onFailure { codeError = it.message }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_invite_code_button")
                        ) {
                            Text("Apply Invite Code (Bonus Coins)", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = KokDeepNavy,
                border = BorderStroke(1.dp, KokGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Your Invite Code", style = MaterialTheme.typography.labelMedium, color = KokTextSecondary)
                    Text(
                        text = myInviteCode,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = KokGoldLight,
                        modifier = Modifier.testTag("my_invite_code_text")
                    )
                    Text(
                        text = "Invite friends to join KOK VOICE CHAT and earn Bonus Coins! (Bonus rewards earn 0 SP.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = KokWarningAmber
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("KOK Invite Code", myInviteCode))
                                onShowMessage("Copied invite code $myInviteCode")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceElevated,
                            border = BorderStroke(1.dp, KokSurfaceBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_invite_code_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = KokNeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Code", style = MaterialTheme.typography.labelLarge, color = KokNeonCyan)
                            }
                        }

                        GradientPrimaryButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join KOK VOICE CHAT! Use my invite code $myInviteCode and claim your Welcome Bonus coins!"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Invite Friends to KOK VOICE CHAT"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_invite_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Invite Friends", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileAppPermissionsCard(
    onOpenSettings: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkMicGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun checkNotifGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    var micGranted by remember { mutableStateOf(checkMicGranted()) }
    var notifGranted by remember { mutableStateOf(checkNotifGranted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = checkMicGranted()
                notifGranted = checkNotifGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        onShowMessage(if (granted) "Microphone permission granted." else "Enable Microphone in Android App Settings.")
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        onShowMessage(if (granted) "Notification permission granted." else "Enable Notifications in Android App Settings.")
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = KokSurfaceCard,
        border = BorderStroke(1.dp, KokSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_permissions_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = KokNeonCyan)
                Text("App Permissions & Privacy", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }

            PermissionStatusRow(
                icon = Icons.Filled.Mic,
                title = "Microphone (Voice Rooms)",
                granted = micGranted,
                onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )

            PermissionStatusRow(
                icon = Icons.Filled.Notifications,
                title = "Push Notifications",
                granted = notifGranted,
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        notifGranted = true
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                ) {
                    Text("System App Info", color = KokNeonCyan)
                }
                TextButton(onClick = onOpenSettings) {
                    Text("Audio & Account Settings", color = KokRoyalBlue)
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = KokDeepNavy,
        border = BorderStroke(1.dp, KokSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = if (granted) KokSuccessEmerald else KokWarningAmber, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            if (granted) {
                StatusPill(
                    text = "Allowed",
                    containerColor = KokSuccessEmerald.copy(alpha = 0.2f),
                    contentColor = KokSuccessEmerald
                )
            } else {
                TextButton(onClick = onRequest) {
                    Text("Allow", color = KokNeonCyan)
                }
            }
        }
    }
}
