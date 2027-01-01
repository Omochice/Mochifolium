pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
        // Readium's PDFium adapter depends on a PdfiumAndroid fork published only on JitPack.
        // The repository is limited to that group so JitPack cannot serve any other artifact.
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeGroup("com.github.marain87") }
        }
    }
}

rootProject.name = "mochifolium"

include(":app", ":baselineprofile", ":core")
