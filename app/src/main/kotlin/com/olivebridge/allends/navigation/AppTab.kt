package com.olivebridge.allends.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.olivebridge.allends.R
import com.olivebridge.allends.core.navigation.Route

/** 하단 탭. 탭마다 자기 화면 스택을 가진다. */
enum class AppTab(val root: Route, @param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    TODAY(Route.Today, R.string.tab_today, R.drawable.ic_tab_today),
    WORLD(Route.World, R.string.tab_world, R.drawable.ic_tab_world),
    MY_PRAYER(Route.MyPrayer, R.string.tab_my_prayer, R.drawable.ic_tab_my_prayer),
    SETTINGS(Route.Settings, R.string.tab_settings, R.drawable.ic_tab_settings),
}
