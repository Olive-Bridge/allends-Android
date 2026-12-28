package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing

/** 이어 붙은 줄들이 카드 하나로 보이게 처음과 마지막 줄의 모서리와 바깥 여백만 둔다. */
internal fun Modifier.cardRow(isFirst: Boolean, isLast: Boolean, topGap: Dp = Spacing.sm): Modifier {
    val top = if (isFirst) Radius.md else 0.dp
    val bottom = if (isLast) Radius.md else 0.dp
    return padding(top = if (isFirst) topGap else 0.dp, bottom = if (isLast) Spacing.lg else 0.dp)
        .clip(RoundedCornerShape(top, top, bottom, bottom))
}
