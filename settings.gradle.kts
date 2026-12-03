rootProject.name = "mytop-library"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// System ids: the ROM-detection ids, and the scraper services' ids for each system (plain JVM).
include(":systems")
// A game's language and its region/locale matching (plain JVM).
include(":language")
