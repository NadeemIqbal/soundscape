import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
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
    jvm {
        compilations.all {
            compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }
        }
    }

    sourceSets {
        val jvmMain by getting {
            dependencies {
                api(project(":transcription"))
                api(project(":core"))
                implementation(libs.whisperJni)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (project.hasProperty("signingInMemoryKey") || project.hasProperty("signing.keyId")) {
        signAllPublications()
    }
    coordinates("io.github.nadeemiqbal", "soundscape-transcription-whisper", libVersion)
    pom {
        name.set("Soundscape Transcription Whisper")
        description.set(
            "Desktop JVM transcription via whisper.cpp through the whisper-jni binding. " +
                "Implements the soundscape Transcriber SPI; consumers point it at a GGUF " +
                "model file. Native libraries for macOS (arm64/x86_64), Linux (x86_64), and " +
                "Windows (x86_64) are bundled via the whisper-jni transitive dependency.",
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
