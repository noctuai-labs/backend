import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.changelog.ChangelogPluginConstants
import org.jetbrains.changelog.ChangelogSectionUrlBuilder
import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.springframework.boot.gradle.plugin.SpringBootPlugin
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    kotlin("jvm") version "1.9.23"
    kotlin("plugin.spring") version "1.9.23" apply false
    kotlin("plugin.jpa") version "1.9.23" apply false
    id("org.springframework.boot") version "3.2.3" apply false
    id("io.spring.dependency-management") version "1.1.4" apply false
    id("org.jlleitschuh.gradle.ktlint") version "12.1.0"
    id("net.researchgate.release") version "3.0.2"
    id("org.openapi.generator") version "7.4.0" apply false
    id("org.jetbrains.changelog") version "2.2.0"
}

repositories {
    nctMaven()
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    group = "com.noctuai.nctboxintegrator"
    java.sourceCompatibility = JavaVersion.VERSION_17

    extensions.configure<AllOpenExtension> {
        annotation("jakarta.persistence.Entity")
        annotation("jakarta.persistence.Embeddable")
        annotation("jakarta.persistence.MappedSuperclass")
    }

    repositories {
        nctMaven()
    }

    tasks.withType<BootJar> {
        enabled = false
    }

    ktlint {
        filter {
            exclude("**/generated/**")
        }
    }

    dependencies {
        implementation("org.springframework.boot:spring-boot-starter")
        implementation("org.springframework.boot:spring-boot-starter-validation")
        implementation("org.jetbrains.kotlin:kotlin-reflect")
        implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test")
        implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
        implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
        implementation("io.github.oshai:kotlin-logging:6.0.3")
        implementation(platform(SpringBootPlugin.BOM_COORDINATES))

        testImplementation("org.springframework.boot:spring-boot-starter-test") {
            exclude(module = "mockito-core")
            exclude(module = "mockito-junit-jupiter")
        }
        testImplementation("com.ninja-squad:springmockk:4.0.2")
        testImplementation("org.awaitility:awaitility-kotlin")
        testImplementation("org.apache.commons:commons-lang3")
    }

    extra["kotlin-coroutines.version"] = "1.8.0"

    kotlin {
        compilerOptions {
            freeCompilerArgs.add("-Xjsr305=strict")
            jvmTarget = JvmTarget.JVM_17
        }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging {
            showStandardStreams = true
            showCauses = true
            showExceptions = true
            showStackTraces = true
            exceptionFormat = TestExceptionFormat.FULL
            events = setOf(
                TestLogEvent.FAILED,
                TestLogEvent.PASSED,
                TestLogEvent.SKIPPED,
                TestLogEvent.STANDARD_OUT,
                TestLogEvent.STANDARD_ERROR
            )
        }
    }
}

release {
    buildTasks = emptyList()
    git {
        requireBranch = ""
        pushToRemote = "origin"
    }
}

changelog {
    repositoryUrl = "https://bitbucket.org/noctuai/nct-standalone-integrator"
    introduction = """
        All notable changes to this project will be documented in this file.

        The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
        and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
    """.trimIndent()
    groups = ChangelogPluginConstants.GROUPS + "Maintenance"
    sectionUrlBuilder = ChangelogSectionUrlBuilder { url, currentVersion, previousVersion, isUnreleased ->
        url + when {
            isUnreleased -> previousVersion?.let { "/branches/compare/HEAD%0D$it" } ?: "/commits"
            previousVersion == null -> "/commits/$currentVersion"
            else -> "/branches/compare/$currentVersion%0D$previousVersion"
        }
    }
}

tasks.wrapper {
    gradleVersion = "8.7"
    distributionType = Wrapper.DistributionType.BIN
}

fun RepositoryHandler.nctMaven() = maven {
    url = uri("https://nexus.noctuai.com/repository/maven-public/")
    credentials {
        username = property("nctUser") as String
        password = property("nctPassword") as String
    }
}
