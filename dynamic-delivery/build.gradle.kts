import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * ================================================================================================
 * :dynamic-delivery Build Configuration
 * ================================================================================================
 *
 * This module is the foundational engine for Store-Agnostic Dynamic Feature Delivery (DFD)
 * in Compose Multiplatform.
 *
 * It provides:
 * 1. The shared contracts and interfaces (DynamicFeaturePlugin, FeatureManifest, FeatureState).
 * 2. Cryptographic security (Ed25519 signature verification against tampering, anti-rollback checks).
 * 3. ClassLoader management (Android DexClassLoader with API 34+ setReadOnly enforcement,
 *    Desktop URLClassLoader with file-lock release, and iOS AOT static fallback).
 * 4. Multiplatform resource bridging (supporting org.jetbrains.compose.resources in loaded bytecode).
 * 5. Finance-grade remote revocation & kill-switch (instant memory unmount and disk file shredding).
 * ================================================================================================
 */

plugins {
    // Kotlin Multiplatform toolchain
    alias(libs.plugins.kotlin.multiplatform)
    // Android KMP library plugin (AGP 9 standard for pure multiplatform libraries)
    alias(libs.plugins.android.kmp.library)
    // Compose Multiplatform UI framework
    alias(libs.plugins.compose.multiplatform)
    // Official Kotlin 2.0+ Compose Compiler plugin (synthesizes Composer parameters into Composable interfaces)
    alias(libs.plugins.kotlin.compose)
    // Kotlinx Serialization for parsing plugin manifests (plugin.json) and cryptographic signatures
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    // --------------------------------------------------------------------------------------------
    // 1. Android Target
    // --------------------------------------------------------------------------------------------
    // minSdk 30 (Android 11) allows us to use Android's native ResourcesLoader & ResourcesProvider APIs
    // to dynamically mount/unmount resources without integer ID collisions (0x7f...).
    // compileSdk 37 ensures compatibility with the latest Android 14+ Writable DEX security rules.
    androidLibrary {
        namespace = "pro.jayeshseth.dynamic"
        compileSdk = 37
        minSdk = 30
    }

    // --------------------------------------------------------------------------------------------
    // 2. Desktop Target (JVM)
    // --------------------------------------------------------------------------------------------
    // JVM 17 target provides native Ed25519 JCA cryptographic verification out of the box,
    // plus standard Closeable URLClassLoader support.
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // --------------------------------------------------------------------------------------------
    // 3. iOS Targets (AOT Static Framework)
    // --------------------------------------------------------------------------------------------
    // iOS kernel enforces W^X memory protection and Apple App Store Guideline 2.5.2 forbids downloading
    // executable code over the internet. Features on iOS are statically linked at compile time.
    iosArm64()
    iosSimulatorArm64()

    // 4. Web Targets (Wasm & JS)
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }
    js(IR) {
        browser()
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                // Core Compose UI, Foundation, and Material 3 design system
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.components.resources)

                // Coroutines for async streaming downloads and isolated feature lifecycles
                implementation(libs.kotlinx.coroutines.core)

                // JSON serialization for plugin manifests and signed release envelopes
                implementation(libs.kotlinx.serialization.json)

                // Ktor HTTP client for streaming dynamic bundle downloads
                implementation(libs.ktor.client.core)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
            }
        }

        val desktopMain by getting {
            dependencies {
                // Desktop Compose desktop runtime (Swing / Skiko)
                implementation(compose.desktop.currentOs)
                implementation(libs.ktor.client.okhttp)
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
            }
        }

        val iosMain by getting {
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }

        val webMain by getting {
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }
    }
}
