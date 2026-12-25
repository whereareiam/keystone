plugins {
    id("module-java")
    `java-test-fixtures`
}

description = "Keystone's delivery: rendering through Semantica per recipient, display.yml, the language chain, the gate, player markup, the console with ANSI colours and the Configura module of contents and displays"

dependencies {
    api(projects.keystoneApi)
    api(libs.semantica.common)
    api(libs.semantica.source.file)
    api(libs.configura)

    compileOnly(libs.bundles.adventure)

    annotationProcessor(libs.semantica.processor)

    testFixturesApi(libs.bundles.adventure)
    testFixturesApi(libs.adventure.plain)
    testFixturesApi(libs.semantica.syntax.icu)
    testFixturesApi(libs.semantica.testing)
    testFixturesImplementation(libs.semantica.format.adventure.v5)
    testFixturesCompileOnly(libs.jetbrains.annotations)
    testFixturesCompileOnly(libs.lombok)
    testFixturesAnnotationProcessor(libs.lombok)

    testImplementation(libs.semantica.format.adventure.v5)
}

// Test fixtures are for Keystone's own tests; they are not published.
val javaComponent = components["java"] as AdhocComponentWithVariants
javaComponent.withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
javaComponent.withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }

// Delivery, the console and display files ask a part's kind; one that named a part would treat it apart from added ones.
val partUsers = fileTree("src/main/java/me/whereareiam/keystone/common") {
    include("delivery/**/*.java", "console/**/*.java", "display/**/*.java")
}
val verifyParts = tasks.register("verifyParts") {
    description = "Fails when delivery, the console or display files name a part instead of asking its kind."
    group = "verification"
    inputs.files(partUsers)

    doLast {
        val named = Regex("""keystone\.type\.part\.(?!Part\b|PartKind\b)\w+""")
        val breaches = partUsers.files.flatMap { file ->
            named.findAll(file.readText()).map { "${file.name}: ${it.value.substringAfterLast('.')}" }
        }
        if (breaches.isNotEmpty())
            throw GradleException("Only a part's kind knows the part: ${breaches.joinToString()}")
    }
}

tasks.named("check") {
    dependsOn(verifyParts)
}
