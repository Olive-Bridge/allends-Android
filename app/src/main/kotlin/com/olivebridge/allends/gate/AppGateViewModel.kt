package com.olivebridge.allends.gate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.ConfigRepository
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 저장된 마지막 설정으로 먼저 판정하고, 새 설정을 받거나 공지 기간이 바뀌면 다시 판정한다. */
class AppGateViewModel(
    private val repository: ConfigRepository,
    installedVersion: String,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val installed = AppVersion.parse(installedVersion)
    private val input = MutableStateFlow<Input?>(null)
    private val current = MutableStateFlow<AppGate?>(null)
    private var refresh: Job? = null

    /** 처음 판정하기 전에는 null. */
    val gate: StateFlow<AppGate?> = current.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = repository.cachedConfig()
            // 서버의 답이 먼저 왔으면 저장본으로 덮지 않는다.
            input.update { it ?: Input(cached) }
        }
        viewModelScope.launch { input.collectLatest { if (it != null) judge(it.config) } }
    }

    /** 앱이 앞으로 왔다. 그동안 공지 기간이 바뀌었을 수 있어 다시 판정하고 새 설정을 받는다. */
    fun refresh(language: AppLanguage) {
        judgeAgain()
        refresh?.cancel()
        refresh = viewModelScope.launch {
            // 받지 못하면 저장된 마지막 설정을 계속 쓴다. 오프라인에서도 강제 업데이트는 남는다.
            repository.refreshConfig(language).valueOrNull()?.let { input.value = Input(it) }
        }
    }

    /** 닫을 수 있는 것만 닫힌다. */
    fun dismiss() {
        val gate = current.value ?: return
        if (gate.blocksApp) return
        viewModelScope.launch {
            when (gate) {
                is AppGate.RecommendedUpdate -> repository.dismissUpdate(gate.latest)
                is AppGate.Announcement -> repository.dismissNotice(gate.notice.id)
                is AppGate.RequiredUpdate, AppGate.None -> return@launch
            }
            judgeAgain()
        }
    }

    private fun judgeAgain() = input.update { it?.copy(round = it.round + 1) }

    /** 판정하고, 보이는 공지가 끝나거나 다음 공지가 시작하는 시각마다 다시 판정한다. */
    private suspend fun judge(config: AppConfig?) {
        while (true) {
            val now = now()
            val visible = config?.let { repository.visibleNotices(it, now) }.orEmpty()
            current.value = AppGate.resolve(config?.update, visible, installed, repository.dismissedUpdate())
            val changes = visible.mapNotNull { it.endsAt } + config?.notices.orEmpty().map { it.startsAt }
            val next = changes.filter { it > now }.minOrNull() ?: return
            // 밀리초 아래를 버리면 바뀌기 직전에 깨어 여러 번 판정한다.
            delay(Duration.between(now, next).toMillis() + 1)
        }
    }

    /** [round] 는 같은 설정으로 다시 판정할 때 올린다. */
    private data class Input(val config: AppConfig?, val round: Int = 0)
}
