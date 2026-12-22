package com.olivebridge.allends.core.countryprofile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** 화면이 보일 때, 그리고 보이는 동안 자정을 넘기거나 기기의 시각·시간대가 바뀔 때 [onRefresh] 를 부른다. */
@Composable
fun DayRefreshEffect(onRefresh: () -> Unit) {
    val context = LocalContext.current
    val refresh by rememberUpdatedState(onRefresh)
    LifecycleResumeEffect(context) {
        refresh()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
}
