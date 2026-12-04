plugins {
    id("module-java")
    // ModDevGradle, on the build's classpath through its settings plugin (settings.gradle.kts)
    id("net.neoforged.moddev")
}

description = "Adventure 5 on NeoForge servers without adventure-platform: components converted into the game's, and " +
    "command sources and players as audiences for chat, the action bar, titles, boss bars and sounds"

// Compiles against Minecraft and NeoForge, which the mod that uses it runs. The tests run inside NeoForge, without
// starting a game, so that the game's types initialise (src/test/resources/META-INF/neoforge.mods.toml).
neoForge {
    version = libs.versions.neoforge.get()

    mods {
        create("keystone_adventure_test") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.test.get())
        }
    }

    unitTest {
        enable()
        testedMod = mods["keystone_adventure_test"]
    }
}

dependencies {
    api(libs.adventure.api)
    // Gson is the game's own: Minecraft pins it, and a mod runs on the game's copy.
    implementation(libs.adventure.gson) {
        exclude(group = "com.google.code.gson")
    }

    // Adventure 5's module requires org.jetbrains.annotations, which its published runtime dependencies leave out; a
    // game layer without it cannot load Adventure.
    runtimeOnly(libs.jetbrains.annotations)

    testImplementation(libs.mockito)
}

// It refers to Minecraft's classes: NeoForge loads it in the game's layer, also when a mod nests it.
tasks.jar {
    manifest {
        attributes("FMLModType" to "GAMELIBRARY")
    }
}
