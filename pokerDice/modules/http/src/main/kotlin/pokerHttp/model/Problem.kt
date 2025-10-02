package pokerHttp.model

import org.springframework.http.ResponseEntity
import java.net.URI

class Problem(
    typeUri: URI,
) {
    val type = typeUri.toASCIIString()

    companion object {
        const val MEDIA_TYPE = "application/problem+json"
        private const val BASE_URL = "https://github.com/isel-leic-daw/2024-daw-leic51d-g06-1/tree/main/docs/problems/"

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
        val channelAlreadyExists = Problem(URI("${BASE_URL}channel-exist"))
        val noChannelsFound = Problem(URI("${BASE_URL}channel-not-found"))
        val userNotAuthorized = Problem(URI("${BASE_URL}user-not-authorized"))
        val userNotInvited = Problem(URI("${BASE_URL}user-not-invited"))
        val inviteExpired = Problem(URI("${BASE_URL}invite-expired"))
        val invalidMessage = Problem(URI("${BASE_URL}invalid-message"))
        val inviteNotFound = Problem(URI("${BASE_URL}invite-not-found"))
        val userNotInChannel = Problem(URI("${BASE_URL}user-not-in-channel"))
        val userAlreadyInThisChannel = Problem(URI("${BASE_URL}user-already-in-this-channel"))
        val noUpdateProvided = Problem(URI("${BASE_URL}no-update-provided"))
        val lobbyIsFull= Problem(URI("${BASE_URL}server-is-full"))
    }
}
