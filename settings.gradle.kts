pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Receptariy"
include(":server")

// Android-модуль потрібен лише для збірки застосунку. У Docker сервер
// збирається з -PserverOnly=true, тому :app не підключається і AGP/Android SDK
// не потрібні.
if (!gradle.startParameter.projectProperties.containsKey("serverOnly")) {
    include(":app")
}
