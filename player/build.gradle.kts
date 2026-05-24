import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.vanniktech.maven.publish)
}

val libVersion: String =
    (System.getenv("RELEASE_VERSION") ?: findProperty("version") as String?)
        ?.removePrefix("v")
        ?.takeUnless { it.isBlank() || it == "unspecified" }
        ?: "0.4.0-SNAPSHOT"

group = "io.github.nadeemiqbal"
version = libVersion

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate()

    androidTarget {
        publishLibraryVariants("release")
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
            }
        }
    }

    jvm("desktop") {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
            }
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()
    macosX64()
    macosArm64()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(project(":effects"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.media3.exoplayer)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.jlayer)
                implementation(libs.mp3spi)
                implementation(libs.tritonus.share)
            }
        }
    }
}

android {
    namespace = "io.github.nadeemiqbal.soundscape.player"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // media3 ships @UnstableApi liberally and the Kotlin @OptIn(UnstableApi::class)
    // form is already applied at every call site. Android lint's separate
    // UnsafeOptInUsageError check doesn't recognize Kotlin's @OptIn.
    lint {
        disable += "UnsafeOptInUsageError"
    }
}

tasks.matching { it.name == "wasmJsBrowserTest" || it.name == "wasmJsNodeTest" }
    .configureEach { enabled = false }

mavenPublishing {
    publishToMavenCentral()

    if (
        project.hasProperty("signingInMemoryKey") ||
        project.hasProperty("signing.keyId")
    ) {
        signAllPublications()
    }

    coordinates("io.github.nadeemiqbal", "soundscape-player", libVersion)

    pom {
        name.set("Soundscape Player")
        description.set(
            "Audio playback engine for the soundscape Kotlin Multiplatform library. " +
                "Provides queue, gapless playback, crossfade, seek, speed control, and an " +
                "effects-chain hook. Backed by Media3 ExoPlayer on Android, " +
                "AVQueuePlayer/AVAudioEngine on Apple, JavaSound on Desktop, and the Web Audio " +
                "API on WASM.",
        )
        inceptionYear.set("2026")
        url.set("https://github.com/NadeemIqbal/soundscape")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("NadeemIqbal")
                name.set("Nadeem Iqbal")
                email.set("mr_nadeem_iqbal@yahoo.com")
                url.set("https://github.com/NadeemIqbal")
            }
        }
        scm {
            url.set("https://github.com/NadeemIqbal/soundscape")
            connection.set("scm:git:git://github.com/NadeemIqbal/soundscape.git")
            developerConnection.set("scm:git:ssh://git@github.com/NadeemIqbal/soundscape.git")
        }
    }
}
