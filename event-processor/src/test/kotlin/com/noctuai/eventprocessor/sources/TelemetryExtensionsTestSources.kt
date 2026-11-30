package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.params.provider.Arguments.arguments

object TelemetryExtensionsTestSources {
    fun areaSource() = listOf(
        AreaSource(
            topLeft = 0.3546861f to 0.19514768f,
            bottomRight = 0.56119806f to 0.04978147f,
            expectedArea = 0.030019859f
        ),
        AreaSource(
            topLeft = 0.46730283f to 0.7956531f,
            bottomRight = 0.8972505f to 0.16057965f,
            expectedArea = 0.2730483f
        ),
        AreaSource(
            topLeft = 0.45734337f to 0.40704006f,
            bottomRight = 0.7719268f to 0.04381042f,
            expectedArea = 0.11426603f
        ),
        AreaSource(
            topLeft = 0.57265323f to 0.82382345f,
            bottomRight = 0.871475f to 0.5483868f,
            expectedArea = 0.08230646f
        ),
        AreaSource(
            topLeft = 0.77843565f to 0.19059204f,
            bottomRight = 0.8844956f to 0.1509344f,
            expectedArea = 0.004206088f
        ),
        AreaSource(
            topLeft = 0.9947526f to 0.5295626f,
            bottomRight = 0.9975757f to 0.38013235f,
            expectedArea = 0.00042185868f
        ),
        AreaSource(
            topLeft = 0.51962936f to 0.7653727f,
            bottomRight = 0.58884335f to 0.18692328f,
            expectedArea = 0.04003679f
        ),
        AreaSource(
            topLeft = 0.7145344f to 0.8506282f,
            bottomRight = 0.9600832f to 0.41309685f,
            expectedArea = 0.10743529f
        ),
        AreaSource(
            topLeft = 0.28252652f to 0.6006366f,
            bottomRight = 0.7288403f to 0.3838763f,
            expectedArea = 0.09674311f
        ),
        AreaSource(
            topLeft = 0.59934014f to 0.35403416f,
            bottomRight = 0.7537067f to 0.23355463f,
            expectedArea = 0.018598009f
        )
    ).map {
        arguments(
            named(
                "topLeft: ${it.topLeft}, bottomRight: ${it.bottomRight}",
                TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = it.topLeft.first, y = it.topLeft.second),
                    bottomRight = TelemetryPointDTO(x = it.bottomRight.first, y = it.bottomRight.second)
                )
            ),
            named("expectedArea: ${it.expectedArea}", it.expectedArea)
        )
    }

    fun bottomCenterSource() = listOf(
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.19f, y = 0.59f),
                bottomRight = TelemetryPointDTO(x = 0.63f, y = 0.04f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.41f, y = 0.04f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.53f, y = 0.24f),
                bottomRight = TelemetryPointDTO(x = 0.94f, y = 0.02f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.735f, y = 0.02f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.74f, y = 0.71f),
                bottomRight = TelemetryPointDTO(x = 0.91f, y = 0.28f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.825f, y = 0.28f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.42f, y = 0.24f),
                bottomRight = TelemetryPointDTO(x = 0.94f, y = 0.23f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.68f, y = 0.23f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.71f, y = 0.45f),
                bottomRight = TelemetryPointDTO(x = 0.91f, y = 0.1f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.81f, y = 0.1f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.55f, y = 0.55f),
                bottomRight = TelemetryPointDTO(x = 0.74f, y = 0.17f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.645f, y = 0.17f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.8f, y = 0.72f),
                bottomRight = TelemetryPointDTO(x = 0.84f, y = 0.09f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.82f, y = 0.09f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.27f, y = 0.4f),
                bottomRight = TelemetryPointDTO(x = 0.72f, y = 0.19f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.495f, y = 0.19f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.04f, y = 0.67f),
                bottomRight = TelemetryPointDTO(x = 0.41f, y = 0.46f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.225f, y = 0.46f)
        ),
        BottomCenterSource(
            boundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.81f, y = 0.72f),
                bottomRight = TelemetryPointDTO(x = 0.94f, y = 0.66f)
            ),
            expectedBottomCenter = TelemetryPointDTO(x = 0.875f, y = 0.66f)
        )
    ).map { (bbox, expectedBottomCenter) ->
        arguments(
            named("topLeft: ${bbox.topLeft}, bottomRight: ${bbox.bottomRight}", bbox),
            named("expectedBottomCenter: $expectedBottomCenter", expectedBottomCenter)
        )
    }

    fun nonOverlappingSource() = listOf(
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.6088795f,
                    y = 0.7335966f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9141992f, y = 0.68113476f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.8936179f, y = 0.5433621f),
                bottomRight = TelemetryPointDTO(x = 0.9715972f, y = 0.42618605f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.8936179f,
                    y = 0.5433621f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9715972f, y = 0.42618605f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.73776245f, y = 0.738626f),
                bottomRight = TelemetryPointDTO(x = 0.78215563f, y = 0.1062358f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.58409494f,
                    y = 0.53846645f
                ),
                bottomRight = TelemetryPointDTO(x = 0.99727f, y = 0.1379267f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.6969882f, y = 0.08011835f),
                bottomRight = TelemetryPointDTO(x = 0.879999f, y = 0.076121084f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.6969882f,
                    y = 0.08011835f
                ),
                bottomRight = TelemetryPointDTO(x = 0.879999f, y = 0.076121084f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.047310416f, y = 0.056397762f),
                bottomRight = TelemetryPointDTO(x = 0.598507f, y = 0.044291355f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.047310416f,
                    y = 0.056397762f
                ),
                bottomRight = TelemetryPointDTO(x = 0.598507f, y = 0.044291355f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.8683259f, y = 0.2789281f),
                bottomRight = TelemetryPointDTO(x = 0.888982f, y = 0.23575121f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.8683259f,
                    y = 0.2789281f
                ),
                bottomRight = TelemetryPointDTO(x = 0.888982f, y = 0.23575121f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.5194163f, y = 0.30274191f),
                bottomRight = TelemetryPointDTO(x = 0.5631848f, y = 0.0077381763f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.5194163f,
                    y = 0.30274191f
                ),
                bottomRight = TelemetryPointDTO(x = 0.5631848f, y = 0.0077381763f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.20053074f, y = 0.38100272f),
                bottomRight = TelemetryPointDTO(x = 0.38187796f, y = 0.2107768f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.5339404f,
                    y = 0.62378377f
                ),
                bottomRight = TelemetryPointDTO(x = 0.7063119f, y = 0.11055263f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.8412406f, y = 0.054703817f),
                bottomRight = TelemetryPointDTO(x = 0.88417226f, y = 0.035137795f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.8412406f,
                    y = 0.054703817f
                ),
                bottomRight = TelemetryPointDTO(x = 0.88417226f, y = 0.035137795f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.108164616f, y = 0.41104358f),
                bottomRight = TelemetryPointDTO(x = 0.60930586f, y = 0.09315465f)
            )
        ),
        NonOverlappingAreaSource(
            first = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.13390888f,
                    y = 0.7687711f
                ),
                bottomRight = TelemetryPointDTO(x = 0.79974186f, y = 0.07534641f)
            ),
            second = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.6541064f, y = 0.049818087f),
                bottomRight = TelemetryPointDTO(x = 0.9057687f, y = 0.026595265f)
            )
        )
    ).map {
        arguments(
            named("first: ${it.first.simpleString()}", it.first),
            named("second: ${it.second.simpleString()}", it.second)
        )
    }

    fun overlappingSource() = listOf(
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.3021659f,
                    y = 0.59198904f
                ),
                bottomRight = TelemetryPointDTO(x = 0.50472236f, y = 0.07215775f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.13079025f,
                    y = 0.58483845f
                ),
                bottomRight = TelemetryPointDTO(x = 0.57220834f, y = 0.0056816926f)
            ),
            expectedArea = 0.10384679f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.80574435f,
                    y = 0.9621928f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9973453f, y = 0.43065193f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.90219575f, y = 0.7273267f),
                bottomRight = TelemetryPointDTO(x = 0.9697536f, y = 0.49240762f)
            ),
            expectedArea = 0.015870633f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.30549172f,
                    y = 0.2985356f
                ),
                bottomRight = TelemetryPointDTO(x = 0.8475187f, y = 0.23357868f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.43866286f,
                    y = 0.34090698f
                ),
                bottomRight = TelemetryPointDTO(x = 0.87162924f, y = 0.25245443f)
            ),
            expectedArea = 0.01884055f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.8362967f,
                    y = 0.24784483f
                ),
                bottomRight = TelemetryPointDTO(x = 0.99987245f, y = 0.1576005f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.99005145f,
                    y = 0.22309618f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9979457f, y = 0.19618684f)
            ),
            expectedArea = 0.00021242978f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.9574753f,
                    y = 0.58803177f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9682208f, y = 0.12484651f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.8374216f, y = 0.34718353f),
                bottomRight = TelemetryPointDTO(x = 0.9858292f, y = 0.011169287f)
            ),
            expectedArea = 0.0023891148f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.8374216f,
                    y = 0.34718353f
                ),
                bottomRight = TelemetryPointDTO(x = 0.9858292f, y = 0.011169287f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.9535706f, y = 0.2250133f),
                bottomRight = TelemetryPointDTO(x = 0.97032815f, y = 0.19701213f)
            ),
            expectedArea = 0.00046923102f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.24970713f,
                    y = 0.46583346f
                ),
                bottomRight = TelemetryPointDTO(x = 0.6583528f, y = 0.35651153f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.27874893f,
                    y = 0.50593495f
                ),
                bottomRight = TelemetryPointDTO(x = 0.64136225f, y = 0.35022968f)
            ),
            expectedArea = 0.039641585f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.106175065f,
                    y = 0.84976983f
                ),
                bottomRight = TelemetryPointDTO(x = 0.985806f, y = 0.6400881f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.21161279f, y = 0.739558f),
                bottomRight = TelemetryPointDTO(x = 0.82300055f, y = 0.39683586f)
            ),
            expectedArea = 0.060814675f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.7802735f,
                    y = 0.07620427f
                ),
                bottomRight = TelemetryPointDTO(x = 0.8561963f, y = 0.034146562f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.79248375f, y = 0.6196995f),
                bottomRight = TelemetryPointDTO(x = 0.982908f, y = 0.060728423f)
            ),
            expectedArea = 0.0009860054f
        ),
        OverlappingAreaSource(
            firstBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(
                    x = 0.79248375f,
                    y = 0.6196995f
                ),
                bottomRight = TelemetryPointDTO(x = 0.982908f, y = 0.060728423f)
            ),
            secondBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(x = 0.659467f, y = 0.5646717f),
                bottomRight = TelemetryPointDTO(x = 0.93555486f, y = 0.3320705f)
            ),
            expectedArea = 0.033278514f
        )
    ).map {
        arguments(
            named("first: ${it.firstBoundingBoxDTO.simpleString()}", it.firstBoundingBoxDTO),
            named("second: ${it.secondBoundingBoxDTO.simpleString()}", it.secondBoundingBoxDTO),
            named("expected area: ${it.expectedArea}", it.expectedArea)
        )
    }

    private fun TelemetryBoundingBoxDTO.simpleString() =
        "(topLeft = ${topLeft.simpleString()}, bottomRight = ${bottomRight.simpleString()})"

    private fun TelemetryPointDTO.simpleString() = (x to y).toString()

    private data class AreaSource(
        val topLeft: Pair<Float, Float>,
        val bottomRight: Pair<Float, Float>,
        val expectedArea: Float
    )

    private data class BottomCenterSource(
        val boundingBoxDTO: TelemetryBoundingBoxDTO,
        val expectedBottomCenter: TelemetryPointDTO
    )

    private data class OverlappingAreaSource(
        val firstBoundingBoxDTO: TelemetryBoundingBoxDTO,
        val secondBoundingBoxDTO: TelemetryBoundingBoxDTO,
        val expectedArea: Float
    )

    private data class NonOverlappingAreaSource(
        val first: TelemetryBoundingBoxDTO,
        val second: TelemetryBoundingBoxDTO
    )
}
