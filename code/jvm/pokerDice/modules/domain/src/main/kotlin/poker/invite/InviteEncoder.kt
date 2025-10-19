package poker.invite

interface InviteEncoder {
    fun createValidationInformation(invite: String): InviteValidationInfo
}
