package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** 흰 바탕의 카드. [onClick] 을 넣으면 카드 전체가 버튼이 된다. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = Spacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Radius.lg)
    Column(
        modifier
            .fillMaxWidth()
            .cardShadow(shape)
            .clip(shape)
            .background(AllEndsTheme.colors.surface)
            .border(1.dp, AllEndsTheme.colors.border, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** 넓은 화면에서 내용을 가운데에 두고 폭을 제한한다. */
fun Modifier.readableWidth(maxWidth: Dp = ContentWidth.reading): Modifier = fillMaxWidth()
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = maxWidth)
    .fillMaxWidth()

internal fun Modifier.cardShadow(shape: Shape): Modifier = shadow(shape, blur = 8.dp, y = 2.dp, alpha = 0.06f)

internal fun Modifier.floatingShadow(shape: Shape): Modifier = shadow(shape, blur = 16.dp, y = 6.dp, alpha = 0.12f)

private fun Modifier.shadow(shape: Shape, blur: Dp, y: Dp, alpha: Float): Modifier =
    dropShadow(shape, Shadow(radius = blur, color = Color.Black.copy(alpha = alpha), offset = DpOffset(0.dp, y)))
