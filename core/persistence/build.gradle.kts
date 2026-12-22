plugins {
    id("allends.android.library")
}

dependencies {
    api(libs.androidx.datastore.core)
    api(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
