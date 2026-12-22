package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.ReportCategory
import com.olivebridge.allends.core.domain.ReportDraft
import com.olivebridge.allends.core.domain.ReportError
import com.olivebridge.allends.core.domain.ReportRepository
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.Duration
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** 오류 신고 작성. 보내지 못하면 쓴 내용을 그대로 둔다. */
class ReportViewModel(
    private val reports: ReportRepository,
    private val countryRepository: CountryRepository,
    private val dates: DateProvider,
) : ViewModel() {
    val body = TextFieldState()

    /** 처음에는 고르지 않은 상태다. */
    var category: ReportCategory? by mutableStateOf(null)
        private set

    /** 잘못된 정보의 나라. 고르지 않아도 된다. */
    var iso2: String? by mutableStateOf(null)

    /** 고를 수 있는 나라의 ISO2. 목록을 받지 못했으면 비어 있다. */
    var countries: List<String> by mutableStateOf(emptyList())
        private set
    var isSending by mutableStateOf(false)
        private set

    /** 보낸 지 [COOLDOWN] 이 지나지 않아 다시 보낼 수 없다. */
    var isCoolingDown by mutableStateOf(false)
        private set
    private var isSent by mutableStateOf(false)
    private var cooldown: Job? = null
    private val channel = Channel<ReportError?>(Channel.BUFFERED)

    /** 보낼 때마다 나오는 결과. 보냈으면 null, 아니면 실패한 이유다. */
    val results: Flow<ReportError?> = channel.receiveAsFlow()

    val bodyLength get() = ReportDraft.lengthOf(body.text.toString())

    /** 넘치면 음수다. */
    val remainingLength get() = ReportDraft.BODY_LENGTH.last - bodyLength
    val isBodyTooShort get() = bodyLength in 1 until ReportDraft.BODY_LENGTH.first
    val canSubmit get() = draft?.isValid == true && !isSending && !isCoolingDown

    /** 뒤로 갈 때 버릴지 물어야 하는지. */
    val hasUnsentInput get() = !isSent && (category != null || bodyLength > 0)

    private val draft get() = category?.let { ReportDraft(it, iso2, body.text.toString()) }

    fun select(category: ReportCategory) {
        this.category = category
        if (category != ReportCategory.WRONG_INFO) iso2 = null
    }

    /** 화면이 보일 때마다 부른다. */
    fun refresh() {
        viewModelScope.launch {
            // 세계 탭을 연 적이 없으면 저장된 목록이 없다.
            val list = countryRepository.cachedCountries() ?: countryRepository.refreshCountries().valueOrNull()
            countries = list.orEmpty().map { it.iso2 }
        }
        watchCooldown()
    }

    fun submit(language: AppLanguage) {
        val draft = draft
        if (draft == null || !canSubmit) return
        isSending = true
        viewModelScope.launch {
            val error = reports.submit(draft, language)
            isSent = error == null
            isSending = false
            channel.send(error)
            watchCooldown()
        }
    }

    private fun watchCooldown() {
        cooldown?.cancel()
        cooldown = viewModelScope.launch {
            do {
                val elapsed = reports.lastSentAt()?.let { Duration.between(it, dates.now()) }
                // 기기 시각을 되돌려 보낸 시각이 미래가 되면 막지 않는다. 횟수는 서버가 다시 막는다.
                val remaining = elapsed?.takeIf { it in Duration.ZERO..<COOLDOWN }?.let { COOLDOWN - it }
                isCoolingDown = remaining != null
                remaining?.let { delay(it.toMillis().coerceAtLeast(1)) }
            } while (remaining != null)
        }
    }

    companion object {
        /** 다시 보낼 수 있을 때까지의 시간. */
        val COOLDOWN: Duration = Duration.ofSeconds(60)
    }
}
