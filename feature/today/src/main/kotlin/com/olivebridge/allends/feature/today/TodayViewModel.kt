package com.olivebridge.allends.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.TodayRepository
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TodayUiState {
    data object Loading : TodayUiState

    /** [isPrayed] 는 [date] 에 이 나라를 기도했는지. */
    data class Loaded(val detail: CountryDetail, val date: LocalDate, val isPrayed: Boolean) : TodayUiState

    data object Failed : TodayUiState
}

class TodayViewModel(
    private val today: TodayRepository,
    private val countries: CountryRepository,
    private val prayerRecords: PrayerRecordRepository,
    private val dates: DateProvider,
) : ViewModel() {
    /** 어느 날, 어느 언어의 화면인지. 둘 중 하나라도 바뀌면 앞의 내용은 없는 것과 같다. */
    private data class Request(val date: LocalDate, val language: AppLanguage)

    private sealed interface Content {
        data object Loading : Content

        data class Shown(val detail: CountryDetail, val request: Request) : Content

        data object Failed : Content
    }

    private val content = MutableStateFlow<Content>(Content.Loading)
    private var loading: Pair<Request, Job>? = null
    private var refreshed: Pair<Request, Instant>? = null

    val state: StateFlow<TodayUiState> = combine(content, prayerRecords.records) { content, records ->
        when (content) {
            Content.Loading -> TodayUiState.Loading

            Content.Failed -> TodayUiState.Failed

            is Content.Shown -> {
                val date = content.request.date
                TodayUiState.Loaded(content.detail, date, PrayerRecord(content.detail.iso2, date) in records)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState.Loading)

    /** 저장된 오늘의 나라를 먼저 보이고 서버 값으로 바꾼다. 읽는 중이거나 방금 받았으면 아무것도 하지 않는다. */
    fun load(language: AppLanguage) {
        val request = Request(dates.today(), language)
        val current = loading
        if (current != null && current.first == request && current.second.isActive) return
        if (isFresh(request)) return
        current?.second?.cancel()
        loading = request to viewModelScope.launch { read(request) }
    }

    /**
     * 보이는 나라를 오늘 기도했다고 남긴다. 저장하지 못했으면 false.
     *
     * 자정이 지나고 새 나라를 읽기 전이면 남기지 않는다. 어제의 나라가 오늘 날짜로 남지 않게 하기 위해서다.
     */
    suspend fun pray(): Boolean {
        val shown = content.value as? Content.Shown ?: return true
        if (shown.request.date != dates.today()) return true
        return prayerRecords.add(PrayerRecord(shown.detail.iso2, shown.request.date))
    }

    private suspend fun read(request: Request) {
        if (!isShown(request)) {
            content.value = Content.Loading
            today.cachedCountry(request.date)
                ?.let { countries.cachedDetail(it.iso2, request.language) }
                ?.let { content.value = Content.Shown(it, request) }
        }
        val iso2 = today.refreshCountry(request.date).valueOrNull()?.iso2
        val detail = iso2?.let { countries.refreshDetail(it, request.language).valueOrNull() }
        if (detail != null) {
            content.value = Content.Shown(detail, request)
            refreshed = request to dates.now()
            return
        }
        // 상세만 받지 못했으면 서버가 고른 나라의 저장본을 쓴다. 저장된 것과 나라가 달라졌을 수 있다.
        val saved = iso2?.let { countries.cachedDetail(it, request.language) }
        if (saved != null) {
            content.value = Content.Shown(saved, request)
        } else if (!isShown(request)) {
            content.value = Content.Failed
        }
    }

    private fun isShown(request: Request) = (content.value as? Content.Shown)?.request == request

    private fun isFresh(request: Request): Boolean {
        val (last, at) = refreshed ?: return false
        val elapsed = Duration.between(at, dates.now())
        // 기기 시계를 되돌려 음수가 되면 오래된 것으로 본다.
        return last == request && isShown(request) && !elapsed.isNegative && elapsed < REFRESH_INTERVAL
    }

    private companion object {
        val REFRESH_INTERVAL: Duration = Duration.ofMinutes(10)
    }
}
