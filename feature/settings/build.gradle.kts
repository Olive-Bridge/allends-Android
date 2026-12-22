plugins {
    id("allends.feature")
}

android {
    resourcePrefix = "settings_"
}

dependencies {
    implementation(project(":core:countryprofile"))
    implementation(libs.androidx.activity.compose)
}
