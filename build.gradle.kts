plugins {
// Uncomment if you are using IntelliJ.
//  idea
    java
    id("com.azuredoom.hytale-tools") version "1.+"
}


tasks.withType<Javadoc>().configureEach {
    (options as org.gradle.external.javadoc.StandardJavadocDocletOptions).addStringOption("Xdoclint:-missing", "-quiet")
}

group = project.property("group").toString()

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(property("java_version").toString().toInt()))
}

hytaleTools {
    javaVersion = property("java_version").toString().toInt()
    hytaleVersion = property("hytale_version").toString()
    manifestServerVersion = property("manifestServerVersion").toString()
    manifestGroup = property("manifest_group").toString()
    modId = property("mod_id").toString()
    modDescription = property("mod_description").toString()
    modUrl = property("mod_url").toString()
    mainClass = property("main_class").toString()
    modCredits = property("mod_author").toString()
    manifestDependencies = property("manifest_dependencies").toString()
    manifestOptionalDependencies = property("manifest_opt_dependencies").toString()
    curseforgeId = property("curseforgeID").toString()
    disabledByDefault = property("disabled_by_default").toString().toBoolean()
    includesPack = property("includes_pack").toString().toBoolean()
    patchline = property("patchline").toString()
    injectServerJavadocsIntoSources = property("injectServerJavadocsIntoSources").toString().toBoolean()
    generateAssetsBinary = property("generateAssetsBinary").toString().toBoolean()
    // hytaleHomeOverride = property("hytaleHomeOverride").toString()
}

repositories {
    mavenCentral()
}

// Tests see the same server classes (and its JOML) as the plugin.
configurations.testImplementation {
    extendsFrom(configurations.compileOnly.get())
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}

tasks.test {
    // For example: ./gradlew test -Pcategory=Path
    val category = providers.gradleProperty("category")
    useJUnitPlatform {
        if (category.isPresent) includeTags(category.get())
    }
}

tasks.named<Jar>("jar") {
    archiveBaseName.set(project.property("mod_name").toString())
    archiveVersion.set(project.property("version").toString())
}

// The tools for development: see tools/README.md. They never ship with the mod.
val screenshots = sourceSets.create("screenshots") {
    java.setSrcDirs(listOf("tools/screenshots/java"))
    resources.setSrcDirs(listOf("tools/screenshots/resources"))
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
}

tasks.register<Jar>("screenshotsJar") {
    description = "Builds the tool that takes the screenshots."
    from(screenshots.output)
    archiveBaseName.set("PipeSlideScreenshots")
    archiveVersion.set("")
    destinationDirectory.set(layout.buildDirectory.dir("tools"))
}

val circuitPath = sourceSets.create("circuitPath") {
    java.setSrcDirs(listOf("tools/circuit-path"))
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    runtimeClasspath += compileClasspath
}

tasks.register<JavaExec>("circuitPath") {
    description = "Writes the path of a player on the circuit of the photos, for tools/plan_camera.py."
    classpath = circuitPath.runtimeClasspath
    mainClass.set("dev.pipeslide.CircuitPath")
    args("tools/screenshots/resources/Server/Prefabs/PipeSlideScreenshots/Circuit.prefab.json",
            "build/tools/land/path.txt")
}

// Uncomment if you are using IntelliJ.
// idea {
//     module {
//         isDownloadSources = true
//         isDownloadJavadoc = true
//     }
// }
