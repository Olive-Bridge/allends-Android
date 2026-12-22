package com.olivebridge.allends.core.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class WorldStats(
    val unreachedPopulation: PartOfTotal,
    val unreachedGroups: PartOfTotal,
    val languagesWithoutResources: PartOfTotal,
    /** 세계 기독교인 비율(0~100). */
    val christianPercent: BigDecimal,
    val fetchedAt: Instant,
)

data class TodayCountry(
    /** 요청한 기기 현지 날짜. */
    val date: LocalDate,
    val iso2: String,
    /** 순환 회차. 긴급 지정이면 null. */
    val cycleNumber: Int?,
    /** 관리자가 긴급 지정한 날인지. */
    val isOverride: Boolean,
)
