plugins {
    id("allends.feature")
}

android {
    resourcePrefix = "world_"
}

dependencies {
    implementation(project(":core:countryprofile"))
}
