package com.olivebridge.allends.core.countryprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppBottomSheet
import com.olivebridge.allends.core.designsystem.AppMessageKind
import com.olivebridge.allends.core.designsystem.AppToast
import com.olivebridge.allends.core.designsystem.AppToastHost
import com.olivebridge.allends.core.designsystem.AppToastState
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.CountryMap
import com.olivebridge.allends.core.domain.ImageScale
import com.olivebridge.allends.core.domain.countryFlag
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * 나라 하나의 화면. 오늘 탭과 국가 상세가 함께 쓴다. 사진이 상태 표시줄 뒤까지 올라간다.
 *
 * @param todayDate 있으면 사진 위에 "오늘의 나라 · 12월 22일"과 공유 버튼을 보인다(오늘 탭 전용).
 * @param onPray 기도했다고 남긴다. 저장하지 못했으면 false 를 돌려준다.
 */
@Composable
fun CountryProfile(
    detail: CountryDetail,
    todayDate: LocalDate?,
    isPrayed: Boolean,
    onPray: suspend () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AllEndsTheme.colors
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val toast = remember { AppToastState() }
    val prayFailed = stringResource(R.string.cp_pray_failed)
    var showsDefinition by rememberSaveable { mutableStateOf(false) }
    val heroHeight = heroHeight()

    Box(modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Hero(detail.iso2, detail.photo?.url, todayDate, heroHeight)
            Column(Modifier.readableWidth().padding(horizontal = Spacing.screenHorizontal)) {
                Row(
                    Modifier.padding(top = Spacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Title(detail, Modifier.weight(1f))
                    MapImage(detail.map)
                }
                // 원천과 서버 캐시가 모두 비면 수치가, 게시된 글이 없으면 본문이 없다. 있는 것만 보인다.
                detail.stats?.let {
                    InfoCard(it, onShowDefinition = { showsDefinition = true }, Modifier.padding(top = Spacing.lg))
                }
                detail.content?.let { Situation(it, Modifier.padding(top = Spacing.xxl)) }
                SourceFooter(detail)
                PrayButton(
                    countryName = countryName(detail.iso2, currentAppLanguage.locale),
                    isPrayed = isPrayed,
                    onClick = {
                        scope.launch {
                            if (onPray()) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            } else {
                                toast.show(AppToast(AppMessageKind.ERROR, prayFailed))
                            }
                        }
                    },
                    modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xxl),
                )
            }
        }
        StatusBarBackground(visible = remember { derivedStateOf { scroll.value > 0 } }.value, heroHeight, scroll::value)
        AppToastHost(toast, Modifier.statusBarsPadding())
    }

    if (showsDefinition) {
        AppBottomSheet(onDismiss = { showsDefinition = false }) { close -> UnreachedDefinition(onClose = close) }
    }
}

/** 전체 폭의 16:9. 가로로 넓은 화면에서는 사진이 화면을 다 덮지 않게 높이를 줄인다. */
@Composable
private fun heroHeight(): Dp {
    val window = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { minOf(window.width * 9f / 16f, window.height * 0.6f).toDp() }
}

/** 사진이 지나간 뒤 본문이 상태 표시줄의 글자와 겹쳐 보이지 않게 가린다. */
@Composable
private fun StatusBarBackground(visible: Boolean, heroHeight: Dp, scrolled: () -> Int) {
    val heroPixels = with(LocalDensity.current) { heroHeight.roundToPx() }
    val inset = WindowInsets.statusBars.getTop(LocalDensity.current)
    val covers by remember(heroPixels, inset) { derivedStateOf { scrolled() > heroPixels - inset } }
    if (visible && covers) {
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(AllEndsTheme.colors.background),
        )
    }
}

@Composable
private fun Hero(iso2: String, url: String?, todayDate: LocalDate?, height: Dp) {
    val colors = AllEndsTheme.colors
    Box(Modifier.fillMaxWidth().height(height).background(colors.surfaceMuted)) {
        // 사진을 받는 동안과 받지 못했을 때 보이고, 받으면 사진이 덮는다.
        Icon(
            painterResource(R.drawable.cp_ic_photo),
            contentDescription = null,
            Modifier.align(Alignment.Center).size(IconSize.xl),
            colors.textTertiary,
        )
        AsyncImage(url, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // 어두운 사진 위에서도 상태 표시줄의 글자가 읽히게 한다.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(
                    Brush.verticalGradient(
                        0f to colors.background.copy(alpha = 0.7f),
                        0.7f to colors.background.copy(alpha = 0.6f),
                        1f to colors.background.copy(alpha = 0f),
                    ),
                ),
        )
        if (todayDate != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = Spacing.screenHorizontal, end = Spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.cp_today_badge, monthAndDay(todayDate, currentAppLanguage.locale)),
                    Modifier
                        .weight(1f, fill = false)
                        .background(colors.surface.copy(alpha = OVERLAY_ALPHA), CircleShape)
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    color = colors.textPrimary,
                    style = AppTypography.caption,
                )
                ShareCountryButton(iso2)
            }
        }
    }
}

@Composable
private fun Title(detail: CountryDetail, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            countryFlag(detail.iso2)?.let {
                Text(it, Modifier.clearAndSetSemantics {}, style = AppTypography.figureLarge)
            }
            Text(
                countryName(detail.iso2, currentAppLanguage.locale),
                Modifier.semantics { heading() },
                color = colors.textPrimary,
                style = AppTypography.titleLarge,
            )
        }
        Text(
            regionLine(LocalResources.current, detail.subregion, detail.continent),
            color = colors.textSecondary,
            style = AppTypography.bodySmall,
        )
    }
}

/** 주변 땅 위에 그 나라를 겹친 작은 지도. 그림에는 투명도만 있어 테마 색을 입힌다. */
@Composable
private fun MapImage(map: CountryMap) {
    val colors = AllEndsTheme.colors
    Box(
        Modifier
            .width(96.dp)
            .aspectRatio(3f / 2f)
            .clip(RoundedCornerShape(Radius.md))
            .background(colors.mapSea),
    ) {
        MapLayer(map.base, colors.mapLand)
        MapLayer(map.highlight, colors.accent)
    }
}

@Composable
private fun MapLayer(urls: Map<ImageScale, String>, color: Color) {
    val scales = if (LocalDensity.current.density >= 3f) {
        listOf(ImageScale.X3, ImageScale.X2)
    } else {
        listOf(ImageScale.X2, ImageScale.X3)
    }
    AsyncImage(
        scales.firstNotNullOfOrNull(urls::get),
        contentDescription = null,
        Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        colorFilter = ColorFilter.tint(color),
    )
}
