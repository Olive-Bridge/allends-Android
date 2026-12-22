package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.AppLanguage

/** 제목이 붙은 묶음. */
@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            title,
            Modifier.semantics { heading() },
            color = AllEndsTheme.colors.textSecondary,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodySmall,
        )
        content()
    }
}

/** 줄을 쌓는 카드. */
@Composable
internal fun RowCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md)).background(AllEndsTheme.colors.surface),
        content = content,
    )
}

@Composable
internal fun RowDivider() = HorizontalDivider(color = AllEndsTheme.colors.separator)

/** 카드의 한 줄. 누를 수 있는 줄은 [modifier] 에 clickable 을 붙인다. */
@Composable
internal fun CardRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = AllEndsTheme.colors.textPrimary,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = Spacing.lg, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(title, color = titleColor, style = AppTypography.bodyReading)
            if (subtitle != null) {
                Text(subtitle, color = AllEndsTheme.colors.textSecondary, style = AppTypography.caption)
            }
        }
        trailing()
    }
}

/** 여러 줄 중 하나를 고르는 줄. 고른 줄에 체크 표시를 둔다. */
@Composable
internal fun ChoiceRow(
    title: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    titleColor: Color = AllEndsTheme.colors.textPrimary,
) {
    CardRow(
        title,
        Modifier.selectable(isSelected, role = Role.RadioButton, onClick = onSelect),
        titleColor = titleColor,
    ) {
        if (isSelected) {
            Icon(
                painterResource(DesignR.drawable.ds_ic_check),
                contentDescription = null,
                Modifier.size(IconSize.md),
                AllEndsTheme.colors.accent,
            )
        }
    }
}

@Composable
internal fun Chevron() = Icon(
    painterResource(DesignR.drawable.ds_ic_forward),
    contentDescription = null,
    Modifier.size(IconSize.md),
    AllEndsTheme.colors.textTertiary,
)

/** 그 언어로 쓴 이름. */
internal val AppLanguage.endonym: String
    get() = when (this) {
        AppLanguage.KOREAN -> "한국어"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.SPANISH -> "Español"
        AppLanguage.PORTUGUESE -> "Português"
        AppLanguage.SIMPLIFIED_CHINESE -> "简体中文"
        AppLanguage.TRADITIONAL_CHINESE -> "繁體中文"
        AppLanguage.FRENCH -> "Français"
    }

/** 다른 앱에서 연다. 열 앱이 없으면 아무 일도 하지 않는다. */
internal fun UriHandler.openOrIgnore(uri: String) {
    try {
        openUri(uri)
    } catch (_: IllegalArgumentException) {
        // 브라우저나 메일 앱이 없는 기기다.
    }
}
