package com.noctuai.integrationtest.util

import com.noctuai.auth.provider.ApiKeyFilter
import com.noctuai.auth.utils.JwtTokenUtil
import io.restassured.common.mapper.TypeRef
import io.restassured.module.mockmvc.specification.MockMvcRequestSpecification
import io.restassured.response.ExtractableResponse
import io.restassured.response.ValidatableResponseOptions

inline fun <reified T> ValidatableResponseOptions<*, *>.extractingBody(block: (T) -> Unit) {
    extract().`as`(object : TypeRef<T>() {}).let(block)
}

inline fun <reified T> ExtractableResponse<*>.typedBody(): T = `as`(object : TypeRef<T>() {})

fun MockMvcRequestSpecification.jwtToken(token: String): MockMvcRequestSpecification =
    header(JwtTokenUtil.TOKEN_HEADER, token)

fun MockMvcRequestSpecification.apiKey(key: String): MockMvcRequestSpecification =
    header(ApiKeyFilter.API_KEY_HEADER, key)
