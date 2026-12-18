import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.animation)
            implementation(libs.kotlinx.coroutines.core)
        }

        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "pro.jayeshseth.communitystage.MainKt"
        nativeDistributions {
            packageName = "community-stage"
            packageVersion = "1.0.0"
            description = "Community Stage - BLRKOTLIN & BLRDROID Particle Stage"
            copyright = "© 2026 pro.jayeshseth"
            vendor = "pro.jayeshseth"

            linux {
                packageName = "community-stage"
                menuGroup = "Graphics"
            }
        }
    }
}
