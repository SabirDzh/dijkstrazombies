pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.neoforged.net/releases")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.1"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        mavenCentral()
        maven("https://maven.neoforged.net/releases")
    }
}

rootProject.name = "dijkstrazombies"

include(":core")
include(":mc-bridge")
include(":neoforge")

stonecutter {
    create(rootProject) {
        versions("1.21.1-neoforge")
        vcsVersion = "1.21.1-neoforge"
    }
}
