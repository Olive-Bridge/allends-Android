package com.olivebridge.allends.push

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

/** 알림이나 공유 링크를 눌러 열 나라. 열 수 있을 때까지 화면이 다시 만들어져도 남는다. 마지막 하나만 기억한다. */
class PushLinkViewModel(private val state: SavedStateHandle) : ViewModel() {
    val country: StateFlow<String?> = state.getStateFlow(COUNTRY, null)

    fun open(iso2: String) {
        state[COUNTRY] = iso2
    }

    fun opened() {
        state[COUNTRY] = null
    }

    private companion object {
        const val COUNTRY = "country"
    }
}
