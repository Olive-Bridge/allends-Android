// 안드로이드를 모르는 순수 Kotlin 모듈.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = bytecodeVersion
    targetCompatibility = bytecodeVersion
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(bytecodeVersion.toString())
        allWarningsAsErrors = true
    }
}

dependencies {
    testImplementation(catalogLibrary("junit"))
}
