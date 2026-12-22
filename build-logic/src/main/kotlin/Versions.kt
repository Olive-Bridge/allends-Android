import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/** 모든 모듈이 만드는 바이트코드 버전. */
val bytecodeVersion = JavaVersion.VERSION_17

private val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun Project.catalogInt(alias: String): Int = catalog.findVersion(alias).get().requiredVersion.toInt()

fun Project.catalogLibrary(alias: String): Provider<MinimalExternalModuleDependency> = catalog.findLibrary(alias).get()
