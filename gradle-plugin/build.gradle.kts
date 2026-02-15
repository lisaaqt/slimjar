import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.api.publish.maven.MavenPublication

plugins {
    `java-gradle-plugin`
    `kotlin-dsl`
    groovy
    `maven-publish`
    id("com.gradle.plugin-publish") version "1.2.1"
    id("com.github.johnrengelman.shadow") version "7.1.2"
}

group = "io.github.slimjar"
version = "1.3.0"

repositories {
    mavenCentral()
    maven("https://plugins.gradle.org/m2/")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

val shadowImplementation by configurations.creating

configurations {
    compileOnly.get().extendsFrom(shadowImplementation)
    testImplementation.get().extendsFrom(shadowImplementation)
}

dependencies {
    shadowImplementation(project(":slimjar"))
    shadowImplementation("com.google.code.gson:gson:2.8.9")

    compileOnly("gradle.plugin.com.github.johnrengelman:shadow:7.1.2")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.5.2")

    testImplementation("org.junit.jupiter:junit-jupiter-api:5.7.0")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.7.0")
    testImplementation("org.assertj:assertj-core:3.27.7")
}

/* ---------------------- Shadow Configuration ---------------------- */

val shadowJar by tasks.existing(ShadowJar::class) {
    archiveClassifier.set("")
    configurations = listOf(shadowImplementation)

    relocate("me.lucko.jarrelocator", "io.github.slimjar.jarrelocator")
    relocate("com.google.gson", "io.github.slimjar.gson")
    relocate("kotlin", "kotlin")
}

artifacts {
    add("runtimeOnly", shadowJar)
}

tasks.named<Jar>("jar") {
    enabled = false
}

tasks.withType<GenerateModuleMetadata>().configureEach {
    enabled = false
}

/* ---------------------- Verification Task ---------------------- */

val ensureDependenciesAreInlined by tasks.registering {
    group = "verification"
    description = "Ensures all declared dependencies are inlined into shadowed jar"
    dependsOn(shadowJar)

    doLast {
        val nonInlined = mutableListOf<String>()

        zipTree(shadowJar.get().archiveFile.get().asFile).visit {
            if (
                !isDirectory &&
                !relativePath.pathString.startsWith("META-INF") &&
                relativePath.lastName.endsWith(".class") &&
                !relativePath.pathString.startsWith("io/github/slimjar")
            ) {
                nonInlined.add(relativePath.pathString)
            }
        }

        if (nonInlined.isNotEmpty()) {
            throw GradleException("Found non inlined dependencies: $nonInlined")
        }
    }
}

tasks.named("check") {
    dependsOn(ensureDependenciesAreInlined)
}

/* ---------------------- Kotlin ---------------------- */

tasks.withType<KotlinCompile>().configureEach {
    kotlinOptions {
        jvmTarget = "21"
        freeCompilerArgs += "-Xopt-in=kotlin.RequiresOptIn"
    }
}

/* ---------------------- Testing ---------------------- */

tasks.test {
    useJUnitPlatform()
}

/* ---------------------- Publishing ---------------------- */

publishing {
    publications.withType<MavenPublication>().configureEach {
        if (name == "pluginMaven") {
            artifact(shadowJar)
        }
    }
}

/* ---------------------- Gradle Plugin Metadata ---------------------- */

gradlePlugin {
    website.set("https://github.com/SlimJar/slimjar")
    vcsUrl.set("https://github.com/SlimJar/slimjar")

    plugins {
        register("slimjar") {
            id = "io.github.slimjar"
            displayName = "SlimJar"
            description = "Very easy to setup and downloads any public dependency at runtime!"
            implementationClass = "io.github.slimjar.SlimJarPlugin"
            tags.set(listOf("runtime dependency", "relocation"))
        }
    }
}
