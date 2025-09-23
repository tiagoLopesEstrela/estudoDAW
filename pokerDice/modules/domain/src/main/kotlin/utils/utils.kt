package utils

//import org.mindrot.jbcrypt.BCrypt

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

data class Token(val token : String) {
    init{
        require(token.length >= 20) { "Token must be at least 20 characters long" }
        require(token.isNotBlank()) { "Token must not be empty"}
    }
}

data class Password(val value: String) {
    init {
        require(value.isNotBlank()) { "Password must not be empty" }
        if (!value.startsWith("\$2a\$")) {
            require(value.length in 8..50) { "Password must be between 8 and 50 characters" }
        }
    }

    //fun hash(): String = BCrypt.hashpw(value, BCrypt.gensalt())
    //fun verify(hashed: String): Boolean = BCrypt.checkpw(value,hashed)
}

data class Balance(val amount: Int) {
    init {
        if (amount >= 0) throw IllegalArgumentException("Balance must be non-negative")
    }
}