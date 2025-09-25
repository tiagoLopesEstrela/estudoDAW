package domain.poker

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInfo
}