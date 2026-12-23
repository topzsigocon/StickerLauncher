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

rootProject.name = "StickerLauncher"
include(":app")
include(":core:designsystem")
include(":feature:home")

include(":feature:appdrawer")

include(":engine:sticker")
include(":feature:editor")

include(":core:database")

include(":feature:worlds")
include(":engine:theme")
