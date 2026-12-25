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
    }
}
rootProject.name = "TormentaLivros"
include(":shared", ":desktop", ":androidApp")

// Agrupa os três módulos de código dentro de src/, mantendo os nomes Gradle.
project(":shared").projectDir = file("src")
project(":desktop").projectDir = file("src/desktop")
project(":androidApp").projectDir = file("src/androidApp")
