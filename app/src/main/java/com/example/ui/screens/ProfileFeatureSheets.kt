package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterFrames
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.repository.KokRepository
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldLight
import com.example.ui.theme.KokNeonCyan
import com.example.ui.theme.KokRoyalBlue
import com.example.ui.theme.KokSuccessEmerald
import com.example.ui.theme.KokSurfaceBorder
import com.example.ui.theme.KokSurfaceCard
import com.example.ui.theme.KokSurfaceElevated
import com.example.ui.theme.KokTextSecondary

enum class ProfileFeatureSheetType {
    CUSTOM_CENTER,
    ARISTOCRACY,
    SVIP,
    LOVE_HOUSE,
    CP_LEVEL,
    FAMILY,
    COLLECTION_HALL,
    NAMEPLATE,
    CUSTOMER_SERVICE,
    LANGUAGE,
    FEEDBACK
}

@Composable
fun SvipEmblemCrest(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFF3E2E22), Color(0xFF140D08))),
                topLeft = Offset(w * 0.12f, h * 0.78f),
                size = Size(w * 0.76f, h * 0.18f)
            )
            val shield = Path().apply {
                moveTo(w * 0.22f, h * 0.14f)
                lineTo(w * 0.78f, h * 0.14f)
                lineTo(w * 0.88f, h * 0.38f)
                lineTo(w * 0.50f, h * 0.84f)
                lineTo(w * 0.12f, h * 0.38f)
                close()
            }
            drawPath(
                shield,
                brush = Brush.linearGradient(listOf(Color(0xFFFFF8B0), Color(0xFFFFCA28), Color(0xFF9C5E00)))
            )
            drawPath(shield, Color(0xFFFFF59D), style = Stroke(width = 2.dp.toPx()))
        }
        Text(
            text = "S",
            style = TextStyle(
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD54F)))
            ),
            modifier = Modifier.offset(y = (-6).dp)
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = Color(0xFFB71C1C),
            border = BorderStroke(1.dp, Color(0xFFFFD54F)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "SVIP",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 8.sp),
                color = Color(0xFFFFF59D),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
fun LevelEmblemShield(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFF283446), Color(0xFF0E141E))),
                topLeft = Offset(w * 0.12f, h * 0.78f),
                size = Size(w * 0.76f, h * 0.18f)
            )
            val shield = Path().apply {
                moveTo(w * 0.20f, h * 0.14f)
                lineTo(w * 0.50f, h * 0.08f)
                lineTo(w * 0.80f, h * 0.14f)
                quadraticTo(w * 0.80f, h * 0.62f, w * 0.50f, h * 0.84f)
                quadraticTo(w * 0.20f, h * 0.62f, w * 0.20f, h * 0.14f)
                close()
            }
            drawPath(
                shield,
                brush = Brush.linearGradient(listOf(Color(0xFFFFF6A8), Color(0xFFFFC107), Color(0xFF7D4B00)))
            )
            drawPath(shield, Color(0xFFFFF8E1), style = Stroke(width = 2.dp.toPx()))
            val innerTri = Path().apply {
                moveTo(w * 0.34f, h * 0.30f)
                lineTo(w * 0.66f, h * 0.30f)
                lineTo(w * 0.50f, h * 0.62f)
                close()
            }
            drawPath(innerTri, Color(0xFF261700))
            val innerGem = Path().apply {
                moveTo(w * 0.38f, h * 0.33f)
                lineTo(w * 0.62f, h * 0.33f)
                lineTo(w * 0.50f, h * 0.56f)
                close()
            }
            drawPath(innerGem, brush = Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFA000))))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileFeatureDetailSheet(
    sheetType: ProfileFeatureSheetType,
    user: UserEntity,
    currentLanguage: String,
    activeNameplate: String,
    onSelectLanguage: (String) -> Unit,
    onSelectNameplate: (String) -> Unit,
    onPurchaseVip: (targetTier: String, costCoins: Long) -> Unit,
    onOpenMedalCenter: () -> Unit,
    onOpenFrameCenter: () -> Unit,
    onOpenUserLevel: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var feedbackText by remember { mutableStateOf("") }
    var supportInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KokSurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (sheetType) {
                ProfileFeatureSheetType.CUSTOM_CENTER -> {
                    val lvl = user.computedLevel()
                    Text("Custom Center", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    Text(
                        text = "Customize your VIP privileges, Royal Frames, Medals, Level Titles & Entrance Effects.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KokTextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KokSurfaceElevated,
                        border = BorderStroke(1.dp, KokGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Active Level & Entry Effect", style = MaterialTheme.typography.labelLarge, color = KokGold)
                            Text("Lv.$lvl • ${KokEconomyCatalog.levelTitle(lvl)}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Entry Effect: ${KokEconomyCatalog.entryEffectForLevel(lvl)}", style = MaterialTheme.typography.bodySmall, color = KokNeonCyan)
                            LinearProgressIndicator(
                                progress = { KokEconomyCatalog.levelProgressFraction(user.sp) },
                                color = KokGold,
                                trackColor = KokDeepNavy,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = onOpenFrameCenter,
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceElevated,
                            border = BorderStroke(1.dp, KokElectricViolet),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.FilterFrames, contentDescription = null, tint = KokElectricViolet)
                                Text("Avatar Frames", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("${user.unlockedFrameList().size} unlocked", style = MaterialTheme.typography.labelSmall, color = KokNeonCyan)
                            }
                        }
                        Surface(
                            onClick = onOpenMedalCenter,
                            shape = RoundedCornerShape(14.dp),
                            color = KokSurfaceElevated,
                            border = BorderStroke(1.dp, KokGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = KokGold)
                                Text("Medal Honor", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("${user.equippedMedalList().size}/3 equipped", style = MaterialTheme.typography.labelSmall, color = KokGoldLight)
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenUserLevel,
                        shape = RoundedCornerShape(14.dp),
                        color = KokSurfaceElevated,
                        border = BorderStroke(1.dp, KokNeonCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = KokNeonCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Level 1–100 & Milestone Chests", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Claim Bonus Coins, Medals & Permanent Frames", style = MaterialTheme.typography.bodySmall, color = KokTextSecondary)
                            }
                        }
                    }

                    ProfileVipSetupCard(user = user, onPurchaseVip = onPurchaseVip)
                }

                ProfileFeatureSheetType.SVIP, ProfileFeatureSheetType.ARISTOCRACY -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SvipEmblemCrest(modifier = Modifier.size(48.dp))
                        Column {
                            Text("VIP & SVIP Privileges", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                            Text("Current Tier: ${if (user.vipTier == UserEntity.VIP_NONE) "Standard" else user.vipTier}", style = MaterialTheme.typography.labelMedium, color = KokTextSecondary)
                        }
                    }
                    ProfileVipSetupCard(user = user, onPurchaseVip = onPurchaseVip)
                }

                ProfileFeatureSheetType.LOVE_HOUSE, ProfileFeatureSheetType.CP_LEVEL -> {
                    Text("Love House & CP Level", style = MaterialTheme.typography.titleLarge, color = Color(0xFFFF80AB))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KokSurfaceElevated,
                        border = BorderStroke(1.dp, Color(0xFFE040FB).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("CP Affinity Active", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                text = "Send Relationship gifts to another user's ID in Voice Rooms to earn SP (1 SP/coin) and celebrate together!",
                                style = MaterialTheme.typography.bodySmall,
                                color = KokTextSecondary
                            )
                        }
                    }
                }

                ProfileFeatureSheetType.FAMILY -> {
                    Text("KOK Family & Clan", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KokSurfaceElevated,
                        border = BorderStroke(1.dp, KokGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Clan: KOK Royal Family", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("Member ID: ${user.displayIdBadge()} • Active Voice Squad", style = MaterialTheme.typography.bodySmall, color = KokNeonCyan)
                        }
                    }
                }

                ProfileFeatureSheetType.COLLECTION_HALL -> {
                    Text("Collection Hall", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    Text(
                        text = "Showcase your unlocked Level Medals (${user.unlockedMedalList().size}), Frames (${user.unlockedFrameList().size}), and Sent Gifts (${KokRepository.formatMillions(user.sentGiftCoins)}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KokTextSecondary
                    )
                }

                ProfileFeatureSheetType.NAMEPLATE -> {
                    Text("Select Nameplate", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    listOf("India Royal Gold", "Purple Sovereign", "Dragon Emperor").forEach { plate ->
                        val selected = activeNameplate == plate
                        Surface(
                            onClick = {
                                onSelectNameplate(plate)
                                onShowMessage("Nameplate set to $plate")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) KokRoyalBlue.copy(alpha = 0.25f) else KokSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) KokGold else KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(plate, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KokSuccessEmerald)
                                }
                            }
                        }
                    }
                }

                ProfileFeatureSheetType.CUSTOMER_SERVICE -> {
                    Text("Customer Service", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    StatusPill("24h Support Desk • ID: ${user.displayIdBadge()}", KokRoyalBlue.copy(alpha = 0.3f), KokNeonCyan)
                    OutlinedTextField(
                        value = supportInput,
                        onValueChange = { supportInput = it },
                        label = { Text("Describe your payment, recharge, or account question") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GradientPrimaryButton(
                        onClick = {
                            if (supportInput.isNotBlank()) {
                                onShowMessage("Support ticket submitted for ID ${user.displayIdBadge()}!")
                                onDismiss()
                            } else {
                                onShowMessage("Please write your message first.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Support Ticket")
                    }
                }

                ProfileFeatureSheetType.LANGUAGE -> {
                    Text("App Language", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    listOf("English", "हिन्दी (Hindi)", "Hinglish").forEach { lang ->
                        val chosen = currentLanguage == lang
                        Surface(
                            onClick = {
                                onSelectLanguage(lang)
                                onShowMessage("Language switched to $lang")
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (chosen) KokRoyalBlue.copy(alpha = 0.28f) else KokSurfaceElevated,
                            border = BorderStroke(1.dp, if (chosen) KokGold else KokSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lang, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                if (chosen) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KokSuccessEmerald)
                            }
                        }
                    }
                }

                ProfileFeatureSheetType.FEEDBACK -> {
                    Text("Send Feedback", style = MaterialTheme.typography.titleLarge, color = KokGoldLight)
                    OutlinedTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        label = { Text("Share suggestions for KOK VOICE CHAT") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GradientPrimaryButton(
                        onClick = {
                            if (feedbackText.isNotBlank()) {
                                onShowMessage("Thank you for your feedback!")
                                onDismiss()
                            } else {
                                onShowMessage("Please type feedback before sending.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Feedback")
                    }
                }
            }
        }
    }
}
