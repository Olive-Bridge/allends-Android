package com.olivebridge.allends

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.NotificationPermission
import com.olivebridge.allends.navigation.AllEndsRoot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    private lateinit var container: AppContainer
    private lateinit var overrides: Configuration

    private val notificationRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        container.launch { container.notificationPermission.markAsked() }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        container = (newBase.applicationContext as AllEndsApplication).container
        // 첫 화면부터 고른 글자 크기로 그려야 해서 작은 설정 파일을 읽는 동안만 기다린다.
        overrides = runBlocking { container.display.preferences.first() }.toOverrides()
        applyOverrideConfiguration(overrides)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AllEndsTheme {
                AllEndsRoot(container)
            }
        }
        lifecycleScope.launch { container.display.preferences.collect(::apply) }
        // 화면이 다시 만들어질 때는 묻는 창이 아직 떠 있을 수 있어 처음 열 때만 묻는다.
        if (savedInstanceState == null) lifecycleScope.launch { askForNotifications() }
    }

    /** 기도 알림은 처음부터 켜져 있어, 아직 묻지 않았으면 앱을 처음 열 때 한 번 묻는다. */
    private suspend fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!container.reminders.settings.first().isEnabled) return
        if (container.notificationPermission.current() == NotificationPermission.NOT_ASKED) {
            notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private suspend fun apply(preferences: DisplayPreferences) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && preferences.language != null) {
            // 시스템이 기억하므로 비운다. 남겨 두면 시스템 설정에서 바꾼 언어를 되돌리게 된다.
            // 비우면 이 함수가 다시 불리지만, 넘기기 전에 화면이 다시 만들어져도 잃지 않게 먼저 넘긴다.
            preferences.applyToSystem(this)
            container.display.update { it.copy(language = null) }
            return
        }
        preferences.applyToSystem(this)
        if (preferences.toOverrides() != overrides) recreate()
    }
}
