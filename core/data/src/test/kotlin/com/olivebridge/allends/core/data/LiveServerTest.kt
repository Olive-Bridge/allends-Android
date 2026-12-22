package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.TOTAL_COUNTRY_COUNT
import com.olivebridge.allends.core.domain.valueOrNull
import com.olivebridge.allends.core.network.PublicApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/**
 * 운영 서버의 실제 응답을 읽기만 해서 모두 해석되는지 본다. 평소와 CI 에서는 건너뛴다.
 *
 * `ALLENDS_LIVE=1 ./gradlew :core:data:testDebugUnitTest --tests '*LiveServerTest' --rerun`
 */
class LiveServerTest {
    @get:Rule
    val fixture = DataFixture()

    @Test
    fun `운영 서버의 응답을 모두 해석한다`() = runBlocking {
        assumeTrue(System.getenv("ALLENDS_LIVE") == "1")
        val api = PublicApi("https://allends-api.olivebridge.net", {})
        val dates = DateProvider()
        val snapshots = Snapshots(fixture.store, dates, fixture.reporter)
        val today = RemoteTodayRepository(api, snapshots, fixture.reporter, this)
        val countries = RemoteCountryRepository(api, snapshots, fixture.reporter, this)
        val world = RemoteWorldRepository(api, snapshots, fixture.reporter, this)
        val settings = LocalSettings(fixture.file("settings"), this + Job(), fixture.reporter)

        val iso2 = requireNotNull(today.refreshCountry(dates.utcToday()).valueOrNull()).iso2
        assertNotNull(world.refreshStats().valueOrNull())
        val config = RemoteConfigRepository(api, snapshots, settings, fixture.reporter)
        assertNotNull(config.refreshConfig(AppLanguage.KOREAN).valueOrNull())
        for (language in AppLanguage.entries) {
            assertEquals(language, countries.refreshDetail(iso2, language).valueOrNull()?.content?.language)
        }

        val list = requireNotNull(countries.refreshCountries().valueOrNull())
        assertEquals(TOTAL_COUNTRY_COUNT, list.size)
        assertEquals(emptyList<String>(), list.filter { it.continent == null }.map { it.iso2 })
        // 서버에 캐시가 없는 나라는 하나에 5초쯤 걸리고 Joshua Project 까지 요청이 가므로 몇 나라만 본다.
        for (sample in list.filterIndexed { index, _ -> index % 20 == 0 }) {
            assertNotNull(sample.iso2, countries.refreshDetail(sample.iso2, AppLanguage.ENGLISH).valueOrNull())
        }
        assertEquals(emptyList<Any>(), fixture.reported)
    }
}
