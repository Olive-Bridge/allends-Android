package com.olivebridge.allends.feature.world

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * 고정한 나라를 끌어서 옮기는 동안의 상태.
 *
 * @param firstIndex 목록에서 고정한 나라가 시작하는 자리
 * @param itemKey ISO2 를 목록 항목의 key 로 바꾼다
 */
@Stable
internal class PinReorderState(
    private val list: LazyListState,
    private val firstIndex: Int,
    private val itemKey: (String) -> Any,
) {
    /** 끌기 시작한 뒤의 순서. 저장한 순서가 화면에 돌아오면 [clear] 로 비운다. */
    var order by mutableStateOf<List<String>?>(null)
        private set
    var dragged by mutableStateOf<String?>(null)
        private set

    /** 끄는 줄이 제자리에서 떨어진 거리. */
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(iso2: String, visible: List<String>) {
        order = visible
        dragged = iso2
        offset = 0f
    }

    fun dragBy(delta: Float) {
        offset += delta
        moveIfCrossed()
    }

    /** 손을 뗀 뒤의 순서. */
    fun drop(): List<String>? {
        dragged = null
        offset = 0f
        return order
    }

    fun clear() {
        if (dragged == null) order = null
    }

    /** 화면 끝에 가까이 끌고 있으면 목록을 민다. 끄는 동안 돌린다. */
    suspend fun scrollAtEdges() {
        while (true) {
            withFrameNanos {}
            val order = order ?: continue
            val info = list.layoutInfo
            val item = info.visibleItemsInfo.find { it.key == dragged?.let(itemKey) } ?: continue
            val top = item.offset + offset
            val step = item.size / EDGE_SCROLL_FRAMES
            val delta = when {
                top < info.viewportStartOffset && order.first() != dragged -> -step
                top + item.size > info.viewportEndOffset && order.last() != dragged -> step
                else -> continue
            }
            dragBy(list.scrollBy(delta))
        }
    }

    private fun moveIfCrossed() {
        val iso2 = dragged ?: return
        val order = order ?: return
        val from = order.indexOf(iso2)
        val rows = list.layoutInfo.visibleItemsInfo.filter { it.index - firstIndex in order.indices }
        // 앞서 옮긴 결과가 아직 배치되지 않았으면 자리가 맞지 않으므로 다음 움직임을 기다린다.
        val row = rows.find { it.key == itemKey(iso2) && it.index - firstIndex == from } ?: return
        val center = (row.offset + offset + row.size / 2f)
            .coerceIn(rows.first().offset.toFloat(), rows.last().run { offset + size - 1f })
        val target = rows.find { center >= it.offset && center < it.offset + it.size } ?: return
        if (target.key == row.key) return
        val to = target.index - firstIndex
        // 맨 위에 보이는 줄이 움직이면 목록이 그 줄을 따라 스크롤된다. 지금 자리를 지키게 한다.
        list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        this.order = order.toMutableList().apply { add(to, removeAt(from)) }
        val newTop = if (to > from) target.offset + target.size - row.size else target.offset
        offset += row.offset - newTop
    }
}

/** 화면 끝에서 한 줄을 넘기는 데 걸리는 프레임 수. */
private const val EDGE_SCROLL_FRAMES = 8f
