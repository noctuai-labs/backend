dependencies {
    implementation(project(":api"))
    implementation(project(":commons"))
    implementation(project(":persistence"))
    implementation("org.springframework.kafka:spring-kafka")
    testImplementation(project(":commons").dependencyProject.sourceSets["test"].output)
}
