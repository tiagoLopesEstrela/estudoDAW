package poker.utils

import poker.token.TokenValidationInfo
import kotlinx.datetime.Instant

data class Id(val id: Int) {
    init {
        if (id<0) throw IllegalArgumentException("Id must be non-negative")
    }
}

data class Name(val name: String) {
}

data class Description(val description: String) {
}

data class Rounds(val rounds: Int) {
    init {
        if (rounds <= 0) throw IllegalArgumentException("Rounds must be positive")
    }
}

data class ExpectedPlayers(val count: Int) {
    init {
        if (count < 2) throw IllegalArgumentException("Players count must be at least 2")
    }
}

data class Email(val value: String) {
    init { require(value.isNotBlank()) { "Email must not be empty" }
        require(value.length in 5..100) { "Email must be between 5 and 100 characters" }
        require(value.all { it.isLetterOrDigit() || it == '@' || it == '.' || it == '_' }) { "Email must contain only letters, numbers, @, ., and _" } }

}


class Token(
    val tokenValidationInfo: TokenValidationInfo,
    val userId: Int,
    val createdAt: Instant,
    val lastUsedAt: Instant,
)

data class Balance(var amount: Int) {
    init {
        if (amount >= 0) throw IllegalArgumentException("Balance must be non-negative")
    }
}