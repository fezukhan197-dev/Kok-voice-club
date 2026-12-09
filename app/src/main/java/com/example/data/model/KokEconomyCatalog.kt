package com.example.data.model

import androidx.compose.ui.graphics.Color

/**
 * Central domain catalog and pure rules for KOK VOICE CHAT's Coin Wallet,
 * Official Recharge Packages, SP & Level (1..100), Milestone Rewards (Lv 10..100),
 * Medals, Frames, Combo Options, and Admin-Configurable Economy Settings.
 */
object KokEconomyCatalog {

    const val SP_PER_LEVEL = 10_000_000L
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 100
    const val MAX_SP_CAP = 1_000_000_000L // Level 100 = 1,000,000,000 SP
    const val MAX_EQUIPPED_MEDALS = 3

    const val DEFAULT_WELCOME_BONUS = 5_000_000L
    const val DEFAULT_DAILY_BONUS = 1_500_000L
    const val DEFAULT_REFERRAL_REWARD = 1_000_000_000L

    val GIFT_COMBO_OPTIONS = listOf(1, 7, 77, 777, 7777)

    object TxType {
        const val RECHARGE = "RECHARGE"
        const val GIFT_SENT = "GIFT_SENT"
        const val GIFT_RECEIVED = "GIFT_RECEIVED"
        const val BONUS = "BONUS"
        const val LEVEL_REWARD = "LEVEL_REWARD"
        const val REFERRAL_REWARD = "REFERRAL_REWARD"
        const val VIP = "VIP"
        const val GAME = "GAME"
        const val ADMIN = "ADMIN"
    }

    object TxStatus {
        const val SUCCESS = "SUCCESS"
        const val PENDING = "PENDING"
        const val FAILED = "FAILED"
    }

    enum class FrameCategory(val label: String) {
        LEVEL("Level Frames"),
        VIP("VIP Frames"),
        SVIP("SVIP Frames"),
        GIFT_ACHIEVEMENT("Gift Achievement"),
        SPECIAL_EVENT("Special Event")
    }

    enum class MedalCategory(val label: String) {
        LEVEL_MILESTONE("Level Milestone"),
        VIP_SVIP("VIP & SVIP"),
        GIFT_ACHIEVEMENT("Gift Achievement")
    }

    data class RechargePackage(
        val id: String,
        val priceInr: Int,
        val coins: Long,
        val label: String,
        val tag: String? = null, // "Popular", "Best Value", or null
        val enabled: Boolean = true
    )

    data class LevelMilestoneReward(
        val level: Int,
        val requiredSp: Long,
        val bonusCoins: Long,
        val medalId: String,
        val medalName: String,
        val frameId: String,
        val frameName: String,
        val levelTitle: String,
        val entryEffect: String
    )

    data class MedalCatalogItem(
        val id: String,
        val name: String,
        val category: MedalCategory,
        val requirementText: String,
        val requiredLevel: Int? = null,
        val primaryColorHex: Long,
        val secondaryColorHex: Long
    )

    data class FrameCatalogItem(
        val id: String,
        val name: String,
        val category: FrameCategory,
        val requirementText: String,
        val requiredLevel: Int? = null,
        val ringStartHex: Long,
        val ringEndHex: Long,
        val glowHex: Long
    )

    data class EconomyConfig(
        val rechargePackages: List<RechargePackage> = defaultRechargePackages,
        val giftPriceOverrides: Map<String, Long> = emptyMap(),
        val dailyBonusCoins: Long = DEFAULT_DAILY_BONUS,
        val welcomeBonusCoins: Long = DEFAULT_WELCOME_BONUS,
        val referralRewardCoins: Long = DEFAULT_REFERRAL_REWARD,
        val levelBonusOverrides: Map<Int, Long> = emptyMap()
    ) {
        fun bonusForMilestone(level: Int): Long {
            return levelBonusOverrides[level]
                ?: milestoneForLevel(level)?.bonusCoins
                ?: 0L
        }

        fun giftPrice(giftId: String, defaultPrice: Long): Long {
            return giftPriceOverrides[giftId]?.takeIf { it > 0L } ?: defaultPrice
        }
    }

    // Exact official default recharge packages
    val defaultRechargePackages: List<RechargePackage> = listOf(
        RechargePackage(id = "pkg_130", priceInr = 130, coins = 3_000_000L, label = "Starter Pack", tag = null),
        RechargePackage(id = "pkg_260", priceInr = 260, coins = 6_000_000L, label = "Royal Pack", tag = "Popular"),
        RechargePackage(id = "pkg_650", priceInr = 650, coins = 15_000_000L, label = "Noble Chest", tag = "Popular"),
        RechargePackage(id = "pkg_1300", priceInr = 1300, coins = 30_000_000L, label = "Sovereign Vault", tag = "Best Value"),
        RechargePackage(id = "pkg_2600", priceInr = 2600, coins = 60_000_000L, label = "Emperor Treasury", tag = "Best Value"),
        RechargePackage(id = "pkg_6500", priceInr = 6500, coins = 150_000_000L, label = "Supreme Crown", tag = "Best Value")
    )

    // Exact 10 Milestone Rewards (Levels 10..100)
    val levelMilestones: List<LevelMilestoneReward> = listOf(
        LevelMilestoneReward(
            level = 10,
            requiredSp = 100_000_000L,
            bonusCoins = 500_000L,
            medalId = "medal_bronze_king",
            medalName = "Bronze King",
            frameId = "frame_lv10_bronze",
            frameName = "Bronze King Frame",
            levelTitle = "Bronze Knight",
            entryEffect = "Golden Sparkle Trail"
        ),
        LevelMilestoneReward(
            level = 20,
            requiredSp = 200_000_000L,
            bonusCoins = 1_000_000L,
            medalId = "medal_silver_royal",
            medalName = "Silver Royal",
            frameId = "frame_lv20_silver",
            frameName = "Silver Royal Frame",
            levelTitle = "Silver Baron",
            entryEffect = "Starlight Shimmer Wave"
        ),
        LevelMilestoneReward(
            level = 30,
            requiredSp = 300_000_000L,
            bonusCoins = 1_500_000L,
            medalId = "medal_golden_king",
            medalName = "Golden King",
            frameId = "frame_lv30_golden",
            frameName = "Golden King Frame",
            levelTitle = "Golden Viscount",
            entryEffect = "Royal Gold Crest Entrance"
        ),
        LevelMilestoneReward(
            level = 40,
            requiredSp = 400_000_000L,
            bonusCoins = 2_000_000L,
            medalId = "medal_diamond",
            medalName = "Diamond",
            frameId = "frame_lv40_diamond",
            frameName = "Diamond Sovereign Frame",
            levelTitle = "Diamond Marquis",
            entryEffect = "Prism Diamond Burst"
        ),
        LevelMilestoneReward(
            level = 50,
            requiredSp = 500_000_000L,
            bonusCoins = 2_500_000L,
            medalId = "medal_royal_king",
            medalName = "Royal King",
            frameId = "frame_lv50_royal",
            frameName = "Royal King Frame",
            levelTitle = "Royal Duke",
            entryEffect = "Violet Velvet Spotlight"
        ),
        LevelMilestoneReward(
            level = 60,
            requiredSp = 600_000_000L,
            bonusCoins = 3_000_000L,
            medalId = "medal_legendary",
            medalName = "Legendary",
            frameId = "frame_lv60_legendary",
            frameName = "Legendary Aura Frame",
            levelTitle = "Legendary Archduke",
            entryEffect = "Mystic Thunder Aurora"
        ),
        LevelMilestoneReward(
            level = 70,
            requiredSp = 700_000_000L,
            bonusCoins = 3_500_000L,
            medalId = "medal_emperor",
            medalName = "Emperor",
            frameId = "frame_lv70_emperor",
            frameName = "Emperor Crown Frame",
            levelTitle = "Imperial Prince",
            entryEffect = "Imperial Dragon Banner"
        ),
        LevelMilestoneReward(
            level = 80,
            requiredSp = 800_000_000L,
            bonusCoins = 4_000_000L,
            medalId = "medal_celestial",
            medalName = "Celestial",
            frameId = "frame_lv80_celestial",
            frameName = "Celestial Halo Frame",
            levelTitle = "Celestial Sovereign",
            entryEffect = "Astral Nebula Portal"
        ),
        LevelMilestoneReward(
            level = 90,
            requiredSp = 900_000_000L,
            bonusCoins = 4_500_000L,
            medalId = "medal_phoenix_legend",
            medalName = "Phoenix Legend",
            frameId = "frame_lv90_phoenix",
            frameName = "Phoenix Legend Frame",
            levelTitle = "Phoenix Immortal",
            entryEffect = "Solar Phoenix Wings"
        ),
        LevelMilestoneReward(
            level = 100,
            requiredSp = 1_000_000_000L,
            bonusCoins = 5_000_000L,
            medalId = "medal_ultimate_king",
            medalName = "Ultimate King",
            frameId = "frame_lv100_ultimate",
            frameName = "Ultimate King Frame",
            levelTitle = "Supreme KOK Monarch",
            entryEffect = "Celestial Crown & Fireworks"
        )
    )

    val allMedals: List<MedalCatalogItem> = listOf(
        // 10 Level Milestone Medals
        MedalCatalogItem("medal_bronze_king", "Bronze King", MedalCategory.LEVEL_MILESTONE, "Reach Level 10 (100M SP)", 10, 0xFFCD7F32, 0xFF7A4419),
        MedalCatalogItem("medal_silver_royal", "Silver Royal", MedalCategory.LEVEL_MILESTONE, "Reach Level 20 (200M SP)", 20, 0xFFE2E8F0, 0xFF64748B),
        MedalCatalogItem("medal_golden_king", "Golden King", MedalCategory.LEVEL_MILESTONE, "Reach Level 30 (300M SP)", 30, 0xFFFFD54F, 0xFFB26A00),
        MedalCatalogItem("medal_diamond", "Diamond", MedalCategory.LEVEL_MILESTONE, "Reach Level 40 (400M SP)", 40, 0xFF67E8F9, 0xFF0284C7),
        MedalCatalogItem("medal_royal_king", "Royal King", MedalCategory.LEVEL_MILESTONE, "Reach Level 50 (500M SP)", 50, 0xFFC084FC, 0xFF6D28D9),
        MedalCatalogItem("medal_legendary", "Legendary", MedalCategory.LEVEL_MILESTONE, "Reach Level 60 (600M SP)", 60, 0xFFF472B6, 0xFF9D174D),
        MedalCatalogItem("medal_emperor", "Emperor", MedalCategory.LEVEL_MILESTONE, "Reach Level 70 (700M SP)", 70, 0xFFFBBF24, 0xFF991B1B),
        MedalCatalogItem("medal_celestial", "Celestial", MedalCategory.LEVEL_MILESTONE, "Reach Level 80 (800M SP)", 80, 0xFF818CF8, 0xFF312E81),
        MedalCatalogItem("medal_phoenix_legend", "Phoenix Legend", MedalCategory.LEVEL_MILESTONE, "Reach Level 90 (900M SP)", 90, 0xFFFB923C, 0xFFB91C1C),
        MedalCatalogItem("medal_ultimate_king", "Ultimate King", MedalCategory.LEVEL_MILESTONE, "Reach Level 100 (1B SP)", 100, 0xFFFFF59D, 0xFFD97706),

        // Separate VIP / SVIP Honors (NOT Level Milestones)
        MedalCatalogItem("medal_vip_guardian", "VIP Guardian", MedalCategory.VIP_SVIP, "Activate VIP Membership", null, 0xFFA855F7, 0xFF4C1D95),
        MedalCatalogItem("medal_svip_sovereign", "SVIP Sovereign", MedalCategory.VIP_SVIP, "Activate SVIP Membership", null, 0xFFFFD700, 0xFF78350F),

        // Separate Gift Achievement Honors (NOT Level Milestones)
        MedalCatalogItem("medal_gift_generous", "Generous Heart", MedalCategory.GIFT_ACHIEVEMENT, "Send 10M+ gift coins to others", null, 0xFFFB7185, 0xFF881337),
        MedalCatalogItem("medal_gift_benefactor", "Galaxy Benefactor", MedalCategory.GIFT_ACHIEVEMENT, "Send 100M+ gift coins to others", null, 0xFF22D3EE, 0xFF1E3A8A)
    )

    val allFrames: List<FrameCatalogItem> = listOf(
        // Exclusive Level Frames (Permanent upon milestone claim)
        FrameCatalogItem("frame_lv10_bronze", "Bronze King Frame", FrameCategory.LEVEL, "Level 10 Milestone Reward", 10, 0xFFCD7F32, 0xFFF59E0B, 0xFFD97706),
        FrameCatalogItem("frame_lv20_silver", "Silver Royal Frame", FrameCategory.LEVEL, "Level 20 Milestone Reward", 20, 0xFFF1F5F9, 0xFF94A3B8, 0xFFCBD5E1),
        FrameCatalogItem("frame_lv30_golden", "Golden King Frame", FrameCategory.LEVEL, "Level 30 Milestone Reward", 30, 0xFFFFF176, 0xFFFFA000, 0xFFFFD54F),
        FrameCatalogItem("frame_lv40_diamond", "Diamond Sovereign", FrameCategory.LEVEL, "Level 40 Milestone Reward", 40, 0xFF67E8F9, 0xFF3B82F6, 0xFF00E5FF),
        FrameCatalogItem("frame_lv50_royal", "Royal King Frame", FrameCategory.LEVEL, "Level 50 Milestone Reward", 50, 0xFFC084FC, 0xFFF59E0B, 0xFFA855F7),
        FrameCatalogItem("frame_lv60_legendary", "Legendary Aura", FrameCategory.LEVEL, "Level 60 Milestone Reward", 60, 0xFFF472B6, 0xFF8B5CF6, 0xFFEC4899),
        FrameCatalogItem("frame_lv70_emperor", "Emperor Crown", FrameCategory.LEVEL, "Level 70 Milestone Reward", 70, 0xFFFACC15, 0xFFDC2626, 0xFFF59E0B),
        FrameCatalogItem("frame_lv80_celestial", "Celestial Halo", FrameCategory.LEVEL, "Level 80 Milestone Reward", 80, 0xFF818CF8, 0xFF2DD4BF, 0xFF6366F1),
        FrameCatalogItem("frame_lv90_phoenix", "Phoenix Legend", FrameCategory.LEVEL, "Level 90 Milestone Reward", 90, 0xFFFB923C, 0xFFF43F5E, 0xFFEA580C),
        FrameCatalogItem("frame_lv100_ultimate", "Ultimate King", FrameCategory.LEVEL, "Level 100 Milestone Reward", 100, 0xFFFFF59D, 0xFFD946EF, 0xFFFFD700),

        // VIP & SVIP Frames
        FrameCatalogItem("frame_vip_violet", "VIP Violet Crest", FrameCategory.VIP, "Included with VIP Tier", null, 0xFFA855F7, 0xFF4F7CFF, 0xFF8B5CF6),
        FrameCatalogItem("frame_svip_gold", "SVIP Imperial Gold", FrameCategory.SVIP, "Included with SVIP Tier", null, 0xFFFFE57F, 0xFFD97706, 0xFFFFC107),

        // Gift Achievement Frames
        FrameCatalogItem("frame_gift_patron", "Starlight Patron", FrameCategory.GIFT_ACHIEVEMENT, "Send 25M+ gift coins to others", null, 0xFFFB7185, 0xFFFBBF24, 0xFFF43F5E),
        FrameCatalogItem("frame_gift_dragon", "Celestial Dragon", FrameCategory.GIFT_ACHIEVEMENT, "Send 250M+ gift coins to others", null, 0xFF00E5FF, 0xFFFACC15, 0xFF38BDF8),

        // Special Event Frames
        FrameCatalogItem("frame_event_lotus", "Royal Lotus Gala", FrameCategory.SPECIAL_EVENT, "Special Event / Admin Grant", null, 0xFFF472B6, 0xFFFCD34D, 0xFFE879F9),
        FrameCatalogItem("frame_event_star", "KOK Anniversary Gold", FrameCategory.SPECIAL_EVENT, "Special Event / Admin Grant", null, 0xFFFFD700, 0xFF7C3AED, 0xFFFBBF24)
    )

    /**
     * Level 1..100 calculation:
     * Every 10,000,000 cumulative SP = 1 level tier.
     * Lv 10 = 100M SP, Lv 20 = 200M SP, Lv 50 = 500M SP, Lv 100 = 1,000M (1B) SP.
     */
    fun calculateLevel(sp: Long): Int {
        val safeSp = sp.coerceAtLeast(0L)
        return (safeSp / SP_PER_LEVEL).toInt().coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    fun currentLevelFloorSp(level: Int): Long {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return if (clamped <= 1) 0L else clamped.toLong() * SP_PER_LEVEL
    }

    fun nextLevelTargetSp(level: Int): Long {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return if (clamped >= MAX_LEVEL) MAX_SP_CAP else (clamped + 1).toLong() * SP_PER_LEVEL
    }

    fun levelProgressFraction(sp: Long): Float {
        val level = calculateLevel(sp)
        if (level >= MAX_LEVEL) return 1f
        val floor = currentLevelFloorSp(level)
        val target = nextLevelTargetSp(level)
        val span = (target - floor).coerceAtLeast(1L)
        return ((sp - floor).toDouble() / span.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun levelTitle(level: Int): String {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        val achieved = levelMilestones.lastOrNull { clamped >= it.level }
        return achieved?.levelTitle ?: when {
            clamped >= 5 -> "Rising Star"
            else -> "KOK Explorer"
        }
    }

    fun entryEffectForLevel(level: Int): String {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return levelMilestones.lastOrNull { clamped >= it.level }?.entryEffect ?: "Standard Room Entry"
    }

    fun milestoneForLevel(level: Int): LevelMilestoneReward? =
        levelMilestones.firstOrNull { it.level == level }

    fun findFrame(frameId: String?): FrameCatalogItem? =
        frameId?.takeIf { it.isNotBlank() }?.let { id -> allFrames.firstOrNull { it.id == id } }

    fun findMedal(medalId: String?): MedalCatalogItem? =
        medalId?.takeIf { it.isNotBlank() }?.let { id -> allMedals.firstOrNull { it.id == id } }

    fun frameColors(frameId: String?): Pair<Color, Color>? {
        val frame = findFrame(frameId) ?: return null
        return Color(frame.ringStartHex) to Color(frame.ringEndHex)
    }

    /**
     * Strict SP Rule enforcement:
     * Only completed gifts sent to ANOTHER user's ID earn 1 SP per coin.
     */
    fun calculateEligibleGiftSp(
        senderId: String,
        recipientId: String?,
        giftCoinsSpent: Long,
        txStatus: String
    ): Long {
        if (txStatus != TxStatus.SUCCESS) return 0L
        if (giftCoinsSpent <= 0L) return 0L
        val cleanSender = senderId.trim()
        val target = recipientId?.trim().orEmpty()
        if (
            cleanSender.isEmpty() ||
            cleanSender.equals("SYSTEM", ignoreCase = true) ||
            target.isEmpty() ||
            target == cleanSender ||
            target.equals("SYSTEM", ignoreCase = true)
        ) {
            return 0L
        }
        return giftCoinsSpent
    }

    fun splitCoinDeduction(
        availableCoins: Long,
        bonusCoins: Long,
        deductAmount: Long
    ): Pair<Long, Long> {
        val amount = deductAmount.coerceAtLeast(0L)
        val avail = availableCoins.coerceAtLeast(0L)
        val bonus = bonusCoins.coerceAtLeast(0L)
        val fromAvail = minOf(avail, amount)
        val remaining = amount - fromAvail
        val fromBonus = minOf(bonus, remaining)
        return (avail - fromAvail) to (bonus - fromBonus)
    }

    fun encodeIdList(ids: List<String>): String =
        ids.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(",")

    fun decodeIdList(csv: String?): List<String> =
        csv.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
}
