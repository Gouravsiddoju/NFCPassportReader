package com.yourcompany.nfcpassportreader

import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.util.Log
import java.io.IOException

class NfcPassportService {

    companion object {
        private const val TAG = "NfcPassportService"

        // APDU commands for e-Passport - fixed byte conversions
        private val SELECT_MASTER = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x0C, 0x07, 0xA0.toByte(), 0x00, 0x00, 0x02, 0x47.toByte(), 0x10, 0x01)
        private val SELECT_EF_COM = byteArrayOf(0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02, 0x01, 0x1E)
        private val SELECT_DG1 = byteArrayOf(0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02, 0x01, 0x01)
    }

    private lateinit var isoDep: IsoDep

    data class PassportData(
        val documentNumber: String = "",
        val surname: String = "",
        val givenNames: String = "",
        val nationality: String = "",
        val dateOfBirth: String = "",
        val gender: String = "",
        val dateOfExpiry: String = "",
        val personalNumber: String = "",
        val rawData: String = "",
        val status: String = ""
    )

    fun readPassportData(tag: Tag): PassportData {
        return try {
            connect(tag)

            Log.d(TAG, "Selecting master file...")
            val masterResponse = isoDep.transceive(SELECT_MASTER)
            if (!isSuccessResponse(masterResponse)) {
                return PassportData(status = "Failed to select master file. Response: ${bytesToHex(masterResponse)}")
            }

            Log.d(TAG, "Selecting EF.COM...")
            val efComResponse = isoDep.transceive(SELECT_EF_COM)
            if (!isSuccessResponse(efComResponse)) {
                return PassportData(status = "Failed to select EF.COM. Response: ${bytesToHex(efComResponse)}")
            }

            Log.d(TAG, "Selecting DG1...")
            val dg1Response = isoDep.transceive(SELECT_DG1)
            if (!isSuccessResponse(dg1Response)) {
                return PassportData(status = "Failed to select DG1. Response: ${bytesToHex(dg1Response)}")
            }

            Log.d(TAG, "Reading binary data...")
            val readCommand = byteArrayOf(0x00, 0xB0.toByte(), 0x00, 0x00, 0x00)
            val dataResponse = isoDep.transceive(readCommand)

            if (isSuccessResponse(dataResponse)) {
                val hexData = bytesToHex(dataResponse)
                Log.d(TAG, "Raw data received: $hexData")

                PassportData(
                    documentNumber = extractDocumentNumber(hexData),
                    rawData = hexData,
                    status = "Success: Data read from chip"
                )
            } else {
                PassportData(status = "Failed to read data. Response: ${bytesToHex(dataResponse)}")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error reading passport: ${e.message}", e)
            PassportData(status = "Error: ${e.message ?: "Unknown error"}")
        } finally {
            try {
                disconnect()
            } catch (e: Exception) {
                Log.e(TAG, "Error during disconnect: ${e.message}")
            }
        }
    }

    private fun connect(tag: Tag) {
        isoDep = IsoDep.get(tag)
        isoDep.connect()
        isoDep.timeout = 30000
        Log.d(TAG, "Connected to NFC tag. Max transceive length: ${isoDep.maxTransceiveLength}")
    }

    private fun disconnect() {
        try {
            isoDep.close()
            Log.d(TAG, "Disconnected from NFC tag")
        } catch (e: IOException) {
            Log.e(TAG, "Error closing connection: ${e.message}")
        }
    }

    private fun isSuccessResponse(response: ByteArray): Boolean {
        if (response.size < 2) return false
        val sw1 = response[response.size - 2].toInt() and 0xFF
        val sw2 = response[response.size - 1].toInt() and 0xFF
        return sw1 == 0x90 && sw2 == 0x00
    }

    private fun extractDocumentNumber(hexData: String): String {
        // Very basic extraction - in real implementation, you'd parse ASN.1 structure
        return if (hexData.length > 20) {
            "CHIP-${hexData.substring(0, 8)}"
        } else {
            "Unknown"
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        val hexChars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = "0123456789ABCDEF"[v ushr 4]
            hexChars[i * 2 + 1] = "0123456789ABCDEF"[v and 0x0F]
        }
        return String(hexChars)
    }

    fun isNfcSupported(): Boolean {
        return true
    }
}