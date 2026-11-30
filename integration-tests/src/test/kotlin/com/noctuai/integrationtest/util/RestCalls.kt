package com.noctuai.integrationtest.util

import com.noctuai.auth.dto.UserLoginDTO
import com.noctuai.auth.utils.JwtTokenUtil
import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.standalone.webapp.model.AnalyticsMetadataDTO
import com.noctuai.standalone.webapp.model.SwitchAnalyticsDTO
import com.noctuai.standalone.webapp.model.SwitchAnalyticsResponseDTO
import generated.com.noctuai.standalone.webapp.model.AllStreamTagsResponse
import generated.com.noctuai.standalone.webapp.model.CreateStreamTagRequest
import generated.com.noctuai.standalone.webapp.model.NewStreamRequest
import generated.com.noctuai.standalone.webapp.model.StreamResponse
import generated.com.noctuai.standalone.webapp.model.StreamTagDetailedResponse
import generated.com.noctuai.standalone.webapp.model.StreamTagResponse
import generated.com.noctuai.standalone.webapp.model.UpdateStreamRequest
import generated.com.noctuai.standalone.webapp.model.UpdateStreamTagRequest
import io.restassured.http.ContentType
import io.restassured.module.mockmvc.kotlin.extensions.Extract
import io.restassured.module.mockmvc.kotlin.extensions.Given
import io.restassured.module.mockmvc.kotlin.extensions.Then
import io.restassured.module.mockmvc.kotlin.extensions.When
import org.springframework.http.HttpStatus
import java.util.UUID
import kotlin.reflect.KClass

object RestCalls {

    fun getStream(streamId: String): StreamResponse =
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/stream/$streamId")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun getAllStreams(): List<StreamResponse> =
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/stream")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun createStream(newStreamRequest: NewStreamRequest): StreamResponse =
        Given {
            contentType(ContentType.JSON)
            body(newStreamRequest)
        } When {
            post("/stream")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun updateStream(streamId: String, updateStreamRequest: UpdateStreamRequest): StreamResponse =
        Given {
            contentType(ContentType.JSON)
            body(updateStreamRequest)
        } When {
            patch("/stream/$streamId")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun deleteStream(streamId: String) {
        Given {
            contentType(ContentType.JSON)
        } When {
            delete("/stream/$streamId")
        } Then {
            status(HttpStatus.NO_CONTENT)
        }
    }

    fun updateAnalyticsEventingSettings(
        streamId: String,
        analyticsType: AnalyticsType,
        settings: AnalyticsEventingSettingsDTO
    ): AnalyticsEventingSettingsDTO =
        Given {
            contentType(ContentType.JSON)
            body(settings)
        } When {
            put("/stream/$streamId/analytics/${analyticsType.name}/settings")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun <T : AnalyticsDTO> updateAnalytics(
        analyticsUpdateDTO: AnalyticsUpdateDTO,
        streamId: String,
        typeToExtract: KClass<T>
    ): T = Given {
        contentType(ContentType.JSON)
        body(analyticsUpdateDTO)
    } When {
        put("/stream/$streamId/analytics")
    } Then {
        status(HttpStatus.OK)
    } Extract {
        `as`(typeToExtract.java)
    }

    inline fun <reified T : AnalyticsDTO> updateAnalytics(
        analyticsUpdateDTO: AnalyticsUpdateDTO,
        streamId: String
    ): T = Given {
        contentType(ContentType.JSON)
        body(analyticsUpdateDTO)
    } When {
        put("/stream/$streamId/analytics")
    } Then {
        status(HttpStatus.OK)
    } Extract {
        typedBody()
    }

    fun loginAndRetrieveJwtToken(loginDTO: UserLoginDTO): String =
        Given {
            contentType(ContentType.JSON)
            body(loginDTO)
        } When {
            post("/user/auth/login")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            header(JwtTokenUtil.TOKEN_HEADER)
        }

    fun switchAnalyticsState(
        streamId: String,
        analyticsType: AnalyticsType,
        newEnabled: Boolean
    ): SwitchAnalyticsResponseDTO = Given {
        contentType(ContentType.JSON)
        body(SwitchAnalyticsDTO(newEnabled))
    } When {
        patch("/stream/$streamId/analytics/$analyticsType")
    } Then {
        status(HttpStatus.OK)
    } Extract {
        typedBody()
    }

    fun getRemainingAvailableAnalytics(): AvailableAnalyticsDTO =
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/available-analytics")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun getStreamTag(tagId: UUID): StreamTagDetailedResponse =
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/tags/$tagId")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun getAllStreamTags(): AllStreamTagsResponse =
        Given {
            contentType(ContentType.JSON)
        } When {
            get("/tags")
        } Then {
            status(HttpStatus.OK)
        } Extract {
            typedBody()
        }

    fun createStreamTag(createStreamTagRequest: CreateStreamTagRequest): StreamTagResponse =
        Given {
            contentType(ContentType.JSON)
            body(createStreamTagRequest)
        } When {
            post("/tags")
        } Then {
            status(HttpStatus.CREATED)
        } Extract {
            typedBody()
        }

    fun updateStreamTag(tagId: UUID, updateStreamTagRequest: UpdateStreamTagRequest) {
        Given {
            contentType(ContentType.JSON)
            body(updateStreamTagRequest)
        } When {
            put("/tags/$tagId")
        } Then {
            status(HttpStatus.NO_CONTENT)
        }
    }

    fun deleteStreamTag(tagId: UUID) {
        Given {
            contentType(ContentType.JSON)
        } When {
            delete("/tags/$tagId")
        } Then {
            status(HttpStatus.NO_CONTENT)
        }
    }

    inline fun <reified T : AnalyticsMetadataDTO> getAnalyticsMetadata(
        streamId: String,
        analyticsType: AnalyticsType
    ): T = Given {
        contentType(ContentType.JSON)
    } When {
        get("/stream/$streamId/analytics/$analyticsType/metadata")
    } Then {
        status(HttpStatus.OK)
    } Extract {
        typedBody()
    }
}
