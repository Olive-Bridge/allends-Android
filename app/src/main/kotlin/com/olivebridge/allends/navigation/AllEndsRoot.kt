package com.olivebridge.allends.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.olivebridge.allends.AppContainer
import com.olivebridge.allends.BuildConfig
import com.olivebridge.allends.core.designsystem.AppToastState
import com.olivebridge.allends.core.designsystem.LimitedFontScale
import com.olivebridge.allends.core.navigation.Route
import com.olivebridge.allends.feature.myprayer.MonthlyPrayersScreen
import com.olivebridge.allends.feature.myprayer.MonthlyPrayersViewModel
import com.olivebridge.allends.feature.myprayer.MyPrayerScreen
import com.olivebridge.allends.feature.myprayer.MyPrayerViewModel
import com.olivebridge.allends.feature.myprayer.PrayedCountriesScreen
import com.olivebridge.allends.feature.myprayer.PrayedCountriesViewModel
import com.olivebridge.allends.feature.settings.LanguageScreen
import com.olivebridge.allends.feature.settings.PrivacyPolicyScreen
import com.olivebridge.allends.feature.settings.ReportScreen
import com.olivebridge.allends.feature.settings.ReportViewModel
import com.olivebridge.allends.feature.settings.SettingsScreen
import com.olivebridge.allends.feature.settings.SettingsViewModel
import com.olivebridge.allends.feature.today.TodayScreen
import com.olivebridge.allends.feature.today.TodayViewModel
import com.olivebridge.allends.feature.world.CountryDetailScreen
import com.olivebridge.allends.feature.world.CountryDetailViewModel
import com.olivebridge.allends.feature.world.WorldScreen
import com.olivebridge.allends.feature.world.WorldViewModel

/**
 * 탭 막대와 지금 고른 탭의 화면. Route 를 실제 화면으로 바꾸는 곳은 여기뿐이다.
 *
 * @param linkedCountry 알림이나 공유 링크를 눌러 열 나라. 열고 나면 [onLinkOpened] 를 부른다.
 */
@Composable
fun AllEndsRoot(container: AppContainer, linkedCountry: String?, onLinkOpened: () -> Unit) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    val backStacks = AppTab.entries.associateWith { rememberNavBackStack(it.root) }
    val backStack = backStacks.getValue(selectedTab)
    LaunchedEffect(linkedCountry) {
        if (linkedCountry == null) return@LaunchedEffect
        // 세계 탭에 쌓인 화면 대신 그 나라를 연다. 뒤로 가면 나라 목록이다.
        val world = backStacks.getValue(AppTab.WORLD)
        while (world.size > 1) world.removeAt(world.lastIndex)
        world.add(Route.Country(linkedCountry))
        selectedTab = AppTab.WORLD
        onLinkOpened()
    }
    // 신고를 보낸 화면이 닫힌 뒤 설정 화면에 뜨는 알림이라 두 화면이 함께 쓴다.
    val reportToasts = remember { AppToastState() }
    // 보이지 않는 탭의 화면도 기억해 두어야 다른 탭에 갔다 와도 ViewModel 과 스크롤 위치가 남는다.
    val entries = backStacks.mapValues { (tab, stack) -> rememberTabEntries(tab, stack, container, reportToasts) }

    Scaffold(
        bottomBar = { TabBar(selectedTab, onSelect = { selectedTab = it }) },
    ) { padding ->
        // 탭을 바꿀 때는 화면 전환 효과 없이 바로 바꾼다.
        key(selectedTab) {
            NavDisplay(
                entries = entries.getValue(selectedTab),
                // 위쪽은 화면마다 맡는다. 나라 화면의 사진은 상태 표시줄 뒤까지 올라간다.
                modifier = Modifier
                    .padding(bottom = padding.calculateBottomPadding())
                    .consumeWindowInsets(PaddingValues(bottom = padding.calculateBottomPadding())),
                onBack = { backStack.removeLastOrNull() },
            )
        }
    }

    // 탭 첫 화면에서 뒤로 가면 오늘 탭으로, 오늘 탭에서는 앱 밖으로 나간다.
    BackHandler(enabled = selectedTab != AppTab.TODAY && backStack.size == 1) {
        selectedTab = AppTab.TODAY
    }
}

@Composable
private fun rememberTabEntries(
    tab: AppTab,
    backStack: NavBackStack<NavKey>,
    container: AppContainer,
    reportToasts: AppToastState,
): List<NavEntry<NavKey>> = rememberDecoratedNavEntries(
    backStack = backStack,
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        // 화면이 스택에서 빠질 때 그 화면의 ViewModel 도 정리한다.
        rememberViewModelStoreNavEntryDecorator(),
    ),
    entryProvider = entryProvider {
        entry<Route.Today> {
            TodayScreen(
                viewModel {
                    with(container) { TodayViewModel(today, countries, prayerRecords, dates) }
                },
            )
        }
        entry<Route.World> {
            WorldScreen(
                viewModel { with(container) { WorldViewModel(world, countries, pinnedCountries) } },
                onOpenCountry = { backStack.add(Route.Country(it)) },
            )
        }
        entry<Route.MyPrayer> {
            MyPrayerScreen(
                viewModel {
                    with(container) {
                        MyPrayerViewModel(prayerRecords, countries, reminders, notificationPermission, dates)
                    }
                },
                onShowCountries = { backStack.add(Route.PrayedCountries) },
                onShowMonths = { backStack.add(Route.MonthlyPrayers) },
            )
        }
        entry<Route.MonthlyPrayers> {
            MonthlyPrayersScreen(
                viewModel { with(container) { MonthlyPrayersViewModel(prayerRecords, dates) } },
                onBack = { backStack.removeLastOrNull() },
            )
        }
        entry<Route.PrayedCountries> {
            PrayedCountriesScreen(
                viewModel { with(container) { PrayedCountriesViewModel(prayerRecords, countries) } },
                onBack = { backStack.removeLastOrNull() },
                onOpenCountry = { backStack.add(Route.Country(it)) },
            )
        }
        entry<Route.Settings> {
            SettingsScreen(
                viewModel { with(container) { SettingsViewModel(BuildConfig.VERSION_NAME, display, config) } },
                reportToasts,
                onOpenLanguage = { backStack.add(Route.Language) },
                onOpenReport = { backStack.add(Route.Report) },
                onOpenPrivacyPolicy = { backStack.add(Route.PrivacyPolicy) },
            )
        }
        entry<Route.Language> {
            LanguageScreen(onSelect = container::selectLanguage, onBack = { backStack.removeLastOrNull() })
        }
        entry<Route.Report> {
            ReportScreen(
                viewModel { with(container) { ReportViewModel(reports, countries, dates) } },
                sentToasts = reportToasts,
                onBack = { backStack.removeLastOrNull() },
            )
        }
        entry<Route.PrivacyPolicy> { PrivacyPolicyScreen(onBack = { backStack.removeLastOrNull() }) }
        // 같은 나라를 두 탭에서 열어도 ViewModel 을 나눠 쓰지 않게 탭까지 넣어 구분한다.
        entry<Route.Country>(clazzContentKey = { "$tab/${it.iso2}" }) { route ->
            CountryDetailScreen(
                viewModel {
                    with(container) {
                        CountryDetailViewModel(route.iso2, countries, prayerRecords, pinnedCountries, dates)
                    }
                },
                onBack = { backStack.removeLastOrNull() },
            )
        }
    },
)

@Composable
private fun TabBar(selectedTab: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationBar {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selectedTab,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = {
                    // 폭이 정해진 칸이라 글자를 끝까지 키우면 이름이 낱말 중간에서 끊긴다.
                    LimitedFontScale {
                        Text(stringResource(tab.title), textAlign = TextAlign.Center)
                    }
                },
            )
        }
    }
}
