package domain.poker

import utils.Id

data class User(
    val uid: Id,
    val name: Name,
    val email: Email,
    val password: Password,
    val token: Token
){
}