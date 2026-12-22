package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

enum class AppButtonStyle { PRIMARY, SECONDARY }

/**
 * 채운 버튼. 폭은 [modifier] 로 정한다.
 *
 * [loading] 인 동안에는 글자 자리에 진행 표시가 돌고 다시 눌리지 않는다. 버튼 크기는 그대로다.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = AllEndsTheme.colors
    val inProgress = stringResource(R.string.ds_in_progress)
    Button(
        onClick = { if (!loading) onClick() },
        modifier = modifier
            .heightIn(min = 50.dp)
            .semantics { if (loading) stateDescription = inProgress },
        enabled = enabled,
        shape = RoundedCornerShape(Radius.md),
        colors = when (style) {
            AppButtonStyle.PRIMARY -> ButtonDefaults.buttonColors(
                containerColor = colors.accentFill,
                contentColor = colors.onAccent,
                disabledContainerColor = colors.accentFillDisabled,
                disabledContentColor = colors.onAccent,
            )

            AppButtonStyle.SECONDARY -> ButtonDefaults.buttonColors(
                containerColor = colors.surface,
                contentColor = colors.textPrimary,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.textDisabled,
            )
        },
        elevation = null,
        border = when (style) {
            AppButtonStyle.PRIMARY -> null
            AppButtonStyle.SECONDARY -> BorderStroke(1.dp, if (enabled) colors.border else colors.separator)
        },
        contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.xs),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                Modifier.alpha(if (loading) 0f else 1f),
                style = AppTypography.label,
                textAlign = TextAlign.Center,
            )
            if (loading) {
                CircularProgressIndicator(Modifier.size(IconSize.md), LocalContentColor.current, strokeWidth = 2.dp)
            }
        }
    }
}

/** 바탕이 없는 글자 버튼. */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = AllEndsTheme.colors
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(Radius.sm),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (destructive) colors.danger else colors.accent,
            disabledContentColor = colors.textDisabled,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.sm),
    ) {
        Text(text, style = AppTypography.label, textAlign = TextAlign.Center)
    }
}
