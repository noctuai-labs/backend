package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitDetectionDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitValueDTO

object OccupiedBedDetectionServiceTestSources {

    fun getTelemetryOfNonOverlappingData() = TelemetryBedExitValueDTO(
        beds = listOf(
            TelemetryBedExitDetectionDTO(
                id = 899,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.16830803f, y = 0.4307314f),
                    bottomRight = TelemetryPointDTO(x = 0.28886282f, y = 0.2947012f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6499,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.20534216f, y = 0.2555012f),
                    bottomRight = TelemetryPointDTO(x = 0.21193977f, y = 0.18804398f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 9415,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.9278196f, y = 0.008425976f),
                    bottomRight = TelemetryPointDTO(x = 0.945863f, y = 0.0027795765f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7819,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.968899f, y = 0.8852534f),
                    bottomRight = TelemetryPointDTO(x = 0.9847424f, y = 0.7221903f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3375,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.94344276f, y = 0.49949118f),
                    bottomRight = TelemetryPointDTO(x = 0.96632946f, y = 0.4655772f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5340,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.84286064f, y = 0.8700172f),
                    bottomRight = TelemetryPointDTO(x = 0.867123f, y = 0.34504524f)
                ),
                detectionConfidence = 1.0f
            )
        ),
        heads = listOf(
            TelemetryBedExitDetectionDTO(
                id = 4997,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.69230646f, y = 0.34460235f),
                    bottomRight = TelemetryPointDTO(x = 0.9253234f, y = 0.29132688f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 2546,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.59265435f, y = 0.20756231f),
                    bottomRight = TelemetryPointDTO(x = 0.59348124f, y = 0.041244965f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8960,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.868982f, y = 0.45712522f),
                    bottomRight = TelemetryPointDTO(x = 0.94932544f, y = 0.45105135f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5296,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.48300144f, y = 0.5327101f),
                    bottomRight = TelemetryPointDTO(x = 0.51034915f, y = 0.4842805f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 291,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.9650394f, y = 0.356315f),
                    bottomRight = TelemetryPointDTO(x = 0.96724075f, y = 0.26722834f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8481,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.055848587f, y = 0.043825015f),
                    bottomRight = TelemetryPointDTO(x = 0.23679037f, y = 0.018033793f)
                ),
                detectionConfidence = 1.0f
            )
        ),
        people = listOf(
            TelemetryBedExitDetectionDTO(
                id = 456,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.4929488f, y = 0.14893007f),
                    bottomRight = TelemetryPointDTO(x = 0.58359706f, y = 0.046180043f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4672,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6213424f, y = 0.0051772124f),
                    bottomRight = TelemetryPointDTO(x = 0.7499187f, y = 0.0032237584f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6925,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.63218224f, y = 0.8815245f),
                    bottomRight = TelemetryPointDTO(x = 0.6424075f, y = 0.6640914f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 973,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8390584f, y = 0.0637405f),
                    bottomRight = TelemetryPointDTO(x = 0.9205948f, y = 0.057308935f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7062,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8711766f, y = 0.2682205f),
                    bottomRight = TelemetryPointDTO(x = 0.8757719f, y = 0.23492272f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7390,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.9473379f, y = 0.10467318f),
                    bottomRight = TelemetryPointDTO(x = 0.98234993f, y = 0.037921093f)
                ),
                detectionConfidence = 1.0f
            )
        )
    )

    fun getSampleBedExitTelemetry() = TelemetryBedExitValueDTO(
        beds = listOf(
            TelemetryBedExitDetectionDTO(
                id = 3151,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.1010159f, y = 0.9312827f),
                    bottomRight = TelemetryPointDTO(x = 0.460187f, y = 0.120802864f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6626,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.75517404f, y = 0.95331484f),
                    bottomRight = TelemetryPointDTO(x = 0.8707766f, y = 0.28380603f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5901,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7839652f, y = 0.58658046f),
                    bottomRight = TelemetryPointDTO(x = 0.7971883f, y = 0.015308264f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8161,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.08166391f, y = 0.41363597f),
                    bottomRight = TelemetryPointDTO(x = 0.18679304f, y = 0.03325886f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4726,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.5490177f, y = 0.14133097f),
                    bottomRight = TelemetryPointDTO(x = 0.7177212f, y = 0.08850435f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8856,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8079398f, y = 0.5392377f),
                    bottomRight = TelemetryPointDTO(x = 0.8511728f, y = 0.41171125f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8693,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.32603753f, y = 0.2538719f),
                    bottomRight = TelemetryPointDTO(x = 0.3926816f, y = 0.22781484f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6052,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.18757449f, y = 0.4276412f),
                    bottomRight = TelemetryPointDTO(x = 0.34416413f, y = 0.03545429f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4889,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.97049075f, y = 0.6908312f),
                    bottomRight = TelemetryPointDTO(x = 0.9852065f, y = 0.057117026f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7252,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.2458093f, y = 0.85799146f),
                    bottomRight = TelemetryPointDTO(x = 0.73535854f, y = 0.71286947f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6704,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.053134896f, y = 0.52039146f),
                    bottomRight = TelemetryPointDTO(x = 0.84524846f, y = 0.31257582f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6389,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.98162854f, y = 0.9174761f),
                    bottomRight = TelemetryPointDTO(x = 0.99262464f, y = 0.8376096f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5771,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.69699997f, y = 0.9111433f),
                    bottomRight = TelemetryPointDTO(x = 0.7161119f, y = 0.6609922f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 856,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7723676f, y = 0.027205417f),
                    bottomRight = TelemetryPointDTO(x = 0.8071823f, y = 0.017217036f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 995,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7898584f, y = 0.9622003f),
                    bottomRight = TelemetryPointDTO(x = 0.91302174f, y = 0.67457604f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8477,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.07270109f, y = 0.9023733f),
                    bottomRight = TelemetryPointDTO(x = 0.39894605f, y = 0.56675494f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3321,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6607411f, y = 0.22879867f),
                    bottomRight = TelemetryPointDTO(x = 0.78288823f, y = 0.1920743f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5515,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.022087226f, y = 0.8408939f),
                    bottomRight = TelemetryPointDTO(x = 0.8528328f, y = 0.12991272f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3267,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7578396f, y = 0.98745036f),
                    bottomRight = TelemetryPointDTO(x = 0.8687847f, y = 0.398276f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 398,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8478466f, y = 0.0052387803f),
                    bottomRight = TelemetryPointDTO(x = 0.90817606f, y = 0.000234583f)
                ),
                detectionConfidence = 1.0f
            )
        ),
        heads = listOf(
            TelemetryBedExitDetectionDTO(
                id = 119,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.29715446f, y = 0.8465428f),
                    bottomRight = TelemetryPointDTO(x = 0.93908477f, y = 0.015683899f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5614,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.15878709f, y = 0.78371495f),
                    bottomRight = TelemetryPointDTO(x = 0.48415437f, y = 0.2987148f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 484,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.56712383f, y = 0.5978562f),
                    bottomRight = TelemetryPointDTO(x = 0.7071508f, y = 0.052329823f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 9542,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.9672712f, y = 0.6950866f),
                    bottomRight = TelemetryPointDTO(x = 0.9740198f, y = 0.3416074f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 1988,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.25970155f, y = 0.16388461f),
                    bottomRight = TelemetryPointDTO(x = 0.6732003f, y = 0.108838156f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 884,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6029295f, y = 0.117429845f),
                    bottomRight = TelemetryPointDTO(x = 0.66986567f, y = 0.1030951f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8557,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.5303768f, y = 0.053001005f),
                    bottomRight = TelemetryPointDTO(x = 0.9796487f, y = 0.048343644f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8816,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.37891617f, y = 0.48200637f),
                    bottomRight = TelemetryPointDTO(x = 0.9455848f, y = 0.2903704f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3320,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.17575367f, y = 0.7932522f),
                    bottomRight = TelemetryPointDTO(x = 0.35071427f, y = 0.3004593f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4559,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.52238244f, y = 0.09799917f),
                    bottomRight = TelemetryPointDTO(x = 0.6920223f, y = 0.07248078f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7346,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8096999f, y = 0.7394571f),
                    bottomRight = TelemetryPointDTO(x = 0.8651146f, y = 0.45387578f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7095,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.23833832f, y = 0.14928791f),
                    bottomRight = TelemetryPointDTO(x = 0.43274242f, y = 0.058203068f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8927,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7075804f, y = 0.9443178f),
                    bottomRight = TelemetryPointDTO(x = 0.82229763f, y = 0.6210463f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6585,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.06603229f, y = 0.64370704f),
                    bottomRight = TelemetryPointDTO(x = 0.5889208f, y = 0.573459f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3368,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.17339902f, y = 0.84571624f),
                    bottomRight = TelemetryPointDTO(x = 0.4158307f, y = 0.33763877f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3869,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.10077078f, y = 0.83394223f),
                    bottomRight = TelemetryPointDTO(x = 0.71516436f, y = 0.26386568f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 7670,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.3933736f, y = 0.584689f),
                    bottomRight = TelemetryPointDTO(x = 0.773628f, y = 0.24600483f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6479,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.33707052f, y = 0.48677132f),
                    bottomRight = TelemetryPointDTO(x = 0.56930345f, y = 0.33334115f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 429,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8650622f, y = 0.55556303f),
                    bottomRight = TelemetryPointDTO(x = 0.9071177f, y = 0.22374135f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8658,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.06055107f, y = 0.24950746f),
                    bottomRight = TelemetryPointDTO(x = 0.4732062f, y = 0.10398115f)
                ),
                detectionConfidence = 1.0f
            )
        ),
        people = listOf(
            TelemetryBedExitDetectionDTO(
                id = 934,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6443447f, y = 0.8112321f),
                    bottomRight = TelemetryPointDTO(x = 0.94125265f, y = 0.48916528f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4546,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.077751815f, y = 0.28504893f),
                    bottomRight = TelemetryPointDTO(x = 0.34002668f, y = 0.23773947f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 4273,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.49762273f, y = 0.6441469f),
                    bottomRight = TelemetryPointDTO(x = 0.70758075f, y = 0.041613795f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3093,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.84111f, y = 0.08438668f),
                    bottomRight = TelemetryPointDTO(x = 0.9977778f, y = 0.061048057f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 5598,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.11016815f, y = 0.11552477f),
                    bottomRight = TelemetryPointDTO(x = 0.60333806f, y = 0.032006588f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 9860,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.32890078f, y = 0.13355464f),
                    bottomRight = TelemetryPointDTO(x = 0.9005315f, y = 0.123127125f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 1394,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.54807746f, y = 0.8008665f),
                    bottomRight = TelemetryPointDTO(x = 0.9423509f, y = 0.05232781f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8550,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6947938f, y = 0.050696317f),
                    bottomRight = TelemetryPointDTO(x = 0.889754f, y = 0.042981494f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8363,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6098305f, y = 0.7003133f),
                    bottomRight = TelemetryPointDTO(x = 0.61135197f, y = 0.18987735f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 2535,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.7283911f, y = 0.5747834f),
                    bottomRight = TelemetryPointDTO(x = 0.7731839f, y = 0.3315069f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3465,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.8819332f, y = 0.96701837f),
                    bottomRight = TelemetryPointDTO(x = 0.92865705f, y = 0.21970698f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 9704,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.84987897f, y = 0.96757025f),
                    bottomRight = TelemetryPointDTO(x = 0.99826115f, y = 0.33193138f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 1152,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.11991735f, y = 0.47825113f),
                    bottomRight = TelemetryPointDTO(x = 0.8878301f, y = 0.12248325f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 741,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.22127868f, y = 0.9188438f),
                    bottomRight = TelemetryPointDTO(x = 0.9480111f, y = 0.78143567f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3909,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.17343412f, y = 0.06504201f),
                    bottomRight = TelemetryPointDTO(x = 0.6421575f, y = 0.010834598f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 268,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.6331446f, y = 0.49981612f),
                    bottomRight = TelemetryPointDTO(x = 0.8794419f, y = 0.205446f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 706,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.75746316f, y = 0.9313169f),
                    bottomRight = TelemetryPointDTO(x = 0.93187207f, y = 0.07793f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 8425,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.18544507f, y = 0.36404517f),
                    bottomRight = TelemetryPointDTO(x = 0.7275526f, y = 0.31556213f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 3689,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.5932194f, y = 0.7922162f),
                    bottomRight = TelemetryPointDTO(x = 0.9554037f, y = 0.7468522f)
                ),
                detectionConfidence = 1.0f
            ),
            TelemetryBedExitDetectionDTO(
                id = 6508,
                bbox = TelemetryBoundingBoxDTO(
                    topLeft = TelemetryPointDTO(x = 0.625596f, y = 0.6144833f),
                    bottomRight = TelemetryPointDTO(x = 0.912265f, y = 0.4351037f)
                ),
                detectionConfidence = 1.0f
            )
        )
    )
}
