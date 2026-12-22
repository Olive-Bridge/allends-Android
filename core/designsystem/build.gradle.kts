plugins {
    id("allends.android.compose")
}

android {
    // 리소스 이름은 앱 전체에서 하나라 겹치면 덮어쓴다.
    resourcePrefix = "ds_"
}

dependencies {
    // 컴포넌트를 한 화면에 모아 보는 디버그 전용 화면(CatalogActivity)
    debugImplementation(libs.androidx.activity.compose)
}
