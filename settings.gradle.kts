pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "Geori"
include(":domain", ":application", ":adapters:local", ":adapters:remote", ":adapters:platform", ":presentation", ":app", ":test-support")
