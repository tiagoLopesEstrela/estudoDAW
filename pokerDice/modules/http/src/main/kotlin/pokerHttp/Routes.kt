package pokerHttp

import java.net.URI

object Routes{
    const val BASE = "/api"
    const val HOME = BASE

    fun home(): URI = URI(HOME)
    object User {
        const val REGISTER = "$BASE/register"
        const val LOGIN = "$BASE/login"
        const val LOGOUT = "$BASE/logout"
        const val PROFILE = "$BASE/user"
        const val PROFILE_BY_NAME = "$BASE/user/name/{name}"
        const val TOKEN_REFRESH = "$BASE/token/refresh"
        const val INVITE = "$BASE/user/invite"
    }

    object LOBBY {
        const val CREATEORGETALL = "$BASE/lobbies"
        const val GET = "$BASE/lobbies/{lobbyId}"
        const val JOIN = "$BASE/lobbies/{lobbyId}/join"
        const val LEAVE = "$BASE/lobbies/{lobbyId}/leave"
        const val DELETE = "$BASE/lobbies/{lobbyId}"
    }

    object MATCH {
        const val GET = "$BASE/matches/{matchId}" // get match by id
        const val CREATE = "$BASE/matches/create" // create match
        const val START = "$BASE/matches/{matchId}/start" // start round
        const val PLAY = "$BASE/matches/{matchId}/play"// play turn
        const val RESULT = "$BASE/matches/{matchId}/result"// get match state
        const val END = "$BASE/matches/{matchId}/end"// end round
    }
}