plugins {
    id("allends.jvm.library")
    // 화면 테스트가 함께 쓰는 가짜 저장소(src/testFixtures)
    id("java-test-fixtures")
}

dependencies {
    // 저장소 인터페이스가 Flow 를 돌려준다.
    api(libs.kotlinx.coroutines.core)
}
