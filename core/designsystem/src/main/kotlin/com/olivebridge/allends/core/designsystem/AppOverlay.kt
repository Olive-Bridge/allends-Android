package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch

/** 되돌릴 수 없는 일을 하기 전에 묻는 대화상자. [onDismiss] 는 확인을 누른 뒤에도 불린다. */
@Composable
fun AppDialog(
    title: String,
    confirmTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    destructive: Boolean = false,
    dismissTitle: String = stringResource(R.string.ds_cancel),
) {
    val colors = AllEndsTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            AppTextButton(
                confirmTitle,
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                destructive = destructive,
            )
        },
        dismissButton = { AppTextButton(dismissTitle, onDismiss) },
        title = { Text(title, style = AppTypography.titleSmall) },
        text = message?.let { { Text(it, style = AppTypography.bodyMedium) } },
        shape = RoundedCornerShape(Radius.xl),
        containerColor = colors.backgroundElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
    )
}

/**
 * 내용 높이만큼 올라오는 시트. 내용이 화면보다 길면 스크롤된다. 스스로 스크롤하는 목록을 넣을 때는 [scrollable] 을 끈다.
 * 안의 버튼으로 닫을 때는 content 가 받는 함수를 부른다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    // 반만 올라온 상태로 멈추면 내용이 잘려 보인다.
    val sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
        containerColor = AllEndsTheme.colors.backgroundElevated,
        contentColor = AllEndsTheme.colors.textPrimary,
        scrimColor = AllEndsTheme.colors.overlay,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(bottom = Spacing.xl),
        ) {
            content { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
        }
    }
}
