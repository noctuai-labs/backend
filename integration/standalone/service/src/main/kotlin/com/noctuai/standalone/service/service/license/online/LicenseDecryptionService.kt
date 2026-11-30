package com.noctuai.standalone.service.service.license.online

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.noctuai.commons.dto.license.RefreshTokenDTO
import com.noctuai.commons.dto.license.response.EncryptedRefreshTokenDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.security.KeyFactory
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val ASYMMETRIC_ENCRYPTION_ALGORITHM = "RSA"
private const val SYMMETRIC_ENCRYPTION_ALGORITHM = "AES/CBC/PKCS5Padding"
private const val SYMMETRIC_KEY_GENERATION_ALGORITHM = "AES"

@Service
@OnlineLicensingBean
class LicenseDecryptionService(
    private val objectMapper: ObjectMapper,
    @Value("\${application.licensing.online.decryption-public-key}") private val publicDecryptionKey: String
) {

    fun decryptRefreshToken(refreshTokenApiDTO: RefreshTokenApiDTO): RefreshTokenDTO {
        val decryptedSymmetricKey =
            createSymmetricKeyFromBytes(
                decryptWithPublicKey(refreshTokenApiDTO.encryptedRefreshToken.encryptedSymmetricKey)
            )
        return decryptTokenWithSymmetricKey(decryptedSymmetricKey, refreshTokenApiDTO.encryptedRefreshToken)
            .run(objectMapper::readValue)
    }

    private fun decryptTokenWithSymmetricKey(key: SecretKey, tokenDTO: EncryptedRefreshTokenDTO): String {
        val initParamSpec = IvParameterSpec(Base64.getDecoder().decode(tokenDTO.initializationVector))
        val decryption = Cipher.getInstance(SYMMETRIC_ENCRYPTION_ALGORITHM).apply {
            this.init(Cipher.DECRYPT_MODE, key, initParamSpec)
        }
        val tokenAsBytes = Base64.getDecoder().decode(tokenDTO.refreshToken)
        return decryption.doFinal(tokenAsBytes).decodeToString()
    }

    private fun decryptWithPublicKey(secretKey: String): ByteArray {
        val decryptionCipher = Cipher.getInstance(ASYMMETRIC_ENCRYPTION_ALGORITHM)
            .apply { init(Cipher.DECRYPT_MODE, getPublicKeyFromString(publicDecryptionKey)) }
        return decryptionCipher.doFinal(Base64.getDecoder().decode(secretKey))
    }

    private fun createSymmetricKeyFromBytes(symmetricKey: ByteArray) =
        SecretKeySpec(
            symmetricKey,
            SYMMETRIC_KEY_GENERATION_ALGORITHM
        )

    private fun getPublicKeyFromString(publicKey: String): PublicKey {
        val keyAsBytes = Base64.getDecoder().decode(publicKey)
        val publicKeySpec = X509EncodedKeySpec(keyAsBytes)
        return KeyFactory.getInstance(ASYMMETRIC_ENCRYPTION_ALGORITHM).generatePublic(publicKeySpec)
    }
}
