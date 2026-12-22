package com.olivebridge.allends.push

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.olivebridge.allends.MainActivity
import com.olivebridge.allends.R
import com.olivebridge.allends.core.domain.DisplayPreferencesRepository
import com.olivebridge.allends.core.navigation.countryCodeOrNull
import com.olivebridge.allends.postNotification
import com.olivebridge.allends.toOverrides
import kotlinx.coroutines.flow.first

/** 긴급 기도 요청 알림. 기도 알림과 따로 끌 수 있게 채널을 나눈다. */
class EmergencyNotifications(private val context: Context, private val display: DisplayPreferencesRepository) {
    private val channelId = context.getString(R.string.emergency_channel_id)

    /** 이미 있으면 이름만 지금 언어로 바뀐다. */
    suspend fun createChannel() {
        // Android 12 까지는 앱에서 고른 언어를 시스템이 몰라 직접 입힌다.
        val localized = context.createConfigurationContext(display.preferences.first().toOverrides())
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat.Builder(channelId, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(localized.getString(R.string.emergency_channel))
                .build(),
        )
    }

    /** 앱을 쓰는 중에 온 푸시를 띄운다. 앱이 뒤에 있으면 Firebase 가 같은 채널로 직접 띄운다. */
    suspend fun show(title: String?, body: String?, data: Map<String, String>) {
        createChannel()
        val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        data.forEach { (key, value) -> open.putExtra(key, value) }
        context.postNotification(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.notification_accent))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        NOTIFICATION_ID,
                        open,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val NOTIFICATION_ID = 2
    }
}

/**
 * 긴급 기도 알림을 눌러 열렸으면 그 나라의 ISO2. 서버가 `type`, `iso2`, `date` 를 싣는다.
 *
 * 다른 앱도 이 인텐트를 만들 수 있어 형식이 맞지 않으면 무시한다.
 */
internal fun Intent.emergencyCountry(): String? =
    if (getStringExtra("type") == "emergency") getStringExtra("iso2")?.let(::countryCodeOrNull) else null
