package com.olivebridge.allends.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

class AppStatusAction(val title: String, val onClick: () -> Unit)

/** 화면이나 구역을 채우는 안내(비어 있음, 오류, 오프라인). 큰 글자에서 넘치면 스크롤된다. */
@Composable
fun AppStatusView(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    tint: Color = AllEndsTheme.colors.textTertiary,
    iconBackground: Color = AllEndsTheme.colors.surfaceMuted,
    primaryAction: AppStatusAction? = null,
    secondaryAction: AppStatusAction? = null,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(Spacing.xl)
                .widthIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(72.dp).background(iconBackground, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(IconSize.xl), tint)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title,
                    color = AllEndsTheme.colors.textPrimary,
                    style = AppTypography.titleSmall,
                    textAlign = TextAlign.Center,
                )
                if (message != null) {
                    Text(
                        message,
                        color = AllEndsTheme.colors.textSecondary,
                        style = AppTypography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (primaryAction != null || secondaryAction != null) {
                Column(
                    Modifier.padding(top = Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    primaryAction?.let { AppButton(it.title, it.onClick) }
                    secondaryAction?.let { AppTextButton(it.title, it.onClick) }
                }
            }
        }
    }
}

@Composable
fun AppNoResultsView(keyword: String, modifier: Modifier = Modifier) {
    AppStatusView(
        icon = R.drawable.ds_ic_search,
        title = stringResource(R.string.ds_no_results_title),
        modifier = modifier,
        message = stringResource(R.string.ds_no_results_message, keyword),
    )
}

@Composable
fun AppErrorView(onRetry: () -> Unit, modifier: Modifier = Modifier, message: String? = null) {
    AppStatusView(
        icon = R.drawable.ds_ic_warning,
        title = stringResource(R.string.ds_error_title),
        modifier = modifier,
        message = message,
        tint = AllEndsTheme.colors.danger,
        iconBackground = AllEndsTheme.colors.dangerSubtle,
        primaryAction = AppStatusAction(stringResource(R.string.ds_retry), onRetry),
    )
}

@Composable
fun AppOfflineView(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    AppStatusView(
        icon = R.drawable.ds_ic_offline,
        title = stringResource(R.string.ds_offline_title),
        modifier = modifier,
        message = stringResource(R.string.ds_offline_message),
        tint = AllEndsTheme.colors.warning,
        iconBackground = AllEndsTheme.colors.warningSubtle,
        primaryAction = AppStatusAction(stringResource(R.string.ds_retry), onRetry),
    )
}

@Composable
fun AppLoadingView(modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.ds_loading)
    Box(modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            Modifier.semantics { contentDescription = loading },
            color = AllEndsTheme.colors.accent,
        )
    }
}

/** 내용이 들어올 자리. 시스템에서 애니메이션을 끄면 빛이 지나가지 않는다. */
@Composable
fun AppSkeleton(height: Dp, modifier: Modifier = Modifier, radius: Dp = Radius.sm) {
    val highlight = AllEndsTheme.colors.background.copy(alpha = 0.6f)
    val phase by rememberInfiniteTransition().animateFloat(
        initialValue = -0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing)),
    )
    Spacer(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(AllEndsTheme.colors.surfaceMuted)
            .drawBehind {
                val start = phase * size.width
                val end = start + size.width / 2
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, highlight, Color.Transparent), start, end))
            },
    )
}
