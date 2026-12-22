plugins {
    id("allends.jvm.library")
}

dependencies {
    // 저장소 인터페이스가 Flow 를 돌려준다.
    api(libs.kotlinx.coroutines.core)
}
