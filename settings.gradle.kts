pluginManagement {
    repositories {
        google()
        // Maven Central rate-limits shared CI addresses; its own mirror answers the same
        // coordinates without the wall.
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central rate-limits shared CI addresses; its own mirror answers the same
        // coordinates without the wall.
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
        // NewPipeExtractor is published by JitPack, pinned to one commit.
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "nazla"
include(":app")
