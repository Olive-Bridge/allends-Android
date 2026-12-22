package com.olivebridge.allends

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging
import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.push.TopicMessaging
import kotlinx.coroutines.tasks.await

/**
 * Firebase 의 푸시와 오류 수집(Crashlytics). 사용 통계(Analytics)는 쓰지 않는다.
 *
 * Crashlytics 의 기록은 Google 로 간다. 나라 코드와 기도 기록을 넘기지 않는다.
 */
class FirebaseServices private constructor() : TopicMessaging {
    // 개발 앱은 보내지 않는다. 넘기면 보내지도 않을 기록이 기기에 쌓인다.
    private val crashlytics = if (BuildConfig.DEBUG) null else FirebaseCrashlytics.getInstance()

    /** 뒤에 충돌이나 실패가 생기면 함께 보낼 한 줄. */
    fun log(message: String) {
        crashlytics?.log(message)
    }

    fun report(failure: DiagnosticFailure) {
        crashlytics?.recordException(ReportedFailure(failure))
    }

    override suspend fun subscribe(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic).await()
    }

    override suspend fun unsubscribe(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic).await()
    }

    companion object {
        /** `google-services.json` 없이 빌드했으면(CI, 다른 사람의 복사본) null. */
        fun of(context: Context): FirebaseServices? =
            if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseServices()
    }
}

/** Crashlytics 는 호출 위치로 문제를 묶는다. 보고하는 곳은 한 군데뿐이라 실패한 일과 종류를 위치 자리에 넣는다. */
internal class ReportedFailure(failure: DiagnosticFailure) : Exception(failure.toString()) {
    init {
        stackTrace = arrayOf(StackTraceElement(failure.operation, failure.type, failure.code, 0))
    }
}
