package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme

/** 기도한 비율(0~1)을 채운 막대. 옆에 같은 수치를 글자로 쓰므로 읽어 주지 않는다. */
@Composable
internal fun PrayedProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(colors.controlTrack)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.accent, CircleShape))
    }
}
