dependencies {
    implementation(project(":commons"))
    api("org.springframework.boot:spring-boot-starter-data-jpa")
    api("org.flywaydb:flyway-core")
    runtimeOnly("org.postgresql:postgresql")
}
