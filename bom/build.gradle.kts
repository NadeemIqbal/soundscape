plugins {
    `java-platform`
    alias(libs.plugins.vanniktech.maven.publish)
}

val libVersion: String =
    (System.getenv("RELEASE_VERSION") ?: findProperty("version") as String?)
        ?.removePrefix("v")
        ?.takeUnless { it.isBlank() || it == "unspecified" }
        ?: "0.3.0-SNAPSHOT"

group = "io.github.nadeemiqbal"
version = libVersion

javaPlatform {
    allowDependencies()
}

dependencies {
    constraints {
        api("io.github.nadeemiqbal:soundscape-core:$libVersion")
        api("io.github.nadeemiqbal:soundscape-player:$libVersion")
        api("io.github.nadeemiqbal:soundscape-recorder:$libVersion")
        api("io.github.nadeemiqbal:soundscape-effects:$libVersion")
        api("io.github.nadeemiqbal:soundscape-streaming:$libVersion")
        api("io.github.nadeemiqbal:soundscape-background:$libVersion")
        api("io.github.nadeemiqbal:soundscape-transcription:$libVersion")
        api("io.github.nadeemiqbal:soundscape-ui-compose:$libVersion")
        api("io.github.nadeemiqbal:soundscape-transcription-whisper:$libVersion")
        api("io.github.nadeemiqbal:soundscape-desktop-ffmpeg:$libVersion")
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (project.hasProperty("signingInMemoryKey") || project.hasProperty("signing.keyId")) {
        signAllPublications()
    }
    coordinates("io.github.nadeemiqbal", "soundscape-bom", libVersion)
    pom {
        name.set("Soundscape BOM")
        description.set(
            "Bill of Materials for the soundscape Kotlin Multiplatform audio library: pin " +
                "once, import every soundscape-* module at a single aligned version.",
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
