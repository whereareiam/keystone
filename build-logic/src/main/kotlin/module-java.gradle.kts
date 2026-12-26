import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    `java-library`
    `maven-publish`
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

group = "me.whereareiam"
version = providers.environmentVariable("VERSION").orElse("dev").get()

// Compilation and tests use Java 21 whichever Java runs Gradle; Semantica needs it.
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    withSourcesJar()
}

dependencies {
    add("compileOnly", libs.findLibrary("jetbrains-annotations").get())
    add("compileOnly", libs.findLibrary("lombok").get())

    add("annotationProcessor", libs.findLibrary("lombok").get())

    add("testImplementation", libs.findLibrary("junit-jupiter").get())

    add("testCompileOnly", libs.findLibrary("jetbrains-annotations").get())
    add("testCompileOnly", libs.findLibrary("lombok").get())
    add("testAnnotationProcessor", libs.findLibrary("lombok").get())

    add("testRuntimeOnly", libs.findLibrary("junit-platform-launcher").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // Semantica's processor reads the arguments of a default by the methods' parameter names. An incremental build hands
    // it the interfaces it does not recompile as class files, and only -parameters keeps the names there.
    options.compilerArgs.add("-parameters")
}

// A Java module name of its own, such as me.whereareiam.keystone.platform.common, so that a NeoForge mod can nest the
// jar and no two jars share a module.
tasks.named<Jar>("jar") {
    val moduleName = "me.whereareiam.keystone." + project.name.removePrefix("keystone-").replace('-', '.')
    manifest {
        attributes("Automatic-Module-Name" to moduleName)
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // Mockito attaches its agent to mock platform types.
    jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off")
}

// Published as keystone-<project>, such as keystone-api or keystone-platform-bukkit-paper.
publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = if (project.name.startsWith("keystone-")) project.name else "keystone-${project.name}"

            pom {
                url.set("https://github.com/whereareiam/keystone")
                description.set(provider { project.description })
            }
        }
    }

    repositories {
        maven {
            val base = providers.environmentVariable("PUBLISH_MAVEN_BASE_URL")
                .orElse("https://registry.whereareiam.me/maven")
                .get()
            val repository = providers.environmentVariable("PUBLISH_MAVEN_REPOSITORY")
                .orElse("packages")
                .get()

            url = uri("$base/$repository")

            credentials {
                username = providers.environmentVariable("PUBLISH_USER").orNull
                password = providers.environmentVariable("PUBLISH_TOKEN").orNull
            }
        }
    }
}

// Adventure is passed on only by a platform, which brings the one it runs on. Every other module keeps its own
// (compileOnly, never api or compileOnlyApi), so a plugin compiles against its platform's Adventure, not one Keystone
// was built with.
val adventurePlatforms = setOf(
    "platform-bukkit-bukkit",
    "platform-bukkit-paper",
    "platform-proxy-velocity",
    "platform-proxy-bungeecord",
)
// and every line of the NeoForge platform, such as platform-neoforge-26-1
val adventurePlatform = project.name in adventurePlatforms || project.name.startsWith("platform-neoforge-")
val modulePath = project.path
val passedAdventure = provider {
    if (adventurePlatform) emptyList()
    else listOf("api", "compileOnlyApi").flatMap { configuration ->
        configurations.getByName(configuration).dependencies
            .filter { it.group == "net.kyori" }
            .map { "$configuration(${it.group}:${it.name})" }
    }
}

val verifyAdventure = tasks.register("verifyAdventure") {
    description = "Fails when a module that is no platform passes Adventure on."
    group = "verification"
    inputs.property("passed", passedAdventure)

    doLast {
        val passed = passedAdventure.get()
        if (passed.isNotEmpty())
            throw GradleException("$modulePath passes Adventure on, which only a platform may: ${passed.joinToString()}")
    }
}

tasks.named("check") {
    dependsOn(verifyAdventure)
}
