package com.olivebridge.allends.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.olivebridge.allends.core.navigation.Route

/** 탭 막대와 지금 고른 탭의 화면. Route 를 실제 화면으로 바꾸는 곳은 여기뿐이다. */
@Composable
fun AllEndsRoot() {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    val backStacks = AppTab.entries.associateWith { rememberNavBackStack(it.root) }
    val backStack = backStacks.getValue(selectedTab)
    // 다른 탭에 갔다 와도 스크롤 위치 같은 화면 상태를 지킨다.
    val stateHolder = rememberSaveableStateHolder()

    Scaffold(
        bottomBar = { TabBar(selectedTab, onSelect = { selectedTab = it }) },
    ) { padding ->
        stateHolder.SaveableStateProvider(selectedTab) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.padding(padding),
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider<NavKey> {
                    entry<Route.Today> { TabPlaceholder(AppTab.TODAY) }
                    entry<Route.World> { TabPlaceholder(AppTab.WORLD) }
                    entry<Route.MyPrayer> { TabPlaceholder(AppTab.MY_PRAYER) }
                    entry<Route.Settings> { TabPlaceholder(AppTab.SETTINGS) }
                },
            )
        }
    }

    // 탭 첫 화면에서 뒤로 가면 오늘 탭으로, 오늘 탭에서는 앱 밖으로 나간다.
    BackHandler(enabled = selectedTab != AppTab.TODAY && backStack.size == 1) {
        selectedTab = AppTab.TODAY
    }
}

@Composable
private fun TabBar(selectedTab: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationBar {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selectedTab,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.title)) },
            )
        }
    }
}

/** 피처 화면이 생기기 전까지 쓰는 자리. */
@Composable
private fun TabPlaceholder(tab: AppTab) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(tab.title), style = MaterialTheme.typography.headlineSmall)
    }
}
