package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.ReportDevice
import com.olivebridge.allends.core.domain.ReportDraft
import com.olivebridge.allends.core.domain.ReportError
import com.olivebridge.allends.core.domain.ReportRepository
import com.olivebridge.allends.core.network.ApiResponse
import com.olivebridge.allends.core.network.PublicApi
import com.olivebridge.allends.core.network.ReportDto
import java.time.Instant

class RemoteReportRepository(
    private val api: PublicApi,
    private val settings: LocalSettings,
    private val device: ReportDevice,
    private val dates: DateProvider,
    private val reporter: DiagnosticReporter,
) : ReportRepository {
    override suspend fun submit(draft: ReportDraft, language: AppLanguage): ReportError? {
        val report = ReportDto(
            category = draft.category.key,
            iso2 = draft.iso2,
            body = draft.body,
            platform = PLATFORM,
            appVersion = device.appVersion,
            osVersion = device.osVersion,
            deviceModel = device.deviceModel,
            lang = language.tag,
        )
        return when (val response = api.createReport(report)) {
            is ApiResponse.Success -> {
                settings.update { it.copy(lastReportSentAtMillis = dates.now().toEpochMilli()) }
                null
            }

            is ApiResponse.Rejected -> errorFor(response)

            is ApiResponse.Failed -> {
                reporter.reportFailed(OPERATION, response)
                ReportError.NETWORK
            }
        }
    }

    override suspend fun lastSentAt(): Instant? = settings.current().lastReportSentAtMillis?.let(Instant::ofEpochMilli)

    private fun errorFor(response: ApiResponse.Rejected): ReportError {
        if (response.status >= 500) return ReportError.SERVER
        if (response.status == 429 || response.code == "RATE_LIMITED") return ReportError.RATE_LIMITED
        // 앱이 서버와 같은 규칙으로 맞춰 보내므로 나머지 거절은 앱의 잘못이다. 신고 내용은 보고하지 않는다.
        reporter.reportRejected(OPERATION, response)
        return if (response.code == "VALIDATION_FAILED") ReportError.INVALID else ReportError.SERVER
    }

    private companion object {
        const val OPERATION = "createReport"
    }
}
