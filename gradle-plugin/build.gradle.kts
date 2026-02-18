import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.authentication.http.BasicAuthentication

plugins {
    `java-gradle-plugin`
    `kotlin-dsl`
    groovy
    `maven-publish`
    id("com.gradleup.shadow") version "9.3.1"
    id("com.gradle.plugin-publish") version "2.0.0"
}

group = "dev.lisaa.slimjar"
version = "1.4.2"

repositories {
    mavenCentral()
    gradlePluginPortal()
}

/* ---------------------- Java ---------------------- */

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

/*
 * Emit Java 17 bytecode for maximum Gradle compatibility
 */
tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xopt-in=kotlin.RequiresOptIn")
    }
}

/* ---------------------- Configurations ---------------------- */

val shadowImplementation by configurations.creating

configurations {
    compileOnly.get().extendsFrom(shadowImplementation)
    testImplementation.get().extendsFrom(shadowImplementation)
}

/* ---------------------- Dependencies ---------------------- */

dependencies {
    shadowImplementation(project(":slimjar"))
    shadowImplementation("com.google.code.gson:gson:2.8.9")

    compileOnly("com.gradleup.shadow:shadow-gradle-plugin:9.2.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.5.2")

    testImplementation("org.junit.jupiter:junit-jupiter-api:5.7.0")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.7.0")
    testImplementation("org.assertj:assertj-core:3.27.7")
}

/* ---------------------- Shadow ---------------------- */

val shadowJar by tasks.existing(ShadowJar::class) {
    archiveClassifier.set("")
    configurations = listOf(shadowImplementation)

    relocate("me.lucko.jarrelocator", "dev.lisaa.slimjar.jarrelocator")
    relocate("com.google.gson", "dev.lisaa.slimjar.gson")
}

/*
 * Replace normal jar with shadow jar
 */
tasks.named<Jar>("jar") {
    enabled = false
}

artifacts {
    add("archives", shadowJar)
}

/* ---------------------- Verification ---------------------- */

val ensureDependenciesAreInlined by tasks.registering {
    group = "verification"
    dependsOn(shadowJar)

    doLast {
        val nonInlined = mutableListOf<String>()

        zipTree(shadowJar.get().archiveFile).visit {
            if (
                !isDirectory &&
                !relativePath.pathString.startsWith("META-INF") &&
                relativePath.lastName.endsWith(".class") &&
                !relativePath.pathString.startsWith("dev/lisaa/slimjar")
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

/* ---------------------- Testing ---------------------- */

tasks.test {
    useJUnitPlatform()
}

/* ---------------------- Publishing ---------------------- */

publishing {
    repositories {
        maven {
            name = "lisaaCentral"
            url = uri("https://artifactory.lisaa.dev/maven-releases")

            credentials(PasswordCredentials::class)

            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }

    publications.withType<MavenPublication>().configureEach {
        if (name == "pluginMaven") {
            artifact(shadowJar)
        }
    }
}

/* ---------------------- Gradle Plugin ---------------------- */

gradlePlugin {
    website.set("https://github.com/lisaaqt/slimjar")
    vcsUrl.set("https://github.com/lisaaqt/slimjar")

    plugins {
        register("slimjar") {
            id = "dev.lisaa.slimjar"
            displayName = "SlimJar"
            description = "Very easy to setup and downloads any public dependency at runtime!"
            implementationClass = "dev.lisaa.slimjar.SlimJarPlugin"
            tags.set(listOf("runtime dependency", "relocation"))
        }
    }
}
