package top.role.android.feature.reading.report

import top.role.android.core.convex.ConvexMobileClient

class ContentReportRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {
        private const val CREATE_REPORT_PATH =
            "mobile/native/account/review:createReportMobile"
    }

    // MARK: - Create Doc Report

    suspend fun createDocReport(
        docId: String,
        reason: MobileReportReason,
        description: String?,
    ): MobileCreateReportResponse {

        val normalizedDescription = description
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val args = buildMap<String, Any?> {

            put("targetType", "doc")
            put("targetId", docId)
            put("reason", reason.name)

            normalizedDescription?.let {
                put("description", it)
            }
        }

        return convex.mutation(
            name = CREATE_REPORT_PATH,
            args = args,
        )
    }
}