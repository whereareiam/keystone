plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // The NeoForge lines configure ModDevGradle (neoforge-line); the build applies it through its settings plugin,
    // which puts it on every project's classpath (settings.gradle.kts).
    compileOnly(libs.moddev.gradle)
}
