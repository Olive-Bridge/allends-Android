package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.ConfigRepository
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Notice
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.network.ApiResponse
import com.olivebridge.allends.core.network.ConfigDto
import com.olivebridge.allends.core.network.PublicApi
import java.time.Instant

internal const val PLATFORM = "android"

class RemoteConfigRepository(
    private val api: PublicApi,
    snapshots: Snapshots,
    private val settings: LocalSettings,
    private val reporter: DiagnosticReporter,
) : ConfigRepository {
    private val source =
        RemoteSource(OPERATION, ConfigDto.serializer(), snapshots, reporter, toDomain = ConfigDto::toDomain)

    override suspend fun cachedConfig(): AppConfig? = source.cached(SnapshotKey.CONFIG)

    override suspend fun refreshConfig(language: AppLanguage): Outcome<AppConfig, FetchError> {
        var received = 0
        val outcome = source.refresh(SnapshotKey.CONFIG) {
            api.getConfig(PLATFORM, language.tag).also {
                if (it is ApiResponse.Success) received = it.body.notices.size
            }
        }
        if (outcome is Outcome.Success && outcome.value.notices.size < received) {
            // 형식이 틀린 공지를 뺐다. 나머지 설정은 그대로 쓴다.
            reporter.report(DiagnosticFailure(OPERATION, MAPPING_ERROR))
        }
        return outcome
    }

    override suspend fun visibleNotices(config: AppConfig, now: Instant): List<Notice> {
        val dismissed = settings.current().dismissedNoticeIds
        return config.notices.filter { it.isActiveAt(now) && !(it.isDismissible && it.id in dismissed) }
    }

    override suspend fun dismissNotice(id: Int) =
        settings.update { it.copy(dismissedNoticeIds = it.dismissedNoticeIds + id) }

    override suspend fun dismissedUpdate(): AppVersion? = settings.current().dismissedUpdate?.let(AppVersion::parse)

    override suspend fun dismissUpdate(latest: AppVersion) =
        settings.update { it.copy(dismissedUpdate = latest.toString()) }

    private companion object {
        const val OPERATION = "getConfig"
    }
}
