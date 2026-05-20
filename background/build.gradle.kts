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
        ?: "0.2.0-SNAPSHOT"

group = "io.github.nadeemiqbal"
version = libVersion

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate()

    androidTarget {
        publishLibraryVariants("release")
        compilations.all { compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } } }
    }
    jvm("desktop") {
        compilations.all { compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } } }
    }
    iosX64(); iosArm64(); iosSimulatorArm64()
    macosX64(); macosArm64()
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(project(":player"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies { implementation(kotlin("test")) }

        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.media3.session)
                implementation(libs.androidx.media3.exoplayer)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.jna)
                implementation(libs.jna.platform)
                implementation(libs.dbus.java)
                implementation(libs.dbus.java.transport)
            }
        }
    }
}

android {
    namespace = "io.github.nadeemiqbal.soundscape.background"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

tasks.matching { it.name == "wasmJsBrowserTest" || it.name == "wasmJsNodeTest" }
    .configureEach { enabled = false }

mavenPublishing {
    publishToMavenCentral()
    if (project.hasProperty("signingInMemoryKey") || project.hasProperty("signing.keyId")) {
        signAllPublications()
    }
    coordinates("io.github.nadeemiqbal", "soundscape-background", libVersion)
    pom {
        name.set("Soundscape Background")
        description.set(
            "Background playback and system transport controls for soundscape: Android " +
                "MediaSession + AudioFocus, iOS/macOS MPNowPlayingInfoCenter + " +
                "MPRemoteCommandCenter, Linux MPRIS over D-Bus, Windows SMTC via JNA, and the " +
                "navigator.mediaSession API on WASM.",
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
                id.set("NadeemIqbal"); name.set("Nadeem Iqbal")
                email.set("mr_nadeem_iqbal@yahoo.com"); url.set("https://github.com/NadeemIqbal")
            }
        }
        scm {
            url.set("https://github.com/NadeemIqbal/soundscape")
            connection.set("scm:git:git://github.com/NadeemIqbal/soundscape.git")
            developerConnection.set("scm:git:ssh://git@github.com/NadeemIqbal/soundscape.git")
        }
    }
}
