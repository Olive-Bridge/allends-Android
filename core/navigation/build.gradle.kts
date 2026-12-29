plugins {
    id("allends.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:domain"))
    api(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.serialization.core)
}
