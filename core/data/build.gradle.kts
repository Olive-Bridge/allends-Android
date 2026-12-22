plugins {
    id("allends.android.library")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:persistence"))
    implementation(project(":core:diagnostics"))
}
