package poker

import java.net.URI

object Routes {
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
        const val START_MATCH = "$BASE/lobbies/{lobbyId}/start"
    }

    object MATCH {
        //const val GET = "$BASE/matches/{matchId}"
        const val CREATE = "$BASE/matches/create/{lobbyId}"
        const val START = "$BASE/matches/{matchId}/start"
        const val PLAY = "$BASE/matches/{matchId}/play"
        const val END_TURN = "$BASE/matches/{matchId}/end_turn"
        const val RESULT = "$BASE/matches/{matchId}/result"
        const val END = "$BASE/matches/{matchId}/rounds/{roundNumber}/end"
    }
}
