package com.olivebridge.allends.core.designsystem

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class AppMessageKind(@param:DrawableRes internal val icon: Int, @param:StringRes internal val label: Int) {
    INFO(R.drawable.ds_ic_info, R.string.ds_kind_info),
    SUCCESS(R.drawable.ds_ic_success, R.string.ds_kind_success),
    WARNING(R.drawable.ds_ic_warning, R.string.ds_kind_warning),
    ERROR(R.drawable.ds_ic_error, R.string.ds_kind_error),
    ;

    internal val tint: Color
        @Composable get() = with(AllEndsTheme.colors) {
            when (this@AppMessageKind) {
                INFO -> accent
                SUCCESS -> success
                WARNING -> warning
                ERROR -> danger
            }
        }
}

/** 값이 같아도 새로 띄우면 다른 알림이라 data class 로 만들지 않는다. */
class AppToast(
    val kind: AppMessageKind,
    val title: String,
    val message: String? = null,
    val actionTitle: String? = null,
    val onAction: () -> Unit = {},
) {
    internal val durationMillis = if (kind == AppMessageKind.ERROR) 5_000L else 3_000L
}

@Stable
class AppToastState {
    var current: AppToast? by mutableStateOf(null)
        private set

    fun show(toast: AppToast) {
        current = toast
    }

    fun dismiss() {
        current = null
    }
}

/** 화면 위쪽에 잠깐 뜨는 알림 자리. 화면 내용 위에 겹쳐 둔다. */
@Composable
fun AppToastHost(state: AppToastState, modifier: Modifier = Modifier) {
    val toast = state.current
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(toast) {
        if (toast == null) return@LaunchedEffect
        // 접근성 설정에서 "작업 수행 시간"을 늘린 사람에게는 더 오래 보여 준다.
        val duration = accessibility?.calculateRecommendedTimeoutMillis(
            toast.durationMillis,
            containsIcons = true,
            containsText = true,
            containsControls = toast.actionTitle != null,
        )
        delay(duration ?: toast.durationMillis)
        state.dismiss()
    }
    AnimatedContent(
        targetState = toast,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
        },
        contentAlignment = Alignment.TopCenter,
    ) { shown ->
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (shown != null) {
                ToastCard(
                    shown,
                    onDismiss = state::dismiss,
                    Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun ToastCard(toast: AppToast, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    val shape = RoundedCornerShape(Radius.lg)
    val dismissDistance = with(LocalDensity.current) { 40.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    Row(
        modifier
            .offset { IntOffset(0, drag.roundToInt()) }
            .draggable(
                rememberDraggableState { drag = (drag + it).coerceAtMost(0f) },
                Orientation.Vertical,
                onDragStopped = { if (drag < -dismissDistance) onDismiss() else drag = 0f },
            )
            .widthIn(max = ContentWidth.form)
            .floatingShadow(shape)
            .background(colors.backgroundElevated, shape)
            .border(1.dp, toast.kind.tint.copy(alpha = 0.25f), shape)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                dismiss {
                    onDismiss()
                    true
                }
            }
            .padding(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(toast.kind.icon),
            stringResource(toast.kind.label),
            Modifier.size(IconSize.md),
            toast.kind.tint,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(toast.title, color = colors.textPrimary, style = AppTypography.label)
            if (toast.message != null) {
                Text(toast.message, color = colors.textSecondary, style = AppTypography.bodySmall)
            }
        }
        if (toast.actionTitle != null) {
            AppTextButton(
                toast.actionTitle,
                onClick = {
                    toast.onAction()
                    onDismiss()
                },
            )
        }
    }
}
