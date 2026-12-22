package com.olivebridge.allends.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.olivebridge.allends.MainActivity
import com.olivebridge.allends.R
import com.olivebridge.allends.core.domain.DisplayPreferencesRepository
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.ReminderSettings
import com.olivebridge.allends.core.domain.ReminderSettingsRepository
import com.olivebridge.allends.core.domain.nextReminder
import com.olivebridge.allends.core.domain.shouldRemind
import com.olivebridge.allends.toOverrides
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/**
 * 기도 알림을 예약하고 띄운다.
 *
 * 다음 알림 하나만 예약한다. 울릴 때 오늘 기도했는지 보고 띄운 뒤 그다음 것을 예약하므로, 앱을 오래 열지 않아도
 * 끊기지 않는다. 정확한 시각을 약속하는 알람은 따로 허락을 받아야 해서 쓰지 않는다. 기기가 쉬는 중이면 늦을 수 있다.
 */
class PrayerReminders(
    private val context: Context,
    private val settings: ReminderSettingsRepository,
    private val prayerRecords: PrayerRecordRepository,
    private val display: DisplayPreferencesRepository,
    private val now: () -> ZonedDateTime = ZonedDateTime::now,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(context)

    /** 설정이나 기도 기록이 바뀔 때마다 다시 예약한다. 취소할 때까지 끝나지 않는다. */
    suspend fun keepScheduled() = combine(settings.settings, prayerRecords.records, ::schedule).collect {}

    /** 지금 설정과 기록으로 한 번 예약한다. */
    suspend fun reschedule() = schedule(settings.settings.first(), prayerRecords.records.first())

    /** [scheduledOn] 에 예약한 알림이 울렸다. */
    suspend fun onAlarm(scheduledOn: LocalDate) {
        val prayedDates = prayerRecords.records.first().dates
        if (shouldRemind(settings.settings.first(), prayedDates, scheduledOn, now().toLocalDate())) show()
        reschedule()
    }

    private fun schedule(settings: ReminderSettings, records: Set<PrayerRecord>) {
        val now = now()
        // 이미 떠 있는 알림도 기도했으면 할 일이 없다.
        if (now.toLocalDate() in records.dates) notifications.cancel(NOTIFICATION_ID)
        val next = nextReminder(settings, records.dates, now)
        val alarm = alarmIntent(next?.toLocalDate())
        if (next == null) {
            alarms.cancel(alarm)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), alarm)
        }
    }

    /** 날짜가 달라도 같은 예약으로 다뤄져 늘 하나만 남는다. */
    private fun alarmIntent(date: LocalDate?) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_DATE, date?.toString()),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private suspend fun show() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        // Android 12 까지는 앱에서 고른 언어를 시스템이 몰라 직접 입힌다.
        val localized = context.createConfigurationContext(display.preferences.first().toOverrides())
        // 이미 있으면 이름만 지금 언어로 바뀐다.
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(localized.getString(R.string.reminder_channel))
                .build(),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // 앞의 알림을 보지 않았으면 새 알림이 그 자리를 대신한다.
        notifications.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.notification_accent))
                .setContentTitle(localized.getString(R.string.reminder_text))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val CHANNEL_ID = "prayer_reminders"
        const val NOTIFICATION_ID = 1
    }
}

private val Set<PrayerRecord>.dates get() = mapTo(mutableSetOf()) { it.date }
