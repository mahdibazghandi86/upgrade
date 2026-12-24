pluginManagement {
    repositories {
        // KSP lives on Maven Central. Direct fetch is needed because the Aliyun
        // mirrors return 502 for artifacts they do not have cached, which stops
        // Gradle from trying the next repository.
        maven {
            url = uri("https://repo1.maven.org/maven2")
            content { includeGroupByRegex("com\\.google\\.devtools\\.ksp.*") }
        }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven {
            url = uri("https://repo1.maven.org/maven2")
            content { includeGroupByRegex("com\\.google\\.devtools\\.ksp.*") }
        }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        google()
        mavenCentral()
    }
}

rootProject.name = "Upgrade"
include(":app")
