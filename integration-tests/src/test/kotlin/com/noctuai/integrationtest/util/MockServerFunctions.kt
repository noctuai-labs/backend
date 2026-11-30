package com.noctuai.integrationtest.util

import com.noctuai.integrationtest.starter.MockServerStarter
import org.mockserver.client.ForwardChainExpectation
import org.mockserver.client.MockServerClient
import org.mockserver.matchers.MatchType
import org.mockserver.matchers.Times
import org.mockserver.mock.Expectation
import org.mockserver.model.HttpRequest
import org.mockserver.model.HttpResponse
import org.mockserver.model.JsonBody
import org.mockserver.model.MediaType
import org.mockserver.verify.VerificationTimes
import org.springframework.http.HttpStatus

inline fun toRequest(
    times: Times = Times.once(),
    requestSetup: HttpRequest.() -> Unit
): ForwardChainExpectation = MockServerStarter.client.`when`(HttpRequest().apply(requestSetup), times)

fun HttpRequest.withJsonBody(jsonString: String, matchType: MatchType = MatchType.STRICT): HttpRequest =
    withBody(JsonBody.json(jsonString, matchType)).withContentType(MediaType.APPLICATION_JSON)

fun HttpRequest.post(path: String): HttpRequest = withMethod("POST").withPath(path)
fun HttpRequest.get(path: String): HttpRequest = withMethod("GET").withPath(path)
fun HttpRequest.put(path: String): HttpRequest = withMethod("PUT").withPath(path)
fun HttpRequest.delete(path: String): HttpRequest = withMethod("DELETE").withPath(path)
fun HttpRequest.patch(path: String): HttpRequest = withMethod("PATCH").withPath(path)

inline infix fun ForwardChainExpectation.respond(
    responseSetup: HttpResponse.() -> Unit
): Array<Expectation> = respond(HttpResponse().apply(responseSetup))

fun HttpResponse.withStatus(httpStatus: HttpStatus): HttpResponse = withStatusCode(httpStatus.value())

fun HttpResponse.withJsonBody(jsonString: String): HttpResponse = withBody(JsonBody.json(jsonString))
    .withContentType(MediaType.APPLICATION_JSON)

inline fun verifyRequest(
    count: Int = 1,
    requestSetup: HttpRequest.() -> Unit
): MockServerClient = MockServerStarter.client.verify(
    HttpRequest().apply(requestSetup),
    VerificationTimes.exactly(count)
)
