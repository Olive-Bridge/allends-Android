package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/** 입력한 글자는 [state] 의 text 로 읽는다. */
@Composable
fun AppSearchField(state: TextFieldState, placeholder: String, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    BasicTextField(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .semantics { contentDescription = placeholder },
        textStyle = AppTypography.bodyLarge.copy(color = colors.textPrimary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        // 입력하는 동안 이미 걸러지므로 검색 키는 키보드만 내린다.
        onKeyboardAction = { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.accent),
        decorator = { field ->
            Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .background(colors.surfaceMuted, CircleShape)
                    .padding(start = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ds_ic_search), null, Modifier.size(IconSize.md), colors.textTertiary)
                Box(Modifier.weight(1f).padding(horizontal = Spacing.sm)) {
                    if (state.text.isEmpty()) {
                        Text(placeholder, color = colors.textTertiary, style = AppTypography.bodyLarge, maxLines = 1)
                    }
                    field()
                }
                if (state.text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            state.clearText()
                            focusRequester.requestFocus()
                        },
                    ) {
                        Icon(
                            painterResource(R.drawable.ds_ic_clear),
                            stringResource(R.string.ds_clear_search),
                            Modifier.size(IconSize.md),
                            colors.textTertiary,
                        )
                    }
                }
            }
        },
    )
}

/** 목록 칸 전체를 눌러 바꾸는 곳에서는 [onCheckedChange] 를 null 로 두고 칸에 toggleable 을 붙인다. */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AllEndsTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.accent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = colors.borderStrong,
            uncheckedBorderColor = colors.borderStrong,
        ),
    )
}
