package com.olivebridge.allends.feature.world

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTextButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Spacing

/** 고정한 나라와 끌어서 옮기는 상태. */
internal class PinnedRows(
    val countries: List<NamedCountry>,
    val reorder: PinReorderState,
    val onReorder: (List<String>) -> Unit,
)

@Composable
internal fun rememberPinnedRows(
    pinned: List<NamedCountry>,
    list: LazyListState,
    onReorder: (List<String>) -> Unit,
): PinnedRows {
    val reorder = remember(list) { PinReorderState(list, FIRST_PINNED_INDEX, ::pinnedKey) }
    // 저장한 순서가 돌아왔다.
    LaunchedEffect(pinned) { reorder.clear() }
    if (reorder.dragged != null) LaunchedEffect(Unit) { reorder.scrollAtEdges() }

    val byCode = pinned.associateBy { it.iso2 }
    val moved = reorder.order?.takeIf { it.toSet() == byCode.keys }?.map(byCode::getValue)
    return PinnedRows(moved ?: pinned, reorder, onReorder)
}

@Composable
internal fun PinnedTitle(canReorder: Boolean, isEditing: Boolean, onToggleEditing: () -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.world_pinned),
            Modifier
                .weight(1f)
                .padding(start = Spacing.xs, top = Spacing.md, bottom = Spacing.sm)
                .semantics { heading() },
            color = AllEndsTheme.colors.accent,
            fontWeight = FontWeight.Bold,
            style = AppTypography.caption,
        )
        if (canReorder) {
            AppTextButton(
                stringResource(if (isEditing) R.string.world_done else R.string.world_reorder),
                onToggleEditing,
            )
        }
    }
}

internal fun LazyListScope.pinnedRows(
    rows: PinnedRows,
    isEditing: Boolean,
    onOpen: (String) -> Unit,
    onUnpin: (String) -> Unit,
    modifier: Modifier,
) {
    itemsIndexed(rows.countries, key = { _, it -> pinnedKey(it.iso2) }) { index, country ->
        val isLast = index == rows.countries.lastIndex
        val shape = rowShape(isFirst = index == 0, isLast)
        val isDragged = rows.reorder.dragged == country.iso2
        // 끄는 줄은 손가락을 따라가고, 나머지는 바뀐 자리로 미끄러진다.
        val placed = if (isDragged) {
            Modifier.zIndex(1f).graphicsLayer { translationY = rows.reorder.offset }
        } else {
            Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
        }
        if (isEditing) {
            val lifted = rowShape(isFirst = true, isLast = true)
            val card = if (isDragged) Modifier.shadow(Spacing.sm, lifted) else Modifier.clip(shape)
            Box(placed.then(modifier).then(card)) {
                EditingRow(rows, country, index, hasDivider = !isLast && !isDragged)
            }
        } else {
            CountryRow(
                country,
                isPinned = true,
                shape,
                hasDivider = !isLast,
                onOpen = { onOpen(country.iso2) },
                onTogglePin = { onUnpin(country.iso2) },
                placed.then(modifier),
            )
        }
    }
}

/** 손잡이를 끌어 옮기는 줄. 화면 읽기에서는 위·아래로 옮기는 동작을 쓴다. */
@Composable
private fun EditingRow(rows: PinnedRows, country: NamedCountry, index: Int, hasDivider: Boolean) {
    val colors = AllEndsTheme.colors
    val iso2s = rows.countries.map { it.iso2 }
    val moveUp = stringResource(R.string.world_move_up)
    val moveDown = stringResource(R.string.world_move_down)
    val move = { to: Int -> rows.onReorder(iso2s.toMutableList().apply { add(to, removeAt(index)) }) }
    RowSurface(
        country,
        colors.accentTint,
        hasDivider,
        Modifier.semantics(mergeDescendants = true) {
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction(moveUp) { move(index - 1).let { true } })
                if (index < iso2s.lastIndex) add(CustomAccessibilityAction(moveDown) { move(index + 1).let { true } })
            }
        },
    ) {
        Box(
            Modifier.size(48.dp).pointerInput(rows.reorder, country.iso2, iso2s.toSet()) {
                val drop = { rows.reorder.drop()?.let(rows.onReorder) ?: Unit }
                detectVerticalDragGestures(
                    onDragStart = { rows.reorder.start(country.iso2, iso2s) },
                    onDragEnd = drop,
                    onDragCancel = drop,
                    onVerticalDrag = { change, delta ->
                        change.consume()
                        rows.reorder.dragBy(delta)
                    },
                )
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.world_ic_drag), null, Modifier.size(IconSize.lg), colors.textTertiary)
        }
    }
}

/** '고정한 나라' 제목 다음 자리. */
private const val FIRST_PINNED_INDEX = FILTERS_INDEX + 2

/** 아래 목록의 key 와 다르게 해, 고정할 때 화면이 옮겨 간 줄을 따라 맨 위로 튀지 않게 한다. */
private fun pinnedKey(iso2: String): Any = "pinned/$iso2"
