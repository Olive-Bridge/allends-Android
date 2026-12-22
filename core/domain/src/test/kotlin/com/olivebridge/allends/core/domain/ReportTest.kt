package com.olivebridge.allends.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportTest {
    private fun draft(body: String, category: ReportCategory = ReportCategory.APP_PROBLEM) =
        ReportDraft(category, "KR", body)

    @Test
    fun `정리한 내용이 10자에서 1000자면 보낼 수 있다`() {
        val expected = mapOf(9 to false, 10 to true, 1000 to true, 1001 to false)
        assertEquals(expected, expected.mapValues { draft("가".repeat(it.key)).isValid })
        // 이모지는 UTF-16 으로 두 칸이지만 서버는 한 글자로 센다.
        assertEquals(true, draft("🙏".repeat(1000)).isValid)
    }

    @Test
    fun `공백은 내용으로 세지 않는다`() {
        assertEquals("", draft(" \n\t  \r\n ").body)
        assertEquals("가나다라마바사아자차", draft("   가나다라마바사아자차   ").body)
    }

    @Test
    fun `줄바꿈과 탭을 맞추고 다른 제어 문자는 지운다`() {
        assertEquals("가\n나\n다 라", draft("가\r\n나\r다\t라").body)
        assertEquals("가나다라\n마", draft("가\u000C나\u000B다\u0085라\u0000\n마").body)
    }

    @Test
    fun `잘못된 정보일 때만 나라를 함께 보낸다`() {
        assertNull(draft("").iso2)
        assertEquals("KR", draft("", ReportCategory.WRONG_INFO).iso2)
    }

    @Test
    fun `입력 중인 글의 길이는 정리한 뒤로 센다`() {
        assertEquals(4, ReportDraft.lengthOf("  가나\r\n다  "))
    }

    @Test
    fun `기기 정보를 서버가 받는 형식으로 맞춘다`() {
        fun model(model: String) = ReportDevice.of("1.0.0", "16", 36, model).deviceModel
        assertEquals("SM-S921N", model("SM-S921N"))
        assertEquals("moto g(60)", model("moto g(60)"))
        assertEquals("Mi 11", model("小米 Mi 11"))
        assertEquals("unknown", model("홍길동"))
        assertEquals("a".repeat(40), model("a".repeat(60)))
        assertEquals("16", ReportDevice.of("1.0.0", "16", 36, "x").osVersion)
        assertEquals("37", ReportDevice.of("1.0.0", "Baklava", 37, "x").osVersion)
    }
}
