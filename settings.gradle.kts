pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // NewPipeExtractor is published by JitPack, pinned to one commit.
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "nazla"
include(":app")
