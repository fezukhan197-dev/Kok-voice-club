package com.example.data.remote

import android.content.Context
import com.example.R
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
import com.example.data.remote.FirestoreModels.toDirectMessageEntity
import com.example.data.remote.FirestoreModels.toEconomyConfig
import com.example.data.remote.FirestoreModels.toFriendRelationEntity
import com.example.data.remote.FirestoreModels.toGiftHistoryEntity
import com.example.data.remote.FirestoreModels.toGreedyBetHistoryEntity
import com.example.data.remote.FirestoreModels.toNotificationEntity
import com.example.data.remote.FirestoreModels.toPaymentOrderEntity
import com.example.data.remote.FirestoreModels.toPublicUserEntity
import com.example.data.remote.FirestoreModels.toRoomChatMessageEntity
import com.example.data.remote.FirestoreModels.toRoomEntity
import com.example.data.remote.FirestoreModels.toRoomMemberEntity
import com.example.data.remote.FirestoreModels.toUserEntity
import com.example.data.remote.FirestoreModels.toWalletTransactionEntity
import com.example.util.SecurityHelper
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.math.BigInteger
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class FirestoreSyncDataSource(context: Context) {
    val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    val walletPaymentClient = WalletPaymentClient()
    val notifDocIdsByNumericId = ConcurrentHashMap<Long, String>()

    fun generateUniqueTxId(prefix: String = "KOKTX"): String {
        val randomPart = UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.US)
        return "${prefix}_$randomPart"
    }

    suspend fun getEconomyConfig(): KokEconomyCatalog.EconomyConfig {
        return runCatching {
            db.collection("app_config").document("economy").get().await().toEconomyConfig()
        }.getOrElse { KokEconomyCatalog.EconomyConfig() }
    }

    fun observeEconomyConfig(): Flow<KokEconomyCatalog.EconomyConfig> = callbackFlow {
        val reg = db.collection("app_config").document("economy")
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.toEconomyConfig() ?: KokEconomyCatalog.EconomyConfig())
            }
        awaitClose { reg.remove() }
    }

    fun observePaymentOrders(uid: String): Flow<List<PaymentOrderEntity>> = callbackFlow {
        val reg = db.collection("payment_orders")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val orders = snap?.documents.orEmpty()
                    .mapNotNull { it.toPaymentOrderEntity() }
                    .sortedByDescending { it.createdAt }
                    .take(50)
                trySend(orders)
            }
        awaitClose { reg.remove() }
    }

    fun observeGiftHistory(uid: String): Flow<List<GiftHistoryEntity>> = callbackFlow {
        val reg = db.collection("gift_history")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toGiftHistoryEntity() }
                    .sortedByDescending { it.createdAt }
                    .take(100)
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun ensureUserProfile(
        fbUser: FirebaseUser,
        preferredName: String? = null
    ): Result<UserEntity> = runCatching {
        val uid = fbUser.uid
        val isOwnerEmail = fbUser.email?.trim().orEmpty().equals(UserEntity.MASTER_ADMIN_EMAIL, ignoreCase = true) && fbUser.isEmailVerified
        val provider = if (!fbUser.phoneNumber.isNullOrBlank() && fbUser.email.isNullOrBlank()) {
            UserEntity.PROVIDER_PHONE
        } else {
            UserEntity.PROVIDER_GOOGLE
        }
        val cleanEmail = fbUser.email?.trim()?.lowercase(Locale.US).orEmpty()
        val rawName = preferredName?.trim()?.takeIf { it.length >= 2 }
            ?: fbUser.displayName?.trim()?.takeIf { it.length >= 2 }
            ?: cleanEmail.substringBefore("@").takeIf { it.length >= 2 }
            ?: fbUser.phoneNumber?.takeLast(6)?.let { "KOK_$it" }
            ?: "KOK_${uid.take(6)}"
        val displayName = rawName.take(40)
        val avatarUrl = fbUser.photoUrl?.toString()
        val economy = getEconomyConfig()
        val userRef = db.collection("users").document(uid)
        val publicRef = db.collection("public_users").document(uid)

        var createdNewUser = false
        val syncedUser = db.runTransaction { tx ->
            val snap = tx.get(userRef)
            val existing = snap.toUserEntity()
            if (existing != null) {
                val upgradedVip = if (isOwnerEmail) UserEntity.VIP_SVIP else existing.vipTier
                val resolvedEmail = existing.email.ifBlank { cleanEmail }
                val updatedAvail = if (isOwnerEmail && existing.coins < UserEntity.OWNER_INITIAL_COINS) {
                    (UserEntity.OWNER_INITIAL_COINS - existing.bonusCoins).coerceAtLeast(0L)
                } else {
                    existing.availableCoins
                }
                val upgradedCoins = updatedAvail + existing.bonusCoins
                val unlockedFrames = if (isOwnerEmail) {
                    KokEconomyCatalog.encodeIdList(existing.unlockedFrameList() + "frame_svip_gold")
                } else {
                    existing.unlockedFrames
                }
                val unlockedMedals = if (isOwnerEmail) {
                    KokEconomyCatalog.encodeIdList(existing.unlockedMedalList() + "medal_svip_sovereign")
                } else {
                    existing.unlockedMedals
                }
                val updates = mutableMapOf<String, Any>(
                    "onlineStatus" to UserEntity.STATUS_ONLINE,
                    "availableCoins" to updatedAvail,
                    "bonusCoins" to existing.bonusCoins,
                    "coins" to upgradedCoins,
                    "userLevel" to existing.computedLevel().toLong(),
                    "unlockedFrames" to unlockedFrames,
                    "unlockedMedals" to unlockedMedals,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (upgradedVip != existing.vipTier) updates["vipTier"] = upgradedVip
                if (resolvedEmail != existing.email) updates["email"] = resolvedEmail
                tx.update(userRef, updates)

                val updated = existing.copy(
                    onlineStatus = UserEntity.STATUS_ONLINE,
                    coins = upgradedCoins,
                    availableCoins = updatedAvail,
                    userLevel = existing.computedLevel(),
                    unlockedFrames = unlockedFrames,
                    unlockedMedals = unlockedMedals,
                    vipTier = upgradedVip,
                    email = resolvedEmail
                )
                tx.set(publicRef, FirestoreModels.publicUserMap(updated))
                updated
            } else {
                createdNewUser = true
                val displayId = SecurityHelper.generateUniqueUserId()
                val startAvail = if (isOwnerEmail) UserEntity.OWNER_INITIAL_COINS else 0L
                val startBonus = if (isOwnerEmail) 0L else economy.welcomeBonusCoins.coerceAtLeast(0L)
                val startCoins = startAvail + startBonus
                val startVip = if (isOwnerEmail) UserEntity.VIP_SVIP else UserEntity.VIP_NONE
                val startBio = if (isOwnerEmail) {
                    "KOK Voice Chat Owner & Master Admin"
                } else {
                    "Hey! I'm hanging out on KOK VOICE CHAT."
                }
                val createMap = FirestoreModels.userCreateMap(
                    uid = uid,
                    kokDisplayId = displayId,
                    username = displayName,
                    bio = startBio,
                    avatarUri = avatarUrl,
                    email = cleanEmail,
                    phoneNumber = fbUser.phoneNumber,
                    authProvider = provider,
                    availableCoins = startAvail,
                    bonusCoins = startBonus,
                    vipTier = startVip
                )
                tx.set(userRef, createMap)
                val created = UserEntity(
                    userId = uid,
                    email = cleanEmail,
                    username = displayName,
                    bio = startBio,
                    avatarUri = avatarUrl,
                    passwordHash = "",
                    passwordSalt = "",
                    onlineStatus = UserEntity.STATUS_ONLINE,
                    coins = startCoins,
                    availableCoins = startAvail,
                    bonusCoins = startBonus,
                    sp = 0L,
                    userLevel = 1,
                    unlockedMedals = if (isOwnerEmail) "medal_svip_sovereign" else "",
                    equippedMedals = if (isOwnerEmail) "medal_svip_sovereign" else "",
                    unlockedFrames = if (isOwnerEmail) "frame_svip_gold" else "",
                    equippedFrame = if (isOwnerEmail) "frame_svip_gold" else null,
                    vipTier = startVip,
                    authProvider = provider,
                    phoneNumber = fbUser.phoneNumber,
                    kokDisplayId = displayId
                )
                tx.set(publicRef, FirestoreModels.publicUserMap(created))
                created
            }
        }.await()

        if (createdNewUser) {
            runCatching {
                val txId = generateUniqueTxId("WLC")
                val txTitle = if (isOwnerEmail) {
                    "Owner Master Account"
                } else {
                    "New User Welcome Bonus"
                }
                db.collection("users").document(uid)
                    .collection("wallet_transactions")
                    .add(
                        mapOf(
                            "userId" to uid,
                            "txId" to txId,
                            "txType" to KokEconomyCatalog.TxType.BONUS,
                            "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                            "senderId" to "SYSTEM",
                            "receiverId" to syncedUser.displayIdBadge(),
                            "paymentMethod" to "WELCOME_BONUS",
                            "title" to txTitle,
                            "amount" to syncedUser.coins,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                db.collection("users").document(uid)
                    .collection("notifications")
                    .add(
                        mapOf(
                            "targetUserId" to uid,
                            "senderId" to uid,
                            "type" to NotificationEntity.TYPE_ACCOUNT_UPDATE,
                            "title" to if (isOwnerEmail) "Owner Account Ready" else "Welcome Bonus Credited!",
                            "body" to "Your KOK ID is ${syncedUser.displayIdBadge()}. Enjoy live voice chat!",
                            "referenceId" to uid,
                            "isRead" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
        syncedUser
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    fun observeCurrentUser(uid: String): Flow<UserEntity?> = callbackFlow {
        val path = "users/$uid"
        val reg = db.collection("users").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toUserEntity())
            }
        awaitClose { reg.remove() }
    }

    fun observePublicUser(targetUserId: String): Flow<UserEntity?> = callbackFlow {
        val path = "public_users/$targetUserId"
        val reg = db.collection("public_users").document(targetUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toPublicUserEntity())
            }
        awaitClose { reg.remove() }
    }

    fun observeOtherPublicUsers(excludeUid: String): Flow<List<UserEntity>> = callbackFlow {
        val reg = db.collection("public_users")
            .whereGreaterThan("userId", "")
            .limit(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "public_users")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toPublicUserEntity() }
                    .filter { it.userId != excludeUid }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun searchPublicUsers(query: String, excludeUid: String): Flow<List<UserEntity>> =
        observeOtherPublicUsers(excludeUid).map { users ->
            val q = query.trim().lowercase(Locale.US)
            if (q.isEmpty()) users
            else users.filter {
                it.userId.lowercase(Locale.US).contains(q) ||
                    it.kokDisplayId.lowercase(Locale.US).contains(q) ||
                    it.username.lowercase(Locale.US).contains(q)
            }.take(25)
        }

    fun observeLiveRooms(): Flow<List<RoomEntity>> = callbackFlow {
        val reg = db.collection("rooms")
            .whereEqualTo("status", "LIVE")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "rooms")
                    return@addSnapshotListener
                }
                val rooms = snap?.documents.orEmpty()
                    .mapNotNull { it.toRoomEntity() }
                    .sortedWith(
                        compareByDescending<RoomEntity> { it.onlineCount }
                            .thenByDescending { it.createdAt }
                    )
                trySend(rooms)
            }
        awaitClose { reg.remove() }
    }

    fun observeRoom(roomId: String): Flow<RoomEntity?> = callbackFlow {
        val path = "rooms/$roomId"
        val reg = db.collection("rooms").document(roomId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toRoomEntity())
            }
        awaitClose { reg.remove() }
    }

    fun observeRoomMembers(roomId: String): Flow<List<RoomMemberEntity>> = callbackFlow {
        val path = "rooms/$roomId/members"
        val reg = db.collection("rooms").document(roomId).collection("members")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val members = snap?.documents.orEmpty()
                    .mapNotNull { it.toRoomMemberEntity(roomId) }
                    .distinctBy { it.userId }
                    .sortedWith(compareBy<RoomMemberEntity> { it.seatIndex }.thenBy { it.joinedAt })
                trySend(members)
            }
        awaitClose { reg.remove() }
    }

    fun observeRoomMessages(roomId: String): Flow<List<RoomChatMessageEntity>> = callbackFlow {
        val path = "rooms/$roomId/messages"
        val reg = db.collection("rooms").document(roomId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toRoomChatMessageEntity(roomId) }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeFriendRelations(uid: String): Flow<List<FriendRelationEntity>> = callbackFlow {
        val reg = db.collection("friend_relations")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toFriendRelationEntity() }
                    .sortedByDescending { it.updatedAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeDirectMessages(uid: String): Flow<List<DirectMessageEntity>> = callbackFlow {
        val reg = db.collection("direct_messages")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toDirectMessageEntity() }
                    .sortedByDescending { it.timestamp }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeNotifications(uid: String): Flow<List<NotificationEntity>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val docs = snap?.documents.orEmpty()
                val mapped = docs.mapNotNull { doc ->
                    doc.toNotificationEntity()?.also { entity ->
                        notifDocIdsByNumericId[entity.id] = doc.id
                    }
                }
                trySend(mapped)
            }
        awaitClose { reg.remove() }
    }

    fun observeWalletTransactions(uid: String): Flow<List<WalletTransactionEntity>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("wallet_transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents.orEmpty().mapNotNull { it.toWalletTransactionEntity() })
            }
        awaitClose { reg.remove() }
    }

    fun observeGreedyBetHistory(uid: String): Flow<List<GreedyBetHistoryEntity>> = callbackFlow {
        val reg = db.collection("greedy_bet_history")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toGreedyBetHistoryEntity() }
                    .sortedByDescending { it.timestamp }
                    .take(50)
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun getUser(uid: String): UserEntity? {
        val snap = db.collection("users").document(uid).get().await()
        return snap.toUserEntity()
    }

    suspend fun findPublicUserByIdOrDisplayId(idOrBadge: String): UserEntity? {
        val trimmed = idOrBadge.trim()
        if (trimmed.isEmpty()) return null
        val direct = db.collection("public_users").document(trimmed).get().await()
        direct.toPublicUserEntity()?.let { return it }
        val byBadge = db.collection("public_users")
            .whereEqualTo("kokDisplayId", trimmed)
            .limit(1)
            .get()
            .await()
        return byBadge.documents.firstOrNull()?.toPublicUserEntity()
    }

    suspend fun updateProfile(uid: String, username: String, bio: String, avatarUri: String?): Result<Unit> = runCatching {
        val cleanName = username.trim()
        if (cleanName.length < 2) throw IllegalArgumentException("Username must be at least 2 characters.")
        val cleanBio = bio.trim().take(240)
        val userRef = db.collection("users").document(uid)
        val publicRef = db.collection("public_users").document(uid)
        db.runTransaction { tx ->
            val current = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            val updates = mutableMapOf<String, Any>(
                "username" to cleanName.take(40),
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarUri != null) updates["avatarUri"] = avatarUri.take(1024)
            tx.update(userRef, updates)
            val updated = current.copy(username = cleanName.take(40), bio = cleanBio, avatarUri = avatarUri ?: current.avatarUri)
            tx.set(publicRef, FirestoreModels.publicUserMap(updated))
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    suspend fun updateOnlineStatus(uid: String, status: String) {
        if (status !in setOf(UserEntity.STATUS_ONLINE, UserEntity.STATUS_BUSY, UserEntity.STATUS_OFFLINE)) return
        runCatching {
            val batch = db.batch()
            batch.update(db.collection("users").document(uid), mapOf("onlineStatus" to status, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(db.collection("public_users").document(uid), mapOf("onlineStatus" to status, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
        }
    }

    /**
     * Daily Bonus credits bonusCoins ONLY (0 SP). Amount is dynamically configurable via app_config/economy.
     */
    suspend fun claimDailyWalletBonus(uid: String): Result<Long> = runCatching {
        val economy = getEconomyConfig()
        val bonus = economy.dailyBonusCoins.coerceAtLeast(1L)
        val now = System.currentTimeMillis()
        val cooldownMs = 24L * 60 * 60 * 1000L
        val userRef = db.collection("users").document(uid)
        val txId = generateUniqueTxId("DAILY")
        val txRef = userRef.collection("wallet_transactions").document()
        db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            val elapsed = now - user.lastDailyClaimAt
            if (user.lastDailyClaimAt > 0L && elapsed < cooldownMs) {
                val hoursLeft = ((cooldownMs - elapsed) / 3_600_000L).coerceAtLeast(1L)
                throw IllegalStateException("Daily bonus available again in ${hoursLeft}h.")
            }
            val nextBonus = clampAddCoins(user.bonusCoins, bonus)
            val nextTotal = clampAddCoins(user.availableCoins, nextBonus)
            tx.update(
                userRef,
                mapOf(
                    "bonusCoins" to nextBonus,
                    "coins" to nextTotal,
                    "lastDailyClaimAt" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txId" to txId,
                    "txType" to KokEconomyCatalog.TxType.BONUS,
                    "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                    "senderId" to "SYSTEM",
                    "receiverId" to user.displayIdBadge(),
                    "paymentMethod" to "DAILY_BONUS",
                    "title" to "Daily Bonus Reward (0 SP)",
                    "amount" to bonus,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        bonus
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    /**
     * Referral / Invite code rewards bonusCoins ONLY (0 SP) with strict anti-self & duplicate checks.
     */
    suspend fun redeemInviteCode(uid: String, rawCode: String): Result<Long> = runCatching {
        val normalized = rawCode.trim().uppercase(Locale.US)
        val targetBadge = normalized.removePrefix("KOK-")
        if (targetBadge.length < 6) throw IllegalArgumentException("Enter a valid invite code (e.g. KOK-12345678).")
        val inviter = findPublicUserByIdOrDisplayId(targetBadge)
        if (inviter?.userId == uid) throw IllegalArgumentException("You cannot apply your own invite code.")
        val economy = getEconomyConfig()
        val canonicalCode = "KOK-$targetBadge"
        val reward = economy.referralRewardCoins.coerceAtLeast(1L)
        val userRef = db.collection("users").document(uid)
        val txId = generateUniqueTxId("REF")
        val txRef = userRef.collection("wallet_transactions").document()
        val caller = db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            if (!user.redeemedInviteCode.isNullOrBlank()) {
                throw IllegalStateException("You already applied invite code ${user.redeemedInviteCode}.")
            }
            if (targetBadge == user.displayIdBadge()) {
                throw IllegalArgumentException("You cannot apply your own invite code.")
            }
            val nextBonus = clampAddCoins(user.bonusCoins, reward)
            val nextTotal = clampAddCoins(user.availableCoins, nextBonus)
            tx.update(
                userRef,
                mapOf(
                    "redeemedInviteCode" to canonicalCode,
                    "bonusCoins" to nextBonus,
                    "coins" to nextTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txId" to txId,
                    "txType" to KokEconomyCatalog.TxType.REFERRAL_REWARD,
                    "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                    "senderId" to targetBadge,
                    "receiverId" to user.displayIdBadge(),
                    "paymentMethod" to "REFERRAL_CODE",
                    "title" to "Referral Bonus ($canonicalCode)",
                    "amount" to reward,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            user
        }.await()

        if (inviter != null && inviter.userId != uid) {
            runCatching {
                db.collection("users").document(inviter.userId).collection("notifications").add(
                    mapOf(
                        "targetUserId" to inviter.userId,
                        "senderId" to uid,
                        "type" to NotificationEntity.TYPE_ACCOUNT_UPDATE,
                        "title" to "Referral Code Redeemed!",
                        "body" to "${caller.username} (ID: ${caller.displayIdBadge()}) joined using $canonicalCode.",
                        "referenceId" to uid,
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        reward
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    /**
     * Claim one-time Level Milestone Reward (Levels 10, 20, 30, 40, 50, 60, 70, 80, 90, 100).
     * Awards bonusCoins (0 SP!), permanent medal, and permanent frame. Duplicate claim impossible.
     */
    suspend fun claimLevelMilestoneReward(
        uid: String,
        level: Int,
        activeRoomId: String? = null
    ): Result<KokEconomyCatalog.LevelMilestoneReward> = runCatching {
        val milestone = KokEconomyCatalog.milestoneForLevel(level)
            ?: throw IllegalArgumentException("No milestone reward configured for Level $level.")
        val economy = getEconomyConfig()
        val bonusAmount = economy.bonusForMilestone(level).coerceAtLeast(milestone.bonusCoins)
        val userRef = db.collection("users").document(uid)
        val publicRef = db.collection("public_users").document(uid)
        val txRef = userRef.collection("wallet_transactions").document()
        val notifRef = userRef.collection("notifications").document()
        val txId = generateUniqueTxId("LVL$level")

        val updatedUser = db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            if (user.sp < milestone.requiredSp) {
                throw IllegalStateException(
                    "Reach Level ${milestone.level} (${milestone.requiredSp} SP) to unlock this reward."
                )
            }
            val claimed = user.claimedMilestoneSet()
            if (level in claimed) {
                throw IllegalStateException("Level $level milestone reward has already been claimed.")
            }

            val nextClaimed = KokEconomyCatalog.encodeIdList((claimed + level).sorted().map { it.toString() })
            val nextMedals = KokEconomyCatalog.encodeIdList(user.unlockedMedalList() + milestone.medalId)
            val nextEquippedMedals = if (user.equippedMedalList().size < KokEconomyCatalog.MAX_EQUIPPED_MEDALS) {
                KokEconomyCatalog.encodeIdList(user.equippedMedalList() + milestone.medalId)
            } else {
                user.equippedMedals
            }
            val nextFrames = KokEconomyCatalog.encodeIdList(user.unlockedFrameList() + milestone.frameId)
            val nextEquippedFrame = user.equippedFrame ?: milestone.frameId
            val nextBonus = clampAddCoins(user.bonusCoins, bonusAmount)
            val nextTotal = clampAddCoins(user.availableCoins, nextBonus)
            val computedLv = KokEconomyCatalog.calculateLevel(user.sp)

            tx.update(
                userRef,
                mapOf(
                    "bonusCoins" to nextBonus,
                    "coins" to nextTotal,
                    "userLevel" to computedLv.toLong(),
                    "claimedMilestoneLevels" to nextClaimed,
                    "unlockedMedals" to nextMedals,
                    "equippedMedals" to nextEquippedMedals,
                    "unlockedFrames" to nextFrames,
                    "equippedFrame" to nextEquippedFrame,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val updated = user.copy(
                bonusCoins = nextBonus,
                coins = nextTotal,
                userLevel = computedLv,
                claimedMilestoneLevels = nextClaimed,
                unlockedMedals = nextMedals,
                equippedMedals = nextEquippedMedals,
                unlockedFrames = nextFrames,
                equippedFrame = nextEquippedFrame
            )
            tx.set(publicRef, FirestoreModels.publicUserMap(updated))
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txId" to txId,
                    "txType" to KokEconomyCatalog.TxType.LEVEL_REWARD,
                    "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                    "senderId" to "SYSTEM",
                    "receiverId" to user.displayIdBadge(),
                    "paymentMethod" to "LEVEL_${milestone.level}_MILESTONE",
                    "title" to "Level ${milestone.level} Milestone: ${milestone.medalName}",
                    "amount" to bonusAmount,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                notifRef,
                mapOf(
                    "targetUserId" to uid,
                    "senderId" to uid,
                    "type" to NotificationEntity.TYPE_ACCOUNT_UPDATE,
                    "title" to "Level ${milestone.level} Milestone Unlocked!",
                    "body" to "Claimed +$bonusAmount bonus coins, ${milestone.medalName} medal & ${milestone.frameName}!",
                    "referenceId" to milestone.frameId,
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            updated
        }.await()

        if (!activeRoomId.isNullOrBlank()) {
            runCatching {
                db.collection("rooms").document(activeRoomId)
                    .collection("members").document(uid)
                    .update(
                        mapOf(
                            "userLevel" to updatedUser.computedLevel().toLong(),
                            "equippedFrame" to (updatedUser.equippedFrame ?: ""),
                            "equippedMedals" to updatedUser.equippedMedals,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }

        milestone.copy(bonusCoins = bonusAmount)
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    /**
     * Equip or swap avatar frame & up to 3 unlocked medals, persisting across profile & live voice rooms.
     */
    suspend fun updateEquippedCosmetics(
        uid: String,
        equippedFrame: String?,
        equippedMedals: List<String>,
        activeRoomId: String? = null
    ): Result<Unit> = runCatching {
        val userRef = db.collection("users").document(uid)
        val publicRef = db.collection("public_users").document(uid)
        val cleanMedals = equippedMedals.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            .take(KokEconomyCatalog.MAX_EQUIPPED_MEDALS)

        val updatedUser = db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            val unlockedFrames = user.unlockedFrameList().toSet()
            val unlockedMedals = user.unlockedMedalList().toSet()

            val targetFrame = equippedFrame?.trim()?.takeIf { it.isNotBlank() }
            if (targetFrame != null && targetFrame !in unlockedFrames) {
                throw IllegalStateException("Unlock this frame first before equipping.")
            }
            if (cleanMedals.any { it !in unlockedMedals }) {
                throw IllegalStateException("You can only equip unlocked medals.")
            }

            val medalsCsv = KokEconomyCatalog.encodeIdList(cleanMedals)
            val updates = mutableMapOf<String, Any>(
                "equippedMedals" to medalsCsv,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetFrame != null) {
                updates["equippedFrame"] = targetFrame
            } else {
                updates["equippedFrame"] = FieldValue.delete()
            }
            tx.update(userRef, updates)

            val updated = user.copy(equippedFrame = targetFrame, equippedMedals = medalsCsv)
            tx.set(publicRef, FirestoreModels.publicUserMap(updated))
            updated
        }.await()

        if (!activeRoomId.isNullOrBlank()) {
            runCatching {
                val memberUpdates = mutableMapOf<String, Any>(
                    "equippedMedals" to updatedUser.equippedMedals,
                    "userLevel" to updatedUser.computedLevel().toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updatedUser.equippedFrame?.let { memberUpdates["equippedFrame"] = it }
                db.collection("rooms").document(activeRoomId)
                    .collection("members").document(uid)
                    .update(memberUpdates)
                    .await()
            }
        }
        Unit
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    suspend fun createRechargeOrder(
        idToken: String,
        packageId: String,
        paymentMethod: String
    ): Result<RechargeOrderCreationResult> {
        return walletPaymentClient.createRechargeOrder(
            packageId = packageId,
            paymentMethod = paymentMethod,
            firebaseIdToken = idToken
        )
    }

    suspend fun verifyRechargePayment(
        idToken: String,
        orderId: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String,
        upiReference: String
    ): Result<RechargePaymentVerificationResult> {
        return walletPaymentClient.verifyRechargePayment(
            orderId = orderId,
            gatewayOrderId = gatewayOrderId,
            gatewayPaymentId = gatewayPaymentId,
            gatewaySignature = gatewaySignature,
            upiReference = upiReference,
            firebaseIdToken = idToken
        )
    }

    /**
     * Records a local PENDING payment intent ONLY if backend payment server is unconfigured,
     * never faking coins or SP on the client.
     */
    suspend fun recordPendingUnconfiguredOrder(
        uid: String,
        pack: KokEconomyCatalog.RechargePackage,
        paymentMethod: String,
        reason: String
    ): Result<String> = runCatching {
        val user = getUser(uid) ?: throw IllegalStateException("User not found.")
        val orderId = generateUniqueTxId("ORD")
        val txId = generateUniqueTxId("RCH")
        db.collection("payment_orders").document(orderId).set(
            mapOf(
                "orderId" to orderId,
                "userId" to uid,
                "kokDisplayId" to user.displayIdBadge(),
                "packageId" to pack.id,
                "amountInr" to pack.priceInr.toLong(),
                "coins" to pack.coins,
                "status" to KokEconomyCatalog.TxStatus.PENDING,
                "paymentMethod" to paymentMethod.take(40),
                "gatewayOrderId" to "",
                "gatewayPaymentId" to "",
                "txId" to txId,
                "failureReason" to reason.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("users").document(uid).collection("wallet_transactions").add(
            mapOf(
                "userId" to uid,
                "txId" to txId,
                "txType" to KokEconomyCatalog.TxType.RECHARGE,
                "status" to KokEconomyCatalog.TxStatus.PENDING,
                "senderId" to user.displayIdBadge(),
                "receiverId" to "KOK_TREASURY",
                "paymentMethod" to paymentMethod.take(40),
                "title" to "Recharge ₹${pack.priceInr} (Awaiting Payment Verification)",
                "amount" to pack.coins,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        orderId
    }

    suspend fun purchaseVipTier(uid: String, targetTier: String, costCoins: Long): Result<String> = runCatching {
        if (targetTier !in setOf(UserEntity.VIP_GOLD, UserEntity.VIP_SVIP)) {
            throw IllegalArgumentException("Invalid VIP tier.")
        }
        val userRef = db.collection("users").document(uid)
        val publicRef = db.collection("public_users").document(uid)
        val txRef = userRef.collection("wallet_transactions").document()
        val notifRef = userRef.collection("notifications").document()
        val txId = generateUniqueTxId("VIP")
        db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            if (user.vipTier == targetTier) throw IllegalStateException("You already have $targetTier active!")
            if (user.coins < costCoins) throw IllegalStateException("Not enough coins!")
            val (nextAvail, nextBonus) = KokEconomyCatalog.splitCoinDeduction(user.availableCoins, user.bonusCoins, costCoins)
            val nextTotal = nextAvail + nextBonus
            val tierMedal = if (targetTier == UserEntity.VIP_SVIP) "medal_svip_sovereign" else "medal_vip_guardian"
            val tierFrame = if (targetTier == UserEntity.VIP_SVIP) "frame_svip_gold" else "frame_vip_violet"
            val nextMedals = KokEconomyCatalog.encodeIdList(user.unlockedMedalList() + tierMedal)
            val nextFrames = KokEconomyCatalog.encodeIdList(user.unlockedFrameList() + tierFrame)
            tx.update(
                userRef,
                mapOf(
                    "availableCoins" to nextAvail,
                    "bonusCoins" to nextBonus,
                    "coins" to nextTotal,
                    "vipTier" to targetTier,
                    "unlockedMedals" to nextMedals,
                    "unlockedFrames" to nextFrames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                publicRef,
                FirestoreModels.publicUserMap(
                    user.copy(vipTier = targetTier, unlockedMedals = nextMedals, unlockedFrames = nextFrames)
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txId" to txId,
                    "txType" to KokEconomyCatalog.TxType.VIP,
                    "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                    "senderId" to user.displayIdBadge(),
                    "receiverId" to "KOK_VIP",
                    "paymentMethod" to "COIN_WALLET",
                    "title" to "Activated $targetTier Membership",
                    "amount" to -costCoins,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                notifRef,
                mapOf(
                    "targetUserId" to uid,
                    "senderId" to uid,
                    "type" to NotificationEntity.TYPE_ACCOUNT_UPDATE,
                    "title" to "$targetTier Activated!",
                    "body" to "Unlocked $targetTier badge, VIP medal & VIP avatar frame!",
                    "referenceId" to tierFrame,
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        targetTier
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    suspend fun grantGameRewardCoins(uid: String, rewardTitle: String, coinsWon: Long): Result<Long> = runCatching {
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("wallet_transactions").document()
        val txId = generateUniqueTxId("GAME")
        db.runTransaction { tx ->
            val user = tx.get(userRef).toUserEntity() ?: throw IllegalStateException("User not found.")
            val nextBonus = clampAddCoins(user.bonusCoins, coinsWon)
            val nextTotal = clampAddCoins(user.availableCoins, nextBonus)
            tx.update(
                userRef,
                mapOf(
                    "bonusCoins" to nextBonus,
                    "coins" to nextTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txId" to txId,
                    "txType" to KokEconomyCatalog.TxType.GAME,
                    "status" to KokEconomyCatalog.TxStatus.SUCCESS,
                    "senderId" to "GAME_HUB",
                    "receiverId" to user.displayIdBadge(),
                    "paymentMethod" to "MINI_GAME",
                    "title" to "$rewardTitle (0 SP)".take(140),
                    "amount" to coinsWon,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        coinsWon
    }.recoverCatching { throw IllegalStateException(FirestoreErrorHandler.toUserMessage(it)) }

    suspend fun deleteUserDocuments(uid: String) {
        runCatching { db.collection("public_users").document(uid).delete().await() }
        runCatching { db.collection("users").document(uid).delete().await() }
    }

    fun clampAddCoins(current: Long, delta: Long): Long {
        return BigInteger.valueOf(current)
            .add(BigInteger.valueOf(delta))
            .coerceIn(BigInteger.ZERO, BigInteger.valueOf(Long.MAX_VALUE))
            .toLong()
    }
}
