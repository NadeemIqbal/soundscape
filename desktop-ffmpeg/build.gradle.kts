import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.vanniktech.maven.publish)
}

val libVersion: String =
    (System.getenv("RELEASE_VERSION") ?: findProperty("version") as String?)
        ?.removePrefix("v")
        ?.takeUnless { it.isBlank() || it == "unspecified" }
        ?: "0.3.0-SNAPSHOT"

group = "io.github.nadeemiqbal"
version = libVersion

kotlin {
    jvm {
        compilations.all {
            compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }
        }
    }

    sourceSets {
        val jvmMain by getting {
            dependencies {
                api(project(":core"))
                api(project(":player"))
                implementation(libs.javacv)
                implementation(libs.ffmpeg.platform.gpl)
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (project.hasProperty("signingInMemoryKey") || project.hasProperty("signing.keyId")) {
        signAllPublications()
    }
    coordinates("io.github.nadeemiqbal", "soundscape-desktop-ffmpeg", libVersion)
    pom {
        name.set("Soundscape Desktop FFmpeg")
        description.set(
            "AAC, ALAC, and other patent-encumbered codec support on Desktop JVM via FFmpeg-Kit " +
                "(GPL build) shipped through the org.bytedeco:ffmpeg-platform-gpl native bundle. " +
                "Pulls bundled native binaries for macOS (arm64/x86_64), Linux (x86_64), and " +
                "Windows (x86_64). LICENSE NOTICE: this artifact pulls GPL-licensed FFmpeg " +
                "binaries; commercial consumers that ship soundscape-desktop-ffmpeg must comply " +
                "with the GPL or substitute their own LGPL FFmpeg build.",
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
