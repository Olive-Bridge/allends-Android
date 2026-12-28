package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.LocalOverlaysAllowed
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Spacing

/** 기도한 나라의 정렬. 지금 기준("최신순")을 보이고, 누르면 고르는 메뉴가 뜬다. */
@Composable
internal fun SortMenu(selected: PrayedCountrySort, onSelect: (PrayedCountrySort) -> Unit, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    var isOpen by remember { mutableStateOf(false) }
    val description = "${stringResource(R.string.prayer_sort)}, ${selected.title}"
    Box(modifier) {
        TextButton(
            onClick = { isOpen = true },
            Modifier.semantics { contentDescription = description },
            contentPadding = PaddingValues(start = Spacing.sm),
        ) {
            Text(
                selected.title,
                color = colors.textSecondary,
                fontWeight = FontWeight.Bold,
                style = AppTypography.bodySmall,
            )
            Icon(painterResource(R.drawable.prayer_ic_expand), null, Modifier.size(IconSize.sm), colors.textSecondary)
        }
        DropdownMenu(isOpen && LocalOverlaysAllowed.current, onDismissRequest = { isOpen = false }) {
            PrayedCountrySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort.title) },
                    onClick = {
                        isOpen = false
                        onSelect(sort)
                    },
                    Modifier.semantics { this.selected = sort == selected },
                    trailingIcon = {
                        if (sort == selected) {
                            Icon(painterResource(DesignR.drawable.ds_ic_check), null, Modifier.size(IconSize.md))
                        }
                    },
                )
            }
        }
    }
}

private val PrayedCountrySort.title: String
    @Composable get() = when (this) {
        PrayedCountrySort.RECENT -> stringResource(R.string.prayer_sort_recent)
        PrayedCountrySort.COUNT -> stringResource(R.string.prayer_sort_count)
    }
