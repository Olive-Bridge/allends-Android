package com.olivebridge.allends.gate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.olivebridge.allends.R
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppButton
import com.olivebridge.allends.core.designsystem.AppButtonStyle
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.openOrIgnore

/**
 * 업데이트 안내와 공지를 가운데 카드로 띄운다. 떠 있는 동안 시트와 대화상자는 그리지 않는다(LocalOverlaysAllowed).
 *
 * 닫은 공지는 다시 뜨지 않으므로 바깥을 눌러서는 닫지 않는다. 막는 화면에서 뒤로 가면 [onLeave] 로 앱을 나간다.
 */
@Composable
fun AppGateDialog(gate: AppGate, onDismiss: () -> Unit, onLeave: () -> Unit) {
    when (gate) {
        AppGate.None -> Unit

        is AppGate.RequiredUpdate -> GateCard(
            title = stringResource(R.string.gate_required_title),
            message = stringResource(R.string.gate_required_message),
            action = stringResource(R.string.gate_open_store) to gate.storeUrl,
            dismissTitle = null,
            onBack = onLeave,
            onDismiss = onDismiss,
        )

        is AppGate.RecommendedUpdate -> GateCard(
            title = stringResource(R.string.gate_recommended_title),
            message = stringResource(R.string.gate_recommended_message),
            action = stringResource(R.string.gate_update) to gate.storeUrl,
            dismissTitle = stringResource(R.string.gate_later),
            onBack = onDismiss,
            onDismiss = onDismiss,
        )

        is AppGate.Announcement -> GateCard(
            title = gate.notice.title,
            message = gate.notice.body,
            action = gate.notice.url?.let { stringResource(R.string.gate_details) to it },
            dismissTitle = if (gate.blocksApp) null else stringResource(R.string.gate_close),
            onBack = if (gate.blocksApp) onLeave else onDismiss,
            onDismiss = onDismiss,
        )
    }
}

/** [action] 은 버튼 이름과 열 주소다. [dismissTitle] 이 null 이면 닫을 수 없다. */
@Composable
private fun GateCard(
    title: String,
    message: String,
    action: Pair<String, String>?,
    dismissTitle: String?,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AllEndsTheme.colors
    val uriHandler = LocalUriHandler.current
    Dialog(onBack, DialogProperties(dismissOnClickOutside = false)) {
        Surface(
            Modifier.padding(vertical = Spacing.xl),
            shape = RoundedCornerShape(Radius.xl),
            color = colors.backgroundElevated,
        ) {
            Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                // 글이 길면 버튼은 남기고 글만 스크롤한다.
                Column(
                    Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        title,
                        Modifier.semantics { heading() },
                        color = colors.textPrimary,
                        style = AppTypography.titleSmall,
                    )
                    Text(message, color = colors.textSecondary, style = AppTypography.bodyLarge)
                }
                if (action != null || dismissTitle != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        action?.let { (name, url) ->
                            AppButton(name, { uriHandler.openOrIgnore(url) }, Modifier.fillMaxWidth())
                        }
                        dismissTitle?.let {
                            AppButton(it, onDismiss, Modifier.fillMaxWidth(), AppButtonStyle.SECONDARY)
                        }
                    }
                }
            }
        }
    }
}
