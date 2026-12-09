package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RoomEntity
import com.example.data.local.UserEntity
import com.example.data.model.KokEconomyCatalog
import com.example.ui.theme.KokDeepNavy
import com.example.ui.theme.KokElectricViolet
import com.example.ui.theme.KokGold
import com.example.ui.theme.KokGoldDeep
import com.example.ui.theme.KokGoldLight
import com.example.ui.theme.KokGradients
import com.example.ui.theme.KokNeonCyan
import com.example.ui.theme.KokRoyalBlue
import com.example.ui.theme.KokSuccessEmerald
import com.example.ui.theme.KokSurfaceBorder
import com.example.ui.theme.KokTextMuted
import com.example.ui.theme.KokWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KokBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        border = BorderStroke(1.5.dp, KokGradients.goldShimmer),
        color = KokDeepNavy
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_kok_hero),
            contentDescription = stringResource(R.string.cd_brand_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun UserAvatarView(
    username: String,
    avatarUri: String?,
    size: Dp = 48.dp,
    onlineStatus: String? = null,
    isSpeaking: Boolean = false,
    equippedFrame: String? = null,
    userLevel: Int? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val frameSpec = KokEconomyCatalog.findFrame(equippedFrame)
    val frameRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "frame_rotation"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (isSpeaking) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulseScale)
                    .border(2.dp, KokNeonCyan.copy(alpha = 0.85f), CircleShape)
            )
        }

        if (frameSpec != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(frameRotation)
                    .border(
                        width = (size * 0.065f).coerceIn(2.dp, 4.5.dp),
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(frameSpec.ringStartHex),
                                Color(frameSpec.ringEndHex),
                                Color(frameSpec.glowHex),
                                Color(frameSpec.ringStartHex)
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        val innerPad = when {
            frameSpec != null && isSpeaking -> 4.dp
            frameSpec != null -> 3.dp
            isSpeaking -> 3.dp
            else -> 0.dp
        }
        val initial = username.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad)
                .clip(CircleShape)
                .background(KokGradients.primaryBrand)
                .border(
                    width = if (isSpeaking) 1.8.dp else 1.dp,
                    color = when {
                        isSpeaking -> KokNeonCyan
                        frameSpec != null -> Color(frameSpec.glowHex).copy(alpha = 0.7f)
                        else -> KokSurfaceBorder
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUri.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUri,
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (size.value * 0.38f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
        }

        if (userLevel != null && userLevel >= 1 && size >= 52.dp) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1F1242),
                border = BorderStroke(1.dp, KokGold),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Text(
                    text = "Lv.$userLevel",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KokGoldLight,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        if (onlineStatus != null) {
            val dotColor = when (onlineStatus) {
                UserEntity.STATUS_ONLINE -> KokSuccessEmerald
                UserEntity.STATUS_BUSY -> KokWarningAmber
                else -> KokTextMuted
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28f).coerceAtLeast(10.dp))
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(2.dp, KokDeepNavy, CircleShape)
            )
        }
    }
}

@Composable
fun GoldenCoinIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(listOf(KokGoldLight, KokGold, KokGoldDeep)),
            radius = r,
            center = c
        )
        drawCircle(
            color = Color(0xFFFFF8DC),
            radius = r * 0.86f,
            center = c,
            style = Stroke(width = (r * 0.14f).coerceAtLeast(1f))
        )
        drawCircle(
            color = Color(0xFF8A4B00),
            radius = r * 0.56f,
            center = c,
            style = Stroke(width = (r * 0.10f).coerceAtLeast(0.8f))
        )
        val star = Path().apply {
            moveTo(c.x, c.y - r * 0.34f)
            lineTo(c.x + r * 0.24f, c.y)
            lineTo(c.x, c.y + r * 0.34f)
            lineTo(c.x - r * 0.24f, c.y)
            close()
        }
        drawPath(star, Color(0xFF9C5400))
    }
}

@Composable
fun TreasureChestGraphic(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Radiant aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(KokGold.copy(alpha = 0.42f), Color.Transparent)
            ),
            radius = w * 0.50f,
            center = Offset(w * 0.5f, h * 0.52f)
        )
        // Open chest lid
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF7B3CE0), Color(0xFF421A86))),
            topLeft = Offset(w * 0.16f, h * 0.22f),
            size = Size(w * 0.68f, h * 0.26f),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        // Overflowing golden coins
        listOf(
            Offset(0.32f, 0.44f),
            Offset(0.45f, 0.40f),
            Offset(0.58f, 0.42f),
            Offset(0.68f, 0.45f)
        ).forEach { p ->
            drawCircle(
                brush = Brush.radialGradient(listOf(KokGoldLight, KokGoldDeep)),
                radius = w * 0.10f,
                center = Offset(w * p.x, h * p.y)
            )
        }
        // Chest base
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF5B22B8), Color(0xFF281259))),
            topLeft = Offset(w * 0.14f, h * 0.46f),
            size = Size(w * 0.72f, h * 0.38f),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
        // Golden bands
        drawRoundRect(
            brush = KokGradients.goldShimmer,
            topLeft = Offset(w * 0.14f, h * 0.46f),
            size = Size(w * 0.72f, h * 0.09f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            brush = KokGradients.goldShimmer,
            topLeft = Offset(w * 0.43f, h * 0.43f),
            size = Size(w * 0.14f, h * 0.20f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawCircle(
            color = KokObsidianColor,
            radius = w * 0.032f,
            center = Offset(w * 0.50f, h * 0.53f)
        )
    }
}

private val KokObsidianColor = Color(0xFF1A0D33)

@Composable
fun EquippedMedalsBadgeRow(
    medalIds: List<String>,
    modifier: Modifier = Modifier
) {
    val medals = medalIds.mapNotNull { KokEconomyCatalog.findMedal(it) }
        .take(KokEconomyCatalog.MAX_EQUIPPED_MEDALS)
    if (medals.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        medals.forEach { medal ->
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(medal.secondaryColorHex).copy(alpha = 0.35f),
                border = BorderStroke(1.dp, Color(medal.primaryColorHex))
            ) {
                Text(
                    text = "🏅 ${medal.name}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(medal.primaryColorHex),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun RoomCoverView(
    coverUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    when (coverUri) {
        null, "", RoomEntity.COVER_STUDIO -> {
            Image(
                painter = painterResource(id = R.drawable.img_cover_studio),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        RoomEntity.COVER_LOFI -> {
            Image(
                painter = painterResource(id = R.drawable.img_cover_lofi),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        RoomEntity.COVER_STAGE -> {
            Image(
                painter = painterResource(id = R.drawable.img_cover_stage),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            AsyncImage(
                model = coverUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    }
}

@Composable
fun GradientPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = KokGradients.primaryBrand,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        contentColor = Color.White,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = if (enabled) brush else Brush.horizontalGradient(
                        listOf(KokRoyalBlue.copy(alpha = 0.35f), KokElectricViolet.copy(alpha = 0.35f))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

fun formatClockTime(timestamp: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
}

fun formatFullDateTime(timestamp: Long): String {
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
