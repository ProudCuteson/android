package top.role.android.feature.main.navigation

import top.role.android.feature.reading.interaction.ContentInteractionRepository
import top.role.android.feature.reading.report.ContentReportRepository
import top.role.android.feature.reading.block.ContentBlockRepository
import top.role.android.feature.reading.reward.ContentRewardRepository
import top.role.android.feature.reading.comment.ContentCommentRepository

data class ContentEngagementDependencies(
    val interactionRepository: ContentInteractionRepository,
    val reportRepository: ContentReportRepository,
    val blockRepository: ContentBlockRepository,
    val rewardRepository: ContentRewardRepository,
    val commentRepository: ContentCommentRepository,
)