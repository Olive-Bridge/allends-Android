package com.olivebridge.allends.push

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.FakeDisplayPreferencesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], qualifiers = "en", application = Application::class)
class EmergencyNotificationsTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val display = FakeDisplayPreferencesRepository()
    private val notifications = EmergencyNotifications(app, display)
    private val data = mapOf("type" to "emergency", "iso2" to "SD", "date" to "2026-12-22")

    @Test
    fun `앱을 쓰는 중에 온 푸시를 띄우고 누르면 그 나라를 연다`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifications.show("Urgent prayer request", "On Dec 22, please pray with us for Sudan.", data)

        val shown = shadowOf(manager).allNotifications.single()
        assertEquals("Urgent prayer request", shown.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("emergency_prayer", shown.channelId)
        assertEquals("SD", shadowOf(shown.contentIntent).savedIntent.emergencyCountry())
    }

    @Test
    @Config(sdk = [36])
    fun `알림 권한이 없으면 띄우지 않는다`() = runTest {
        notifications.show("제목", "본문", data)
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test
    @Config(sdk = [26])
    fun `채널 이름은 앱에서 고른 언어를 따라 바뀐다`() = runTest {
        notifications.createChannel()
        assertEquals("Urgent prayer requests", manager.getNotificationChannel("emergency_prayer").name)
        display.update { DisplayPreferences(language = AppLanguage.KOREAN) }
        notifications.createChannel()
        assertEquals("긴급 기도 요청", manager.getNotificationChannel("emergency_prayer").name)
    }

    @Test
    fun `긴급 기도가 아니거나 나라 코드가 틀리면 열지 않는다`() {
        fun country(type: String?, iso2: String?) =
            Intent().putExtra("type", type).putExtra("iso2", iso2).emergencyCountry()
        assertEquals("KR", country("emergency", "KR"))
        assertNull(country("news", "KR"))
        assertNull(country("emergency", "KOR"))
        assertNull(country("emergency", null))
        assertNull(Intent(Intent.ACTION_MAIN).emergencyCountry())
    }
}
