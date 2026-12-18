import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * ================================================================================================
 * Reusable DFD Packaging & Signing Pipeline (Kotlin Gradle Script)
 * ================================================================================================
 *
 * This Gradle script provides standard packaging and Ed25519 signing tasks for any
 * Compose Multiplatform feature module intended for dynamic on-demand delivery.
 *
 * USAGE:
 * In your feature module's build.gradle.kts (e.g., :audio-studio or :conference-game):
 *
 *   ext["dfdFeatureId"] = "audio_studio"
 *   ext["dfdFeatureVersion"] = 101
 *   apply(from = rootProject.file("dynamic-delivery/dfd-packager.gradle.kts"))
 *
 * It creates the following Gradle tasks:
 * 1. `packageDesktopDynamicJar`: Packages desktop classes and CMP resources into a standalone JAR.
 * 2. `compileAndroidFeatureDex`: Compiles release Android classes into classes.dex via Android SDK d8.
 * 3. `packageAndroidDynamicFeature`: Packages classes.dex and composeResources into .dfm.zip.
 * 4. `signAndroidDynamicFeature`: Cryptographically signs the Android bundle with Ed25519.
 * 5. `signDesktopDynamicFeature`: Cryptographically signs the Desktop JAR with Ed25519.
 */

val featureId: String = (project.findProperty("dfdFeatureId") as? String) ?: project.name
val featureVersion: Int = (project.findProperty("dfdFeatureVersion") as? String)?.toIntOrNull() ?: 100
val contractAbiVersion: Int = 1

// Output directory for all dynamic feature bundles and signature envelopes
val dfdOutputDir = rootProject.layout.buildDirectory.dir("outputs/dfd")

// ================================================================================================
// 1. DESKTOP STANDALONE JAR TASK
// ================================================================================================
val packageDesktopDynamicJar by tasks.registering(Jar::class) {
    group = "dynamic-feature"
    description = "Packages Desktop classes, composeResources, and META-INF into a standalone dynamic JAR."
    archiveFileName.set("feature-$featureId-desktop-v$featureVersion.jar")
    destinationDirectory.set(dfdOutputDir.map { it.dir("desktop") })

    val kotlinExt = project.extensions.findByType(org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension::class.java)
    val desktopTarget = kotlinExt?.targets?.findByName("desktop") as? org.jetbrains.kotlin.gradle.plugin.mpp.KotlinJvmTarget

    if (desktopTarget != null) {
        val desktopCompilation = desktopTarget.compilations.getByName("main")
        dependsOn(desktopCompilation.compileTaskProvider)
        if (tasks.findByName("desktopProcessResources") != null) {
            dependsOn("desktopProcessResources")
        }

        // Include compiled classes and processed composeResources
        from(desktopCompilation.output.allOutputs)

        // Include META-INF/services
        from("src/commonMain/resources") {
            include("META-INF/services/**")
        }
    }

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

// ================================================================================================
// 2. ANDROID D8 COMPILATION (WITH CLASSPATH DESUGARING)
// ================================================================================================
val compileAndroidFeatureDex by tasks.registering(Exec::class) {
    group = "dynamic-feature"
    description = "Runs Android SDK d8 on compiled feature classes with --classpath desugaring."

    if (tasks.findByName("compileAndroidMain") != null) {
        dependsOn("compileAndroidMain")
    }

    val dexOutDir = layout.buildDirectory.dir("intermediates/dfd_dex/release")
    outputs.file(dexOutDir.map { it.file("classes.dex") })

    doFirst {
        val outDirFile = dexOutDir.get().asFile.apply { mkdirs() }

        // Resolve Android SDK paths
        val androidExt = project.extensions.findByName("android")
        val sdkDir = if (androidExt != null) {
            val getSdkDir = androidExt.javaClass.getMethod("getSdkDirectory")
            getSdkDir.invoke(androidExt) as File
        } else {
            File(System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT") ?: "")
        }

        val buildToolsVersion = "35.0.0"
        val d8Bin = File(sdkDir, "build-tools/$buildToolsVersion/d8")
        val androidJar = File(sdkDir, "platforms/android-35/android.jar")

        val args = mutableListOf(
            d8Bin.absolutePath,
            "--release",
            "--min-api", "30",
            "--output", outDirFile.absolutePath
        )

        if (androidJar.exists()) {
            args.add("--lib")
            args.add(androidJar.absolutePath)
        }

        // Pass host compilation classpath so d8 can desugar interfaces & lambdas
        val compileClasspath = configurations.findByName("androidReleaseCompileClasspath")
            ?: configurations.findByName("releaseCompileClasspath")

        compileClasspath?.files?.forEach { cpFile ->
            if (cpFile.exists()) {
                args.add("--classpath")
                args.add(cpFile.absolutePath)
            }
        }

        // Input classes to compile into classes.dex
        val classesDir = layout.buildDirectory.dir("intermediates/compile_library_classes_jar/release/bundleLibCompileToJarRelease")
        val fallbackClasses = layout.buildDirectory.dir("classes/kotlin/android/main")

        if (classesDir.get().asFile.exists()) {
            args.add(classesDir.get().asFile.absolutePath)
        } else if (fallbackClasses.get().asFile.exists()) {
            args.add(fallbackClasses.get().asFile.absolutePath)
        }

        commandLine(args)
    }
}

// ================================================================================================
// 3. ANDROID ZIP PACKAGING (.dfm.zip)
// ================================================================================================
val packageAndroidDynamicFeature by tasks.registering(Zip::class) {
    group = "dynamic-feature"
    description = "Packages classes.dex, META-INF/services, and composeResources into a signed-ready .dfm.zip archive."
    dependsOn(compileAndroidFeatureDex)

    archiveFileName.set("feature-$featureId-android-v$featureVersion.dfm.zip")
    destinationDirectory.set(dfdOutputDir.map { it.dir("android") })

    // 1. Include classes.dex at the root of the archive for DexClassLoader
    from(layout.buildDirectory.dir("intermediates/dfd_dex/release")) {
        include("classes.dex")
    }

    // 2. Include META-INF/services for ServiceLoader discovery
    from("src/commonMain/resources") {
        include("META-INF/services/**")
    }

    // 3. Include generated CMP resources
    val preparedCmpResources = layout.buildDirectory.dir(
        "generated/compose/resourceGenerator/preparedResources/commonMain/composeResources"
    )
    if (preparedCmpResources.get().asFile.exists()) {
        from(preparedCmpResources) { into("composeResources") }
        from(preparedCmpResources) { into("assets/composeResources") }
    }
}

// ================================================================================================
// 4. DUAL-MODE ED25519 CRYPTOGRAPHIC SIGNING TASK
// ================================================================================================
abstract class SignDynamicFeatureTask : DefaultTask() {
    @get:InputFile abstract val bundleFile: RegularFileProperty
    @get:Input abstract val featureIdProperty: Property<String>
    @get:Input abstract val versionProperty: Property<Int>
    @get:Input abstract val contractAbiProperty: Property<Int>
    @get:OutputFile abstract val signatureEnvelopeFile: RegularFileProperty

    @TaskAction
    fun sign() {
        val artifact = bundleFile.get().asFile
        val featId = featureIdProperty.get()
        val ver = versionProperty.get()
        val abiVer = contractAbiProperty.get()

        // 1. Dual-Mode Key Resolution:
        // Priority A: Environment variable DFD_ED25519_PRIVATE_KEY (Base64 PKCS#8) for CI/CD
        // Priority B: Local auto-generated development keypair in rootProject/build/dfd_keys/
        val envKey = System.getenv("DFD_ED25519_PRIVATE_KEY")
        val privateKeyBytes: ByteArray

        if (!envKey.isNullOrBlank()) {
            privateKeyBytes = Base64.getDecoder().decode(envKey.trim())
        } else {
            // Local dev mode: Auto-generate keypair if not present
            val keysDir = project.rootProject.layout.buildDirectory.dir("dfd_keys").get().asFile.apply { mkdirs() }
            val privKeyFile = File(keysDir, "dev_ed25519_private.key")
            val pubKeyFile = File(keysDir, "dev_ed25519_public.key")

            if (!privKeyFile.exists() || !pubKeyFile.exists()) {
                val keyGen = KeyPairGenerator.getInstance("Ed25519")
                val keyPair = keyGen.generateKeyPair()
                privKeyFile.writeBytes(keyPair.private.encoded)
                pubKeyFile.writeBytes(keyPair.public.encoded)

                val pubKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
                println("\n🔑 [DFD Signer] Generated new local dev Ed25519 keypair in: ${keysDir.absolutePath}")
                println("🔑 [DFD Signer] Public Key (Base64 X.509): $pubKeyBase64\n")
            }
            privateKeyBytes = privKeyFile.readBytes()
        }

        // 2. Compute SHA-256 Digest of the artifact on disk
        val sha256Hex = MessageDigest.getInstance("SHA-256")
            .digest(artifact.readBytes())
            .joinToString("") { "%02x".format(it) }

        val timestamp = System.currentTimeMillis() / 1000L

        // 3. Construct Canonical Deterministic Payload
        val canonicalPayload = "$featId|$ver|$abiVer|$sha256Hex|$timestamp"

        // 4. Sign using Java 17 native Ed25519 JCA
        val privateKey = KeyFactory.getInstance("Ed25519")
            .generatePrivate(PKCS8EncodedKeySpec(privateKeyBytes))

        val signatureBytes = Signature.getInstance("Ed25519").run {
            initSign(privateKey)
            update(canonicalPayload.toByteArray(Charsets.UTF_8))
            sign()
        }
        val signatureB64 = Base64.getEncoder().encodeToString(signatureBytes)

        // 5. Output Signed Envelope JSON
        val envelopeJson = """
        {
          "metadata": {
            "featureId": "$featId",
            "displayName": "${featId.replace('_', ' ').capitalize()}",
            "version": $ver,
            "requiredContractVersion": $abiVer,
            "entryClass": "pro.jayeshseth.feature.$featId.${featId.capitalize()}Plugin",
            "artifactSha256": "$sha256Hex",
            "prefetchPolicy": "ON_DEMAND_ONLY",
            "downloadSizeBytes": ${artifact.length()},
            "timestampEpochSeconds": $timestamp
          },
          "signatureBase64": "$signatureB64"
        }
        """.trimIndent()

        signatureEnvelopeFile.get().asFile.writeText(envelopeJson)
        println("✅ [DFD Signer] Signed bundle generated: ${signatureEnvelopeFile.get().asFile.absolutePath}")
    }
}

tasks.register<SignDynamicFeatureTask>("signAndroidDynamicFeature") {
    group = "dynamic-feature"
    description = "Signs the packaged Android dynamic feature bundle with Ed25519."
    dependsOn(packageAndroidDynamicFeature)
    bundleFile.set(packageAndroidDynamicFeature.flatMap { it.archiveFile })
    featureIdProperty.set(featureId)
    versionProperty.set(featureVersion)
    contractAbiProperty.set(contractAbiVersion)
    signatureEnvelopeFile.set(
        dfdOutputDir.map { it.file("android/feature-$featureId-android-v$featureVersion.sig.json") }
    )
}

tasks.register<SignDynamicFeatureTask>("signDesktopDynamicFeature") {
    group = "dynamic-feature"
    description = "Signs the packaged Desktop dynamic JAR bundle with Ed25519."
    dependsOn(packageDesktopDynamicJar)
    bundleFile.set(packageDesktopDynamicJar.flatMap { it.archiveFile })
    featureIdProperty.set(featureId)
    versionProperty.set(featureVersion)
    contractAbiProperty.set(contractAbiVersion)
    signatureEnvelopeFile.set(
        dfdOutputDir.map { it.file("desktop/feature-$featureId-desktop-v$featureVersion.sig.json") }
    )
}
