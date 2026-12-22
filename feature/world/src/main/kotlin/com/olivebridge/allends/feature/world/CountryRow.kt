package com.olivebridge.allends.feature.world

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.LocalOverlaysAllowed
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.countryFlag
import kotlinx.coroutines.launch

/** 누르면 나라를 열고, 핀 버튼·옆으로 밀기·길게 누르기로 고정하거나 푸는 줄. */
@Composable
internal fun CountryRow(
    country: NamedCountry,
    isPinned: Boolean,
    shape: Shape,
    hasDivider: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AllEndsTheme.colors
    val action = stringResource(if (isPinned) R.string.world_unpin else R.string.world_pin)
    val scope = rememberCoroutineScope()
    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
    // 저장해 두면 고정을 풀어 줄이 돌아올 때 밀린 채로 나온다.
    val swipe = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold) }
    var isMenuOpen by remember { mutableStateOf(false) }

    SwipeToDismissBox(
        swipe,
        backgroundContent = {
            if (isPinned) {
                SwipeBackground(action, colors.textSecondary, colors.background)
            } else {
                SwipeBackground(action, colors.accentFill, colors.onAccent)
            }
        },
        modifier = modifier.clip(shape),
        enableDismissFromStartToEnd = false,
        onDismiss = {
            onTogglePin()
            scope.launch { swipe.reset() }
        },
    ) {
        Box {
            RowSurface(
                country,
                if (isPinned) colors.accentTint else colors.surface,
                hasDivider,
                Modifier.combinedClickable(
                    onLongClickLabel = action,
                    onLongClick = { isMenuOpen = true },
                    onClick = onOpen,
                ),
            ) {
                IconButton(onTogglePin) {
                    Icon(
                        painterResource(if (isPinned) R.drawable.world_ic_pin_filled else R.drawable.world_ic_pin),
                        action,
                        Modifier.size(IconSize.md),
                        if (isPinned) colors.accent else colors.textTertiary,
                    )
                }
            }
            DropdownMenu(isMenuOpen && LocalOverlaysAllowed.current, onDismissRequest = { isMenuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(action) },
                    onClick = {
                        isMenuOpen = false
                        onTogglePin()
                    },
                )
            }
        }
    }
}

/** 국기와 이름. [trailing] 에는 핀 버튼이나 끄는 손잡이를 둔다. */
@Composable
internal fun RowSurface(
    country: NamedCountry,
    color: Color,
    hasDivider: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val colors = AllEndsTheme.colors
    Box(Modifier.fillMaxWidth().background(color)) {
        Row(
            modifier.heightIn(min = 48.dp).padding(start = Spacing.lg, end = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            countryFlag(country.iso2)?.let {
                Text(it, Modifier.clearAndSetSemantics {}, style = AppTypography.titleLarge)
            }
            Text(
                country.name,
                Modifier.weight(1f).padding(vertical = Spacing.sm),
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
                style = AppTypography.bodyReading,
            )
            trailing()
        }
        if (hasDivider) HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = colors.separator)
    }
}

@Composable
private fun SwipeBackground(action: String, color: Color, onColor: Color) {
    Box(
        Modifier.fillMaxSize().background(color).padding(horizontal = Spacing.xl),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(action, color = onColor, style = AppTypography.label)
    }
}

/** 이어 붙은 줄들이 카드 하나로 보이게 처음과 마지막 줄의 모서리만 둥글게 한다. */
internal fun rowShape(isFirst: Boolean, isLast: Boolean): Shape {
    val top = if (isFirst) Radius.md else 0.dp
    val bottom = if (isLast) Radius.md else 0.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}
