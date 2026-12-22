package com.olivebridge.allends.push

import android.annotation.SuppressLint
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.olivebridge.allends.AllEndsApplication

// 이 검사는 토큰 방식만 안다. 매니페스트에서 설치 ID 방식을 켜서 onNewToken 은 불리지 않는다.
@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class PushService : FirebaseMessagingService() {
    private val container get() = (application as AllEndsApplication).container

    /** 앱이 앞에 있을 때만 불린다. */
    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        container.launch {
            container.emergencyNotifications.show(notification.title, notification.body, message.data)
        }
    }

    /** 기기가 처음 등록되거나 등록이 바뀌었다. */
    override fun onRegistered(installationId: String) {
        container.launch { container.emergencyTopics?.onRegistered(container.language()) }
    }
}
