package pokerHttp.controllers
import UsersService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.concurrent.TimeUnit

@RestController
class UsersController(
    private val userService: UsersService,
    private val chatService: ChatService,
) {
    companion object {
        private val log = LoggerFactory.getLogger(UsersController::class.java)
    }

    @PostMapping(Uris.Users.REGISTER)
    fun register(
        @RequestBody input: UserRegisterInputModel,
    ): ResponseEntity<*> {
        val res = userService.register(input.username, input.password, input.inviteCode)
        return when (res) {
            is Success ->
                ResponseEntity
                    .status(201)
                    .header(
                        "Location",
                        Uris.Users.LOGIN,
                    ).build<Unit>()

            is Failure ->
                when (res.value) {
                    UserRegisterError.InsecurePassword -> Problem.response(400, Problem.insecurePassword)
                    UserRegisterError.UserAlreadyExists -> Problem.response(400, Problem.userAlreadyExists)
                    UserRegisterError.InvitationDontExist -> Problem.response(400, Problem.invitationDontExist)
                    UserRegisterError.InvitationExpired -> Problem.response(400, Problem.invitationExpired)
                    UserRegisterError.InvitationUsed -> Problem.response(400, Problem.invitationUsed)
                }
        }
    }

    @GetMapping(Uris.Users.LISTEN)
    fun listen(authenticatedUser: AuthenticatedUser): SseEmitter {
        val sseEmitter = SseEmitter(TimeUnit.HOURS.toMillis(1))
        chatService.addEventEmitter(
            SseEmitterBasedEventEmitter(
                sseEmitter,
            ),
            authenticatedUser.user.id,
        )
        return sseEmitter
    }

    @PostMapping(Uris.Users.LOGIN)
    fun login(
        @RequestBody input: UserLoginInputModel,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.username, input.password)
        return when (res) {
            is Success ->
                ResponseEntity
                    .status(200)
                    .body(UserLoginOutputModel(res.value.tokenValue))

            is Failure ->
                when (res.value) {
                    TokenCreationError.UserOrPasswordAreInvalid ->
                        Problem.response(400, Problem.userOrPasswordAreInvalid)
                }
        }
    }

    @PostMapping(Uris.Users.LOGOUT)
    fun logout(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<*> {
        val res = userService.deleteToken(userAuthenticatedUser.user.id)
        val listener = chatService.getListener(userAuthenticatedUser.user.id)
        chatService.logout(listener!!)
        return ResponseEntity
            .status(200)
            .body(LogoutOutputModel(res.value))
    }

    @PostMapping(Uris.Users.INVITE)
    fun appInvite(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<*> {
        val res = userService.createAppInvite(userAuthenticatedUser.user.id)
        return when (res) {
            is Success ->
                ResponseEntity
                    .status(201)
                    .body(InviteAppOutputModel(res.value))

            is Failure ->
                Problem.response(400, Problem.inviteCreationError)
        }
    }

    @GetMapping(Uris.Users.GET_CHANNELS)
    fun channels(
        userAuthenticatedUser: AuthenticatedUser,
        @RequestParam(required = false) limit: Int?,
        @RequestParam(required = false) offset: Int?,
    ): ResponseEntity<*> {
        val res = userService.channelsByUser(userAuthenticatedUser.user.id, limit, offset)
        val channels =
            res.channels.map {
                ChannelOutputModel(it.id, it.name, it.isPublic, it.adminId)
            }
        return ResponseEntity.status(200).body(ChannelsByUserOutputModel(channels))
    }

    @GetMapping(Uris.Users.INVITED_CHANNELS)
    fun invitedChannels(
        userAuthenticatedUser: AuthenticatedUser,
        @RequestParam(required = false) limit: Int?,
        @RequestParam(required = false) offset: Int?,
    ): ResponseEntity<*> {
        val channels = userService.getInvitedChannels(userAuthenticatedUser.user.id, limit, offset)
        val response =
            channels.invitedChannels.map {
                InvitedChannelsHandle(it.channelId, it.channelName, it.inviterName)
            }
        return ResponseEntity.status(200).body(InvitedChannelsOutputModel(response))
    }
}
