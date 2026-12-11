import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import java.util.jar.JarFile

plugins {
    id("module-java")
    // It refers to Minecraft's classes: NeoForge loads it in the game's layer, also when a mod nests it.
    id("neoforge-game-library")
    // ModDevGradle, on the build's classpath through its settings plugin (settings.gradle.kts)
    id("net.neoforged.moddev")
}

description = "Keystone on NeoForge servers, through adventure-platform-neoforge and Semantica's format for Adventure 4"

// Compiles against Minecraft and NeoForge, which the mod that uses Keystone runs. The tests run inside NeoForge, without
// starting a game, so that the game's types initialise; Keystone's classes and the tests form a mod of the tests' own
// (src/test/resources/META-INF/neoforge.mods.toml), which puts them in the game's layer as the jar's manifest does.
neoForge {
    version = libs.versions.neoforge.get()

    mods {
        create("keystone_test") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.test.get())
        }
    }

    unitTest {
        enable()
        testedMod = mods["keystone_test"]
    }
}

dependencies {
    api(projects.platformCommon)
    implementation(projects.integrationIntercept)
    api(libs.semantica.format.adventure.v4)
    api(libs.adventure.platform.neoforge)
    api(libs.bundles.adventure.neoforge)
    // Every Adventure module adventure-platform-neoforge nests, at the version Keystone brings, so none stays behind.
    api(platform(libs.adventure.neoforge.bom))

    testImplementation(testFixtures(projects.keystoneCommon))
    testImplementation(libs.mockito)
}

// Compiles and tests against the Adventure Keystone brings to NeoForge, the one it runs on, rather than Keystone's own.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "net.kyori" && requested.name.startsWith("adventure") && !requested.name.startsWith("adventure-platform"))
            useVersion(libs.versions.adventure.neoforge.get())
    }
}

// Minecraft 1.21.1 pins an older ICU4J than Semantica's; the tests run on Semantica's, as the mod that nests it does.
configurations.matching { it.name.startsWith("test") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "com.ibm.icu" && requested.name == "icu4j")
            useVersion(libs.versions.icu4j.get())
    }
}

// NeoForge loads a jar that names no type of its own in its plugin layer, which reads neither the game nor the mods;
// a Keystone jar this platform brings whose classes refer to them must be a game library (neoforge-game-library).
// The packages are those of the game and of the mods Keystone's jars use: Minecraft, NeoForge, adventure-platform-neoforge
// and Intercept.
val gamePackages = listOf("net/minecraft/", "com/mojang/", "net/neoforged/", "net/kyori/adventure/platform/", "me/whereareiam/intercept/")
val keystoneJars = files(
    tasks.jar,
    configurations.runtimeClasspath.map { classpath ->
        classpath.incoming.artifactView {
            // Only Keystone's own jars count; the game's pins (ICU4J) need not resolve here.
            lenient(true)
            componentFilter { it is ProjectComponentIdentifier }
        }.files
    },
)

val verifyGameLibraries = tasks.register("verifyGameLibraries") {
    description = "Fails when a Keystone jar on NeoForge refers to the game's or a mod's classes but is no game library."
    group = "verification"
    inputs.files(keystoneJars)

    doLast {
        val wrong = keystoneJars.files.filter { it.isFile }.mapNotNull { file ->
            JarFile(file).use { jar ->
                val gameLibrary = jar.manifest?.mainAttributes?.getValue("FMLModType") == "GAMELIBRARY"
                val refers = jar.entries().asSequence()
                    .filter { it.name.endsWith(".class") }
                    .map { String(jar.getInputStream(it).readAllBytes(), Charsets.ISO_8859_1) }
                    .flatMap { constants -> gamePackages.filter { it in constants } }
                    .toSortedSet()
                if (refers.isNotEmpty() && !gameLibrary) "${file.name} (${refers.joinToString()})" else null
            }
        }
        if (wrong.isNotEmpty())
            throw GradleException("These jars refer to the game's or a mod's classes but are no game library " +
                    "(apply neoforge-game-library): ${wrong.joinToString()}")
    }
}

tasks.named("check") {
    dependsOn(verifyGameLibraries)
}
