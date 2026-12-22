package com.olivebridge.allends.core.navigation

private const val ISO2_LENGTH = 2

/**
 * 딥링크 같은 외부 입력을 서버가 받는 나라 코드(대문자 두 글자)로 바꾼다. 형식이 아니면 `null`.
 *
 * 대문자로 바꾸기 전에 ASCII 영문자인지 본다. 바꾼 뒤에 보면 `ß` → `SS` 처럼 늘어난 글자가 통과한다.
 */
fun countryCodeOrNull(value: String): String? =
    value.takeIf { it.length == ISO2_LENGTH && it.all { char -> char in 'a'..'z' || char in 'A'..'Z' } }?.uppercase()
