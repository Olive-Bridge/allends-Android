package com.olivebridge.allends.core.countryprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing

/** 미전도 기준 안내를 여는 i 버튼. */
@Composable
fun DefinitionInfoButton(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier) {
        Icon(
            painterResource(R.drawable.cp_ic_info),
            stringResource(R.string.cp_show_definition),
            Modifier.size(IconSize.md),
            tint,
        )
    }
}

/** 미전도 종족의 기준과 두 수치를 읽는 법. `AppBottomSheet` 안에 넣는다. */
@Composable
fun UnreachedDefinition(onClose: () -> Unit) {
    val colors = AllEndsTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                stringResource(R.string.cp_definition_title),
                Modifier.semantics { heading() },
                fontWeight = FontWeight.Bold,
                style = AppTypography.titleSmall,
            )
            Text(
                stringResource(R.string.cp_definition_body),
                color = colors.textSecondary,
                style = AppTypography.bodyMedium,
            )
        }
        Criteria()
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Term(stringResource(R.string.cp_christians), stringResource(R.string.cp_christians_definition))
            Term(stringResource(R.string.cp_evangelicals), stringResource(R.string.cp_evangelicals_definition))
        }
        HorizontalDivider(color = colors.separator)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Formula(
                stringResource(R.string.cp_unreached_population),
                stringResource(R.string.cp_unreached_population_formula),
            )
            Formula(stringResource(R.string.cp_unreached_groups), stringResource(R.string.cp_unreached_groups_formula))
            Text(
                stringResource(R.string.cp_definition_note),
                color = colors.textSecondary,
                style = AppTypography.bodySmall,
            )
        }
        Text(
            linkedText(
                stringResource(R.string.cp_definition_source),
                "https://joshuaproject.net/help/definitions",
            ),
            color = colors.textSecondary,
            style = AppTypography.footnote,
        )
        AppButton(stringResource(R.string.cp_ok), onClose, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Criteria() {
    val colors = AllEndsTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.accentTint, RoundedCornerShape(Radius.lg))
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            stringResource(R.string.cp_definition_criteria),
            color = colors.textSecondary,
            style = AppTypography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Criterion(
                stringResource(R.string.cp_christians),
                stringResource(R.string.cp_christians_limit),
                Modifier.weight(1f),
            )
            Criterion(
                stringResource(R.string.cp_evangelicals),
                stringResource(R.string.cp_evangelicals_limit),
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Criterion(title: String, limit: String, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(title, color = colors.textSecondary, style = AppTypography.bodySmall)
        Text(limit, color = colors.accent, style = AppTypography.figureMedium)
    }
}

@Composable
private fun Term(title: String, description: String) {
    Column(
        Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, fontWeight = FontWeight.Bold, style = AppTypography.bodyMedium)
        Text(description, color = AllEndsTheme.colors.textSecondary, style = AppTypography.bodySmall)
    }
}

@Composable
private fun Formula(title: String, formula: String) {
    val colors = AllEndsTheme.colors
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) { append(title) }
            append(" ")
            append(formula)
        },
        color = colors.textSecondary,
        style = AppTypography.bodySmall,
    )
}
