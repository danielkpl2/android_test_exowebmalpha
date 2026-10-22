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
    }
}

rootProject.name = "exoplayer-vp9-alpha-test"
include(":app")

// Media3 from the exoplayer_alpha fork, built from source: only the modules the app uses.
val media3Fork = file("../exoplayer_alpha/media")
gradle.extra["androidxMediaSettingsDir"] = media3Fork.canonicalPath
gradle.extra["androidxMediaModulePrefix"] = "media3-"
listOf("common", "container", "database", "datasource", "decoder", "extractor", "exoplayer", "decoder_vp9_alpha")
    .forEach { dir ->
        val name = ":media3-lib-" + dir.replace('_', '-')
        include(name)
        project(name).projectDir = File(media3Fork, "libraries/$dir")
    }
// Their testImplementation names these; the app never builds their tests, so empty projects do
listOf("test-utils", "test-utils-robolectric", "test-data").forEach { stub ->
    val dir = File(rootDir, "build/media3-test-stubs/$stub")
    dir.mkdirs()
    include(":media3-$stub")
    project(":media3-$stub").projectDir = dir
}
