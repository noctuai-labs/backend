package com.noctuai.standalone.webapp.controller

import com.noctuai.standalone.service.service.license.LicenseService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime

class LicenseControllerTest {
    private val onlineLicenseService: LicenseService = mockk()
    private val tested = LicenseController(onlineLicenseService)

    @Test
    fun `should delegate license expiration to service`() {
        // Given
        val mockedExpirationDate = OffsetDateTime.now().plusDays(100)

        every { onlineLicenseService.getLicenseExpireDateOrThrow() } returns mockedExpirationDate

        // When

        val result = tested.getLicense()

        // Then
        assertEquals(result.expirationDate, mockedExpirationDate)
        assertEquals(result.lifetime, false)
    }
}
