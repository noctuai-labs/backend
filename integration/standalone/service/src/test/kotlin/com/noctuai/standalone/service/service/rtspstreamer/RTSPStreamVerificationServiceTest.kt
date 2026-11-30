package com.noctuai.standalone.service.service.rtspstreamer

import com.noctuai.standalone.service.config.FFProbeConfiguration
import com.noctuai.standalone.service.config.RetryableError
import com.noctuai.standalone.service.exception.InvalidRTSPStreamException
import com.noctuai.standalone.service.service.ProcessExecutionService
import com.noctuai.standalone.service.utils.LINUX_TEST_PROBE_RTSP_COMMAND
import com.noctuai.standalone.service.utils.TEST_FF_PROBE_TIMEOUT
import com.noctuai.standalone.service.utils.TEST_PROBE_RTSP_COMMAND
import com.noctuai.standalone.service.utils.TEST_RTSP_STREAM_URL
import com.noctuai.standalone.service.utils.createTestObjectMapper
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.springframework.core.io.ClassPathResource

private const val SUCCESSFUL_VERIFICATION_FILE_PATH = "successful_rtsp_stream_verification_output.json"

private const val UNSUCCESSFUL_VERIFICATION_FILE_PATH = "unsuccessful_rtsp_stream_verification_output.json"

class RTSPStreamVerificationServiceTest {
    private val ffProbeConfiguration: FFProbeConfiguration = mockk(relaxed = true)
    private val objectMapper = createTestObjectMapper()
    private fun getTestedService() = RTSPStreamVerificationService(ffProbeConfiguration, objectMapper)

    private val successfulOutput = readStringFromFile(SUCCESSFUL_VERIFICATION_FILE_PATH)
    private val unsuccessfulOutput = readStringFromFile(UNSUCCESSFUL_VERIFICATION_FILE_PATH)

    @BeforeEach
    fun setUp() {
        mockkObject(ProcessExecutionService)
        every { ffProbeConfiguration.timeoutMicroseconds } returns TEST_FF_PROBE_TIMEOUT
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should throw exception on error code present`() = runTest {
        // Given
        val tested = getTestedService()
        every { ProcessExecutionService.executeCommand(TEST_PROBE_RTSP_COMMAND) } returns unsuccessfulOutput
        every { ProcessExecutionService.executeCommand(LINUX_TEST_PROBE_RTSP_COMMAND) } returns unsuccessfulOutput

        // Expect
        assertThrows<InvalidRTSPStreamException> { tested.verifyRTSPStream(TEST_RTSP_STREAM_URL) }
    }

    @Test
    fun `should verify RTSP stream successfully`() = runTest {
        // Given
        val tested = getTestedService()
        every { ProcessExecutionService.executeCommand(TEST_PROBE_RTSP_COMMAND) } returns successfulOutput
        every { ProcessExecutionService.executeCommand(LINUX_TEST_PROBE_RTSP_COMMAND) } returns successfulOutput

        // Expect
        assertDoesNotThrow { tested.verifyRTSPStream(TEST_RTSP_STREAM_URL) }
    }

    @Test
    fun `should perform configured number of retries for given error code`() = runTest {
        // Given
        val retriedErrorCode = objectMapper.readTree(unsuccessfulOutput)["error"]!!["code"]!!.asText()
        val numberOfRetries = 4
        every { ffProbeConfiguration.retryableErrors } returns listOf(RetryableError(retriedErrorCode, numberOfRetries))
        val tested = getTestedService()

        val mockedFFProbeResults = List(numberOfRetries) { unsuccessfulOutput } + successfulOutput
        every { ProcessExecutionService.executeCommand(TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults
        every { ProcessExecutionService.executeCommand(LINUX_TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults

        // Expect
        assertDoesNotThrow { tested.verifyRTSPStream(TEST_RTSP_STREAM_URL) }
        verify(exactly = numberOfRetries + 1) { ProcessExecutionService.executeCommand(any()) }
    }

    @Test
    fun `should throw exception after failing configured number of retries for given error code`() = runTest {
        // Given
        val retriedErrorCode = objectMapper.readTree(unsuccessfulOutput)["error"]!!["code"]!!.asText()
        val numberOfRetries = 5
        every { ffProbeConfiguration.retryableErrors } returns listOf(RetryableError(retriedErrorCode, numberOfRetries))
        val tested = getTestedService()

        val mockedFFProbeResults = List(numberOfRetries + 1) { unsuccessfulOutput }
        every { ProcessExecutionService.executeCommand(TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults
        every { ProcessExecutionService.executeCommand(LINUX_TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults

        // Expect
        assertThrows<InvalidRTSPStreamException> { tested.verifyRTSPStream(TEST_RTSP_STREAM_URL) }
        verify(exactly = numberOfRetries + 1) { ProcessExecutionService.executeCommand(any()) }
    }

    @Test
    fun `should stop performing retries for given error code when verification succeeds`() = runTest {
        // Given
        val retriedErrorCode = objectMapper.readTree(unsuccessfulOutput)["error"]!!["code"]!!.asText()
        val possibleNumberOfRetries = 15
        val numberOfRetriesForSuccess = 3
        every { ffProbeConfiguration.retryableErrors } returns listOf(
            RetryableError(retriedErrorCode, possibleNumberOfRetries)
        )
        val tested = getTestedService()

        val mockedFFProbeResults = List(numberOfRetriesForSuccess) { unsuccessfulOutput } + successfulOutput
        every { ProcessExecutionService.executeCommand(TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults
        every { ProcessExecutionService.executeCommand(LINUX_TEST_PROBE_RTSP_COMMAND) } returnsMany mockedFFProbeResults

        // Expect
        assertDoesNotThrow { tested.verifyRTSPStream(TEST_RTSP_STREAM_URL) }
        verify(exactly = numberOfRetriesForSuccess + 1) { ProcessExecutionService.executeCommand(any()) }
    }

    private fun readStringFromFile(path: String) = ClassPathResource(path).file.readText()
}
