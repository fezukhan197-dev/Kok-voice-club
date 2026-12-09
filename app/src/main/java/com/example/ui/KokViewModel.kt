package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LiveVoiceAudioEngine
import com.example.audio.VoiceConnectionState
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
import com.example.data.remote.FirestoreSyncDataSource
import com.example.data.remote.GiftHistoryEntity
import com.example.data.remote.KokAuthManager
import com.example.data.remote.PaymentOrderEntity
import com.example.data.remote.PhoneStartResult
import com.example.data.remote.RechargeOrderCreationResult
import com.example.data.remote.RechargePaymentVerificationResult
import com.example.data.repository.GiftSendResult
import com.example.data.repository.GreedyRoundOutcome
import com.example.data.repository.KokRepository
import com.example.notifications.KokNotificationManager
import com.example.util.SecurityHelper
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ConversationSummary(
    val otherUser: UserEntity,
    val lastMessage: DirectMessageEntity,
    val unreadCount: Int
)

data class PhoneOtpChallenge(
    val normalizedPhone: String,
    val verificationId: String,
    val resendToken: PhoneAuthProvider.ForceResendingToken? = null
)

class KokViewModel(application: Application) : AndroidViewModel(application) {
    private val db = KokDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    private val notificationManager = KokNotificationManager(application)
    private val authManager = KokAuthManager(application)
    private val syncDataSource = FirestoreSyncDataSource(application)

    val repository = KokRepository(db, prefs, notificationManager, authManager, syncDataSource)
    val audioEngine = LiveVoiceAudioEngine(application)

    private val _isSessionLoaded = MutableStateFlow(false)
    val isSessionLoaded: StateFlow<Boolean> = _isSessionLoaded.asStateFlow()

    val currentUserId: StateFlow<String?> = repository.currentUserIdFlow
        .onEach { _isSessionLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val currentUser: StateFlow<UserEntity?> = repository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val economyConfig: StateFlow<KokEconomyCatalog.EconomyConfig> = repository.economyConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KokEconomyCatalog.EconomyConfig())

    val allRooms: StateFlow<List<RoomEntity>> = repository.allRoomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myRooms: StateFlow<List<RoomEntity>> = repository.myRoomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val joinedRooms: StateFlow<List<RoomEntity>> = repository.joinedRoomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val otherUsers: StateFlow<List<UserEntity>> = repository.otherUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendRelations: StateFlow<List<FriendRelationEntity>> = repository.friendRelationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadMessageCount: StateFlow<Int> = repository.unreadMessageCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val notifications: StateFlow<List<NotificationEntity>> = repository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val walletTransactions: StateFlow<List<WalletTransactionEntity>> = repository.walletTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentOrders: StateFlow<List<PaymentOrderEntity>> = repository.paymentOrdersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val giftHistory: StateFlow<List<GiftHistoryEntity>> = repository.giftHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val greedyBetHistory: StateFlow<List<GreedyBetHistoryEntity>> = repository.greedyBetHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noiseGateEnabled: StateFlow<Boolean> = repository.noiseGateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val systemNotificationsEnabled: StateFlow<Boolean> = repository.systemNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val highQualityAudioEnabled: StateFlow<Boolean> = repository.highQualityAudioFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val voiceConnectionState: StateFlow<VoiceConnectionState> = audioEngine.connectionState
    val remoteSpeakingUids: StateFlow<Set<String>> = audioEngine.remoteSpeakingUids

    val conversations: StateFlow<List<ConversationSummary>> = combine(
        repository.currentUserIdFlow,
        repository.otherUsersFlow,
        repository.allDirectMessagesFlow
    ) { uid, others, messages ->
        if (uid.isNullOrBlank()) return@combine emptyList()
        val userMap = others.associateBy { it.userId }
        messages
            .groupBy { msg -> if (msg.senderId == uid) msg.receiverId else msg.senderId }
            .mapNotNull { (otherId, msgs) ->
                val user = userMap[otherId] ?: return@mapNotNull null
                val latest = msgs.maxByOrNull { it.timestamp } ?: return@mapNotNull null
                val unread = msgs.count { it.receiverId == uid && !it.isRead }
                ConversationSummary(user, latest, unread)
            }
            .sortedByDescending { it.lastMessage.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _phoneOtpChallenge = MutableStateFlow<PhoneOtpChallenge?>(null)
    val phoneOtpChallenge: StateFlow<PhoneOtpChallenge?> = _phoneOtpChallenge.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            audioEngine.isSpeaking.collect { speaking ->
                val rid = _activeRoomId.value ?: return@collect
                repository.setSpeaking(rid, speaking)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.currentUserIdFlow.collect { uid ->
                if (!uid.isNullOrBlank()) {
                    repository.ensureSignedInUserSynced()
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun observeUser(userId: String): Flow<UserEntity?> = repository.observeUser(userId)
    fun searchUsers(query: String): Flow<List<UserEntity>> = repository.searchUsers(query)
    fun observeRoom(roomId: String): Flow<RoomEntity?> = repository.observeRoom(roomId)
    fun observeRoomMembers(roomId: String): Flow<List<RoomMemberEntity>> = repository.observeRoomMembers(roomId)
    fun observeRoomMessages(roomId: String): Flow<List<RoomChatMessageEntity>> = repository.observeRoomMessages(roomId)

    fun observeConversation(otherUserId: String): Flow<List<DirectMessageEntity>> {
        val uid = currentUserId.value.orEmpty()
        return repository.observeConversation(uid, otherUserId)
    }

    fun signInWithGoogle(
        activity: Activity,
        preferredName: String? = null,
        onSuccess: (UserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.signInWithGoogle(activity, autoSelectOnly = false, preferredName = preferredName)
                .onSuccess { user ->
                    _statusBanner.value = "Signed in as ${user.username} (ID: ${user.displayIdBadge()})"
                    onSuccess(user)
                }
                .onFailure { onError(it.message ?: "Google Sign-In failed.") }
        }
    }

    fun startPhoneVerification(
        activity: Activity,
        countryCode: String,
        rawNumber: String,
        displayName: String,
        onAutoVerified: (UserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val normalized = SecurityHelper.normalizePhoneNumber(countryCode, rawNumber)
        if (normalized == null) {
            onError("Please enter a valid 7–12 digit phone number.")
            return
        }
        viewModelScope.launch {
            repository.startPhoneVerification(
                activity = activity,
                phoneE164 = normalized,
                preferredName = displayName,
                resendToken = null
            ).onSuccess { result ->
                when (result) {
                    is PhoneStartResult.CodeSent -> {
                        _phoneOtpChallenge.value = PhoneOtpChallenge(
                            normalizedPhone = normalized,
                            verificationId = result.verificationId,
                            resendToken = result.resendToken
                        )
                    }
                    is PhoneStartResult.AutoVerified -> {
                        _phoneOtpChallenge.value = null
                        val user = repository.ensureSignedInUserSynced().getOrNull()
                        if (user != null) {
                            _statusBanner.value = "Phone ID ready: ${user.username} (ID: ${user.displayIdBadge()})"
                            onAutoVerified(user)
                        } else {
                            onError("Phone verification succeeded, but profile sync failed.")
                        }
                    }
                }
            }.onFailure { onError(it.message ?: "Unable to send SMS code.") }
        }
    }

    fun resendPhoneVerification(
        activity: Activity,
        displayName: String,
        onAutoVerified: (UserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val challenge = _phoneOtpChallenge.value
        if (challenge == null) {
            onError("Enter your phone number first.")
            return
        }
        viewModelScope.launch {
            repository.startPhoneVerification(
                activity = activity,
                phoneE164 = challenge.normalizedPhone,
                preferredName = displayName,
                resendToken = challenge.resendToken
            ).onSuccess { result ->
                when (result) {
                    is PhoneStartResult.CodeSent -> {
                        _phoneOtpChallenge.value = PhoneOtpChallenge(
                            normalizedPhone = challenge.normalizedPhone,
                            verificationId = result.verificationId,
                            resendToken = result.resendToken
                        )
                    }
                    is PhoneStartResult.AutoVerified -> {
                        _phoneOtpChallenge.value = null
                        val user = repository.ensureSignedInUserSynced().getOrNull()
                        if (user != null) {
                            _statusBanner.value = "Phone ID ready: ${user.username} (ID: ${user.displayIdBadge()})"
                            onAutoVerified(user)
                        } else {
                            onError("Phone verification succeeded, but profile sync failed.")
                        }
                    }
                }
            }.onFailure { onError(it.message ?: "Could not resend SMS code.") }
        }
    }

    fun verifyPhoneOtp(
        enteredOtp: String,
        displayName: String,
        onSuccess: (UserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val challenge = _phoneOtpChallenge.value
        if (challenge == null) {
            onError("Please request an SMS verification code first.")
            return
        }
        viewModelScope.launch {
            repository.completePhoneVerification(
                verificationId = challenge.verificationId,
                smsCode = enteredOtp,
                preferredName = displayName
            ).onSuccess { user ->
                _phoneOtpChallenge.value = null
                _statusBanner.value = "Phone ID ready: ${user.username} (ID: ${user.displayIdBadge()})"
                onSuccess(user)
            }.onFailure { onError(it.message ?: "Phone verification failed.") }
        }
    }

    fun clearPhoneOtp() {
        _phoneOtpChallenge.value = null
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                _activeRoomId.value?.let { repository.leaveRoom(it) }
                _activeRoomId.value = null
                audioEngine.releaseSession()
                repository.signOut()
            }
            onComplete()
        }
    }

    fun updateProfile(username: String, bio: String, avatarUri: String?, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.updateProfile(username, bio, avatarUri)
            onDone(res)
        }
    }

    fun updateOnlineStatus(status: String) {
        viewModelScope.launch { repository.updateOnlineStatus(status) }
    }

    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                _activeRoomId.value?.let { repository.leaveRoom(it) }
                _activeRoomId.value = null
                audioEngine.releaseSession()
                repository.deleteCurrentAccount()
            }
            onDone()
        }
    }

    fun createRoom(
        name: String,
        description: String,
        category: String,
        topic: String,
        coverUri: String?,
        isPrivate: Boolean,
        password: String,
        onSuccess: (RoomEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createRoom(name, description, category, topic, coverUri, isPrivate, password)
                .onSuccess {
                    _statusBanner.value = "Room \"${it.name}\" (${it.roomId}) is now live!"
                    onSuccess(it)
                }
                .onFailure { onError(it.message ?: "Could not create room.") }
        }
    }

    fun joinRoom(
        roomId: String,
        passwordAttempt: String? = null,
        onSuccess: (RoomEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.joinRoom(roomId, passwordAttempt)
                .onSuccess { room ->
                    _activeRoomId.value = room.roomId
                    audioEngine.configureSession(speakerOn = true)
                    audioEngine.playAcousticCue(659.25, 95)
                    onSuccess(room)
                }
                .onFailure { onError(it.message ?: "Unable to join room.") }
        }
    }

    fun enterAudioSession(roomId: String, unmuted: Boolean) {
        val uid = currentUserId.value ?: return
        _activeRoomId.value = roomId
        audioEngine.configureSession(audioEngine.isSpeakerOn.value)
        audioEngine.joinVoiceChannel(
            roomId = roomId,
            userId = uid,
            unmuted = unmuted,
            highQualityAudio = highQualityAudioEnabled.value,
            idTokenProvider = { force -> repository.getFirebaseIdToken(force) }
        )
    }

    fun toggleSelfMute(roomId: String, currentlyMuted: Boolean) {
        viewModelScope.launch {
            val newMuted = !currentlyMuted
            repository.setSelfMuted(roomId, newMuted)
            audioEngine.updateLocalMicMute(!newMuted)
            if (newMuted) {
                audioEngine.playAcousticCue(392.0, 65)
            } else if (audioEngine.hasRecordPermission()) {
                audioEngine.playAcousticCue(587.33, 65)
            }
        }
    }

    fun toggleSpeaker() {
        val next = !audioEngine.isSpeakerOn.value
        audioEngine.setSpeakerOn(next)
    }

    fun leaveRoom(roomId: String) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                audioEngine.playAcousticCue(349.23, 85)
                audioEngine.releaseSession()
                _activeRoomId.value = null
                repository.leaveRoom(roomId)
            }
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch {
            repository.deleteRoom(roomId)
                .onSuccess { _statusBanner.value = "Room removed." }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun toggleHostMuteMember(roomId: String, targetUserId: String) {
        viewModelScope.launch {
            repository.toggleHostMuteMember(roomId, targetUserId)
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun toggleAdminRole(roomId: String, targetUserId: String) {
        viewModelScope.launch {
            repository.toggleAdminRole(roomId, targetUserId)
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun kickMember(roomId: String, targetUserId: String) {
        viewModelScope.launch {
            repository.kickMember(roomId, targetUserId)
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun sendRoomChatMessage(roomId: String, text: String) {
        viewModelScope.launch { repository.sendRoomChatMessage(roomId, text) }
    }

    fun inviteUserToRoom(roomId: String, targetUserId: String) {
        viewModelScope.launch {
            repository.inviteUserToRoom(roomId, targetUserId)
                .onSuccess { _statusBanner.value = "Room invitation sent." }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun moveToSeat(roomId: String, seatIndex: Int) {
        viewModelScope.launch {
            repository.moveToSeat(roomId, seatIndex)
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun sendRoomGift(
        roomId: String,
        giftId: String,
        giftName: String,
        unitCostCoins: Long,
        quantity: Int,
        recipientQueryOrMode: String,
        onGiftResult: (GiftSendResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.sendRoomGift(
                roomId = roomId,
                giftId = giftId,
                giftName = giftName,
                unitCostCoins = unitCostCoins,
                quantity = quantity,
                recipientQueryOrMode = recipientQueryOrMode
            ).onSuccess { result ->
                audioEngine.playAcousticCue(if (result.milestoneReached != null) 880.0 else 740.0, 120)
                val spPart = if (result.spEarned > 0L) " (+${KokRepository.formatMillions(result.spEarned)} SP)" else ""
                val levelPart = if (result.newLevel > result.leveledUpFrom) " • Level Up Lv.${result.newLevel}!" else ""
                if (result.milestoneReached != null) {
                    _statusBanner.value = "Rocket Lv.${result.newRocketLevel} launched! +${KokRepository.formatMillions(result.bonusAwarded)}$spPart$levelPart"
                } else if (levelPart.isNotEmpty() || spPart.isNotEmpty()) {
                    _statusBanner.value = "Sent ${result.giftName} x${result.quantity} to ${result.recipientLabel}$spPart$levelPart"
                }
                onGiftResult(result)
            }.onFailure { _statusBanner.value = it.message }
        }
    }

    fun grantGameRewardCoins(rewardTitle: String, coinsWon: Long) {
        viewModelScope.launch {
            repository.grantGameRewardCoins(rewardTitle, coinsWon)
                .onSuccess { won ->
                    audioEngine.playAcousticCue(784.0, 110)
                    _statusBanner.value = "You won +${KokRepository.formatMillions(won)} bonus coins!"
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun resolveGreedyRound(
        roomId: String,
        gameName: String,
        placedBets: Map<String, Long>,
        winningOption: String,
        winningMultiplier: Int,
        onOutcome: (GreedyRoundOutcome) -> Unit
    ) {
        viewModelScope.launch {
            repository.resolveGreedyRound(roomId, gameName, placedBets, winningOption, winningMultiplier)
                .onSuccess { outcome ->
                    if (outcome.payoutCoins > 0L) {
                        audioEngine.playAcousticCue(880.0, 130)
                    } else if (outcome.totalBetCoins > 0L) {
                        audioEngine.playAcousticCue(392.0, 90)
                    }
                    onOutcome(outcome)
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun resolveRocketCrashRound(
        roomId: String,
        bet1Coins: Long,
        cashOut1Multiplier: Double?,
        bet2Coins: Long,
        cashOut2Multiplier: Double?,
        crashedAtMultiplier: Double,
        onOutcome: (GreedyRoundOutcome) -> Unit
    ) {
        viewModelScope.launch {
            repository.resolveRocketCrashRound(
                roomId = roomId,
                bet1Coins = bet1Coins,
                cashOut1Multiplier = cashOut1Multiplier,
                bet2Coins = bet2Coins,
                cashOut2Multiplier = cashOut2Multiplier,
                crashedAtMultiplier = crashedAtMultiplier
            ).onSuccess { outcome ->
                if (outcome.payoutCoins > 0L) {
                    audioEngine.playAcousticCue(987.77, 150)
                } else if (outcome.totalBetCoins > 0L) {
                    audioEngine.playAcousticCue(220.0, 130)
                }
                onOutcome(outcome)
            }.onFailure { _statusBanner.value = it.message }
        }
    }

    fun startGameMusic() {
        audioEngine.startGameMusic()
    }

    fun stopGameMusic() {
        audioEngine.stopGameMusic()
    }

    fun toggleGameMusic(playWhenEnabled: Boolean = true) {
        audioEngine.toggleGameMusic(playWhenEnabled)
    }

    fun claimDailyWalletBonus() {
        viewModelScope.launch {
            repository.claimDailyWalletBonus()
                .onSuccess { bonus ->
                    _statusBanner.value = "Claimed +${KokRepository.formatMillions(bonus)} Bonus Coins!"
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun claimLevelMilestoneReward(
        level: Int,
        onClaimed: (KokEconomyCatalog.LevelMilestoneReward) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.claimLevelMilestoneReward(level, _activeRoomId.value)
                .onSuccess { reward ->
                    audioEngine.playAcousticCue(880.0, 140)
                    _statusBanner.value =
                        "Level ${reward.level} unlocked! +${KokRepository.formatMillions(reward.bonusCoins)} Bonus, ${reward.medalName} & ${reward.frameName}!"
                    onClaimed(reward)
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun updateEquippedCosmetics(
        equippedFrame: String?,
        equippedMedals: List<String>,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateEquippedCosmetics(equippedFrame, equippedMedals, _activeRoomId.value)
            res.onSuccess {
                _statusBanner.value = "Profile badges & frame updated!"
            }.onFailure {
                _statusBanner.value = it.message
            }
            onDone(res)
        }
    }

    fun initiateRechargeOrder(
        pack: KokEconomyCatalog.RechargePackage,
        paymentMethod: String,
        onResult: (Result<RechargeOrderCreationResult>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.createRechargeOrder(pack.id, paymentMethod)
            res.onFailure { err ->
                val msg = err.message.orEmpty()
                if (msg.contains("Secrets", ignoreCase = true) ||
                    msg.contains("configured", ignoreCase = true) ||
                    msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Failed to connect", ignoreCase = true)
                ) {
                    val pendingRes = repository.recordPendingUnconfiguredOrder(
                        pack = pack,
                        paymentMethod = paymentMethod,
                        reason = msg.ifBlank { "Payment verification server offline or unconfigured." }
                    )
                    pendingRes.onSuccess { txId ->
                        onResult(
                            Result.success(
                                RechargeOrderCreationResult(
                                    orderId = txId,
                                    txId = txId,
                                    packageId = pack.id,
                                    amountInr = pack.priceInr,
                                    coins = pack.coins,
                                    status = KokEconomyCatalog.TxStatus.PENDING,
                                    gatewayConfigured = false,
                                    gatewayProvider = paymentMethod,
                                    gatewayOrderId = "",
                                    gatewayKeyId = "",
                                    upiDeepLink = "",
                                    message = "Payment gateway pending verification. Order $txId logged as PENDING (0 coins credited until verified)."
                                )
                            )
                        )
                    }.onFailure {
                        onResult(Result.failure(err))
                    }
                } else {
                    onResult(Result.failure(err))
                }
            }
            if (res.isSuccess) {
                onResult(res)
            }
        }
    }

    fun verifyRechargePayment(
        orderId: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String,
        upiReference: String,
        onResult: (Result<RechargePaymentVerificationResult>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.verifyRechargePayment(
                orderId = orderId,
                gatewayOrderId = gatewayOrderId,
                gatewayPaymentId = gatewayPaymentId,
                gatewaySignature = gatewaySignature,
                upiReference = upiReference
            )
            res.onSuccess { ver ->
                _statusBanner.value = ver.message
            }.onFailure {
                _statusBanner.value = it.message
            }
            onResult(res)
        }
    }

    fun redeemInviteCode(code: String, onDone: (Result<Long>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.redeemInviteCode(code)
            result.onSuccess { bonus ->
                _statusBanner.value = "Invite code applied! +${KokRepository.formatMillions(bonus)} Bonus Coins added!"
            }.onFailure {
                _statusBanner.value = it.message
            }
            onDone(result)
        }
    }

    fun purchaseVipTier(targetTier: String, costCoins: Long) {
        viewModelScope.launch {
            repository.purchaseVipTier(targetTier, costCoins)
                .onSuccess { tier ->
                    _statusBanner.value = "$tier membership & exclusive honors unlocked!"
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun sendFriendRequest(targetUserId: String) {
        viewModelScope.launch {
            repository.sendFriendRequest(targetUserId)
                .onSuccess { _statusBanner.value = "Friend request sent!" }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun respondToFriendRequest(relationId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondToFriendRequest(relationId, accept)
                .onSuccess {
                    _statusBanner.value = if (accept) "Friend request accepted!" else "Friend request declined."
                }
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun sendDirectMessage(receiverId: String, text: String, imageUri: String?) {
        viewModelScope.launch {
            repository.sendDirectMessage(receiverId, text, imageUri)
                .onFailure { _statusBanner.value = it.message }
        }
    }

    fun markConversationRead(otherUserId: String) {
        viewModelScope.launch { repository.markConversationRead(otherUserId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun setNoiseGateEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNoiseGateEnabled(enabled) }
    }

    fun setSystemNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSystemNotificationsEnabled(enabled) }
    }

    fun setHighQualityAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHighQualityAudioEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.releaseSession()
    }
}
