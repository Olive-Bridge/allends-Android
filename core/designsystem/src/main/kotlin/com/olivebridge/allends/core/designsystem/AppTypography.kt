package com.olivebridge.allends.core.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 앱에서 쓰는 글자만 남긴 Noto Serif. 언어에 맞는 파일(KR·SC·TC)은 리소스 폴더로 고른다. Scripts/title-fonts.sh 참고. */
private val TitleFont = FontFamily(Font(R.font.ds_title, FontWeight.Bold))

/** 크기는 34·24·18·16·15·14·12·11 여덟 단계만 쓴다. 역할이 달라도 같은 단계를 나눠 써서 화면마다 어긋나 보이지 않게 한다. */
object AppTypography {
    /** 탭 첫 화면의 큰 제목. */
    val display = title(24.sp, tracking = (-0.01).em)

    /** 탭 제목 바로 위의 작은 강조 줄. */
    val eyebrow = text(14.sp, 1.3f, FontWeight.SemiBold)
    val titleLarge = title(24.sp, tracking = (-0.0125).em)
    val titleMedium = title(18.sp)
    val titleSmall = text(16.sp, 1.4f, FontWeight.SemiBold)
    val bodyLarge = text(16.sp, 1.5f)

    /** 오래 읽는 글(나라 상황)과 목록 칸의 주 글자. */
    val bodyReading = text(15.sp, 1.5f)
    val bodyMedium = text(14.sp, 1.5f)
    val bodySmall = text(12.sp, 1.45f)
    val label = text(14.sp, 1.2f, FontWeight.SemiBold)
    val caption = text(12.sp, 1.3f, FontWeight.Medium)

    /** 출처와 안내처럼 가장 작은 글자. */
    val footnote = text(11.sp, 1.6f)

    /** 카드의 주인공 수치(연속 기록 일수). */
    val figureXLarge = text(34.sp, 1.2f, FontWeight.Bold)

    /** 카드의 대표 수치. */
    val figureLarge = text(24.sp, 1.2f, FontWeight.Bold)
    val figureMedium = text(18.sp, 1.2f, FontWeight.Bold)
    val figureSmall = text(16.sp, 1.25f, FontWeight.Bold)
}

private fun text(size: TextUnit, lineHeight: Float, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontSize = size,
    fontWeight = weight,
    lineHeight = size * lineHeight,
    lineHeightStyle = BetweenLines,
    lineBreak = ByWord,
)

// Noto Serif 는 글자 위아래 여백이 커서 한 줄 높이가 글자 크기의 1.44배다. 이보다 좁히면 줄이 겹친다.
private fun title(size: TextUnit, tracking: TextUnit = TextUnit.Unspecified) = TextStyle(
    fontFamily = TitleFont,
    fontSize = size,
    fontWeight = FontWeight.Bold,
    lineHeight = size * 1.45f,
    lineHeightStyle = BetweenLines,
    letterSpacing = tracking,
    lineBreak = ByWord,
)

/** 한국어를 낱말 중간에서 끊지 않는다. 이 기능이 없는 이전 안드로이드에서는 글자 단위로 끊긴다. */
private val ByWord = LineBreak(LineBreak.Strategy.Simple, LineBreak.Strictness.Normal, LineBreak.WordBreak.Phrase)

/** 행간을 줄 사이에만 넣는다. 첫 줄 위와 마지막 줄 아래에도 넣으면 간격 토큰보다 넓어 보인다. */
private val BetweenLines = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
