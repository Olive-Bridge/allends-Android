package com.olivebridge.allends.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.olivebridge.allends.AllEndsApplication
import java.time.LocalDate

/** 예약한 알림이 울릴 때와, 예약이 지워지거나 어긋날 때(재부팅, 앱 업데이트, 시각·시간대 변경) 불린다. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as AllEndsApplication).container
        val pending = goAsync()
        container.launch {
            try {
                when (intent.action) {
                    ACTION_REMIND -> {
                        val date = intent.getStringExtra(EXTRA_DATE)?.let(LocalDate::parse)
                        container.prayerReminders.onAlarm(date ?: container.dates.today())
                    }

                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> container.prayerReminders.reschedule()
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.olivebridge.allends.REMIND"
        const val EXTRA_DATE = "date"
    }
}
