package com.olivebridge.allends.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.olivebridge.allends.core.countryprofile.countryName
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppButton
import com.olivebridge.allends.core.designsystem.AppDialog
import com.olivebridge.allends.core.designsystem.AppMessageKind
import com.olivebridge.allends.core.designsystem.AppToast
import com.olivebridge.allends.core.designsystem.AppToastHost
import com.olivebridge.allends.core.designsystem.AppToastState
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.ReportCategory
import com.olivebridge.allends.core.domain.ReportDraft
import com.olivebridge.allends.core.domain.ReportError

/**
 * 오류 신고 작성. 보내면 이전 화면으로 돌아간다.
 *
 * @param sentToasts 돌아간 화면이 보일 알림
 */
@Composable
fun ReportScreen(viewModel: ReportViewModel, sentToasts: AppToastState, onBack: () -> Unit) {
    val resources = LocalResources.current
    val toasts = remember { AppToastState() }
    var asksDiscard by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    LaunchedEffect(viewModel) {
        viewModel.results.collect { error ->
            if (error == null) {
                sentToasts.show(AppToast(AppMessageKind.SUCCESS, resources.getString(R.string.settings_report_sent)))
                onBack()
            } else {
                toasts.show(
                    AppToast(
                        AppMessageKind.ERROR,
                        resources.getString(error.title),
                        resources.getString(error.message),
                    ),
                )
            }
        }
    }
    // 보내는 중에는 나가지 않는다. 결과를 모른 채 다시 보내게 된다.
    val leave = {
        when {
            viewModel.isSending -> Unit
            viewModel.hasUnsentInput -> asksDiscard = true
            else -> onBack()
        }
    }
    BackHandler(enabled = viewModel.isSending || viewModel.hasUnsentInput, onBack = leave)

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            AppTopBar(stringResource(R.string.settings_report), onBack = leave)
            Form(viewModel)
        }
        AppToastHost(toasts)
    }

    if (asksDiscard) {
        AppDialog(
            title = stringResource(R.string.settings_discard_title),
            confirmTitle = stringResource(R.string.settings_discard),
            onConfirm = onBack,
            onDismiss = { asksDiscard = false },
            message = stringResource(R.string.settings_discard_message),
            destructive = true,
            dismissTitle = stringResource(R.string.settings_keep_editing),
        )
    }
}

@Composable
private fun Form(viewModel: ReportViewModel) {
    val colors = AllEndsTheme.colors
    val language = currentAppLanguage
    val focusManager = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Section(stringResource(R.string.settings_report_category)) {
            RowCard(Modifier.selectableGroup()) {
                CategoryRow(viewModel, ReportCategory.APP_PROBLEM, R.string.settings_report_app_problem)
                RowDivider()
                CategoryRow(viewModel, ReportCategory.WRONG_INFO, R.string.settings_report_wrong_info)
            }
        }
        if (viewModel.category == ReportCategory.WRONG_INFO) CountrySection(viewModel)
        Section(stringResource(R.string.settings_report_body)) {
            BodyField(viewModel.body)
            LengthNote(viewModel)
        }
        Text(
            stringResource(R.string.settings_report_device),
            color = colors.textSecondary,
            style = AppTypography.caption,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AppButton(
                stringResource(R.string.settings_report_send),
                onClick = {
                    focusManager.clearFocus()
                    viewModel.submit(language)
                },
                Modifier.fillMaxWidth(),
                enabled = viewModel.canSubmit || viewModel.isSending,
                loading = viewModel.isSending,
            )
            if (viewModel.isCoolingDown) {
                val seconds = ReportViewModel.COOLDOWN.seconds.toInt()
                Text(
                    pluralStringResource(R.plurals.settings_report_cooldown, seconds, seconds),
                    color = colors.textSecondary,
                    style = AppTypography.caption,
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(viewModel: ReportViewModel, category: ReportCategory, @StringRes title: Int) =
    ChoiceRow(stringResource(title), viewModel.category == category, onSelect = { viewModel.select(category) })

@Composable
private fun CountrySection(viewModel: ReportViewModel) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    val name = viewModel.iso2?.let { countryName(it, currentAppLanguage.locale) }
    Section(stringResource(R.string.settings_report_country)) {
        RowCard {
            CardRow(
                name ?: stringResource(R.string.settings_report_no_country),
                Modifier.clickable(role = Role.Button, onClick = { isPicking = true }),
                titleColor = with(AllEndsTheme.colors) { if (name == null) textSecondary else textPrimary },
            ) { Chevron() }
        }
    }
    if (isPicking) {
        ReportCountrySheet(
            viewModel.countries,
            viewModel.iso2,
            onSelect = { viewModel.iso2 = it },
            onDismiss = { isPicking = false },
        )
    }
}

@Composable
private fun BodyField(state: TextFieldState) {
    val colors = AllEndsTheme.colors
    val label = stringResource(R.string.settings_report_body)
    BasicTextField(
        state,
        Modifier.fillMaxWidth().semantics { contentDescription = label },
        textStyle = AppTypography.bodyLarge.copy(color = colors.textPrimary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        cursorBrush = SolidColor(colors.accent),
        decorator = { field ->
            Box(
                Modifier
                    .heightIn(min = 180.dp)
                    .background(colors.surface, RoundedCornerShape(Radius.md))
                    .padding(Spacing.md),
            ) {
                if (state.text.isEmpty()) {
                    Text(
                        stringResource(R.string.settings_report_body_hint),
                        color = colors.textTertiary,
                        style = AppTypography.bodyLarge,
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun LengthNote(viewModel: ReportViewModel) {
    val colors = AllEndsTheme.colors
    val minimum = ReportDraft.BODY_LENGTH.first
    val remaining = viewModel.remainingLength
    Row(Modifier.padding(horizontal = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(
            if (viewModel.isBodyTooShort) {
                pluralStringResource(R.plurals.settings_report_too_short, minimum, minimum)
            } else {
                ""
            },
            Modifier.weight(1f),
            color = colors.danger,
            style = AppTypography.caption,
        )
        Text(
            pluralStringResource(R.plurals.settings_report_remaining, remaining, remaining),
            color = if (remaining < 0) colors.danger else colors.textSecondary,
            style = AppTypography.caption,
        )
    }
}

private val ReportError.title: Int
    @StringRes get() = when (this) {
        ReportError.RATE_LIMITED -> R.string.settings_report_retry_later
        ReportError.NETWORK -> R.string.settings_report_offline
        ReportError.INVALID, ReportError.SERVER -> R.string.settings_report_failed
    }

private val ReportError.message: Int
    @StringRes get() = when (this) {
        ReportError.RATE_LIMITED -> R.string.settings_report_rate_limited_message
        ReportError.NETWORK -> R.string.settings_report_offline_message
        ReportError.INVALID -> R.string.settings_report_invalid_message
        ReportError.SERVER -> R.string.settings_report_server_message
    }
