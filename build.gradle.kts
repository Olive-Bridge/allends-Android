// 저장소 전체에 도는 작업만 둔다. 모듈 설정은 build-logic 의 플러그인이 맡는다.

plugins {
    // 적용하지 않고 클래스패스에만 올린다. 모듈이 AGP·Kotlin 플러그인을 버전 없이 쓸 수 있게 된다.
    id("allends.android.library") apply false
}

val ktlint: Configuration by configurations.creating

dependencies {
    ktlint(libs.ktlint.cli) {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
}

val ktlintTargets = listOf("**/*.kt", "**/*.kts", "!**/build/**", "!**/.gradle/**")

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Kotlin 코드 스타일을 검사한다."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(ktlintTargets)
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Kotlin 코드 스타일을 고친다."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
    args(listOf("-F") + ktlintTargets)
}
