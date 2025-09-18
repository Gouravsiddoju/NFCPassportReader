package com.yourcompany.nfcpassportreader

import java.security.MessageDigest
import javax.crypto.spec.SecretKeySpec

class BACKey(
    val documentNumber: String,
    val dateOfBirth: String,
    val dateOfExpiry: String
) {
    fun deriveKeys(): Pair<SecretKeySpec, SecretKeySpec> {
        val mrz = calculateMRZ()
        val kSeed = calculateKSeed(mrz)

        val kEnc = deriveKey(kSeed, byteArrayOf(0x00, 0x00, 0x00, 0x01), "ENC")
        val kMac = deriveKey(kSeed, byteArrayOf(0x00, 0x00, 0x00, 0x02), "MAC")

        return Pair(kEnc, kMac)
    }

    private fun calculateMRZ(): String {
        // Format: documentNumber + dateOfBirth + dateOfExpiry
        return documentNumber + dateOfBirth + dateOfExpiry
    }

    private fun calculateKSeed(mrz: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-1")
        val hash = digest.digest(mrz.toByteArray(Charsets.UTF_8))
        return hash.copyOfRange(0, 16)
    }

    private fun deriveKey(kSeed: ByteArray, c: ByteArray, keyType: String): SecretKeySpec {
        val d = when (keyType) {
            "ENC" -> byteArrayOf(0x00, 0x00, 0x00, 0x01)
            "MAC" -> byteArrayOf(0x00, 0x00, 0x00, 0x02)
            else -> throw IllegalArgumentException("Invalid key type")
        }

        val input = kSeed + c + d
        val digest = MessageDigest.getInstance("SHA-1")
        val keyData = digest.digest(input).copyOfRange(0, 16)

        return SecretKeySpec(keyData, "AES")
    }
}