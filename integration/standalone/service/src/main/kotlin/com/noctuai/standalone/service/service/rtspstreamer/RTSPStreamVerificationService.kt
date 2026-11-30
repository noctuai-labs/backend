package com.noctuai.standalone.service.service.rtspstreamer

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.noctuai.standalone.service.config.FFProbeConfiguration
import com.noctuai.standalone.service.exception.InvalidRTSPStreamException
import com.noctuai.standalone.service.service.ProcessExecutionService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.delay
import org.springframework.stereotype.Service

@Service
class RTSPStreamVerificationService(
    private val ffProbeConfiguration: FFProbeConfiguration,
    private val objectMapper: ObjectMapper
) {
    private val logger = KotlinLogging.logger { }
    private val retriesPerErrorCode = ffProbeConfiguration.retryableErrors
        .associate { it.errorCode to it.numberOfRetries }
        .withDefault { 0 }

    suspend fun verifyRTSPStream(streamUrl: String) {
        logger.info { "Attempting to verify connection to rtsp stream with address: $streamUrl" }
        val ffProbeCommand = buildFFProbeCommand(streamUrl)
        var errorCode = verifyStreamWithFFProbe(ffProbeCommand)
        val numberOfRetries = if (errorCode == null) 0 else retriesPerErrorCode.getValue(errorCode)

        for (attempt in (1..<numberOfRetries + 1)) {
            logger.info { "Retrying connection verification of rtsp stream with address: $streamUrl, retry number: $attempt" }
            val retryDelay = (ffProbeConfiguration.retryDelayMin..ffProbeConfiguration.retryDelayMax).random()
            logger.info { "Command called: [ $ffProbeCommand ]" }
            delay(retryDelay)
            errorCode = verifyStreamWithFFProbe(ffProbeCommand)
            if (errorCode != null) {
                logger.warn { "Retry number: $attempt for address $streamUrl failed with errorCode $errorCode" }
            } else {
                break
            }
        }
        if (errorCode != null) {
            logger.warn { "Verification for $streamUrl failed, error code: $errorCode" }
            throw InvalidRTSPStreamException(streamUrl)
        }
        logger.info { "RTSP stream verification succeeded for stream with address: $streamUrl" }
    }

    private fun verifyStreamWithFFProbe(ffProbeCommand: String): String? {
        val processResult = ProcessExecutionService.executeCommand(ffProbeCommand)
        val jsonProbeResult = objectMapper.readTree(processResult)
        return readErrorCode(jsonProbeResult)
    }

    private fun readErrorCode(jsonOutput: JsonNode): String? = jsonOutput["error"]?.get("code")?.asText()

    private fun buildFFProbeCommand(streamUrl: String) =
        "ffprobe -timeout ${ffProbeConfiguration.timeoutMicroseconds}" +
            " -hide_banner -loglevel fatal -show_error -show_format -show_streams -show_programs -show_chapters" +
            " -show_private_data -print_format json \"$streamUrl\""
}
