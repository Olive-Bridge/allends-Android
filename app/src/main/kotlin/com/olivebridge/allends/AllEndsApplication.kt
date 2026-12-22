package com.olivebridge.allends

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class AllEndsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        val app = ProcessLifecycleOwner.get()
        // 앱이 앞에 있는 동안만 맞춘다. 뒤에서는 설정과 기록이 바뀌지 않고, 울릴 때 다시 확인한다.
        // 뒤에서 앱이 깨어날 때마다 다시 예약하면 조금 늦게 오려던 알림을 지울 수 있다.
        app.lifecycleScope.launch {
            app.repeatOnLifecycle(Lifecycle.State.STARTED) { container.prayerReminders.keepScheduled() }
        }
        // 앱이 앞으로 올 때마다 오늘과 내일의 나라를 미리 받는다. 화면 회전에는 다시 부르지 않는다.
        app.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    owner.lifecycleScope.launch { container.dailyContent.prepare(container.language()) }
                }
            },
        )
    }
}
