package domain.poker.invite

interface InviteEncoder {
    fun createValidationInformation(invite: String): InviteValidationInfo
}