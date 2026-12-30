import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 스토어에 올릴 때 쓰는 업로드 키. 저장소에 없는 파일이라, 없으면 서명하지 않은 채 빌드한다. 만드는 법은 README.
val uploadKey = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use(::load) }
}

android {
    namespace = "com.olivebridge.allends"
    compileSdk {
        version = release(catalogInt("compileSdk")) {
            minorApiLevel = catalogInt("compileSdkMinor")
        }
    }

    defaultConfig {
        // 스토어에 올린 뒤에는 바꿀 수 없다. iOS 번들 ID 와 같다.
        applicationId = "com.olivebridge.allends"
        minSdk = catalogInt("minSdk")
        targetSdk = catalogInt("targetSdk")
        // 스토어는 올릴 때마다 더 큰 번호를 요구한다. 배포 워크플로가 -PversionCode 로 넘기므로 여기서 올리지 않는다.
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        // 서버의 업데이트 정책과 비교하므로 항상 major.minor.patch 세 자리로 쓴다.
        versionName = "1.0.0"
    }

    if (uploadKey != null) {
        signingConfigs.create("upload") {
            storeFile = rootProject.file(uploadKey.getProperty("storeFile"))
            storePassword = uploadKey.getProperty("storePassword")
            keyAlias = uploadKey.getProperty("keyAlias")
            keyPassword = uploadKey.getProperty("storePassword")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            // 개발 앱은 푸시만 쓰고 오류 기록은 보내지 않는다.
            manifestPlaceholders["crashlyticsEnabled"] = false
        }
        release {
            manifestPlaceholders["crashlyticsEnabled"] = true
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("upload")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        // 고른 설정이 화면의 리소스에 적용되는지는 안드로이드 위에서만 볼 수 있어 Robolectric 으로 시험한다.
        unitTests.isIncludeAndroidResources = true
    }

    // 지원하는 언어 목록을 res/values-* 에서 만들어 시스템의 앱별 언어 설정(Android 13 이상)에 보여 준다.
    androidResources {
        generateLocaleConfig = true
    }

    // 앱 안에서 언어를 바꾸므로 스토어가 기기 언어의 문구만 골라 설치하지 않게 한다.
    bundle {
        language {
            enableSplit = false
        }
    }

    compileOptions {
        sourceCompatibility = bytecodeVersion
        targetCompatibility = bytecodeVersion
    }

    lint {
        warningsAsErrors = true
        checkDependencies = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

// Firebase 설정도 저장소에 없는 파일이다. 없으면(CI) 푸시와 오류 수집만 꺼진 채 빌드된다.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
    // 줄인 코드의 이름을 되돌릴 표를 Firebase 로 보낸다. 스토어에 올릴 빌드에서만 보낸다.
    (android.buildTypes.getByName("release") as ExtensionAware).configure<CrashlyticsExtension> {
        mappingFileUploadEnabled = uploadKey != null
    }
} else {
    // 푸시가 빠진 앱을 모르고 스토어에 올리지 않게 멈춘다.
    check(uploadKey == null) { "스토어에 올릴 빌드에는 app/google-services.json 이 필요합니다. README 의 Firebase 를 보세요." }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:network"))
    implementation(project(":core:persistence"))
    implementation(project(":core:diagnostics"))
    implementation(project(":core:navigation"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:countryprofile"))
    implementation(project(":feature:today"))
    implementation(project(":feature:world"))
    implementation(project(":feature:myprayer"))
    implementation(project(":feature:settings"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.ui)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.play.services)

    constraints {
        implementation(libs.androidx.fragment) {
            because("앱은 쓰지 않는다. Firebase 가 끌어오는 1.1.0 은 권한 요청 결과를 잘못 전달해 올린다.")
        }
    }

    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
