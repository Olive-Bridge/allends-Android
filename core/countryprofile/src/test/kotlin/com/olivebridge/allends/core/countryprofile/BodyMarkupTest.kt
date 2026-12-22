package com.olivebridge.allends.core.countryprofile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.olivebridge.allends.core.domain.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class BodyMarkupTest {
    /** 서식이 있는 부분만 "글자:서식" 으로 보인다. */
    private fun styled(markup: String): Pair<String, List<String>> {
        val text = bodyText(markup, AppLanguage.ENGLISH, Color.Red)
        val spans = text.spanStyles.mapNotNull {
            val kinds = listOfNotNull(
                "bold".takeIf { _ -> it.item.fontWeight == FontWeight.Bold },
                "accent".takeIf { _ -> it.item.color == Color.Red },
            )
            if (kinds.isEmpty()) null else "${text.text.substring(it.start, it.end)}:${kinds.joinToString("+")}"
        }
        return text.text to spans
    }

    @Test
    fun `굵게와 줄바꿈과 강조를 해석한다`() {
        assertEquals("제목\n본문" to listOf("제목:bold"), styled("<b>제목</b><br>본문"))
        assertEquals("가나다" to listOf("나:accent"), styled("""가<span class="accent">나</span><span>다</span>"""))
        assertEquals("가나" to listOf("가:bold+accent"), styled("""<b><span class="accent">가</span></b>나"""))
    }

    @Test
    fun `다른 태그는 지우고 나머지는 글자로 둔다`() {
        assertEquals("A B\n" to emptyList<String>(), styled("<i>A</i> B<br/>"))
        assertEquals("R&amp;D 3 < 5" to emptyList<String>(), styled("R&amp;D 3 < 5"))
        assertEquals("짝 없음" to emptyList<String>(), styled("</b></span>짝 없음"))
    }

    @Test
    fun `글 전체에 글의 언어를 붙인다`() {
        val text = bodyText("<b>Now</b><br>body", AppLanguage.SIMPLIFIED_CHINESE, Color.Red)
        val tagged = text.spanStyles.single { it.item.localeList != null }
        assertEquals(0 to text.length, tagged.start to tagged.end)
        assertEquals("zh-Hans", tagged.item.localeList?.first()?.toLanguageTag())
    }

    @Test
    fun `작은 종교도 최소 폭을 갖고 전체 폭은 넘지 않는다`() {
        assertEquals(listOf(3f, 97f), barWidths(listOf(0f, 100f), total = 102f, gap = 2f, minimum = 3f))
        assertEquals(listOf(50f, 50f), barWidths(listOf(0f, 0f), total = 102f, gap = 2f, minimum = 3f))
        assertEquals(100f, barWidths(listOf(0.1f, 29.9f, 40f, 30f), 106f, 2f, 3f).sum(), 0.01f)
    }
}
