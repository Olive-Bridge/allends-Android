package com.olivebridge.allends.feature.myprayer

import android.text.format.DateFormat
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.olivebridge.allends.core.designsystem.AppTextButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.LocalOverlaysAllowed
import com.olivebridge.allends.core.designsystem.Spacing
import java.time.LocalTime

/** 알림 시각을 고른다. 시계가 들어가지 않는 낮은 화면에서는 숫자로 입력한다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeDialog(time: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    if (!LocalOverlaysAllowed.current) return
    val state = rememberTimePickerState(time.hour, time.minute, DateFormat.is24HourFormat(LocalContext.current))
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            AppTextButton(
                stringResource(R.string.prayer_ok),
                onClick = {
                    onConfirm(LocalTime.of(state.hour, state.minute))
                    onDismiss()
                },
            )
        },
        dismissButton = { AppTextButton(stringResource(R.string.prayer_cancel), onDismiss) },
        title = {
            Text(
                stringResource(R.string.prayer_reminder_time),
                Modifier.padding(bottom = Spacing.xl),
                style = AppTypography.titleSmall,
            )
        },
    ) {
        val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        if (height > TimePickerDialogDefaults.MinHeightForTimePicker) {
            TimePicker(state)
        } else {
            TimeInput(state)
        }
    }
}
