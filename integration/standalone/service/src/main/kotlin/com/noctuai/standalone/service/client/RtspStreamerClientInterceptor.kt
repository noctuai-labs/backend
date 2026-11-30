package com.noctuai.standalone.service.client

import io.github.oshai.kotlinlogging.KotlinLogging
import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

object RtspStreamerClientInterceptor : Interceptor {
    private val logger = KotlinLogging.logger { }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val requestData = RequestData(
            endpointUrl = request.url.toString(),
            method = request.method
        ).also { logger.info { "Sending RTSP Streamer API request with data: $it" } }

        return chain.proceed(request).also { response ->
            val logMessage = "Call to RTSP Streamer endpoint with data: $requestData" +
                " responded with status code ${response.code}," +
                " within ${response.receivedResponseAtMillis - response.sentRequestAtMillis} ms."
            if (response.isSuccessful) logger.info { logMessage } else logger.warn { logMessage }
        }
    }
}

private data class RequestData(
    val id: UUID = UUID.randomUUID(),
    val endpointUrl: String,
    val method: String
)
