package com.noctuai.standalone.service.utils

import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.dto.license.ClientDTO
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.dto.license.RefreshTokenDTO
import com.noctuai.commons.dto.license.response.EncryptedApplicationIdDTO
import com.noctuai.commons.dto.license.response.EncryptedRefreshTokenDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.commons.utils.collection.STREAM_URL
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.FireSmokeAnalytics
import java.time.OffsetDateTime
import java.util.UUID

const val TEST_RTSP_STREAM_URL = "rtsp://test/test"
const val TEST_FF_PROBE_TIMEOUT = 8000000L
const val TEST_PROBE_RTSP_COMMAND = "ffprobe -timeout $TEST_FF_PROBE_TIMEOUT -hide_banner -loglevel fatal " +
    "-show_error -show_format -show_streams -show_programs -show_chapters -show_private_data -print_format" +
    " json \"$TEST_RTSP_STREAM_URL\""
const val LINUX_TEST_PROBE_RTSP_COMMAND = "ffprobe -stimeout $TEST_FF_PROBE_TIMEOUT -hide_banner -loglevel fatal " +
    "-show_error -show_format -show_streams -show_programs -show_chapters -show_private_data -print_format" +
    " json \"$TEST_RTSP_STREAM_URL\""
const val TEST_STREAM_NAME = "TEST_STREAM"
const val TEST_RTSP_STREAM_USERNAME = "test_user@!name"
const val TEST_RTSP_STREAM_PASSWORD = "Speci@l!"
const val TEST_RTSP_URL_WITH_ENCODED_CREDENTIALS = "rtsp://test_user%40%21name:Speci%40l%21@test/test"
const val ENCRYPTED_REFRESH_TOKEN = "V412eRkpjUrNfn64NvOktmvwlzEMtqfsmWM1ef8bZFijZxFbbuOR4HBL0iHxcYqppX20d3wlkJ" +
    "6tRGsW1k2H9QrxDR5OcBuWkDP1ZL/C+UGRzzfaY+A0pYLbYhQwJjEg27p1xy5r1vyxZvD3u/B/MXuJwss0WPEwPrepAAcIzqPzHjXQpPc7" +
    "t7omAKk9hq2vpEOI4XJ8u808+pkdWI6LO79WLyP2u7IDYthaxYoHUJutbP6qygqPPd8/V2njoWMJGAcjxMd0RV1IuCeVpNVcosKLS3f+UVS" +
    "h75Gi2fUuCQil1olaAW9Gchd7ji+fOzd2M39rkFIucYM8QHffzynDslPGFM8LAXLU/3YUIdawAWJbkNqZGSvBRLmDANYzQ/NJAican9RKHx" +
    "a0i5313NE5Oe1e+4bODxd7zDhQshLBm7udUlnxNRiF4gxIhUahYc9F8JO1ogRw264b0I94bzPH6pQhf4ObWMPUo3W7CL6HP9lW5pn72MsqJ" +
    "2DjC+NlwYQvukb6vCigJUXB5WdN8OUTnOyfxV3RLEfyFDmwYrTmES/oxKbRbYDA/ydmIyqSMXXYj382y84VxhBZZxTIYlTeoA"
const val ENCRYPTED_SYMMETRIC_KEY = "ckmAs/kZLkHjt6HCtpjRp7psdNZ2IZvG1lDEUykfdZFzsPf9I3QQ2/PlsBINZKgBCkGIV7B" +
    "7k3SqCpuLy2rn+SqfSo2OJwSJTLnEau/daFno+lYZV9z/oi7t9PTnLiQyuXQPtXTNBh/PRWsl/Lk5Jzcu6VPoU6aC0KM2Py6xCZWrKE4" +
    "XPV9XOns9Wn1M+7X3iD+jtQcKlipqqHhZEY79cEnPeW1S2QeEM5hc98d3GnJ/5JzLqWCKmet9Y+ndteJtz73OMHCZayDLr8Cy47zdxHC" +
    "i93ys/fwgHCvhzahRW0MBM/tuqq07P1KIEJWGrdrjq0P2P9Dipq+8Z8kDzFwgRw"
const val TOKEN_INITIALIZATION_VECTOR = "svwSY2woUY1Q5j5yTupoLw"
const val ENCRYPTED_APP_ID = "2erWAiAF3FTbCCCHl1z3PDKeX1Fd9rTQrpUk3a0YNd/jVRWKb1cNKvR3EC+j/vdpWj3A8OviaK" +
    "z2Hk/FEBv+Uo78s2qq+9cbCucUAv0S3YI"
const val APP_INITIALIZATION_VECTOR = "T2TmvZ2V5JdW3AOhUCIYmg"
const val TEST_PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAiDjkjrxcLtBzwv7YkTaS9uAW/m2c" +
    "uH7yn61J1Uh0TS8qcLZIjysBwfdZ5aEuZC3g7j5cQTlw67eR9v1A0Edmz5APArUfjgheSRZVrJKMoItFrZYdNz64mlr1zMhv/j+h" +
    "8qCqA9bcBu6CNxKsQKNxuSdzXv0uTLHhPL2f1+jovHp6s6j5KhN3G3JNRMe43P81apkU0L0EGzBu4Vj3FHxb3MMqNlAegmc7N+kU" +
    "9c09HKqaswpwpzEnOkoXlKQDPVK1qnGbYrMgoWiBv5nQBlviF7vmhe6G+SqA4rT73oTb4oh4M0sjjmTIM2i3yWS9nX6VtqMQ9jwVt" +
    "f/fLdhCcKAt8QIDAQAB"

const val TEST_LICENSE_KEY = "TEST_LICENSE_KEY"
val LICENSE_EXPIRE_DATE_TIME_FROM_TOKEN: OffsetDateTime = OffsetDateTime.parse("2023-02-25T15:16:27.117227700Z")

fun prepareSampleRefreshToken(
    refreshToken: String = ENCRYPTED_REFRESH_TOKEN
) = RefreshTokenApiDTO(
    encryptedRefreshToken = EncryptedRefreshTokenDTO(
        refreshToken = refreshToken,
        encryptedSymmetricKey = ENCRYPTED_SYMMETRIC_KEY,
        initializationVector = TOKEN_INITIALIZATION_VECTOR
    ),
    encryptedAppId = EncryptedApplicationIdDTO(
        encryptedAppId = ENCRYPTED_APP_ID,
        initializationVector = APP_INITIALIZATION_VECTOR
    )
)

fun prepareExpectedDecryptedToken(
    licenseExpireDateTime: OffsetDateTime = LICENSE_EXPIRE_DATE_TIME_FROM_TOKEN,
    tokenExpireDate: OffsetDateTime = OffsetDateTime.now().plusMinutes(30),
    refreshAllowedAfter: OffsetDateTime = OffsetDateTime.now().plusMinutes(29),
    licenseInfo: LicenseDTO = prepareFixedDecryptedTokenLicenseDTO(licenseExpireDateTime)
) =
    RefreshTokenDTO(
        id = "4693eb2e-49dc-494a-9bba-ac125fb22d80",
        licenseInfo = licenseInfo,
        issuedAt = OffsetDateTime.parse("2023-02-07T15:12:08.912040200Z"),
        expiresAt = tokenExpireDate,
        refreshAllowedAfterDate = refreshAllowedAfter
    )

private fun prepareFixedDecryptedTokenLicenseDTO(
    expireDateTime: OffsetDateTime,
    analyticsLicenses: List<AnalyticsLicenseDTO> = listOf(
        AnalyticsLicenseDTO(
            id = "testAnalyticId1",
            type = "FireSmoke",
            count = 5
        ),
        AnalyticsLicenseDTO(
            id = "testAnalyticId2",
            type = "FallDetection",
            count = 5
        )
    )
) = LicenseDTO(
    assignedAnalytics = analyticsLicenses,
    client = ClientDTO(
        id = "test",
        name = "testClientName"
    ),
    expireDate = expireDateTime
)

fun prepareFireAnalytics(): FireSmokeAnalytics {
    val stream = Stream(url = STREAM_URL, name = TEST_STREAM_NAME)
    return Analytics.forType(AnalyticsType.FireSmoke, stream).also { stream.analytics += it } as FireSmokeAnalytics
}

fun prepareVPABox(
    availableAnalytics: List<AnalyticsType> = AnalyticsType.entries
) = VPABox(
    id = UUID.randomUUID(),
    availableAnalytics = availableAnalytics,
    capability = 5,
    status = VPABoxStatus.READY
)
