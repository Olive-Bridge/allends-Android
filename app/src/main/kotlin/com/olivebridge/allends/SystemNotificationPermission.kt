package com.olivebridge.allends

import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.olivebridge.allends.core.data.NotificationPermissionHistory
import com.olivebridge.allends.core.domain.NotificationPermission
import com.olivebridge.allends.core.domain.NotificationPermissionRepository

class SystemNotificationPermission(private val context: Context, private val history: NotificationPermissionHistory) :
    NotificationPermissionRepository {
    override suspend fun current(): NotificationPermission = when {
        NotificationManagerCompat.from(context).areNotificationsEnabled() -> NotificationPermission.GRANTED

        // Android 12 까지는 권한을 묻지 않는다. 꺼져 있으면 사용자가 끈 것이다.
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !history.isAsked() -> NotificationPermission.NOT_ASKED

        else -> NotificationPermission.DENIED
    }

    override suspend fun markAsked() = history.markAsked()
}
