pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        // Local AAR files
        flatDir {
            dirs("app/libs")
        }
    }
}

rootProject.name = "ExoWebMAlphaTest"
include(":app")
