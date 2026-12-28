package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Spacing

/** 카드에서 자세한 화면을 여는 글자 버튼("자세히 >"). */
@Composable
internal fun CardDetailButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    TextButton(onClick, modifier, contentPadding = PaddingValues(start = Spacing.sm)) {
        Text(
            title,
            color = colors.accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            style = AppTypography.bodySmall,
        )
        Icon(painterResource(DesignR.drawable.ds_ic_forward), null, Modifier.size(IconSize.sm), colors.accent)
    }
}
