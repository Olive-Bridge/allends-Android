package com.olivebridge.allends.feature.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.countryprofile.label
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.Continent

/** 전체와 다섯 대륙을 3칸 × 2줄로 모두 보인다. [selected] 가 null 이면 전체다. */
@Composable
internal fun ContinentTabs(selected: Continent?, onSelect: (Continent?) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        (listOf(null) + Continent.entries).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                row.forEach { continent ->
                    ContinentTab(
                        continentTitle(continent),
                        continent == selected,
                        onClick = { onSelect(continent) },
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun continentTitle(continent: Continent?): String = stringResource(continent?.label ?: R.string.world_all)

@Composable
private fun ContinentTab(title: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    Box(
        modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.accentFill else colors.surface)
            .border(1.dp, if (isSelected) colors.accentFill else colors.border, CircleShape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        val style = AppTypography.bodyMedium
        Text(
            title,
            autoSize = TextAutoSize.StepBased(AppTypography.footnote.fontSize, style.fontSize),
            color = if (isSelected) colors.onAccent else colors.textPrimary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            style = style,
        )
    }
}
