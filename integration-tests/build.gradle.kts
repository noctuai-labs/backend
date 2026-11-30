val testContainersVersion = "1.18.3"
val mockServerClientVersion = "5.15.0"

extra["testcontainersVersion"] = testContainersVersion

dependencies {
    testImplementation(project(":persistence"))
    testImplementation(project(":event-processor"))
    testImplementation(project(":integration:standalone:webapp"))
    testImplementation(project(":integration:standalone:service"))
    testImplementation(project(":integration:authorization"))
    testImplementation(project(":loadbalancer"))
    testImplementation(project(":api"))
    testImplementation(project(":commons"))
    testImplementation(project(":commons").dependencyProject.sourceSets["test"].output)
    testImplementation(project(":event-processor").dependencyProject.sourceSets["test"].output)
    testImplementation("org.springframework.integration:spring-integration-mqtt")
    testImplementation("org.springframework.integration:spring-integration-jmx")
    testImplementation("org.testcontainers:testcontainers")
    testImplementation("org.testcontainers:postgresql")
    testImplementation("org.testcontainers:hivemq")
    testImplementation("org.testcontainers:mockserver")
    testImplementation("org.mock-server:mockserver-client-java:$mockServerClientVersion")
    testImplementation("org.springframework.kafka:spring-kafka")
    testImplementation("org.springframework.kafka:spring-kafka-test")
    testImplementation("io.rest-assured:spring-mock-mvc-kotlin-extensions")
    testImplementation("com.auth0:java-jwt:4.4.0")
}

dependencyManagement {
    imports {
        mavenBom("org.testcontainers:testcontainers-bom:${property("testcontainersVersion")}")
    }
}

tasks.test {
    jvmArgs = listOf("--add-opens=java.base/java.lang.reflect=ALL-UNNAMED")
}
