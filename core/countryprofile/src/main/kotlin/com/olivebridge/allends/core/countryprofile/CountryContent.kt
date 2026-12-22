package com.olivebridge.allends.core.countryprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppButton
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.CountryContent
import com.olivebridge.allends.core.domain.CountryDetail

/** 나라 상황과 기도제목. */
@Composable
internal fun Situation(content: CountryContent, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Column(modifier) {
        SectionTitle(stringResource(R.string.cp_situation))
        Text(
            bodyText(content.body, content.language, colors.accent),
            Modifier.padding(top = Spacing.lg),
            color = colors.textPrimary,
            style = AppTypography.bodyReading,
        )
        SectionTitle(stringResource(R.string.cp_prayer_topics), Modifier.padding(top = Spacing.xxl))
        Column(
            Modifier
                .padding(top = Spacing.md)
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(Radius.lg)),
        ) {
            content.prayers.forEachIndexed { index, topic ->
                if (index > 0) HorizontalDivider(color = colors.separator)
                PrayerTopic(index + 1, bodyText(topic, content.language, colors.accent))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        color = AllEndsTheme.colors.textPrimary,
        style = AppTypography.titleMedium,
    )
}

@Composable
private fun PrayerTopic(number: Int, topic: AnnotatedString) {
    val colors = AllEndsTheme.colors
    Row(
        Modifier.semantics(mergeDescendants = true) {}.padding(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            // 글자를 키우면 원도 함께 커진다.
            Modifier
                .background(colors.prayerNumberBackground, CircleShape)
                .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                .padding(horizontal = Spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                number.toString(),
                color = colors.prayerNumber,
                fontWeight = FontWeight.Bold,
                style = AppTypography.bodySmall,
            )
        }
        Text(topic, Modifier.weight(1f), color = colors.textPrimary, style = AppTypography.bodyMedium)
    }
}

/** 본문의 출처와 Joshua Project 표기. 수치가 없으면 Joshua Project 표기도 없다. */
@Composable
internal fun SourceFooter(detail: CountryDetail) {
    val date = detail.content?.let { numericDate(it.writtenOn, currentAppLanguage.locale) }
    val sources = sourceLine(LocalResources.current, detail.sources, date)
    Column(
        Modifier.padding(vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        val color = AllEndsTheme.colors.textSecondary
        if (sources != null) Text(sources, color = color, style = AppTypography.footnote)
        if (detail.stats != null) {
            Text(
                joshuaProjectCredit(stringResource(R.string.cp_estimates)),
                color = color,
                style = AppTypography.footnote,
            )
        }
    }
}

/** "Data provided by Joshua Project" 와 뒤에 붙일 [suffix]. "Joshua Project" 만 링크다. */
@Composable
fun joshuaProjectCredit(suffix: String): AnnotatedString =
    linkedText(stringResource(R.string.cp_data_provided_by), "https://joshuaproject.net", suffix)

@Composable
internal fun linkedText(prefix: String, url: String, suffix: String = ""): AnnotatedString {
    val name = stringResource(R.string.cp_joshua_project)
    val accent = AllEndsTheme.colors.accent
    return buildAnnotatedString {
        append(prefix)
        withLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(color = accent)))) { append(name) }
        append(suffix)
    }
}

/** 하루에 한 번 누른다. 기도한 뒤에는 자정까지 누를 수 없는 완료 표시로 남는다. */
@Composable
internal fun PrayButton(countryName: String, isPrayed: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (!isPrayed) {
        AppButton(prayTitle(LocalResources.current, countryName), onClick, modifier.fillMaxWidth())
        return
    }
    val colors = AllEndsTheme.colors
    val shape = RoundedCornerShape(Radius.md)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(colors.surface, shape)
            .border(1.5.dp, colors.accent, shape)
            // 누른 버튼이 사라지므로 화면 읽기에 완료를 알린다.
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.cp_ic_check),
            contentDescription = null,
            Modifier.size(IconSize.md),
            colors.accent,
        )
        Text(stringResource(R.string.cp_prayed), color = colors.accent, style = AppTypography.label)
    }
}
