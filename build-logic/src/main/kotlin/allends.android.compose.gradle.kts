// Compose 화면이 있는 라이브러리 모듈.
plugins {
    id("allends.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(catalogLibrary("compose-bom")))
    implementation(catalogLibrary("compose-foundation"))
    implementation(catalogLibrary("compose-material3"))
    implementation(catalogLibrary("compose-ui"))
    implementation(catalogLibrary("compose-ui-tooling-preview"))
    debugImplementation(catalogLibrary("compose-ui-tooling"))
}
