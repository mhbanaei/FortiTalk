pluginManagement {
    repositories {
        maven { url = uri("C:/tmp/localmaven") }
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("C:/tmp/localmaven") }
        google()
        mavenCentral()
    }
}
rootProject.name = "42TS"
include(":app")
