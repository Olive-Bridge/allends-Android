package com.olivebridge.allends.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigTest {
    private fun version(text: String) = requireNotNull(AppVersion.parse(text))

    @Test
    fun `버전은 자리마다 숫자로 비교한다`() {
        assertTrue(version("1.9.0") < version("1.10.0"))
        assertTrue(version("1.2") < version("1.2.1"))
    }

    @Test
    fun `빠진 자리는 0 이다`() {
        assertEquals(version("1.2"), version("1.2.0"))
        assertEquals(version("1.2").hashCode(), version("1.2.0").hashCode())
    }

    @Test
    fun `숫자와 점 밖의 버전은 만들지 않는다`() {
        for (text in listOf("", "1..2", "1.2-beta", "v1.2", "1.2.", " 1.2", "١.٢", "99999999999")) {
            assertNull(text, AppVersion.parse(text))
        }
    }

    @Test
    fun `버전에 따라 업데이트가 강제이거나 권장이다`() {
        val policy = UpdatePolicy(version("1.1.0"), version("1.2.0"), "https://example.com")
        val expected = mapOf(
            "1.0.9" to UpdateRequirement.REQUIRED,
            "1.1.0" to UpdateRequirement.RECOMMENDED,
            "1.1.5" to UpdateRequirement.RECOMMENDED,
            "1.2.0" to UpdateRequirement.NONE,
            "1.3" to UpdateRequirement.NONE,
        )
        assertEquals(expected, expected.mapValues { policy.requirementFor(version(it.key)) })
    }
}
