// One line of Keystone's NeoForge platform: its shared code compiled against the NeoForge of one Minecraft version,
// in a folder of keystone-platform/type/platform-neoforge/line/ named after that version. The line's build file calls
// neoForgeLine(...) with what sets it apart (NeoForgeLine.kt).
plugins {
    id("module-java")
    // It refers to Minecraft's classes: NeoForge loads it in the game's layer, also when a mod nests it.
    id("neoforge-game-library")
}

// ModDevGradle, on the build's classpath through its settings plugin (settings.gradle.kts)
apply(plugin = "net.neoforged.moddev")

// Every line is the same module, of which a server loads one; a module name cannot hold the line's version.
tasks.named<Jar>("jar") {
    manifest {
        attributes("Automatic-Module-Name" to "me.whereareiam.keystone.platform.neoforge")
    }
}

// Published under the line's Minecraft version, such as keystone-platform-neoforge-26.1.
publishing {
    publications.named<MavenPublication>("maven") {
        artifactId = "keystone-platform-neoforge-${projectDir.name}"
    }
}
