package com.olivebridge.allends.push

import android.app.Application
import android.content.Intent
import androidx.core.net.toUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], application = Application::class)
class SharedCountryTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    private fun view(link: String) = Intent(Intent.ACTION_VIEW, link.toUri())

    private fun opensApp(link: String): Boolean {
        val intent = view(link).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(app.packageName)
        return app.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
    }

    @Test
    fun `나라 주소만 앱이 받는다`() {
        listOf("MM", "mm", "MM/", "MM?lang=ko", "MM/?lang=zh-Hant").forEach {
            val link = "https://allends.olivebridge.net/world/countries/$it"
            assertEquals(link, true, opensApp(link))
            assertEquals(link, "MM", view(link).sharedCountry())
        }
        listOf(
            "https://allends.olivebridge.net/",
            "https://allends.olivebridge.net/world/countries/",
            "https://allends.olivebridge.net/world/countries/MMR",
            "https://allends.olivebridge.net/world/countries/MM/photo",
            "http://allends.olivebridge.net/world/countries/MM",
            "https://example.com/world/countries/MM",
        ).forEach {
            assertEquals(it, false, opensApp(it))
            assertNull(it, view(it).sharedCountry())
        }
    }

    @Test
    fun `보기 인텐트가 아니거나 주소가 없으면 열지 않는다`() {
        val link = "https://allends.olivebridge.net/world/countries/MM".toUri()
        assertNull(Intent(Intent.ACTION_MAIN, link).sharedCountry())
        assertNull(Intent(Intent.ACTION_VIEW).sharedCountry())
    }
}
