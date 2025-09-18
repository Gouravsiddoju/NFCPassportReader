package com.yourcompany.nfcpassportreader

data class PassportData(
    val mrz: String = "",
    val documentType: String = "",
    val issuingCountry: String = "",
    val surname: String = "",
    val givenNames: String = "",
    val documentNumber: String = "",
    val nationality: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val dateOfExpiry: String = "",
    val personalNumber: String = "",
    val facialImage: String = "" // Base64 encoded
) {
    fun toMap(): Map<String, String> {
        return mapOf(
            "mrz" to mrz,
            "documentType" to documentType,
            "issuingCountry" to issuingCountry,
            "surname" to surname,
            "givenNames" to givenNames,
            "documentNumber" to documentNumber,
            "nationality" to nationality,
            "dateOfBirth" to dateOfBirth,
            "gender" to gender,
            "dateOfExpiry" to dateOfExpiry,
            "personalNumber" to personalNumber,
            "facialImage" to facialImage
        )
    }
}