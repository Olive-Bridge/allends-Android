package com.olivebridge.allends.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** 지금 시각과 날짜. 앱을 켜 둔 채 시간대가 바뀔 수 있어 [zone] 은 부를 때마다 읽는다. */
class DateProvider(
    private val instant: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    fun now(): Instant = instant()

    fun today(): LocalDate = now().atZone(zone()).toLocalDate()

    fun utcToday(): LocalDate = now().atOffset(ZoneOffset.UTC).toLocalDate()
}
