package com.noctuai.integrationtest.collection

import generated.com.noctuai.standalone.webapp.model.StreamResponse

data class BasicVpaStreamData(
    val vpaStreamId: String,
    val name: String,
    val url: String
)

fun StreamResponse.toBasicVpaStreamData(restreamerUrl: String) = BasicVpaStreamData(
    vpaStreamId = vpaStreamId,
    name = name,
    url = "$restreamerUrl/$vpaStreamId"
)
