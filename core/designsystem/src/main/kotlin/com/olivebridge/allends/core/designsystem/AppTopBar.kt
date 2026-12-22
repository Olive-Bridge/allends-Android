package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 탭 안에서 한 단계 들어간 화면의 제목과 뒤로 가기. */
@Composable
fun AppTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(onBack, Modifier.align(Alignment.CenterStart)) {
            Icon(
                painterResource(R.drawable.ds_ic_back),
                stringResource(R.string.ds_back),
                Modifier.size(IconSize.lg),
                AllEndsTheme.colors.textPrimary,
            )
        }
        Text(
            title,
            Modifier.padding(horizontal = 48.dp).semantics { heading() },
            color = AllEndsTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            style = AppTypography.titleSmall,
        )
    }
}
