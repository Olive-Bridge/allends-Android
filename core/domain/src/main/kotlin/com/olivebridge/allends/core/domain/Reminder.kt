package com.olivebridge.allends.core.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow

/** 기도 알림 설정. [times] 는 이른 순서이고 중복이 없으며 [MAX_TIMES] 개 이하다. */
data class ReminderSettings(val isEnabled: Boolean, val times: List<LocalTime>) {
    init {
        require(times == normalized(times))
    }

    val canAddTime get() = times.size < MAX_TIMES

    /** 시각을 바꾼다. 중복은 하나만 남기고, 넘치면 늦은 시각을 버린다. */
    fun withTimes(times: List<LocalTime>) = copy(times = normalized(times))

    /** [preferred] 를 더한다. 이미 있으면 1시간씩 뒤로 미뤄 처음 비는 시각을 더하고, 꽉 찼으면 그대로 둔다. */
    fun addingTime(preferred: LocalTime): ReminderSettings {
        if (!canAddTime) return this
        val start = preferred.truncatedTo(ChronoUnit.MINUTES)
        return withTimes(times + generateSequence(start) { it.plusHours(1) }.first { it !in times })
    }

    /** [from] 을 [to] 로 바꾼다. 다른 알림과 같은 시각이면 그대로 둔다. */
    fun replacingTime(from: LocalTime, to: LocalTime) = if (to in times) this else withTimes(times - from + to)

    companion object {
        const val MAX_TIMES = 3

        /** 처음 설치했을 때의 설정. */
        val DEFAULT = ReminderSettings(true, listOf(LocalTime.of(9, 0), LocalTime.NOON, LocalTime.of(21, 0)))

        private fun normalized(times: List<LocalTime>) = times.distinct().sorted().take(MAX_TIMES)
    }
}

/**
 * [now] 다음에 울릴 기도 알림의 시각. 오늘 기도했으면 내일부터 찾고, 울릴 것이 없으면 null 이다.
 *
 * 서머타임으로 없어진 시각은 그만큼 뒤로 밀린다.
 */
fun nextReminder(settings: ReminderSettings, prayedDates: Set<LocalDate>, now: ZonedDateTime): ZonedDateTime? {
    if (!settings.isEnabled) return null
    val today = now.toLocalDate()
    return listOf(today, today.plusDays(1))
        .filter { it !in prayedDates }
        .flatMap { date -> settings.times.map { ZonedDateTime.of(date, it, now.zone) } }
        .filter { it > now }
        .minOrNull()
}

/**
 * [scheduledOn] 에 울리기로 한 알림을 [today] 에 띄울지. 예약한 뒤에 기도했거나 껐으면 띄우지 않는다.
 *
 * 자정 직전의 알림은 다음 날 늦게 올 수 있어 두 날을 모두 본다.
 */
fun shouldRemind(
    settings: ReminderSettings,
    prayedDates: Set<LocalDate>,
    scheduledOn: LocalDate,
    today: LocalDate,
): Boolean = settings.isEnabled && scheduledOn !in prayedDates && today !in prayedDates

interface ReminderSettingsRepository {
    val settings: Flow<ReminderSettings>

    /** 지금 저장된 설정을 [change] 의 결과로 바꾼다. */
    suspend fun update(change: (ReminderSettings) -> ReminderSettings)
}

enum class NotificationPermission {
    GRANTED,

    /** 아직 묻지 않았다. Android 13 이상에만 있다. */
    NOT_ASKED,

    /** 거부했거나 시스템 설정에서 껐다. 시스템 설정에서 켜야 한다. */
    DENIED,
}

/** 알림 권한의 상태. 시스템 설정에서 바뀔 수 있어 화면이 보일 때마다 읽는다. 권한을 묻는 창은 화면이 띄운다. */
interface NotificationPermissionRepository {
    suspend fun current(): NotificationPermission

    /** 권한을 물었다고 남긴다. 시스템은 묻기 전과 거부한 뒤를 구별해 주지 않는다. */
    suspend fun markAsked()
}
