// 탭 하나를 맡는 피처 모듈. 다른 피처와 data, network 에는 의존하지 않는다.
plugins {
    id("allends.android.compose")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:navigation"))
    implementation(project(":core:designsystem"))
    implementation(catalogLibrary("androidx-lifecycle-runtime-compose"))
    implementation(catalogLibrary("androidx-lifecycle-viewmodel-compose"))
    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(catalogLibrary("kotlinx-coroutines-test"))
}
