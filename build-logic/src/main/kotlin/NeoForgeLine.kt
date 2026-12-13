import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import java.util.jar.JarFile

/**
 * Builds this line of Keystone's NeoForge platform for the Minecraft version its folder is named after, such as
 * `line/26.1`. Every line compiles the platform's shared sources (`src/main`, `src/test`) and the parts of the game and
 * of Adventure it runs on, each a folder of `src/` named after the first version it serves:
 * `v1_21_1` and `v1_21_9` for the game's API, with its test fixtures, `v26_3` for test fixtures alone, and
 * `adventure4` or `adventure5` for Semantica's format. NeoForge and adventure-platform-neoforge come from the version
 * catalog under the line's version, such as `neoforge-26-1` and `adventure-platform-neoforge-26-1`.
 *
 * @param java the Java the line's NeoForge runs on
 * @param adventure the major version of the Adventure its adventure-platform-neoforge runs on, 4 or 5
 * @param game the part of the game's API, such as `v1_21_9`
 * @param fixtures the part of the tests' game objects, the game's part unless the game changed only those
 */
fun Project.neoForgeLine(java: Int, adventure: Int, game: String, fixtures: String = game) {
    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    val minecraft = projectDir.name
    val key = minecraft.replace('.', '-')
    val shared = projectDir.resolve("../..").normalize()
    val adventureVersion = when (adventure) {
        4 -> libs.version("adventure-neoforge")
        5 -> libs.version("adventure")
        else -> throw GradleException("$path: Adventure $adventure has no Semantica format")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(java))
    }

    val sourceSets = extensions.getByType<SourceSetContainer>()
    val main = sourceSets.getByName("main")
    val test = sourceSets.getByName("test")
    main.java.srcDirs(shared.resolve("src/main/java"), shared.resolve("src/$game/main/java"), shared.resolve("src/adventure$adventure/main/java"))
    test.java.srcDirs(shared.resolve("src/test/java"), shared.resolve("src/$fixtures/test/java"))
    test.resources.srcDir(shared.resolve("src/test/resources"))

    // The tests run inside NeoForge, without starting a game, so that the game's types initialise; Keystone's classes
    // and the tests form a mod of the tests' own (src/test/resources/META-INF/neoforge.mods.toml), which puts them in
    // the game's layer as the jar's manifest does.
    extensions.configure<NeoForgeExtension> {
        version = libs.version("neoforge-$key")
        val tested = mods.create("keystone_test") {
            sourceSet(main)
            sourceSet(test)
        }
        unitTest {
            enable()
            testedMod.set(tested)
        }
    }

    dependencies.apply {
        add("api", project(mapOf("path" to ":platform-common")))
        add("implementation", project(mapOf("path" to ":integration-intercept")))
        add("api", libs.library("semantica-format-adventure-v$adventure"))
        add("api", libs.library("adventure-platform-neoforge-$key"))
        libs.findBundle("adventure-neoforge").get().get().forEach { add("api", it) }
        // Every Adventure module adventure-platform-neoforge nests, at the version Keystone brings, so none stays behind.
        add("api", platform(libs.library("adventure-neoforge-bom")))

        add("testImplementation", testFixtures(project(mapOf("path" to ":keystone-common"))))
        add("testImplementation", libs.library("mockito"))
    }

    configurations.configureEach {
        resolutionStrategy.eachDependency {
            // Compiles and tests against the Adventure Keystone brings to the line, the one it runs on.
            if (requested.group == "net.kyori" && requested.name.startsWith("adventure") && !requested.name.startsWith("adventure-platform"))
                useVersion(adventureVersion)
        }
    }

    // Minecraft pins an older ICU4J than Semantica's; the tests run on Semantica's, as the mod that brings it does.
    configurations.matching { it.name.startsWith("test") }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "com.ibm.icu" && requested.name == "icu4j")
                useVersion(libs.version("icu4j"))
        }
    }

    verifyGameLibraries()
}

private fun VersionCatalog.version(alias: String): String =
    findVersion(alias).orElseThrow { GradleException("The version catalog has no version $alias") }.requiredVersion

private fun VersionCatalog.library(alias: String): Any =
    findLibrary(alias).orElseThrow { GradleException("The version catalog has no library $alias") }.get()

// NeoForge loads a jar that names no type of its own in its plugin layer, which reads neither the game nor the mods;
// a Keystone jar this platform brings whose classes refer to them must be a game library (neoforge-game-library).
// The packages are those of the game and of the mods Keystone's jars use: Minecraft, NeoForge, adventure-platform-neoforge
// and Intercept.
private fun Project.verifyGameLibraries() {
    val gamePackages = listOf("net/minecraft/", "com/mojang/", "net/neoforged/", "net/kyori/adventure/platform/", "me/whereareiam/intercept/")
    val keystoneJars = files(
        tasks.named("jar"),
        configurations.named("runtimeClasspath").map { classpath ->
            classpath.incoming.artifactView {
                // Only Keystone's own jars count; the game's pins (ICU4J) need not resolve here.
                lenient(true)
                componentFilter { it is ProjectComponentIdentifier }
            }.files
        },
    )

    val verify = tasks.register("verifyGameLibraries") {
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
        dependsOn(verify)
    }
}
