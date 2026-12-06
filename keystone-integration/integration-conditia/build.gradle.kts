plugins {
    id("module-java")
}

description = "Keystone's Conditia integration: a part of a display shown only to the recipients its requires list holds for"

dependencies {
    api(projects.keystoneCommon)

    // The plugin's own Conditia, which it provides at runtime with its condition types.
    compileOnly(libs.conditia.api)
    compileOnly(libs.conditia.adapter.configura)

    testImplementation(testFixtures(projects.keystoneCommon))
    testImplementation(libs.bundles.adventure)
    testImplementation(libs.conditia.api)
    testImplementation(libs.conditia.common)
    testImplementation(libs.conditia.adapter.configura)
    testImplementation(libs.conditia.testing)
}
