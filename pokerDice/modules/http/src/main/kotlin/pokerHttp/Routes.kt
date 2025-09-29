package pokerHttp

object Routes{
    const val BASE = "/api"

    object User {
        const val REGISTER = "$BASE/register"
        const val LOGIN = "$BASE/login"
        const val LOGOUT = "$BASE/logout"
        const val USER = "$BASE/user"
    }

    object LOBBY {
        const val CREATEORGETALL = "$BASE/lobbies"
        const val GET = "$BASE/lobbies/{lobbyId}"
        const val JOIN = "$BASE/lobbies/{lobbyId}/join"
        const val LEAVE = "$BASE/lobbies/{lobbyId}/leave"
        const val DELETE = "$BASE/lobbies/{lobbyId}"
    }

    object MATCH {
        const val GET = "$BASE/matches/{matchId}"
        const val START = "$BASE/matches/{matchId}/start"
        const val PLAY = "$BASE/matches/{matchId}/play"
        const val RESULT = "$BASE/matches/{matchId}/result"
    }
}