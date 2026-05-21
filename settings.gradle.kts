pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "soundscape"

include(":core")
include(":player")
include(":recorder")
include(":effects")
include(":streaming")
include(":background")
include(":transcription")
include(":transcription-whisper")
include(":desktop-ffmpeg")
include(":ui-compose")
include(":bom")

include(":samples:unified:composeApp")
include(":samples:unified:androidApp")
include(":samples:unified:desktopApp")
include(":samples:unified:webApp")
// :samples:unified:iosApp is a standalone Xcode project (not a Gradle module).

include(":samples:platforms:androidApp")
include(":samples:platforms:desktopApp")
include(":samples:platforms:webApp")
// :samples:platforms:iosApp is a standalone Xcode project (not a Gradle module).
