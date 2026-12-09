package com.example.data.repository

import android.app.Activity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.FriendRelationEntity
import com.example.data.local.GreedyBetHistoryEntity
import com.example.data.local.KokDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.RoomChatMessageEntity
import com.example.data.local.RoomEntity
import com.example.data.local.RoomMemberEntity
import com.example.data.local.UserEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.model.KokEconomyCatalog
import com.example.data.preferences.SessionPreferences
import com.example.data.remote.FirestoreRoomOperations
import com.example.data.remote.FirestoreSocialAndAdminOperations
import com.example.data.remote.FirestoreSyncDataSource
import com.example.data.remote.GiftHistoryEntity
import com.example.data.remote.KokAuthManager
import com.example.data.remote.PaymentOrderEntity
import com.example.data.remote.PhoneStartResult
import com.example.data.remote.RechargeOrderCreationResult
import com.example.data.remote.RechargePaymentVerificationResult
import com.example.notifications.KokNotificationManager
import com.example.util.SecurityHelper
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.util.Locale

data class GiftSendResult(
    val giftId: String,
    val giftName: String,
    val quantity: Int,
    val totalCoinsSpent: Long,
    val spEarned: Long,
    val newLevel: Int,
    val leveledUpFrom: Int,
    val recipientLabel: String,
    val newRocketCoins: Long,
    val newRocketLevel: Int,
    val milestoneReached: Long?,
    val bonusAwarded: Long
)

data class GreedyRoundOutcome(
    val gameName: String,
    val winningOption: String,
    val winningMultiplier: Int,
    val totalBetCoins: Long,
    val payoutCoins: Long,
    val netCoins: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class KokRepository(
    private val db: KokDatabase,
    private val prefs: SessionPreferences,
    private val notificationManager: KokNotificationManager,
    private val authManager: KokAuthManager,
    private val sync: FirestoreSyncDataSource
) {
    private val roomOps = FirestoreRoomOperations(sync)
    private val socialOps = FirestoreSocialAndAdminOperations(sync)

    private val joinedRoomIds = MutableStateFlow<Set<String>>(emptySet())
    private val notifiedIds = mutableSetOf<Long>()

    val authUserFlow: Flow<FirebaseUser?> = authManager.authStateFlow()

    val currentUserIdFlow: Flow<String?> = authUserFlow
        .map { it?.uid }
        .distinctUntilChanged()

    val noiseGateFlow: Flow<Boolean> = prefs.noiseGateEnabled
    val systemNotificationsFlow: Flow<Boolean> = prefs.systemNotificationsEnabled
    val highQualityAudioFlow: Flow<Boolean> = prefs.highQualityAudioEnabled

    val economyConfigFlow: Flow<KokEconomyCatalog.EconomyConfig> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(KokEconomyCatalog.EconomyConfig())
        else sync.observeEconomyConfig()
    }

    val currentUserFlow: Flow<UserEntity?> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null)
        else sync.observeCurrentUser(uid).onEach { user ->
            if (user != null) {
                runCatching { db.userDao().upsertUser(user) }
            }
        }
    }

    val allRoomsFlow: Flow<List<RoomEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else sync.observeLiveRooms()
    }

    val myRoomsFlow: Flow<List<RoomEntity>> = combine(currentUserIdFlow, allRoomsFlow) { uid, rooms ->
        if (uid.isNullOrBlank()) emptyList() else rooms.filter { it.ownerId == uid }
    }

    val joinedRoomsFlow: Flow<List<RoomEntity>> = combine(
        currentUserIdFlow,
        allRoomsFlow,
        joinedRoomIds
    ) { uid, rooms, joinedIds ->
        if (uid.isNullOrBlank()) emptyList()
        else rooms.filter { it.roomId in joinedIds || it.ownerId == uid }
    }

    val otherUsersFlow: Flow<List<UserEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeOtherPublicUsers(uid)
    }

    val friendRelationsFlow: Flow<List<FriendRelationEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeFriendRelations(uid)
    }

    val allDirectMessagesFlow: Flow<List<DirectMessageEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeDirectMessages(uid)
    }

    val unreadMessageCountFlow: Flow<Int> = combine(currentUserIdFlow, allDirectMessagesFlow) { uid, messages ->
        if (uid.isNullOrBlank()) 0 else messages.count { it.receiverId == uid && !it.isRead }
    }

    val notificationsFlow: Flow<List<NotificationEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else sync.observeNotifications(uid).onEach { list ->
            val sysEnabled = runCatching { prefs.systemNotificationsEnabled.first() }.getOrDefault(false)
            if (sysEnabled) {
                list.filter { !it.isRead && notifiedIds.add(it.id) }.take(2).forEach { notif ->
                    notificationManager.showSystemNotification(
                        id = (notif.id % Int.MAX_VALUE).toInt(),
                        title = notif.title,
                        body = notif.body
                    )
                }
            }
        }
    }

    val unreadNotificationCountFlow: Flow<Int> = notificationsFlow.map { list -> list.count { !it.isRead } }

    val walletTransactionsFlow: Flow<List<WalletTransactionEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeWalletTransactions(uid)
    }

    val paymentOrdersFlow: Flow<List<PaymentOrderEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observePaymentOrders(uid)
    }

    val giftHistoryFlow: Flow<List<GiftHistoryEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeGiftHistory(uid)
    }

    val greedyBetHistoryFlow: Flow<List<GreedyBetHistoryEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.observeGreedyBetHistory(uid)
    }

    fun observeUser(userId: String): Flow<UserEntity?> = currentUserIdFlow.flatMapLatest { uid ->
        when {
            uid.isNullOrBlank() || userId.isBlank() -> flowOf(null)
            uid == userId -> sync.observeCurrentUser(uid)
            else -> sync.observePublicUser(userId)
        }
    }

    fun searchUsers(query: String): Flow<List<UserEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else sync.searchPublicUsers(query, uid)
    }

    fun observeRoom(roomId: String): Flow<RoomEntity?> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank() || roomId.isBlank()) flowOf(null) else sync.observeRoom(roomId)
    }

    fun observeRoomMembers(roomId: String): Flow<List<RoomMemberEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank() || roomId.isBlank()) flowOf(emptyList()) else sync.observeRoomMembers(roomId)
    }

    fun observeRoomMessages(roomId: String): Flow<List<RoomChatMessageEntity>> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank() || roomId.isBlank()) flowOf(emptyList()) else sync.observeRoomMessages(roomId)
    }

    fun observeConversation(userA: String, userB: String): Flow<List<DirectMessageEntity>> {
        val convId = SecurityHelper.conversationIdFor(userA, userB)
        return allDirectMessagesFlow.map { messages ->
            messages.filter { it.conversationId == convId }.sortedBy { it.timestamp }
        }
    }

    suspend fun ensureSignedInUserSynced(): Result<UserEntity> {
        val fbUser = authManager.currentUser()
            ?: return Result.failure(IllegalStateException("Not signed in."))
        val result = sync.ensureUserProfile(fbUser)
        result.onSuccess { prefs.setCurrentUserId(it.userId) }
        return result
    }

    suspend fun signInWithGoogle(
        activity: Activity,
        autoSelectOnly: Boolean = false,
        preferredName: String? = null
    ): Result<UserEntity> {
        return authManager.signInWithGoogle(activity, autoSelectOnly).mapCatching { fbUser ->
            val user = sync.ensureUserProfile(fbUser, preferredName).getOrThrow()
            prefs.setCurrentUserId(user.userId)
            user
        }
    }

    suspend fun startPhoneVerification(
        activity: Activity,
        phoneE164: String,
        preferredName: String?,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null
    ): Result<PhoneStartResult> {
        return authManager.startPhoneVerification(activity, phoneE164, resendToken).onSuccess { res ->
            if (res is PhoneStartResult.AutoVerified) {
                sync.ensureUserProfile(res.user, preferredName).onSuccess {
                    prefs.setCurrentUserId(it.userId)
                }
            }
        }
    }

    suspend fun completePhoneVerification(
        verificationId: String,
        smsCode: String,
        preferredName: String?
    ): Result<UserEntity> {
        return authManager.verifyPhoneSmsCode(verificationId, smsCode).mapCatching { fbUser ->
            val user = sync.ensureUserProfile(fbUser, preferredName).getOrThrow()
            prefs.setCurrentUserId(user.userId)
            user
        }
    }

    suspend fun getFirebaseIdToken(forceRefresh: Boolean = false): String? {
        val user = authManager.currentUser() ?: return null
        return runCatching {
            val res = com.google.android.gms.tasks.Tasks.await(user.getIdToken(forceRefresh))
            res.token
        }.getOrNull()
    }

    suspend fun signOut() {
        val uid = authManager.currentUser()?.uid
        if (!uid.isNullOrBlank()) {
            sync.updateOnlineStatus(uid, UserEntity.STATUS_OFFLINE)
        }
        joinedRoomIds.value = emptySet()
        notifiedIds.clear()
        prefs.setCurrentUserId(null)
        authManager.signOut()
    }

    suspend fun deleteCurrentAccount() {
        val uid = authManager.currentUser()?.uid ?: return
        sync.deleteUserDocuments(uid)
        runCatching { db.userDao().deleteUser(uid) }
        joinedRoomIds.value = emptySet()
        prefs.setCurrentUserId(null)
        authManager.deleteAuthAccount()
        authManager.signOut()
    }

    suspend fun updateProfile(username: String, bio: String, avatarUri: String?): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.updateProfile(uid, username, bio, avatarUri)
    }

    suspend fun updateOnlineStatus(status: String) {
        val uid = authManager.currentUser()?.uid ?: return
        sync.updateOnlineStatus(uid, status)
    }

    suspend fun claimDailyWalletBonus(): Result<Long> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.claimDailyWalletBonus(uid)
    }

    suspend fun redeemInviteCode(rawCode: String): Result<Long> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.redeemInviteCode(uid, rawCode)
    }

    suspend fun claimLevelMilestoneReward(
        level: Int,
        activeRoomId: String? = null
    ): Result<KokEconomyCatalog.LevelMilestoneReward> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.claimLevelMilestoneReward(uid, level, activeRoomId)
    }

    suspend fun updateEquippedCosmetics(
        equippedFrame: String?,
        equippedMedals: List<String>,
        activeRoomId: String? = null
    ): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.updateEquippedCosmetics(uid, equippedFrame, equippedMedals, activeRoomId)
    }

    suspend fun createRechargeOrder(
        packageId: String,
        paymentMethod: String
    ): Result<RechargeOrderCreationResult> {
        val idToken = getFirebaseIdToken(forceRefresh = false)
            ?: return Result.failure(IllegalStateException("Please sign in to recharge coins."))
        return sync.createRechargeOrder(idToken, packageId, paymentMethod)
    }

    suspend fun verifyRechargePayment(
        orderId: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String,
        upiReference: String
    ): Result<RechargePaymentVerificationResult> {
        val idToken = getFirebaseIdToken(forceRefresh = false)
            ?: return Result.failure(IllegalStateException("Please sign in to verify payment."))
        return sync.verifyRechargePayment(
            idToken = idToken,
            orderId = orderId,
            gatewayOrderId = gatewayOrderId,
            gatewayPaymentId = gatewayPaymentId,
            gatewaySignature = gatewaySignature,
            upiReference = upiReference
        )
    }

    suspend fun recordPendingUnconfiguredOrder(
        pack: KokEconomyCatalog.RechargePackage,
        paymentMethod: String,
        reason: String
    ): Result<String> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.recordPendingUnconfiguredOrder(uid, pack, paymentMethod, reason)
    }

    suspend fun purchaseVipTier(targetTier: String, costCoins: Long): Result<String> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.purchaseVipTier(uid, targetTier, costCoins)
    }

    suspend fun grantGameRewardCoins(rewardTitle: String, coinsWon: Long): Result<Long> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return sync.grantGameRewardCoins(uid, rewardTitle, coinsWon)
    }

    suspend fun resolveGreedyRound(
        roomId: String,
        gameName: String,
        placedBets: Map<String, Long>,
        winningOption: String,
        winningMultiplier: Int
    ): Result<GreedyRoundOutcome> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.resolveGreedyRound(uid, roomId, gameName, placedBets, winningOption, winningMultiplier)
    }

    suspend fun resolveRocketCrashRound(
        roomId: String,
        bet1Coins: Long,
        cashOut1Multiplier: Double?,
        bet2Coins: Long,
        cashOut2Multiplier: Double?,
        crashedAtMultiplier: Double
    ): Result<GreedyRoundOutcome> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.resolveRocketCrashRound(uid, roomId, bet1Coins, cashOut1Multiplier, bet2Coins, cashOut2Multiplier, crashedAtMultiplier)
    }

    suspend fun sendRoomGift(
        roomId: String,
        giftId: String,
        giftName: String,
        unitCostCoins: Long,
        quantity: Int,
        recipientQueryOrMode: String
    ): Result<GiftSendResult> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.sendRoomGift(uid, roomId, giftId, giftName, unitCostCoins, quantity, recipientQueryOrMode)
    }

    suspend fun createRoom(
        name: String,
        description: String,
        category: String,
        topic: String,
        coverUri: String?,
        isPrivate: Boolean,
        password: String
    ): Result<RoomEntity> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Sign in to create a room."))
        return roomOps.createRoom(uid, name, description, category, topic, coverUri, isPrivate, password)
            .onSuccess { joinedRoomIds.value = joinedRoomIds.value + it.roomId }
    }

    suspend fun joinRoom(
        roomId: String,
        passwordAttempt: String? = null
    ): Result<RoomEntity> {
        val fbUser = authManager.currentUser() ?: return Result.failure(IllegalStateException("Sign in to join a room."))
        return roomOps.joinRoom(
            uid = fbUser.uid,
            roomId = roomId,
            passwordAttempt = passwordAttempt
        ).onSuccess {
            joinedRoomIds.value = joinedRoomIds.value + roomId
        }
    }

    suspend fun moveToSeat(roomId: String, targetSeatIndex: Int): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.moveToSeat(uid, roomId, targetSeatIndex)
    }

    suspend fun leaveRoom(roomId: String) {
        val uid = authManager.currentUser()?.uid ?: return
        joinedRoomIds.value = joinedRoomIds.value - roomId
        roomOps.leaveRoom(uid, roomId)
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.deleteRoom(uid, roomId)
    }

    suspend fun setSelfMuted(roomId: String, muted: Boolean) {
        val uid = authManager.currentUser()?.uid ?: return
        roomOps.setSelfMuted(uid, roomId, muted)
    }

    suspend fun setSpeaking(roomId: String, speaking: Boolean) {
        val uid = authManager.currentUser()?.uid ?: return
        roomOps.setSpeaking(uid, roomId, speaking)
    }

    suspend fun toggleHostMuteMember(roomId: String, targetUserId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.toggleHostMuteMember(uid, roomId, targetUserId)
    }

    suspend fun toggleAdminRole(roomId: String, targetUserId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.toggleAdminRole(uid, roomId, targetUserId)
    }

    suspend fun kickMember(roomId: String, targetUserId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return roomOps.kickMember(uid, roomId, targetUserId)
    }

    suspend fun sendRoomChatMessage(roomId: String, text: String) {
        val uid = authManager.currentUser()?.uid ?: return
        roomOps.sendRoomChatMessage(uid, roomId, text)
    }

    suspend fun inviteUserToRoom(roomId: String, targetUserId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return socialOps.inviteUserToRoom(uid, roomId, targetUserId)
    }

    suspend fun sendFriendRequest(targetUserId: String): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return socialOps.sendFriendRequest(uid, targetUserId)
    }

    suspend fun respondToFriendRequest(relationId: String, accept: Boolean): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return socialOps.respondToFriendRequest(uid, relationId, accept)
    }

    suspend fun sendDirectMessage(receiverId: String, text: String, imageUri: String?): Result<Unit> {
        val uid = authManager.currentUser()?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return socialOps.sendDirectMessage(uid, receiverId, text, imageUri)
    }

    suspend fun markConversationRead(otherUserId: String) {
        val uid = authManager.currentUser()?.uid ?: return
        socialOps.markConversationRead(uid, otherUserId)
    }

    suspend fun markAllNotificationsRead() {
        val uid = authManager.currentUser()?.uid ?: return
        socialOps.markAllNotificationsRead(uid)
    }

    suspend fun markNotificationRead(id: Long) {
        val uid = authManager.currentUser()?.uid ?: return
        socialOps.markNotificationRead(uid, id)
    }

    suspend fun setNoiseGateEnabled(enabled: Boolean) = prefs.setNoiseGateEnabled(enabled)
    suspend fun setSystemNotificationsEnabled(enabled: Boolean) = prefs.setSystemNotificationsEnabled(enabled)
    suspend fun setHighQualityAudioEnabled(enabled: Boolean) = prefs.setHighQualityAudioEnabled(enabled)

    companion object {
        fun formatMillions(coins: Long): String {
            return when {
                coins >= 1_000_000_000_000_000L -> {
                    val q = coins / 1_000_000_000_000_000.0
                    if (q % 1.0 == 0.0) "${q.toLong()}Q" else String.format(Locale.US, "%.2f", q).trimEnd('0').trimEnd('.') + "Q"
                }
                coins >= 1_000_000_000_000L -> {
                    val t = coins / 1_000_000_000_000.0
                    if (t % 1.0 == 0.0) "${t.toLong()}T" else String.format(Locale.US, "%.2f", t).trimEnd('0').trimEnd('.') + "T"
                }
                coins >= 1_000_000_000L -> {
                    val b = coins / 1_000_000_000.0
                    if (b % 1.0 == 0.0) "${b.toLong()}B" else String.format(Locale.US, "%.2f", b).trimEnd('0').trimEnd('.') + "B"
                }
                coins >= 1_000_000L -> {
                    val m = coins / 1_000_000.0
                    if (m % 1.0 == 0.0) "${m.toLong()}M" else String.format(Locale.US, "%.1fM", m)
                }
                coins >= 1_000L -> "${coins / 1_000L}K"
                else -> coins.toString()
            }
        }
    }
}
