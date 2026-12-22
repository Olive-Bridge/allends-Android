package com.olivebridge.allends.core.domain

import java.time.LocalDate

/** 어느 나라를 어느 날(기기 현지 날짜) 기도했다는 기록. 같은 날 같은 나라는 하나뿐이다. */
data class PrayerRecord(val iso2: String, val date: LocalDate)

enum class PrayerDayStatus {
    PRAYED,

    /** 기도하지 않은 날. 오늘이면 아직 기도하지 않은 것이다. */
    NOT_PRAYED,

    /** 첫 기록보다 앞선 날(앱을 쓰기 전). 빠진 날로 치지 않는다. */
    BEFORE_START,
}

data class PrayerSummary(
    val streakDays: Int,
    /** 최근 7일의 상태. 마지막 칸이 [today] 다. */
    val recentDays: List<PrayerDayStatus>,
    val today: LocalDate,
    val totalDays: Int,
    val totalCount: Int,
    val prayedCountryCount: Int,
)

data class PrayedCountry(val iso2: String, val count: Int, val lastPrayedOn: LocalDate)

/**
 * 나의 기도 탭의 요약.
 *
 * 연속 기록은 오늘부터 거꾸로 세고, 오늘 기록이 없으면(아직 기도하기 전) 어제부터 센다.
 */
fun prayerSummary(records: Set<PrayerRecord>, today: LocalDate): PrayerSummary {
    val days = records.mapTo(mutableSetOf()) { it.date }
    val streakStart = if (today in days) today else today.minusDays(1)
    val firstDay = days.minOrNull()
    return PrayerSummary(
        streakDays = generateSequence(streakStart) { it.minusDays(1) }.takeWhile { it in days }.count(),
        recentDays = (6L downTo 0L).map { offset ->
            val day = today.minusDays(offset)
            when {
                day in days -> PrayerDayStatus.PRAYED
                day == today -> PrayerDayStatus.NOT_PRAYED
                firstDay == null || day < firstDay -> PrayerDayStatus.BEFORE_START
                else -> PrayerDayStatus.NOT_PRAYED
            }
        },
        today = today,
        totalDays = days.size,
        totalCount = records.size,
        prayedCountryCount = records.distinctBy { it.iso2 }.size,
    )
}

/** 나라별 기도 횟수. 마지막 기도 날이 늦은 순, 같으면 나라 코드 순이다. */
fun prayedCountries(records: Set<PrayerRecord>): List<PrayedCountry> = records
    .groupBy { it.iso2 }
    .map { (iso2, group) -> PrayedCountry(iso2, group.size, group.maxOf { it.date }) }
    .sortedWith(compareByDescending<PrayedCountry> { it.lastPrayedOn }.thenBy { it.iso2 })
