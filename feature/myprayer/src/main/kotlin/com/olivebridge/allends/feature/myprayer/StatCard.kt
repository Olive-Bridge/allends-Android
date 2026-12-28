package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing

/**
 * 라벨과 굵은 값("총 42일"). [detail] 버튼은 라벨 줄의 오른쪽 끝에 둔다.
 *
 * 버튼은 누르는 영역이 라벨보다 높다. 옆 카드와 줄이 어긋나지 않게 라벨 줄의 높이에 넣지 않고 위아래로 넘치게 놓는다.
 * 글자가 커서 라벨과 한 줄에 들어가지 않으면 값 아래로 내린다.
 */
@Composable
internal fun StatCard(title: String, value: String, modifier: Modifier, detail: @Composable () -> Unit = {}) {
    val colors = AllEndsTheme.colors
    Layout(
        content = {
            Text(title, color = colors.textSecondary, style = AppTypography.caption)
            Text(value, color = colors.textPrimary, style = AppTypography.figureLarge)
            detail()
        },
        modifier
            .background(colors.surface, RoundedCornerShape(Radius.md))
            .padding(Spacing.lg)
            .semantics(mergeDescendants = true) {},
    ) { measurables, constraints ->
        val gap = Spacing.xs.roundToPx()
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val button = measurables.getOrNull(2)
        // 카드 높이를 미리 잴 때(IntrinsicSize)는 잰 폭이 정확하지 않으므로 고유 폭으로 정한다.
        val isInline = button != null &&
            measurables[0].maxIntrinsicWidth(Constraints.Infinity) + gap +
            button.maxIntrinsicWidth(Constraints.Infinity) <= width

        val titleText = measurables[0].measure(loose)
        val valueText = measurables[1].measure(loose)
        val detailButton = button?.measure(loose)
        val valueY = titleText.height + gap
        val textHeight = valueY + valueText.height
        val height = if (detailButton == null || isInline) textHeight else textHeight + detailButton.height
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            titleText.placeRelative(0, 0)
            valueText.placeRelative(0, valueY)
            if (isInline) {
                detailButton?.placeRelative(width - detailButton.width, (titleText.height - detailButton.height) / 2)
            } else {
                // 버튼 글자의 안쪽 여백만큼 당겨 값과 왼쪽을 맞춘다.
                detailButton?.placeRelative(-Spacing.sm.roundToPx(), textHeight)
            }
        }
    }
}
