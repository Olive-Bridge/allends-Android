package com.olivebridge.allends

import android.app.Application

class AllEndsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
