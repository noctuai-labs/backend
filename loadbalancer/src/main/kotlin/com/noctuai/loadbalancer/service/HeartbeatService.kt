package com.noctuai.loadbalancer.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.loadbalancer.config.HeartbeatConfig
import com.noctuai.loadbalancer.exceptions.VPABoxNotFoundException
import com.noctuai.loadbalancer.kafka.model.KafkaVPABoxStart
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.util.Timer
import java.util.TimerTask
import java.util.UUID

private const val POISON_PILL_MESSAGE_BACKEND_INITIALIZATION = "Backend initialization"
private const val POISON_PILL_MESSAGE_NO_HEARTBEAT = "VPA box did not send heartbeat in %d ms"

@Service
class HeartbeatService(
    private val vpaBoxService: VPABoxService,
    private val heartbeatConfig: HeartbeatConfig
) {
    private val logger = KotlinLogging.logger { }
    val heartbeatTimers = mutableMapOf<UUID, Timer>()
    val toKillTimer = mutableMapOf<UUID, Timer>()

    init {
        killAllVpaBoxesOnStartup()
    }

    fun processHeartbeatMessage(vpaBoxId: UUID) {
        resetTimer(vpaBoxId)
    }

    fun processStartMessage(message: KafkaVPABoxStart) {
        if (toKillTimer[message.appId] != null) {
            logger.info { "Removing to delete status for app [ ${message.appId} ] - it is finally registered" }
            toKillTimer[message.appId]?.cancel()
            toKillTimer.remove(message.appId)
        }
        when (message.state) {
            VPABoxStatus.INITIALIZING -> createService(message)
            VPABoxStatus.READY -> {
                if (heartbeatTimers[message.appId] == null) {
                    createService(message)
                }
                vpaBoxService.startVPABox(message.appId)
            }
        }
    }

    private fun createService(message: KafkaVPABoxStart) {
        logger.info { "Registering new VPA Box with id [ ${message.appId} ]" }
        vpaBoxService.registerVPABox(
            vpaBoxId = message.appId,
            capability = message.maxStreams,
            availableAnalytics = message.analytics ?: AnalyticsType.entries,
            computeType = message.compute,
            status = message.state
        )
        heartbeatTimers[message.appId] = startTimer(message.appId)
    }

    private fun startTimer(vpaBoxId: UUID): Timer {
        return Timer().apply {
            schedule(
                object : TimerTask() {
                    override fun run() {
                        logger.warn { "VPA Box with id [ $vpaBoxId ] did not send health message - deleting!" }
                        deleteService(
                            vpaBoxId = vpaBoxId,
                            reason = POISON_PILL_MESSAGE_NO_HEARTBEAT.format(heartbeatConfig.maxPingTimeoutMs)
                        )
                    }
                },
                heartbeatConfig.maxPingTimeoutMs
            )
        }
    }

    private fun killAllVpaBoxesOnStartup() {
        vpaBoxService.getAll().forEach {
            vpaBoxService.removeVPABox(
                vpaBoxId = it.id,
                reason = POISON_PILL_MESSAGE_BACKEND_INITIALIZATION
            )
        }
    }

    private fun resetTimer(vpaBoxId: UUID) {
        logger.debug { "Resetting timeout for health message for VPA Box with id [ $vpaBoxId ]" }
        if (heartbeatTimers[vpaBoxId] != null) {
            heartbeatTimers[vpaBoxId]?.cancel()
            heartbeatTimers[vpaBoxId] = startTimer(vpaBoxId)
        } else if (toKillTimer[vpaBoxId] == null) {
            logger.warn { "[ $vpaBoxId ] sending heartbeat message without registering - removing if not registered soon" }
            toKillTimer[vpaBoxId] = startTimer(vpaBoxId)
        }
    }

    private fun deleteService(vpaBoxId: UUID, reason: String) {
        try {
            vpaBoxService.removeVPABox(vpaBoxId, reason)
        } catch (e: VPABoxNotFoundException) {
            logger.warn { "Box with id [ $vpaBoxId ] not found in database" }
        }
        heartbeatTimers.remove(vpaBoxId)
        toKillTimer.remove(vpaBoxId)
    }
}
