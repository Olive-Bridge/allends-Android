package com.olivebridge.allends.core.domain

import java.math.BigDecimal

enum class Religion(val key: String) {
    CHRISTIANITY("christianity"),
    ISLAM("islam"),
    BUDDHISM("buddhism"),
    HINDUISM("hinduism"),
    ETHNIC("ethnic"),
    NONRELIGIOUS("nonreligious"),
    OTHER("other"),

    /** 원천에 값이 없거나 앱이 모르는 종교. */
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromKey(key: String): Religion = entries.find { it.key == key } ?: UNKNOWN
    }
}

/** [percent] 는 백분율(0~100). */
data class ReligionShare(val religion: Religion, val percent: BigDecimal)

/** 화면에 보일 종교 칸(최대 4개): 기독교, 큰 종교 둘, 나머지를 합친 기타. */
fun religionBreakdown(shares: List<ReligionShare>): List<ReligionShare> {
    val (christianity, others) = shares.partition { it.religion == Religion.CHRISTIANITY }
    val (merged, named) = others.partition { it.religion == Religion.OTHER || it.religion == Religion.UNKNOWN }
    val ranked = named.sortedWith(compareByDescending<ReligionShare> { it.percent }.thenBy { it.religion })
    val remainder = (ranked.drop(2) + merged).totalPercent()
    return buildList {
        add(ReligionShare(Religion.CHRISTIANITY, christianity.totalPercent()))
        addAll(ranked.take(2))
        if (remainder.signum() > 0) add(ReligionShare(Religion.OTHER, remainder))
    }
}

private fun List<ReligionShare>.totalPercent(): BigDecimal = fold(BigDecimal.ZERO) { sum, share -> sum + share.percent }
