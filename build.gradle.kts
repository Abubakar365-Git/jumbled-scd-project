plugins {
    java
    application
    id("org.javamodularity.moduleplugin") version "1.8.15"
    id("org.openjfx.javafxplugin") version "0.0.13"
    id("org.beryx.jlink") version "4.2.0"
    jacoco
    pmd
}

group = "com.example"
version = "1.0.0"

repositories {
    mavenCentral()
}

val junitVersion = "5.12.1"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(24)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    mainModule.set("com.example.jumbleddesktop")
    mainClass.set("com.example.jumbleddesktop.Launcher")
}

javafx {
    version = "21.0.6"
    modules = listOf("javafx.controls", "javafx.fxml")
}

dependencies {
    implementation("com.google.genai:google-genai:2.12.0") {
        exclude(group = "com.google.code.findbugs", module = "jsr305")
    }
    testImplementation(platform("org.junit:junit-bom:${junitVersion}"))
    testImplementation("org.junit.jupiter:junit-jupiter:${junitVersion}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

jacoco {
    toolVersion = "0.8.16"
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(true)
    }
}

pmd {
    toolVersion = "7.29.0"
    ruleSets = listOf("category/java/errorprone.xml")
    isConsoleOutput = true
    isIgnoreFailures = false
}

tasks.withType<Pmd> {
    exclude("**/GeminiConnectionSmokeTest.java")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

// The before/after static-analysis comparison is deliberately scoped to application code.
// JUnit test fixtures repeat sample filenames and folder labels by design.
tasks.named<Pmd>("pmdTest") {
    enabled = false
}

val coverageExclusions = listOf(
    "com/example/jumbleddesktop/HelloApplication*",
    "com/example/jumbleddesktop/HelloController*",
    "com/example/jumbleddesktop/FolderBrowserDialog*",
    "com/example/jumbleddesktop/SvgIcon*",
    "com/example/jumbleddesktop/Launcher*",
    "com/example/jumbleddesktop/GeminiService*",
    "com/example/jumbleddesktop/GeminiConnectionSmokeTest*"
)

tasks.jacocoTestReport {
    classDirectories.setFrom(files(classDirectories.files.map { directory ->
        fileTree(directory) { exclude(coverageExclusions) }
    }))
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    classDirectories.setFrom(files(classDirectories.files.map { directory ->
        fileTree(directory) { exclude(coverageExclusions) }
    }))
    violationRules {
        rule {
            limit { minimum = "0.70".toBigDecimal() }
        }
    }
}

tasks.check { dependsOn(tasks.jacocoTestCoverageVerification) }

tasks.register<JavaExec>("runGeminiConnectionSmokeTest") {
    group = "verification"
    description = "Runs the manual Gemini connection smoke test."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.example.jumbleddesktop.GeminiConnectionSmokeTest")
}

tasks.register<Zip>("portableDistribution") {
    group = "distribution"
    description = "Builds a runnable Gradle application distribution with its runtime dependencies."
    dependsOn(tasks.installDist)
    from(tasks.installDist)
    archiveFileName.set("jumbled-desktop-${project.version}.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
}

jlink {
    imageZip.set(layout.buildDirectory.file("/distributions/app-${javafx.platform.classifier}.zip"))
    options.set(listOf("--strip-debug", "--compress", "2", "--no-header-files", "--no-man-pages"))
    launcher {
        name = "app"
    }
}
