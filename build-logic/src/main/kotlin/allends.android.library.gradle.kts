// 안드로이드 라이브러리 모듈. Kotlin 은 AGP 에 내장된 것을 쓴다.
plugins {
    id("com.android.library")
}

android {
    namespace = "com.olivebridge.allends" + path.replace(":", ".")
    compileSdk {
        version = release(catalogInt("compileSdk")) {
            minorApiLevel = catalogInt("compileSdkMinor")
        }
    }

    defaultConfig {
        minSdk = catalogInt("minSdk")
    }

    compileOptions {
        sourceCompatibility = bytecodeVersion
        targetCompatibility = bytecodeVersion
    }

    lint {
        warningsAsErrors = true
        // 새 버전 알림은 업데이트 PR 이 맡는다. 그대로 두면 코드가 그대로여도 CI 가 어느 날 깨진다.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    testImplementation(catalogLibrary("junit"))
}
