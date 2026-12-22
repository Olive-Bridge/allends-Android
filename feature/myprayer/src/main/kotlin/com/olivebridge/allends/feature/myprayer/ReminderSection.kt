package com.olivebridge.allends.feature.myprayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.formatTime
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppSwitch
import com.olivebridge.allends.core.designsystem.AppTextButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.NotificationPermission
import java.time.LocalTime

/** 기도 알림을 켜고 끄고, 하루 최대 3개의 시각을 정한다. */
@Composable
internal fun ReminderSection(state: MyPrayerUiState, viewModel: MyPrayerViewModel, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    val reminders = state.reminders
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.permissionAnswered()
    }
    var editing by rememberSaveable { mutableStateOf<LocalTime?>(null) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.prayer_reminders),
            Modifier.semantics { heading() },
            color = colors.textSecondary,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodySmall,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.md))
                .background(colors.surface)
                .animateContentSize(),
        ) {
            ToggleRow(reminders.isEnabled) { isEnabled ->
                viewModel.setReminderEnabled(isEnabled)
                val shouldAsk = isEnabled && state.permission == NotificationPermission.NOT_ASKED
                if (shouldAsk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (state.showsPermissionNotice) {
                PermissionNotice()
            } else if (reminders.isEnabled) {
                reminders.times.forEach { time ->
                    key(time) {
                        TimeRow(time, onEdit = { editing = time }, onRemove = { viewModel.removeReminderTime(time) })
                    }
                }
                AddRow(reminders.canAddTime, viewModel::addReminderTime)
            }
        }
        Text(
            stringResource(R.string.prayer_reminder_note),
            Modifier.padding(horizontal = Spacing.xs),
            color = colors.textSecondary,
            style = AppTypography.caption,
        )
    }

    editing?.let { time ->
        ReminderTimeDialog(
            time,
            onConfirm = { viewModel.changeReminderTime(time, it) },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun ToggleRow(isEnabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isEnabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.prayer_reminders_toggle),
            Modifier.weight(1f),
            color = AllEndsTheme.colors.textPrimary,
            style = AppTypography.bodyMedium,
        )
        AppSwitch(isEnabled, onCheckedChange = null)
    }
}

@Composable
private fun PermissionNotice() {
    val context = LocalContext.current
    HorizontalDivider(color = AllEndsTheme.colors.separator)
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.sm).padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.prayer_permission_off),
            Modifier.weight(1f),
            color = AllEndsTheme.colors.textSecondary,
            style = AppTypography.bodyMedium,
        )
        AppTextButton(stringResource(R.string.prayer_open_settings), onClick = { openNotificationSettings(context) })
    }
}

private fun openNotificationSettings(context: Context) = context.startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
)

@Composable
private fun TimeRow(time: LocalTime, onEdit: () -> Unit, onRemove: () -> Unit) {
    val colors = AllEndsTheme.colors
    val text = formatTime(time, currentAppLanguage.locale, DateFormat.is24HourFormat(LocalContext.current))
    val label = stringResource(R.string.prayer_reminder_time)
    HorizontalDivider(color = colors.separator)
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.xs).padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Text(
                text,
                Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceMuted)
                    .clickable(role = Role.Button, onClick = onEdit)
                    .semantics { contentDescription = "$label, $text" }
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                color = colors.textPrimary,
                style = AppTypography.bodyMedium,
            )
        }
        IconButton(onRemove) {
            Icon(
                painterResource(R.drawable.prayer_ic_remove),
                stringResource(R.string.prayer_reminder_delete),
                Modifier.size(IconSize.md),
                colors.danger,
            )
        }
    }
}

@Composable
private fun AddRow(canAdd: Boolean, onAdd: () -> Unit) {
    val colors = AllEndsTheme.colors
    HorizontalDivider(color = colors.separator)
    Box(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = canAdd, role = Role.Button, onClick = onAdd)
            .heightIn(min = 48.dp)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            stringResource(if (canAdd) R.string.prayer_reminder_add else R.string.prayer_reminder_full),
            color = if (canAdd) colors.accent else colors.textDisabled,
            fontWeight = FontWeight.Medium,
            style = AppTypography.bodyMedium,
        )
    }
}
