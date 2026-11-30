rootProject.name = "nct-standalone-integrator"

include(
    "commons",
    "loadbalancer",
    "integration:authorization",
    "integration:standalone:service",
    "integration:standalone:webapp",
    "persistence",
    "event-processor",
    "api",
    "integration-tests"
)
