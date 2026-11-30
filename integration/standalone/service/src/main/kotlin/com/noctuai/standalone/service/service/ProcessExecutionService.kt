package com.noctuai.standalone.service.service

import com.noctuai.standalone.service.model.ProcessConfiguration
import java.io.BufferedReader

private const val WINDOWS_SHELL = "cmd.exe"
private const val LINUX_SHELL = "sh"
private const val WINDOWS_OPTIONS = "/c"
private const val LINUX_OPTIONS = "-c"
private const val SYSTEM_PROPERTY_PATH = "os.name"
private const val WINDOWS_SYSTEM_PREFIX = "windows"

object ProcessExecutionService {

    private val isWindowsOS = System.getProperty(SYSTEM_PROPERTY_PATH).lowercase().startsWith(WINDOWS_SYSTEM_PREFIX)

    private val commandConfigurationOptions = if (isWindowsOS) {
        ProcessConfiguration(
            shell = WINDOWS_SHELL,
            options = WINDOWS_OPTIONS
        )
    } else {
        ProcessConfiguration(
            shell = LINUX_SHELL,
            options = LINUX_OPTIONS
        )
    }

    fun executeCommand(command: String): String {
        val processBuilder = ProcessBuilder(
            commandConfigurationOptions.shell,
            commandConfigurationOptions.options,
            command
        ).redirectErrorStream(true)
        val process = processBuilder.start()
        return process.inputReader().use(BufferedReader::readText)
    }
}
