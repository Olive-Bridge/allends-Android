pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AllEnds"

// 의존 방향은 README 의 "구조"를 따른다. 피처끼리는 의존하지 않고, 피처는 data 와 network 를 모른다.
include(":app")
include(":core:domain")
include(":core:network")
include(":core:persistence")
include(":core:data")
include(":core:diagnostics")
include(":core:navigation")
include(":core:designsystem")
include(":core:countryprofile")
include(":feature:today")
include(":feature:world")
include(":feature:myprayer")
include(":feature:settings")
