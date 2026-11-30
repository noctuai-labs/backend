import org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    id("org.openapi.generator")
}

tasks.withType<BootJar> {
    enabled = true
    archiveFileName = "nct-integration-standalone.${archiveExtension.get()}"
}

dependencies {
    implementation(project(":commons"))
    implementation(project(":api"))
    implementation(project(":loadbalancer"))
    implementation(project(":event-processor"))
    implementation(project(":integration:standalone:service"))
    implementation(project(":integration:authorization"))
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")
    api("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.2.0")
    testImplementation(project(":persistence").dependencyProject.sourceSets["test"].output)
    testImplementation(project(":commons").dependencyProject.sourceSets["test"].output)
    testImplementation(project(":integration:standalone:service").dependencyProject.sourceSets["test"].output)
}
val generatedResourcesDir = layout.buildDirectory.dir("generated-resources").get().toString()
val staticResourcesDir = "$projectDir/src/main/resources/static"

kotlin.sourceSets.main {
    kotlin.srcDir("$generatedResourcesDir/src/main/kotlin")
}

openApiGenerate {
    val generatedPackageName = "generated.com.noctuai.standalone.webapp"
    inputSpec = "$staticResourcesDir/openapi/openapi.yaml"
    generatorName = "kotlin-spring"
    outputDir = generatedResourcesDir
    packageName = generatedPackageName
    apiPackage = "$generatedPackageName.api"
    modelPackage = "$generatedPackageName.model"
    configOptions = mapOf(
        "interfaceOnly" to "true",
        "skipDefaultInterface" to "true",
        "basePackage" to generatedPackageName,
        "useSpringBoot3" to "true",
        "exceptionHandler" to "false",
        "useTags" to "true",
        "enumPropertyNaming" to "original"
    )
}

tasks.compileKotlin {
    dependsOn(tasks.openApiGenerate)
}

tasks.withType<BaseKtLintCheckTask> {
    dependsOn(tasks.openApiGenerate)
}

tasks.processResources {
    from(rootProject.file("LICENSE")) {
        into("META-INF")
    }
}
