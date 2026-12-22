package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppScreenHeader
import com.olivebridge.allends.core.designsystem.AppSegmentedControl
import com.olivebridge.allends.core.designsystem.AppToastHost
import com.olivebridge.allends.core.designsystem.AppToastState
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.openOrIgnore
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.TextSize

/**
 * 화면 모드, 글자 크기, 언어, 지원, 정보.
 *
 * @param toasts 오류 신고를 보내고 돌아왔을 때의 알림
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    toasts: AppToastState,
    onOpenLanguage: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            AppScreenHeader(stringResource(R.string.settings_title), stringResource(R.string.settings_app_name))
            state?.let {
                DisplaySections(it.display, viewModel)
                LanguageSection(onOpenLanguage)
                Section(stringResource(R.string.settings_support)) {
                    RowCard {
                        CardRow(
                            stringResource(R.string.settings_report),
                            Modifier.clickable(role = Role.Button, onClick = onOpenReport),
                            subtitle = stringResource(R.string.settings_report_hint),
                        ) { Chevron() }
                    }
                }
                AboutSection(viewModel.appVersion, it.version, onOpenPrivacyPolicy)
            }
            Text(
                "Olive Bridge",
                Modifier.fillMaxWidth().padding(vertical = Spacing.md),
                color = AllEndsTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                style = AppTypography.caption,
            )
        }
        AppToastHost(toasts)
    }
}

@Composable
private fun DisplaySections(display: DisplayPreferences, viewModel: SettingsViewModel) {
    Section(stringResource(R.string.settings_appearance)) {
        AppSegmentedControl(AppearanceMode.entries, display.appearance, viewModel::setAppearance) {
            when (it) {
                AppearanceMode.SYSTEM -> stringResource(R.string.settings_system)
                AppearanceMode.LIGHT -> stringResource(R.string.settings_light)
                AppearanceMode.DARK -> stringResource(R.string.settings_dark)
            }
        }
    }
    Section(stringResource(R.string.settings_text_size)) {
        AppSegmentedControl(TextSize.entries, display.textSize, viewModel::setTextSize) {
            when (it) {
                TextSize.SYSTEM -> stringResource(R.string.settings_system)
                TextSize.SMALL -> stringResource(R.string.settings_small)
                TextSize.STANDARD -> stringResource(R.string.settings_standard)
                TextSize.LARGE -> stringResource(R.string.settings_large)
            }
        }
    }
}

@Composable
private fun LanguageSection(onOpen: () -> Unit) {
    Section(stringResource(R.string.settings_language)) {
        RowCard {
            CardRow(
                stringResource(R.string.settings_app_language),
                Modifier.clickable(role = Role.Button, onClick = onOpen),
            ) {
                DetailText(currentAppLanguage.endonym)
                Chevron()
            }
        }
        Text(
            AppLanguage.entries.joinToString(" · ") { it.endonym },
            Modifier.padding(horizontal = Spacing.xs),
            color = AllEndsTheme.colors.textSecondary,
            style = AppTypography.caption,
        )
    }
}

@Composable
private fun AboutSection(appVersion: String, version: VersionStatus, onOpenPrivacyPolicy: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Section(stringResource(R.string.settings_about)) {
        RowCard {
            VersionRow(appVersion, version, onOpenStore = uriHandler::openOrIgnore)
            RowDivider()
            CardRow(
                stringResource(R.string.settings_data_source),
                Modifier.clickable(role = Role.Button, onClick = { uriHandler.openOrIgnore(JOSHUA_PROJECT_URL) }),
            ) { DetailText("Joshua Project", AllEndsTheme.colors.accent) }
            RowDivider()
            CardRow(stringResource(R.string.settings_photo_credit)) {
                DetailText(stringResource(R.string.settings_photographers))
            }
            RowDivider()
            CardRow(stringResource(R.string.settings_map)) { DetailText("Made with Natural Earth") }
            RowDivider()
            CardRow(
                stringResource(R.string.settings_privacy),
                Modifier.clickable(role = Role.Button, onClick = onOpenPrivacyPolicy),
            ) { Chevron() }
        }
    }
}

/** 새 버전이 있으면 줄 전체가 스토어를 연다. */
@Composable
private fun VersionRow(current: String, version: VersionStatus, onOpenStore: (String) -> Unit) {
    val title = stringResource(R.string.settings_version)
    val currentText = stringResource(R.string.settings_version_current, current)
    when (version) {
        is VersionStatus.UpdateAvailable -> CardRow(
            title,
            Modifier.clickable(role = Role.Button, onClick = { onOpenStore(version.storeUrl) }),
            subtitle = stringResource(R.string.settings_version_latest, current, version.latest),
        ) {
            Text(
                stringResource(R.string.settings_update),
                Modifier
                    .background(AllEndsTheme.colors.accentFill, CircleShape)
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                color = AllEndsTheme.colors.onAccent,
                fontWeight = FontWeight.Bold,
                style = AppTypography.bodySmall,
            )
        }

        VersionStatus.UpToDate -> CardRow(title, subtitle = currentText) {
            DetailText(stringResource(R.string.settings_up_to_date))
        }

        VersionStatus.Unknown -> CardRow(title, subtitle = currentText)
    }
}

@Composable
private fun DetailText(text: String, color: Color = AllEndsTheme.colors.textSecondary) =
    Text(text, color = color, style = AppTypography.bodySmall)

private const val JOSHUA_PROJECT_URL = "https://joshuaproject.net"
