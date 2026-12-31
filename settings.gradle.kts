// Google's mirror of Maven Central comes first, because Central rate-limits shared build machines.
pluginManagement {
    repositories {
        google { content { includeGroupByRegex("androidx.*|com\\.android.*|com\\.google\\.(android|testing).*") } }
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { includeGroupByRegex("androidx.*|com\\.android.*|com\\.google\\.(android|testing).*") } }
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { content { excludeGroupByRegex("androidx.*") } }
        mavenCentral { content { excludeGroupByRegex("androidx.*") } }
    }
}
rootProject.name = "Roam"
include(":app")
