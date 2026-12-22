plugins {
    id("allends.feature")
}

android {
    resourcePrefix = "prayer_"
}

dependencies {
    implementation(project(":core:countryprofile"))
    implementation(libs.androidx.activity.compose)
}
