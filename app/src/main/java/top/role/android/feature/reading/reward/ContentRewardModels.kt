package top.role.android.feature.reading.reward

import kotlinx.serialization.Serializable

// MARK: - Preset

@Serializable
data class ContentRewardPreset(
    val key: String,
    val amountC: Double,
    val label: String,
    val sortOrder: Double,
)

// MARK: - Panel

@Serializable
data class ContentRewardPanel(
    val targetType: String,
    val targetId: String,
    val publishId: String,

    val enabled: Boolean,
    val canReward: Boolean,
    val isOwner: Boolean,

    val balance: Double,
    val spendableCredits: Double,

    val rewardCount: Double,
    val rewardAmountC: Double,

    val presets: List<ContentRewardPreset> = emptyList(),
)

// MARK: - Panel Response

@Serializable
data class ContentRewardPanelResponse(
    val ok: Boolean,
    val panel: ContentRewardPanel? = null,
    val code: String? = null,
    val reason: String? = null,
)

// MARK: - Send Response

@Serializable
data class ContentSendRewardResponse(
    val ok: Boolean,

    val amountC: Double? = null,
    val balanceAfter: Double? = null,

    val presetKey: String? = null,
    val presetLabel: String? = null,

    val spendTransactionId: String? = null,
    val incomeTransactionId: String? = null,
    val creditEarningEntryId: String? = null,

    val code: String? = null,
    val reason: String? = null,

    val requiredC: Double? = null,
    val currentCredits: Double? = null,
)

// MARK: - Action Result

enum class ContentRewardActionResult {
    SUCCESS,
    INSUFFICIENT_CREDITS,
    UNAVAILABLE,
    FAILED,
}