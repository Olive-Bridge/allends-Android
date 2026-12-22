package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.ReminderSettings
import com.olivebridge.allends.core.domain.TextSize
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LocalRepositoriesTest {
    @get:Rule
    val fixture = DataFixture()

    private val record = PrayerRecord("KR", LocalDate.parse("2026-11-28"))

    private fun records(scope: CoroutineScope) =
        LocalPrayerRecordRepository(fixture.file("records"), scope, fixture.reporter)

    /** 앱을 껐다 켠 것처럼 저장소를 닫고 다시 연다. */
    private suspend fun <T> TestScope.session(block: suspend (CoroutineScope) -> T): T {
        val scope = backgroundScope + Job(backgroundScope.coroutineContext.job)
        return block(scope).also { scope.coroutineContext.job.cancelAndJoin() }
    }

    @Test
    fun `기도 기록은 앱을 다시 켜도 남고 같은 기록은 하나다`() = runTest {
        val next = record.copy(date = record.date.plusDays(1))
        session { scope ->
            val repository = records(scope)
            assertEquals(emptySet<PrayerRecord>(), repository.records.first())
            assertTrue(repository.add(record) && repository.add(record) && repository.add(next))
        }
        assertEquals(setOf(record, next), session { records(it).records.first() })
        assertTrue(fixture.reported.isEmpty())
    }

    @Test
    fun `읽지 못하는 기도 기록은 덮어쓰지 않는다`() = runTest {
        val file = fixture.file("records").apply { writeText("""[{"iso2":"KR","date":"x"}]""") }
        val repository = records(backgroundScope)
        assertEquals(emptySet<PrayerRecord>(), repository.records.first())
        assertFalse(repository.add(record))
        assertEquals("""[{"iso2":"KR","date":"x"}]""", file.readText())
        assertTrue(fixture.reported.isNotEmpty() && fixture.reported.none { "KR" in it.toString() })
    }

    @Test
    fun `고정한 나라는 순서대로 남고 중복은 처음 것만 남는다`() = runTest {
        session { LocalPinnedCountryRepository(fixture.settings(it)).updatePinned { listOf("MM", "KR", "MM") } }
        val pinned = session { LocalPinnedCountryRepository(fixture.settings(it)).pinned.first() }
        assertEquals(listOf("MM", "KR"), pinned)
    }

    @Test
    fun `알림 설정은 처음에 기본값이고 바꾸면 앱을 다시 켜도 남는다`() = runTest {
        session { scope ->
            val repository = LocalReminderSettingsRepository(fixture.settings(scope))
            assertEquals(ReminderSettings.DEFAULT, repository.settings.first())
            repository.update { it.copy(isEnabled = false).withTimes(listOf(LocalTime.of(23, 59), LocalTime.MIDNIGHT)) }
        }
        val saved = session { LocalReminderSettingsRepository(fixture.settings(it)).settings.first() }
        assertEquals(ReminderSettings(false, listOf(LocalTime.MIDNIGHT, LocalTime.of(23, 59))), saved)
    }

    @Test
    fun `저장된 알림 시각이 범위 밖이면 그 시각만 버린다`() = runTest {
        fixture.file("settings").writeText("""{"reminderMinutes":[1440,-1,600],"pinnedCountries":["KR"]}""")
        val settings = fixture.settings(backgroundScope)
        val reminders = LocalReminderSettingsRepository(settings).settings.first()
        assertEquals(ReminderSettings(true, listOf(LocalTime.of(10, 0))), reminders)
        assertEquals(listOf("KR"), LocalPinnedCountryRepository(settings).pinned.first())
    }

    @Test
    fun `권한을 물은 것은 앱을 다시 켜도 남는다`() = runTest {
        session { scope ->
            val history = NotificationPermissionHistory(fixture.settings(scope))
            assertFalse(history.isAsked())
            history.markAsked()
        }
        assertTrue(session { NotificationPermissionHistory(fixture.settings(it)).isAsked() })
    }

    @Test
    fun `표시 설정은 처음에 시스템을 따르고 바꾸면 앱을 다시 켜도 남는다`() = runTest {
        val chosen = DisplayPreferences(AppearanceMode.DARK, TextSize.LARGE, AppLanguage.SIMPLIFIED_CHINESE)
        session { scope ->
            val repository = LocalDisplayPreferencesRepository(fixture.settings(scope))
            assertEquals(DisplayPreferences(), repository.preferences.first())
            repository.update { chosen }
        }
        assertEquals(
            chosen,
            session { LocalDisplayPreferencesRepository(fixture.settings(it)).preferences.first() },
        )
    }

    @Test
    fun `모르는 표시 설정이 저장돼 있으면 그 값만 시스템을 따른다`() = runTest {
        fixture.file("settings").writeText("""{"appearance":"SEPIA","textSize":"SMALL","language":"xx"}""")
        val saved = LocalDisplayPreferencesRepository(fixture.settings(backgroundScope)).preferences.first()
        assertEquals(DisplayPreferences(textSize = TextSize.SMALL), saved)
    }
}
