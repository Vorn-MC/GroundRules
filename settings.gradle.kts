pluginManagement {
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.5.0"
    }
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10"
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        versions("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4")
        vcsVersion = "26.4"
    }
}

rootProject.name = "Ground Rules"
include(":forge-26.1", ":forge-26.1.1", ":forge-26.1.2", ":forge-26.2", ":forge-26.3", ":forge-26.4")
