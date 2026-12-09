package com.example.data.remote

import com.example.data.local.DirectMessageEntity
import com.example.data.local.FriendRelationEntity
import com.example.data.local.GreedyBetHistoryEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.RoomChatMessageEntity
import com.example.data.local.RoomEntity
import com.example.data.local.RoomMemberEntity
import com.example.data.local.UserEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.model.KokEconomyCatalog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.util.Locale

data class PaymentOrderEntity(
    val orderId: String,
    val userId: String,
    val packageId: String,
    val amountInr: Int,
    val coins: Long,
    val status: String, // PENDING, SUCCESS, FAILED
    val paymentMethod: String,
    val gatewayOrderId: String,
    val gatewayPaymentId: String,
    val txId: String,
    val failureReason: String,
    val createdAt: Long
)

data class GiftHistoryEntity(
    val id: String,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val senderDisplayId: String,
    val recipientId: String,
    val recipientName: String,
    val recipientDisplayId: String,
    val giftId: String,
    val giftName: String,
    val quantity: Int,
    val totalCoins: Long,
    val spEarned: Long,
    val status: String,
    val createdAt: Long
)

object FirestoreModels {
    private val ESTIMATE = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    fun stableNumericId(docId: String): Long {
        var hash = 1125899906842597L
        for (ch in docId) {
            hash = hash * 31L + ch.code
        }
        return hash and Long.MAX_VALUE
    }

    private fun DocumentSnapshot.readTimestampMillis(
        field: String,
        fallback: Long = System.currentTimeMillis()
    ): Long {
        val raw = get(field, ESTIMATE)
        return when (raw) {
            is Timestamp -> raw.toDate().time
            is Number -> raw.toLong()
            else -> fallback
        }
    }

    fun DocumentSnapshot.toUserEntity(): UserEntity? {
        if (!exists()) return null
        val uid = getString("userId")?.takeIf { it.isNotBlank() } ?: id
        val username = getString("username")?.takeIf { it.isNotBlank() } ?: return null
        val totalCoins = (getLong("coins") ?: KokEconomyCatalog.DEFAULT_WELCOME_BONUS).coerceAtLeast(0L)
        val rawAvail = getLong("availableCoins")
        val rawBonus = getLong("bonusCoins")
        val resolvedAvail: Long
        val resolvedBonus: Long
        when {
            rawAvail != null && rawBonus != null -> {
                resolvedAvail = rawAvail.coerceAtLeast(0L)
                resolvedBonus = rawBonus.coerceAtLeast(0L)
            }
            rawBonus != null -> {
                resolvedBonus = rawBonus.coerceIn(0L, totalCoins)
                resolvedAvail = (totalCoins - resolvedBonus).coerceAtLeast(0L)
            }
            rawAvail != null -> {
                resolvedAvail = rawAvail.coerceIn(0L, totalCoins)
                resolvedBonus = (totalCoins - resolvedAvail).coerceAtLeast(0L)
            }
            else -> {
                // Backward compatibility for legacy docs created before available/bonus split
                resolvedBonus = if (totalCoins <= KokEconomyCatalog.DEFAULT_WELCOME_BONUS) totalCoins else 0L
                resolvedAvail = (totalCoins - resolvedBonus).coerceAtLeast(0L)
            }
        }

        val spValue = (getLong("sp") ?: 0L).coerceAtLeast(0L)
        val storedLevel = (getLong("userLevel") ?: 1L).toInt().coerceIn(1, KokEconomyCatalog.MAX_LEVEL)
        val computedLevel = KokEconomyCatalog.calculateLevel(spValue).coerceAtLeast(storedLevel)

        return UserEntity(
            userId = uid,
            email = getString("email").orEmpty(),
            username = username,
            bio = getString("bio").orEmpty(),
            avatarUri = getString("avatarUri"),
            passwordHash = "",
            passwordSalt = "",
            onlineStatus = getString("onlineStatus") ?: UserEntity.STATUS_ONLINE,
            followersCount = (getLong("followersCount") ?: 0L).toInt(),
            followingCount = (getLong("followingCount") ?: 0L).toInt(),
            createdAt = readTimestampMillis("createdAt"),
            coins = resolvedAvail + resolvedBonus,
            availableCoins = resolvedAvail,
            bonusCoins = resolvedBonus,
            sp = spValue,
            userLevel = computedLevel,
            claimedMilestoneLevels = getString("claimedMilestoneLevels").orEmpty(),
            unlockedMedals = getString("unlockedMedals").orEmpty(),
            equippedMedals = getString("equippedMedals").orEmpty(),
            unlockedFrames = getString("unlockedFrames").orEmpty(),
            equippedFrame = getString("equippedFrame")?.takeIf { it.isNotBlank() },
            sentGiftCoins = (getLong("sentGiftCoins") ?: 0L).coerceAtLeast(0L),
            receivedGiftCoins = (getLong("receivedGiftCoins") ?: 0L).coerceAtLeast(0L),
            vipTier = getString("vipTier") ?: UserEntity.VIP_NONE,
            lastDailyClaimAt = getLong("lastDailyClaimAt") ?: 0L,
            redeemedInviteCode = getString("redeemedInviteCode"),
            authProvider = getString("authProvider") ?: UserEntity.PROVIDER_GOOGLE,
            phoneNumber = getString("phoneNumber"),
            kokDisplayId = getString("kokDisplayId").orEmpty()
        )
    }

    fun DocumentSnapshot.toPublicUserEntity(): UserEntity? {
        if (!exists()) return null
        val uid = getString("userId")?.takeIf { it.isNotBlank() } ?: id
        val username = getString("username")?.takeIf { it.isNotBlank() } ?: return null
        return UserEntity(
            userId = uid,
            email = "",
            username = username,
            bio = getString("bio").orEmpty(),
            avatarUri = getString("avatarUri"),
            passwordHash = "",
            passwordSalt = "",
            onlineStatus = getString("onlineStatus") ?: UserEntity.STATUS_ONLINE,
            followersCount = (getLong("followersCount") ?: 0L).toInt(),
            followingCount = (getLong("followingCount") ?: 0L).toInt(),
            createdAt = readTimestampMillis("updatedAt"),
            coins = 0L,
            availableCoins = 0L,
            bonusCoins = 0L,
            sp = (getLong("sp") ?: 0L).coerceAtLeast(0L),
            userLevel = (getLong("userLevel") ?: 1L).toInt().coerceIn(1, KokEconomyCatalog.MAX_LEVEL),
            equippedMedals = getString("equippedMedals").orEmpty(),
            equippedFrame = getString("equippedFrame")?.takeIf { it.isNotBlank() },
            vipTier = getString("vipTier") ?: UserEntity.VIP_NONE,
            lastDailyClaimAt = 0L,
            redeemedInviteCode = null,
            authProvider = getString("authProvider") ?: UserEntity.PROVIDER_GOOGLE,
            phoneNumber = null,
            kokDisplayId = getString("kokDisplayId").orEmpty()
        )
    }

    fun DocumentSnapshot.toRoomEntity(): RoomEntity? {
        if (!exists()) return null
        val status = getString("status") ?: "LIVE"
        if (status != "LIVE") return null
        val rid = getString("roomId")?.takeIf { it.isNotBlank() } ?: id
        val name = getString("name")?.takeIf { it.isNotBlank() } ?: return null
        return RoomEntity(
            roomId = rid,
            name = name,
            description = getString("description").orEmpty(),
            category = getString("category") ?: RoomEntity.CATEGORY_POPULAR,
            topic = getString("topic") ?: "Social",
            coverUri = getString("coverUri") ?: RoomEntity.COVER_STUDIO,
            ownerId = getString("ownerId").orEmpty(),
            ownerName = getString("ownerName").orEmpty(),
            ownerAvatarUri = getString("ownerAvatarUri"),
            isPrivate = getBoolean("isPrivate") ?: false,
            passwordHash = getString("passwordHash"),
            passwordSalt = getString("passwordSalt"),
            onlineCount = (getLong("onlineCount") ?: 1L).toInt().coerceAtLeast(0),
            createdAt = readTimestampMillis("createdAt"),
            rocketCoins = getLong("rocketCoins") ?: 0L,
            rocketLevel = (getLong("rocketLevel") ?: 0L).toInt()
        )
    }

    fun DocumentSnapshot.toRoomMemberEntity(roomId: String): RoomMemberEntity? {
        if (!exists()) return null
        val uid = getString("userId")?.takeIf { it.isNotBlank() } ?: id
        val username = getString("username")?.takeIf { it.isNotBlank() } ?: return null
        return RoomMemberEntity(
            roomId = getString("roomId") ?: roomId,
            userId = uid,
            username = username,
            avatarUri = getString("avatarUri"),
            role = getString("role") ?: RoomMemberEntity.ROLE_MEMBER,
            isMutedBySelf = getBoolean("isMutedBySelf") ?: false,
            isMutedByHost = getBoolean("isMutedByHost") ?: false,
            isSpeaking = getBoolean("isSpeaking") ?: false,
            joinedAt = readTimestampMillis("joinedAt"),
            seatIndex = (getLong("seatIndex") ?: -1L).toInt(),
            vipTier = getString("vipTier") ?: UserEntity.VIP_NONE,
            kokDisplayId = getString("kokDisplayId").orEmpty(),
            userLevel = (getLong("userLevel") ?: 1L).toInt().coerceIn(1, KokEconomyCatalog.MAX_LEVEL),
            equippedFrame = getString("equippedFrame")?.takeIf { it.isNotBlank() },
            equippedMedals = getString("equippedMedals").orEmpty()
        )
    }

    fun DocumentSnapshot.toRoomChatMessageEntity(roomId: String): RoomChatMessageEntity? {
        if (!exists()) return null
        val text = getString("text") ?: return null
        return RoomChatMessageEntity(
            id = stableNumericId(id),
            roomId = getString("roomId") ?: roomId,
            senderId = getString("senderId").orEmpty(),
            senderName = getString("senderName").orEmpty(),
            text = text,
            timestamp = readTimestampMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toFriendRelationEntity(): FriendRelationEntity? {
        if (!exists()) return null
        val relId = getString("relationId") ?: id
        return FriendRelationEntity(
            relationId = relId,
            requesterId = getString("requesterId").orEmpty(),
            receiverId = getString("receiverId").orEmpty(),
            status = getString("status") ?: FriendRelationEntity.STATUS_PENDING,
            updatedAt = readTimestampMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toDirectMessageEntity(): DirectMessageEntity? {
        if (!exists()) return null
        return DirectMessageEntity(
            id = stableNumericId(id),
            conversationId = getString("conversationId").orEmpty(),
            senderId = getString("senderId").orEmpty(),
            receiverId = getString("receiverId").orEmpty(),
            text = getString("text").orEmpty(),
            imageUri = getString("imageUri"),
            isRead = getBoolean("isRead") ?: false,
            timestamp = readTimestampMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toNotificationEntity(): NotificationEntity? {
        if (!exists()) return null
        return NotificationEntity(
            id = stableNumericId(id),
            targetUserId = getString("targetUserId").orEmpty(),
            type = getString("type") ?: NotificationEntity.TYPE_ACCOUNT_UPDATE,
            title = getString("title").orEmpty(),
            body = getString("body").orEmpty(),
            referenceId = getString("referenceId"),
            isRead = getBoolean("isRead") ?: false,
            timestamp = readTimestampMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toWalletTransactionEntity(): WalletTransactionEntity? {
        if (!exists()) return null
        val title = getString("title").orEmpty()
        val amount = getLong("amount") ?: 0L
        val inferredType = getString("txType") ?: when {
            title.contains("Recharge", ignoreCase = true) || title.contains("Wallet Plan", ignoreCase = true) ->
                KokEconomyCatalog.TxType.RECHARGE
            title.contains("Sent", ignoreCase = true) -> KokEconomyCatalog.TxType.GIFT_SENT
            title.contains("Received", ignoreCase = true) -> KokEconomyCatalog.TxType.GIFT_RECEIVED
            title.contains("Milestone", ignoreCase = true) -> KokEconomyCatalog.TxType.LEVEL_REWARD
            title.contains("Invite", ignoreCase = true) || title.contains("Referral", ignoreCase = true) ->
                KokEconomyCatalog.TxType.REFERRAL_REWARD
            title.contains("VIP", ignoreCase = true) -> KokEconomyCatalog.TxType.VIP
            title.contains("Admin", ignoreCase = true) -> KokEconomyCatalog.TxType.ADMIN
            else -> KokEconomyCatalog.TxType.BONUS
        }
        return WalletTransactionEntity(
            id = stableNumericId(id),
            userId = getString("userId").orEmpty(),
            title = title,
            amount = amount,
            timestamp = readTimestampMillis("createdAt"),
            txId = getString("txId")?.takeIf { it.isNotBlank() } ?: id,
            txType = inferredType,
            status = getString("status") ?: KokEconomyCatalog.TxStatus.SUCCESS,
            senderId = getString("senderId").orEmpty(),
            receiverId = getString("receiverId").orEmpty(),
            paymentMethod = getString("paymentMethod").orEmpty()
        )
    }

    fun DocumentSnapshot.toPaymentOrderEntity(): PaymentOrderEntity? {
        if (!exists()) return null
        return PaymentOrderEntity(
            orderId = getString("orderId") ?: id,
            userId = getString("userId").orEmpty(),
            packageId = getString("packageId").orEmpty(),
            amountInr = (getLong("amountInr") ?: 0L).toInt(),
            coins = getLong("coins") ?: 0L,
            status = getString("status") ?: KokEconomyCatalog.TxStatus.PENDING,
            paymentMethod = getString("paymentMethod").orEmpty(),
            gatewayOrderId = getString("gatewayOrderId").orEmpty(),
            gatewayPaymentId = getString("gatewayPaymentId").orEmpty(),
            txId = getString("txId").orEmpty(),
            failureReason = getString("failureReason").orEmpty(),
            createdAt = readTimestampMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toGiftHistoryEntity(): GiftHistoryEntity? {
        if (!exists()) return null
        return GiftHistoryEntity(
            id = id,
            roomId = getString("roomId").orEmpty(),
            senderId = getString("senderId").orEmpty(),
            senderName = getString("senderName").orEmpty(),
            senderDisplayId = getString("senderKokDisplayId") ?: getString("senderDisplayId").orEmpty(),
            recipientId = getString("receiverId") ?: getString("recipientId").orEmpty(),
            recipientName = getString("receiverName") ?: getString("recipientName").orEmpty(),
            recipientDisplayId = getString("receiverKokDisplayId") ?: getString("recipientDisplayId").orEmpty(),
            giftId = getString("giftId").orEmpty(),
            giftName = getString("giftName").orEmpty(),
            quantity = (getLong("quantity") ?: 1L).toInt(),
            totalCoins = getLong("totalCoins") ?: 0L,
            spEarned = getLong("spAwarded") ?: getLong("spEarned") ?: 0L,
            status = getString("status") ?: KokEconomyCatalog.TxStatus.SUCCESS,
            createdAt = readTimestampMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toEconomyConfig(): KokEconomyCatalog.EconomyConfig {
        if (!exists()) return KokEconomyCatalog.EconomyConfig()
        val rawPacks = get("rechargePackages") as? List<*>
        val parsedPacks = rawPacks?.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            val priceInr = (map["priceInr"] as? Number)?.toInt() ?: return@mapNotNull null
            val coins = (map["coins"] as? Number)?.toLong() ?: return@mapNotNull null
            if (priceInr <= 0 || coins <= 0L) return@mapNotNull null
            KokEconomyCatalog.RechargePackage(
                id = id,
                priceInr = priceInr,
                coins = coins,
                label = (map["label"] as? String)?.takeIf { it.isNotBlank() } ?: "Pack ₹$priceInr",
                tag = (map["tag"] as? String)?.takeIf { it.isNotBlank() },
                enabled = map["enabled"] as? Boolean ?: true
            )
        }?.takeIf { it.isNotEmpty() } ?: KokEconomyCatalog.defaultRechargePackages

        val rawGiftPrices = get("giftPriceOverrides") as? Map<*, *>
        val giftOverrides = rawGiftPrices?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val price = (v as? Number)?.toLong() ?: return@mapNotNull null
            key to price
        }?.toMap() ?: emptyMap()

        val rawLevelBonuses = get("levelBonusOverrides") as? Map<*, *>
        val levelOverrides = rawLevelBonuses?.entries?.mapNotNull { (k, v) ->
            val lvl = k?.toString()?.toIntOrNull() ?: return@mapNotNull null
            val bonus = (v as? Number)?.toLong() ?: return@mapNotNull null
            lvl to bonus
        }?.toMap() ?: emptyMap()

        return KokEconomyCatalog.EconomyConfig(
            rechargePackages = parsedPacks,
            giftPriceOverrides = giftOverrides,
            dailyBonusCoins = (getLong("dailyBonusCoins") ?: KokEconomyCatalog.DEFAULT_DAILY_BONUS).coerceAtLeast(0L),
            welcomeBonusCoins = (getLong("welcomeBonusCoins") ?: KokEconomyCatalog.DEFAULT_WELCOME_BONUS).coerceAtLeast(0L),
            referralRewardCoins = (getLong("referralRewardCoins") ?: KokEconomyCatalog.DEFAULT_REFERRAL_REWARD).coerceAtLeast(0L),
            levelBonusOverrides = levelOverrides
        )
    }

    fun DocumentSnapshot.toGreedyBetHistoryEntity(): GreedyBetHistoryEntity? {
        if (!exists()) return null
        return GreedyBetHistoryEntity(
            id = stableNumericId(id),
            userId = getString("userId").orEmpty(),
            roomId = getString("roomId").orEmpty(),
            gameName = getString("gameName").orEmpty(),
            winningOption = getString("winningOption").orEmpty(),
            winningMultiplier = (getLong("winningMultiplier") ?: 1L).toInt(),
            betsSummary = getString("betsSummary").orEmpty(),
            totalBetCoins = getLong("totalBetCoins") ?: 0L,
            payoutCoins = getLong("payoutCoins") ?: 0L,
            timestamp = readTimestampMillis("createdAt")
        )
    }

    fun userCreateMap(
        uid: String,
        kokDisplayId: String,
        username: String,
        bio: String,
        avatarUri: String?,
        email: String,
        phoneNumber: String?,
        authProvider: String,
        availableCoins: Long,
        bonusCoins: Long,
        vipTier: String
    ): Map<String, Any> {
        val total = (availableCoins + bonusCoins).coerceAtLeast(0L)
        return mapOf(
            "userId" to uid,
            "kokDisplayId" to kokDisplayId,
            "username" to username.take(40),
            "bio" to bio.take(240),
            "avatarUri" to avatarUri?.take(1024),
            "email" to email.take(160),
            "phoneNumber" to phoneNumber?.take(32),
            "onlineStatus" to UserEntity.STATUS_ONLINE,
            "followersCount" to 0L,
            "followingCount" to 0L,
            "coins" to total,
            "availableCoins" to availableCoins,
            "bonusCoins" to bonusCoins,
            "sp" to 0L,
            "userLevel" to 1L,
            "claimedMilestoneLevels" to "",
            "unlockedMedals" to if (vipTier == UserEntity.VIP_SVIP) "medal_svip_sovereign" else "",
            "equippedMedals" to if (vipTier == UserEntity.VIP_SVIP) "medal_svip_sovereign" else "",
            "unlockedFrames" to if (vipTier == UserEntity.VIP_SVIP) "frame_svip_gold" else "",
            "equippedFrame" to if (vipTier == UserEntity.VIP_SVIP) "frame_svip_gold" else null,
            "sentGiftCoins" to 0L,
            "receivedGiftCoins" to 0L,
            "vipTier" to vipTier,
            "lastDailyClaimAt" to 0L,
            "authProvider" to authProvider,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun publicUserMap(user: UserEntity): Map<String, Any> {
        return mapOf(
            "userId" to user.userId,
            "kokDisplayId" to user.displayIdBadge(),
            "username" to user.username.take(40),
            "usernameLower" to user.username.trim().lowercase(Locale.US).take(40),
            "bio" to user.bio.take(240),
            "avatarUri" to user.avatarUri?.take(1024),
            "onlineStatus" to user.onlineStatus,
            "followersCount" to user.followersCount.toLong(),
            "followingCount" to user.followingCount.toLong(),
            "sp" to user.sp,
            "userLevel" to user.computedLevel().toLong(),
            "equippedFrame" to user.equippedFrame,
            "equippedMedals" to user.equippedMedals,
            "vipTier" to user.vipTier,
            "authProvider" to user.authProvider,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }
}
