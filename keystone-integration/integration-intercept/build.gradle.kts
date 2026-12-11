plugins {
    id("module-java")
    // It refers to Intercept's classes, which NeoForge loads as a mod: it is loaded in the game's layer, where Intercept is.
    id("neoforge-game-library")
}

description = "Keystone's Intercept integration on Paper, Velocity and NeoForge: the language a player chose in Intercept comes first in their languages"

dependencies {
    api(projects.keystoneCommon)

    // Intercept's own API, which the server loads from Intercept; never shaded or relocated.
    compileOnly(libs.intercept.api)

    testImplementation(testFixtures(projects.keystoneCommon))
    testImplementation(libs.bundles.adventure)
    testImplementation(libs.intercept.api)
    testImplementation(libs.mockito)
}
