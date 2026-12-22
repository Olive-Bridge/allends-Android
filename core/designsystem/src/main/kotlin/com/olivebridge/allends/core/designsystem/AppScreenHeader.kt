package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** 탭 첫 화면의 제목. [eyebrow] 가 아직 없어도 자리를 비워 두어 값이 들어올 때 화면이 밀리지 않는다. */
@Composable
fun AppScreenHeader(title: String, eyebrow: String?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Text(
            eyebrow ?: " ",
            if (eyebrow == null) Modifier.clearAndSetSemantics {} else Modifier,
            color = AllEndsTheme.colors.accent,
            style = AppTypography.eyebrow,
        )
        Text(
            title,
            Modifier.semantics { heading() },
            color = AllEndsTheme.colors.textPrimary,
            style = AppTypography.display,
        )
    }
}
