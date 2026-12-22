package com.olivebridge.allends.core.designsystem.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppBottomSheet
import com.olivebridge.allends.core.designsystem.AppButton
import com.olivebridge.allends.core.designsystem.AppButtonStyle
import com.olivebridge.allends.core.designsystem.AppCard
import com.olivebridge.allends.core.designsystem.AppDialog
import com.olivebridge.allends.core.designsystem.AppErrorView
import com.olivebridge.allends.core.designsystem.AppLoadingView
import com.olivebridge.allends.core.designsystem.AppMessageKind
import com.olivebridge.allends.core.designsystem.AppNoResultsView
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.AppScreenHeader
import com.olivebridge.allends.core.designsystem.AppSearchField
import com.olivebridge.allends.core.designsystem.AppSkeleton
import com.olivebridge.allends.core.designsystem.AppSwitch
import com.olivebridge.allends.core.designsystem.AppTextButton
import com.olivebridge.allends.core.designsystem.AppToast
import com.olivebridge.allends.core.designsystem.AppToastHost
import com.olivebridge.allends.core.designsystem.AppToastState
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing

/**
 * 공통 컴포넌트를 모아 보는 화면.
 *
 * `adb shell am start -n com.olivebridge.allends.dev/com.olivebridge.allends.core.designsystem.catalog.CatalogActivity`
 */
class CatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AllEndsTheme { Catalog() } }
    }
}

@Composable
private fun Catalog() {
    val toasts = remember { AppToastState() }
    var showsDialog by remember { mutableStateOf(false) }
    var showsSheet by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(AllEndsTheme.colors.background).safeDrawingPadding()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            AppScreenHeader("세계 현황", eyebrow = "197개 나라를 위한 기도")
            Inputs()
            Buttons()
            Row {
                AppTextButton("성공", onClick = { toasts.show(AppToast(AppMessageKind.SUCCESS, "기도했어요")) })
                AppTextButton(
                    "오류",
                    onClick = {
                        toasts.show(AppToast(AppMessageKind.ERROR, "저장하지 못했어요", "잠시 뒤 다시 해 주세요.", "다시 시도"))
                    },
                )
                AppTextButton("대화상자", onClick = { showsDialog = true })
                AppTextButton("시트", onClick = { showsSheet = true })
            }
            Texts()
            AppSkeleton(64.dp)
            AppLoadingView(Modifier.height(100.dp))
            AppNoResultsView("아틀란티스", Modifier.height(240.dp))
            AppErrorView(onRetry = {}, Modifier.height(280.dp))
            AppOfflineView(onRetry = {}, Modifier.height(300.dp))
        }
        AppToastHost(toasts)
    }
    if (showsDialog) {
        AppDialog(
            "기도 기록을 모두 지울까요?",
            confirmTitle = "삭제",
            onConfirm = {},
            onDismiss = { showsDialog = false },
            message = "이 작업은 되돌릴 수 없습니다.",
            destructive = true,
        )
    }
    if (showsSheet) {
        AppBottomSheet(onDismiss = { showsSheet = false }) {
            Text("미전도 종족이란?", style = AppTypography.titleMedium)
            Text("내용 높이만큼 올라옵니다.", Modifier.padding(top = Spacing.sm), style = AppTypography.bodyMedium)
        }
    }
}

@Composable
private fun Inputs() {
    var isOn by remember { mutableStateOf(true) }
    AppSearchField(rememberTextFieldState(), placeholder = "나라 이름 검색")
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("기도 알림", Modifier.weight(1f), style = AppTypography.bodyReading)
            AppSwitch(isOn, { isOn = it })
            AppSwitch(!isOn, { isOn = !it }, Modifier.padding(start = Spacing.sm))
        }
    }
}

@Composable
private fun Buttons() {
    AppButton("기도했어요", onClick = {}, Modifier.fillMaxWidth())
    AppButton("보조 액션", onClick = {}, Modifier.fillMaxWidth(), AppButtonStyle.SECONDARY)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        AppButton("비활성", onClick = {}, Modifier.weight(1f), enabled = false)
        AppButton("진행 중", onClick = {}, Modifier.weight(1f), loading = true)
    }
}

@Composable
private fun Texts() {
    AppCard(onClick = {}) {
        Text("코트디부아르", style = AppTypography.titleLarge)
        Text("Côte d’Ivoire · 科特迪瓦 · 象牙海岸", style = AppTypography.titleMedium)
        Text("작은 제목", style = AppTypography.titleSmall)
        Text(
            "오래 읽는 본문입니다. 두 줄이 되도록 길게 적어서 줄 사이 간격이 iOS 와 비슷하게 보이는지 확인합니다.",
            style = AppTypography.bodyReading,
        )
        Text("보조 글자", color = AllEndsTheme.colors.textSecondary, style = AppTypography.bodySmall)
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text("128일", color = AllEndsTheme.colors.accent, style = AppTypography.figureXLarge)
            Text("42.7%", style = AppTypography.figureLarge)
            Text("5,170만", style = AppTypography.figureSmall)
        }
    }
}
