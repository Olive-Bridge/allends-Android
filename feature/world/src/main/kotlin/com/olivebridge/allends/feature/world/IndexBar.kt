package com.olivebridge.allends.feature.world

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing
import kotlin.math.roundToInt

/**
 * 목록 오른쪽에 겹치는 색인. 나라 목록 바로 위([FILTERS_INDEX] 항목 아래)에서 시작해 스크롤을 따라 올라간다.
 * 남은 높이에 다 들어가지 않으면 키를 점으로 접고, 자리가 생기면 다시 편다.
 */
@Composable
internal fun IndexBar(
    list: LazyListState,
    keys: List<String>,
    available: Set<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxHeight().clipToBounds()) {
        val headerBottom by remember(list) {
            derivedStateOf {
                val items = list.layoutInfo.visibleItemsInfo
                val filters = items.find { it.index == FILTERS_INDEX }
                when {
                    filters != null -> filters.offset + filters.size
                    list.firstVisibleItemIndex > FILTERS_INDEX -> 0
                    else -> null
                }
            }
        }
        // 첫 배치 전이거나 나라 목록이 아직 화면 아래에 있으면 색인을 두지 않는다.
        val top = headerBottom?.let { with(LocalDensity.current) { it.toDp() } } ?: return@BoxWithConstraints
        val start = maxOf(Spacing.sm, top)
        val capacity = indexCapacity(maxHeight - start - Spacing.sm)
        val items = remember(keys, available, capacity) { indexBarItems(keys, available, capacity) }
        IndexColumn(items, keys.filter { it in available }, onSelect, Modifier.padding(top = start))
    }
}

/** [height] 안에 들어가는 칸 수. */
internal fun indexCapacity(height: Dp): Int = ((height + SlotGap) / (SlotHeight + SlotGap)).toInt().coerceAtLeast(0)

@Composable
private fun IndexColumn(
    items: List<IndexBarItem>,
    reachable: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    var selected by remember { mutableStateOf<String?>(null) }
    val select = { key: String ->
        selected = key
        onSelect(key)
    }
    val density = LocalDensity.current
    // 칸 높이가 정해져 있어 글자를 끝까지 키우면 위아래 칸과 겹친다.
    val limited = Density(density.density, minOf(density.fontScale, MAX_FONT_SCALE))
    CompositionLocalProvider(LocalDensity provides limited) {
        Column(
            modifier.adjustable(stringResource(R.string.world_index), reachable, selected, select),
            verticalArrangement = Arrangement.spacedBy(SlotGap),
        ) {
            items.forEach { Slot(it, it.key in reachable, onClick = { select(it.key) }) }
        }
    }
}

@Composable
private fun Slot(item: IndexBarItem, isAvailable: Boolean, onClick: () -> Unit) {
    val colors = AllEndsTheme.colors
    Box(
        Modifier.size(IndexBarWidth, SlotHeight).clip(CircleShape).clickable(isAvailable, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when (item) {
            is IndexBarItem.Key -> Text(
                item.key,
                color = if (isAvailable) colors.accent else colors.textDisabled,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                style = AppTypography.caption,
            )

            is IndexBarItem.Fold -> Box(Modifier.size(4.dp).background(colors.accent, CircleShape))
        }
    }
}

/** 화면 읽기에서는 색인 전체가 조절 막대 하나다. 접힌 것과 상관없이 나라가 있는 키를 차례로 오간다. */
private fun Modifier.adjustable(
    label: String,
    keys: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
): Modifier = clearAndSetSemantics {
    if (keys.isEmpty()) return@clearAndSetSemantics
    val current = keys.indexOf(selected).coerceAtLeast(0)
    contentDescription = label
    stateDescription = keys[current]
    onClick {
        onSelect(keys[current])
        true
    }
    if (keys.size > 1) {
        progressBarRangeInfo = ProgressBarRangeInfo(current.toFloat(), 0f..keys.lastIndex.toFloat(), keys.size - 2)
        setProgress { target ->
            val next = target.roundToInt().coerceIn(keys.indices)
            (next != current).also { if (it) onSelect(keys[next]) }
        }
    }
}

internal val IndexBarWidth = 24.dp
private val SlotHeight = 22.dp
private val SlotGap = 2.dp
private const val MAX_FONT_SCALE = 1.2f
