package com.olivebridge.allends.core.domain

import java.time.LocalDate
import java.time.YearMonth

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
    /** 이번 달([today] 가 속한 달)에 기도한 날 수. */
    val monthDays: Int,
    val prayedCountryCount: Int,
)

data class PrayedCountry(val iso2: String, val count: Int, val lastPrayedOn: LocalDate)

/** 한 달 동안 기도한 날 수. */
data class MonthlyPrayer(val month: YearMonth, val prayedDays: Int) {
    /** 그 달의 전체 날 수. 이번 달도 지난 날이 아니라 전체 날 수다. */
    val dayCount: Int get() = month.lengthOfMonth()
}

/** 한 대륙에서 아직 기도하지 않은 나라([remaining], ISO2)와 전체 나라 수. [continent] 가 null 이면 대륙을 모르는 나라다. */
data class ContinentProgress(val continent: Continent?, val totalCount: Int, val remaining: List<String>) {
    val prayedCount: Int get() = totalCount - remaining.size
}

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
        monthDays = days.count { YearMonth.from(it) == YearMonth.from(today) },
        prayedCountryCount = records.distinctBy { it.iso2 }.size,
    )
}

/** 나라별 기도 횟수. 마지막 기도 날이 늦은 순, 같으면 나라 코드 순이다. */
fun prayedCountries(records: Set<PrayerRecord>): List<PrayedCountry> = records
    .groupBy { it.iso2 }
    .map { (iso2, group) -> PrayedCountry(iso2, group.size, group.maxOf { it.date }) }
    .sortedWith(compareByDescending<PrayedCountry> { it.lastPrayedOn }.thenBy { it.iso2 })

/**
 * 첫 기록이 있는 달부터 이번 달까지의 기도한 날 수. 최근 달이 먼저이고, 사이에 기도하지 않은 달은 0일이다.
 *
 * 설치한 날은 저장하지 않으므로 첫 기록을 시작으로 본다([PrayerDayStatus.BEFORE_START] 와 같은 기준).
 * 기록이 없으면 이번 달만 준다.
 */
fun monthlyPrayers(records: Set<PrayerRecord>, today: LocalDate): List<MonthlyPrayer> {
    val daysByMonth = records.mapTo(mutableSetOf()) { it.date }.groupingBy { YearMonth.from(it) }.eachCount()
    val current = YearMonth.from(today)
    val start = minOf(daysByMonth.keys.minOrNull() ?: current, current)
    return generateSequence(current) { it.minusMonths(1) }
        .takeWhile { it >= start }
        .map { MonthlyPrayer(it, daysByMonth[it] ?: 0) }
        .toList()
}

/** 대륙별 진행도. [Continent] 순서이고 대륙을 모르는 나라는 맨 뒤다. [countries] 에 없는 나라의 기록은 세지 않는다. */
fun continentProgress(records: Set<PrayerRecord>, countries: List<CountrySummary>): List<ContinentProgress> {
    val prayed = records.mapTo(mutableSetOf()) { it.iso2 }
    val byContinent = countries.groupBy { it.continent }
    return (Continent.entries + null).mapNotNull { continent ->
        byContinent[continent]?.let { members ->
            ContinentProgress(continent, members.size, members.map { it.iso2 }.filterNot { it in prayed })
        }
    }
}
