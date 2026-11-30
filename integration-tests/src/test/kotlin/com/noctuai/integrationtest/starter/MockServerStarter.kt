package com.noctuai.integrationtest.starter

import org.mockserver.client.MockServerClient
import org.testcontainers.containers.MockServerContainer
import org.testcontainers.utility.DockerImageName

private const val MOCK_SERVER_VERSION = "5.15.0"

object MockServerStarter {
    private val mockServerContainer = MockServerContainer(
        DockerImageName.parse("mockserver/mockserver:$MOCK_SERVER_VERSION")
    ).apply { start() }

    val client = MockServerClient(mockServerContainer.host, mockServerContainer.serverPort)
    val url: String = mockServerContainer.endpoint
}
