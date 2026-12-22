plugins {
    id("allends.feature")
}

android {
    resourcePrefix = "world_"

    testOptions {
        // 정렬과 색인은 안드로이드의 언어 데이터로 만들어지므로 Robolectric 으로 시험한다.
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":core:countryprofile"))
    testImplementation(libs.robolectric)
}
