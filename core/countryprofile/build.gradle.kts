plugins {
    id("allends.android.compose")
}

android {
    // 리소스 이름은 앱 전체에서 하나라 겹치면 덮어쓴다.
    resourcePrefix = "cp_"

    testOptions {
        // 문구와 나라 이름·숫자 표기는 안드로이드의 언어 데이터로 만들어지므로 Robolectric 으로 시험한다.
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    testImplementation(libs.robolectric)
}
