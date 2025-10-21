package poker.model

import org.springframework.http.ResponseEntity
import java.net.URI

class Problem(
    typeUri: URI,
) {
    val type = typeUri.toASCIIString()

    companion object {
        const val MEDIA_TYPE = "application/problem+json"
        private const val BASE_URL = "https://github.com/isel-leic-daw/2025-daw-leic53d-leic53d-02/tree/main/docs/problems/"

        fun response(
            status: Int,
            problem: Problem,
        ) = ResponseEntity
            .status(status)
            .header("Content-Type", MEDIA_TYPE)
            .body<Any>(problem)

        val userAlreadyInvited = Problem(URI("${BASE_URL}user-already-invited"))
        val dontHavePermission = Problem(URI("${BASE_URL}permission-denied"))
        val userNotFound = Problem(URI("${BASE_URL}user-not-found"))
        val userAlreadyExists = Problem(URI("${BASE_URL}user-already-exists"))
        val invitationDontExist = Problem(URI("${BASE_URL}invite-dont-exist"))
        val inviteCreationError = Problem(URI("${BASE_URL}invite-creation-error"))
        val invitationExpired = Problem(URI("${BASE_URL}invite-expired"))
        val invitationUsed = Problem(URI("${BASE_URL}invite-used"))
        val insecurePassword = Problem(URI("${BASE_URL}insecure-password"))
        val userOrPasswordAreInvalid = Problem(URI("${BASE_URL}user-or-password-invalid"))
        val invalidRequestContent = Problem(URI("${BASE_URL}invalid-content"))
        val lobbyAlreadyExists = Problem(URI("${BASE_URL}lobby-exist"))
        val nolobbysFound = Problem(URI("${BASE_URL}lobby-not-found"))
        val userNotAuthorized = Problem(URI("${BASE_URL}user-not-authorized"))
        val userNotInvited = Problem(URI("${BASE_URL}user-not-invited"))
        val inviteExpired = Problem(URI("${BASE_URL}invite-expired"))
        val invalidMessage = Problem(URI("${BASE_URL}invalid-message"))
        val inviteNotFound = Problem(URI("${BASE_URL}invite-not-found"))
        val userNotInLobby = Problem(URI("${BASE_URL}user-not-in-lobby"))
        val userAlreadyInThisLobby = Problem(URI("${BASE_URL}user-already-in-this-lobby"))
        val noUpdateProvided = Problem(URI("${BASE_URL}no-update-provided"))
        val lobbyIsFull = Problem(URI("${BASE_URL}lobby-is-full"))
        val matchNotFound = Problem(URI("${BASE_URL}match-not-found"))
        val roundNotFound = Problem(URI("${BASE_URL}round-not-found"))
        val notYourTurn = Problem(URI("${BASE_URL}not-your-turn"))
    }
}
