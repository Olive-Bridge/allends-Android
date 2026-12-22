package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.TodayRepository
import com.olivebridge.allends.core.domain.valueOrNull
import kotlinx.coroutines.CoroutineScope

/** 오프라인에서도 오늘과 내일의 나라가 열리게 미리 받는다. 앱이 앞으로 올 때마다 부른다. */
class DailyContentPreparer(
    private val today: TodayRepository,
    private val countries: CountryRepository,
    private val snapshots: Snapshots,
    private val dates: DateProvider,
    scope: CoroutineScope,
) {
    private val inFlight = SingleFlight<Unit, Unit>(scope)

    /** 오래된 저장본을 지우고 이틀 치를 받는다. 실패는 저장소가 보고하므로 남은 일을 계속한다. */
    suspend fun prepare(language: AppLanguage) = inFlight.run(Unit) {
        snapshots.clean()
        val localToday = dates.today()
        // 서버는 UTC 오늘 ±1일만 받는다. 한국은 오전 9시 전까지 "내일"이 범위 밖이라 묻지 않는다.
        val latest = dates.utcToday().plusDays(1)
        listOf(localToday, localToday.plusDays(1))
            .filter { it <= latest }
            .mapNotNull { today.refreshCountry(it).valueOrNull()?.iso2 }
            .distinct()
            .forEach { countries.refreshDetail(it, language) }
    }
}
