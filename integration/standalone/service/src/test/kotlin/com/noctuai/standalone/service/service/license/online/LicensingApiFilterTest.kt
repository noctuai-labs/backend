package com.noctuai.standalone.service.service.license.online

import com.noctuai.commons.dto.license.response.error.OutputErrorCode
import com.noctuai.commons.dto.license.response.error.RequestProcessingFailureResponseDTO
import com.noctuai.standalone.service.client.filter.LicensingApiFilter
import com.noctuai.standalone.service.exception.licensing.online.LicenseAlreadyInitializedException
import com.noctuai.standalone.service.exception.licensing.online.LicenseExpiredException
import com.noctuai.standalone.service.exception.licensing.online.LicenseNotFoundException
import com.noctuai.standalone.service.exception.licensing.online.LicensingGenericServerException
import com.noctuai.standalone.service.exception.licensing.online.LicensingRequestValidationException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.http.HttpStatus
import org.springframework.web.reactive.function.client.ClientRequest
import org.springframework.web.reactive.function.client.ClientResponse
import org.springframework.web.reactive.function.client.ExchangeFunction
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LicensingApiFilterTest {

    private val mockedRequest: ClientRequest = mockk()
    private val exchangeFunctionMock: ExchangeFunction = mockk()
    private val mockedResponse: ClientResponse = mockk()
    private val tested = LicensingApiFilter.licensingErrorFilter()

    @ParameterizedTest
    @MethodSource("generateLicensingFilterTestInput")
    fun `should throw exception on status not found`(testInput: LicensingFilterTestData) {
        // Given
        every { exchangeFunctionMock.exchange(mockedRequest) } returns Mono.just(mockedResponse)
        every { mockedResponse.statusCode() } returns testInput.httpStatus
        every {
            mockedResponse.bodyToMono<RequestProcessingFailureResponseDTO>()
        } returns Mono.just(
            prepareSampleProcessingFailure(
                outputErrorCode = testInput.outputErrorCode
            )
        )
        // Expect
        assertThrows(testInput.expectedException.javaClass) {
            tested.filter(mockedRequest, exchangeFunctionMock).block()
        }
    }

    data class LicensingFilterTestData(
        val expectedException: Throwable,
        val outputErrorCode: OutputErrorCode,
        val httpStatus: HttpStatus
    )

    private fun prepareSampleProcessingFailure(
        outputErrorCode: OutputErrorCode = OutputErrorCode.SERVER_ERROR
    ) =
        RequestProcessingFailureResponseDTO(
            requestId = "testRequestId",
            outputErrorCode = outputErrorCode
        )

    private fun generateLicensingFilterTestInput() = listOf(
        LicensingFilterTestData(
            expectedException = LicenseNotFoundException(""),
            httpStatus = HttpStatus.NOT_FOUND,
            outputErrorCode = OutputErrorCode.LICENSE_NOT_FOUND
        ),
        LicensingFilterTestData(
            expectedException = LicensingGenericServerException(""),
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR,
            outputErrorCode = OutputErrorCode.SERVER_ERROR
        ),
        LicensingFilterTestData(
            expectedException = LicenseAlreadyInitializedException(""),
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR,
            outputErrorCode = OutputErrorCode.INSTANCE_ID_ALREADY_INITIALIZED
        ),
        LicensingFilterTestData(
            expectedException = LicensingRequestValidationException(""),
            httpStatus = HttpStatus.BAD_REQUEST,
            outputErrorCode = OutputErrorCode.INVALID_INSTANCE_ID
        ),
        LicensingFilterTestData(
            expectedException = LicenseExpiredException(""),
            httpStatus = HttpStatus.BAD_REQUEST,
            outputErrorCode = OutputErrorCode.LICENSE_EXPIRED
        )
    )
}
