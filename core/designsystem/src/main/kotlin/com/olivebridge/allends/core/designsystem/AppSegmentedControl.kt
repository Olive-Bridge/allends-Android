package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 몇 가지 중 하나를 고르는 칸. 칸보다 긴 이름은 한 줄에 들어가게 줄인다. */
@Composable
fun <T> AppSegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    title: @Composable (T) -> String,
) {
    val colors = AllEndsTheme.colors
    val style = AppTypography.bodyMedium
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.controlTrack, RoundedCornerShape(Radius.md))
            .padding(Spacing.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(if (isSelected) colors.surface else Color.Transparent)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .heightIn(min = 40.dp)
                    .padding(horizontal = Spacing.xxs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    title(option),
                    color = colors.textPrimary,
                    autoSize = TextAutoSize.StepBased(MIN_FONT_SIZE, style.fontSize, 0.5.sp),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    style = style,
                )
            }
        }
    }
}

private val MIN_FONT_SIZE = 8.sp
