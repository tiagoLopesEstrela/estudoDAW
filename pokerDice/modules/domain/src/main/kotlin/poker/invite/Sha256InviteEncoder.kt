package poker.invite

import java.security.MessageDigest
import java.util.Base64

class Sha256InviteEncoder : InviteEncoder {
    override fun createValidationInformation(invite: String): InviteValidationInfo =
        InviteValidationInfo(hash(invite))

    private fun hash(input: String): String {
        val messageDigest = MessageDigest.getInstance("SHA-256")
        val digest = messageDigest.digest(input.toByteArray(Charsets.UTF_8))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }
}