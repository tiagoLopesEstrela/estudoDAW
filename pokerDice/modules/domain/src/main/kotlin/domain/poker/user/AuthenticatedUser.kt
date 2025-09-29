package domain.poker.user

class AuthenticatedUser(
    val user: User,
    val token: String,
)