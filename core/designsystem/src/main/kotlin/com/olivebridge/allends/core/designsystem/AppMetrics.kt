package com.olivebridge.allends.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 14.dp
    val xl = 20.dp
    val xxl = 28.dp
    val xxxl = 40.dp

    /** 화면 좌우 여백. 태블릿과 가로 화면에서는 내용이 가장자리에 붙어 보이지 않게 넓힌다. */
    val screenHorizontal: Dp
        @Composable get() {
            val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
            return if (width < WideScreen) 18.dp else 40.dp
        }

    private val WideScreen = 600.dp
}

object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

object IconSize {
    val xs = 12.dp
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
    val xl = 32.dp
}

object ContentWidth {
    /** 본문의 최대 폭. 한 줄이 너무 길면 다음 줄 첫 글자를 찾기 어렵다. */
    val reading = 680.dp

    /** 입력과 안내의 최대 폭. */
    val form = 480.dp
}
