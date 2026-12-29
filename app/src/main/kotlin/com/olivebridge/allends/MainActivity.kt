package com.olivebridge.allends

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.LocalOverlaysAllowed
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.NotificationPermission
import com.olivebridge.allends.gate.AppGate
import com.olivebridge.allends.gate.AppGateDialog
import com.olivebridge.allends.gate.AppGateViewModel
import com.olivebridge.allends.navigation.AllEndsRoot
import com.olivebridge.allends.push.PushLinkViewModel
import com.olivebridge.allends.push.emergencyCountry
import com.olivebridge.allends.push.sharedCountry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    private lateinit var container: AppContainer
    private lateinit var overrides: Configuration
    private val gateViewModel by viewModels<AppGateViewModel> {
        viewModelFactory { initializer { AppGateViewModel(container.config, BuildConfig.VERSION_NAME) } }
    }

    private val linkViewModel by viewModels<PushLinkViewModel> {
        viewModelFactory { initializer { PushLinkViewModel(createSavedStateHandle()) } }
    }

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
                val gate by gateViewModel.gate.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalOverlaysAllowed provides (gate == AppGate.None)) {
                    val linked by linkViewModel.country.collectAsStateWithLifecycle()
                    // 판정하기 전이거나 앱을 막는 동안에는 미뤄 두었다가 풀리면 연다.
                    AllEndsRoot(container, linked.takeIf { gate?.blocksApp == false }, linkViewModel::opened)
                }
                gate?.let { AppGateDialog(it, gateViewModel::dismiss, onLeave = { moveTaskToBack(true) }) }
            }
        }
        lifecycleScope.launch { container.display.preferences.collect(::apply) }
        lifecycleScope.launch {
            // 언어를 바꾸면 화면이 다시 만들어져 새 언어의 공지를 받는다.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val language = container.language()
                gateViewModel.refresh(language)
                // 채널이 있어야 뒤에서 온 푸시가 그 채널로 뜨므로 구독보다 먼저 만든다.
                container.emergencyNotifications.createChannel()
                container.emergencyTopics?.sync(language)
            }
        }
        // 화면이 다시 만들어질 때는 묻는 창이 아직 떠 있을 수 있어 처음 열 때만 묻는다.
        if (savedInstanceState == null) lifecycleScope.launch { askForNotifications() }
        // 최근 앱 목록에서 다시 열면 예전에 누른 알림이나 링크의 인텐트가 그대로 온다.
        val isFromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !isFromRecents) openLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        (intent.emergencyCountry() ?: intent.sharedCountry())?.let(linkViewModel::open)
    }

    /** 기도 알림은 처음부터 켜져 있어, 아직 묻지 않았으면 앱을 처음 열 때 한 번 묻는다. */
    private suspend fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        // 강제 업데이트나 막는 공지 위에 묻는 창이 뜨지 않게 풀릴 때까지 기다린다.
        gateViewModel.gate.first { it != null && !it.blocksApp }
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
