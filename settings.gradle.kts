rootProject.name = "compose-webview-multiplatform"

// Expose local credentials as Gradle project properties as early as possible.
val localProperties = java.util.Properties()
val localPropertiesFile = file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
    listOf("mavenCentralUsername", "mavenCentralPassword").forEach { key ->
        val value = localProperties.getProperty(key)
        if (!value.isNullOrBlank() && System.getProperty("org.gradle.project.$key").isNullOrBlank()) {
            System.setProperty("org.gradle.project.$key", value)
        }
    }
}

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://packages.jetbrains.team/maven/p/kpm/public/")
        maven("https://jitpack.io")
        maven("https://jogamp.org/deployment/maven")
    }
}

include(":webview")
include(":sample:androidApp")
include(":sample:desktopApp")
include(":sample:wasmJsApp")
include(":sample:shared")
