package com.olivebridge.allends

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.olivebridge.allends.core.countryprofile.appLanguage
import kotlinx.coroutines.launch

class AllEndsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // 앱이 앞으로 올 때마다 오늘과 내일의 나라를 미리 받는다. 화면 회전에는 다시 부르지 않는다.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    owner.lifecycleScope.launch { container.dailyContent.prepare(resources.configuration.appLanguage) }
                }
            },
        )
    }
}
