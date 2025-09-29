package domain.poker.Token

import domain.poker.Token.TokenValidationInfo

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInfo
}