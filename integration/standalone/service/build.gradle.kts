import org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask

plugins {
    id("org.openapi.generator")
}

dependencies {
    implementation(project(":commons"))
    implementation(project(":loadbalancer"))
    implementation(project(":event-processor"))
    implementation(project(":persistence"))
    implementation(project(":api"))
    implementation(project(":integration:authorization"))
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("com.google.guava:guava:32.1.3-jre")
    implementation("org.springframework.kafka:spring-kafka")
    implementation("org.springframework.integration:spring-integration-mqtt")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test")
    implementation("io.projectreactor.kotlin:reactor-kotlin-extensions")
    implementation("com.auth0:java-jwt:4.4.0")
    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    testImplementation(project(":commons").dependencyProject.sourceSets["test"].output)
}

val generatedResourcesDir = layout.buildDirectory.dir("generated-resources").get().toString()
val staticResourcesDir = "$projectDir/src/main/resources/static"

kotlin.sourceSets.main {
    kotlin.srcDir("$generatedResourcesDir/src/main/kotlin")
}

openApiGenerate {
    val generatedPackageName = "generated.com.noctuai.integrator.client.rtspStreamer"
    inputSpec = "$staticResourcesDir/openapi/rtsp-streamer-openapi.yaml"
    generatorName = "kotlin"
    outputDir = generatedResourcesDir
    packageName = generatedPackageName
    apiPackage = "$generatedPackageName.api"
    modelPackage = "$generatedPackageName.model"
    library = "jvm-okhttp4"
    configOptions = mapOf(
        "interfaceOnly" to "true",
        "useTags" to "true",
        "enumPropertyNaming" to "UPPERCASE",
        "serializationLibrary" to "jackson",
        "useCoroutines" to "true"
    )
}

tasks.compileKotlin {
    dependsOn(tasks.openApiGenerate)
}

tasks.withType<BaseKtLintCheckTask> {
    dependsOn(tasks.openApiGenerate)
}
