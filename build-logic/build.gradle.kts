plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.google.services.plugin)
    implementation(libs.crashlytics.plugin)
    implementation(libs.kotlin.compose.plugin)
    implementation(libs.kotlin.serialization.plugin)
}
