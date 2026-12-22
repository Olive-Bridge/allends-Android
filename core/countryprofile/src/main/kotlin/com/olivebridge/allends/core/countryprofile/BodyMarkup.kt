package com.olivebridge.allends.core.countryprofile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import com.olivebridge.allends.core.domain.AppLanguage

private val Tag = Regex("<\\s*(/?)\\s*([a-zA-Z]*)([^>]*)>")

/**
 * 본문의 `<b>`, `<br>`, `<span class="accent">` 를 서식으로 바꾼다. 다른 태그는 지우고, `&amp;` 같은 문자 참조와
 * 닫히지 않은 꺾쇠는 글자 그대로 둔다(관리자 페이지의 미리보기와 같다).
 *
 * @param language 글이 실제로 쓰인 언어. 앱 언어의 글이 없으면 영어가 오므로, 화면 읽기와 한자 모양이 글을 따르게 한다.
 */
internal fun bodyText(markup: String, language: AppLanguage, accent: Color): AnnotatedString = buildAnnotatedString {
    var boldDepth = 0
    val spans = ArrayDeque<Boolean>()

    fun appendStyled(text: String) {
        val style = SpanStyle(
            color = if (spans.any { it }) accent else Color.Unspecified,
            fontWeight = if (boldDepth > 0) FontWeight.Bold else null,
        )
        if (text.isNotEmpty()) withStyle(style) { append(text) }
    }

    withStyle(SpanStyle(localeList = LocaleList(language.tag))) {
        var position = 0
        for (match in Tag.findAll(markup)) {
            appendStyled(markup.substring(position, match.range.first))
            position = match.range.last + 1
            val (slash, name, attributes) = match.destructured
            val closing = slash.isNotEmpty()
            when (name.lowercase()) {
                "b" -> boldDepth = maxOf(0, boldDepth + if (closing) -1 else 1)
                "br" -> append("\n")
                "span" -> if (closing) spans.removeLastOrNull() else spans.addLast("accent" in attributes)
            }
        }
        appendStyled(markup.substring(position))
    }
}
