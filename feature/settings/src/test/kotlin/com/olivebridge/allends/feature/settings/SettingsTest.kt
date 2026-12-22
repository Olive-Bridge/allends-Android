package com.olivebridge.allends.feature.settings

import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.FakeConfigRepository
import com.olivebridge.allends.core.domain.FakeDisplayPreferencesRepository
import com.olivebridge.allends.core.domain.TextSize
import com.olivebridge.allends.core.domain.UpdatePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun policy(latest: String): UpdatePolicy {
        val version = checkNotNull(AppVersion.parse(latest))
        return UpdatePolicy(version, version, "https://store")
    }

    @Test
    fun `새 버전이 있으면 세 자리로 보인다`() {
        val latest = mapOf("2" to "2.0.0", "1.10" to "1.10.0", "1.2.3.4" to "1.2.3.4")
        for ((version, shown) in latest) {
            val expected = VersionStatus.UpdateAvailable(shown, "https://store")
            assertEquals(expected, VersionStatus.of("1.2.0", policy(version)))
        }
    }

    @Test
    fun `설치 버전이 최신과 같거나 높으면 최신이고 알 수 없으면 현재 버전만 보인다`() {
        for (installed in listOf("1.2.0", "1.2", "1.3.0")) {
            assertEquals(VersionStatus.UpToDate, VersionStatus.of(installed, policy("1.2.0")))
        }
        assertEquals(VersionStatus.Unknown, VersionStatus.of("1.2.0", null))
        assertEquals(VersionStatus.Unknown, VersionStatus.of("1.2.0-beta", policy("1.2.0")))
    }

    @Test
    fun `고른 설정을 저장하고 저장된 정책으로 버전 줄을 정한다`() = runTest(dispatcher) {
        val display = FakeDisplayPreferencesRepository()
        val viewModel =
            SettingsViewModel("1.0.0", display, FakeConfigRepository(AppConfig(policy("1.0.0"), emptyList())))
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        assertEquals(SettingsUiState(DisplayPreferences(), VersionStatus.Unknown), viewModel.state.value)

        viewModel.setAppearance(AppearanceMode.DARK)
        viewModel.setTextSize(TextSize.LARGE)
        viewModel.refresh()
        runCurrent()
        val chosen = DisplayPreferences(AppearanceMode.DARK, TextSize.LARGE)
        assertEquals(chosen, display.preferences.value)
        assertEquals(SettingsUiState(chosen, VersionStatus.UpToDate), viewModel.state.value)
    }

    @Test
    fun `처리방침 화면은 우리 사이트의 https 주소만 안에서 연다`() {
        val targets = mapOf(
            PrivacyPolicyLink.url(AppLanguage.SIMPLIFIED_CHINESE) to LinkTarget.INSIDE,
            "https://OliveBridge.net/allends/support" to LinkTarget.INSIDE,
            "http://olivebridge.net/allends/privacy" to LinkTarget.OUTSIDE,
            "https://olivebridge.net.example.com/" to LinkTarget.OUTSIDE,
            "https://www.olivebridge.net/" to LinkTarget.OUTSIDE,
            "mailto:help@example.com" to LinkTarget.OUTSIDE,
            "intent://scan/#Intent;end" to LinkTarget.BLOCKED,
            "file:///data/data" to LinkTarget.BLOCKED,
            "https://a b" to LinkTarget.BLOCKED,
        )
        assertEquals(targets, targets.mapValues { PrivacyPolicyLink.target(it.key) })
    }
}
