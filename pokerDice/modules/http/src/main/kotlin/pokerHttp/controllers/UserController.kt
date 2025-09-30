package pokerHttp.controllers
import UsersService
import com.sun.org.slf4j.internal.LoggerFactory
import domain.poker.user.AuthenticatedUser
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import pokerHttp.Routes
import pokerHttp.model.*
import utils.Either
import java.util.concurrent.TimeUnit

@RestController
class UsersController(
    private val userService: UsersService,
) {
    companion object {
        private val log = LoggerFactory.getLogger(UsersController::class.java)
    }

    @PostMapping(Routes.User.REGISTER)
    fun register(
        @RequestBody input: UserRegisterInputModel,
    ): ResponseEntity<*> {
        val res = userService.register(input.username, input.password, input.inviteCode)
        return when (res) {
            is Either.Right<*> ->
                ResponseEntity
                    .status(201)
                    .header(
                        "Location",
                        Routes.User.LOGIN,
                    ).build<Unit>()

            is Either.Left<*> ->
                when (res.value) {
                    UserRegisterError.InsecurePassword -> Problem.response(400, Problem.insecurePassword)
                    UserRegisterError.UserAlreadyExists -> Problem.response(400, Problem.userAlreadyExists)
                    UserRegisterError.InvitationDontExist -> Problem.response(400, Problem.invitationDontExist)
                    UserRegisterError.InvitationExpired -> Problem.response(400, Problem.invitationExpired)
                    UserRegisterError.InvitationUsed -> Problem.response(400, Problem.invitationUsed)
                }
        }
    }

    @PostMapping(Routes.User.LOGIN)
    fun login(
        @RequestBody input: UserLoginInputModel,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.username, input.password)
        return when (res) {
            is Either.Right ->
                ResponseEntity
                    .status(200)
                    .body(UserLoginOutputModel(res.value.tokenValue))

            is Either.Left ->
                when (res.value) {
                    TokenCreationError.UserOrPasswordAreInvalid ->
                        Problem.response(400, Problem.userOrPasswordAreInvalid)
                }
        }
    }

    @PostMapping(Routes.User.LOGOUT)
    fun logout(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<*> {
        val res = userService.revokeToken(
            token = userAuthenticatedUser.token
        )
        val listener = chatService.getListener(userAuthenticatedUser.user.id)
        chatService.logout(listener!!)
        return ResponseEntity
            .status(200)
            .body(LogoutOutputModel(res))
    }

    @PostMapping()
    fun getMe() {
        TODO("Not yet implemented")
    }

}
