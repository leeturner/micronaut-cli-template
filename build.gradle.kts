plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.kapt)
  alias(libs.plugins.kotlin.allopen)
  alias(libs.plugins.micronaut.application)
  alias(libs.plugins.shadow)
  alias(libs.plugins.kotlinter)
  alias(libs.plugins.detekt)
}

version = "0.1"
group = "com.example"

repositories {
    mavenCentral()
}

dependencies {
    kapt(libs.picocli.codegen)
    kapt(libs.micronaut.serde.processor)

    implementation(libs.picocli)
    implementation(libs.micronaut.kotlin.extension.functions)
    implementation(libs.micronaut.kotlin.runtime)
    implementation(libs.micronaut.picocli)
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlin.stdlib.jdk8)
    implementation(libs.arrow.core)

    runtimeOnly(libs.logback.classic)

    testImplementation(libs.junit.platform.suite)
    testImplementation(libs.strikt.core)
    testImplementation(libs.strikt.arrow)

    detektPlugins(libs.arrow.detekt.rules)

    // detekt and ktlint bundle the Kotlin analysis API, which pulls in old Guava and OpenTelemetry; keep them past the open advisories.
    // Constraints, not platforms: any dependency on "detekt" replaces the detekt-cli it adds by default
    constraints {
        for (tool in listOf("detekt", "ktlint")) {
            add(tool, libs.guava)
            add(tool, libs.opentelemetry.api)
        }
    }
}

// The analysis API also pulls in org.lz4:lz4-java, which is abandoned with open advisories; its fixes ship in the at.yawk.lz4 fork
configurations.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.lz4:lz4-java")).using(module(libs.lz4.java.get().toString()))
    }
}


application {
    mainClass = "com.example.DemoCommand"
}
java {
    sourceCompatibility = JavaVersion.toVersion("25")
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

detekt {
  toolVersion = libs.versions.detekt.get()
  config.setFrom(file("config/detekt/detekt.yml"))
  buildUponDefaultConfig = true
}

tasks.check { dependsOn(tasks.detektMain, tasks.detektTest) }

micronaut {
  version(libs.versions.micronaut.version.get())
    testRuntime("junit5")
    processing {
        incremental(true)
        annotations("com.example.*")
    }
}

tasks.named<io.micronaut.gradle.docker.MicronautDockerfile>("dockerfile") {
  baseImage = "eclipse-temurin:25-jre"
}

tasks.named<io.micronaut.gradle.docker.NativeImageDockerfile>("dockerfileNative") {
    jdkVersion = "25"
}


