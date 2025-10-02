package pokerHttp.controllers
import TokenExternalInfo
import UserRegisterError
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
        val res = userService.register(input.username, input.password)
        return when (res) {
            is Either.Right<*> ->
                ResponseEntity
                    .status(201)
                    .header(
                        "Location",
                        Routes.User.LOGIN,
                    ).build<Unit>()
            is Either.Left<*> -> {
                val error = res.value as UserRegisterError
                when (error) {
                    UserRegisterError.InsecurePassword -> Problem.response(400, Problem.insecurePassword)
                    UserRegisterError.UserAlreadyExists -> Problem.response(400, Problem.userAlreadyExists)
                    UserRegisterError.InvitationDontExist -> Problem.response(400, Problem.invitationDontExist)
                    UserRegisterError.InvitationExpired -> Problem.response(400, Problem.invitationExpired)
                    UserRegisterError.InvitationUsed -> Problem.response(400, Problem.invitationUsed)
                }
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

    @GetMapping(Routes.User.PROFILE_BY_NAME)
    fun getUserByName(@PathVariable name: String): ResponseEntity<UserProfileOutputModel> {
        val user = userService.getUserByName(name)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            UserProfileOutputModel(
                id = user.id,
                name = user.name
                )
            )
    }

    @PostMapping(Routes.User.INVITE)
    fun createInvite(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<InviteOutputModel> {
        val inviteCode = userService.createInvite(userAuthenticatedUser.user.id)
        return ResponseEntity.status(201).body(InviteOutputModel(inviteCode))
    }

    @PostMapping(Routes.User.TOKEN_REFRESH)
    fun refreshToken(@RequestHeader("Authorization") authorizationHeader: String): ResponseEntity<TokenExternalInfo> {
        val oldToken = authorizationHeader.removePrefix("Bearer ").trim()
        val newTokenInfo = userService.refreshToken(oldToken)
            ?: return ResponseEntity.status(401).build() // token inválido ou expirado

        return ResponseEntity.ok(newTokenInfo)
    }

    @PostMapping(Routes.User.LOGOUT)
    fun logout(
        @RequestHeader("Authorization") authorizationHeader: String
    ): ResponseEntity<LogoutOutputModel> {
        val token = authorizationHeader.removePrefix("Bearer ").trim()
        userService.revokeToken(token)
        return ResponseEntity.ok(
            LogoutOutputModel(token = token)
        )
    }

    @GetMapping(Routes.User.PROFILE)
    fun getMyProfile(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<UserProfileOutputModel> {
        val user = userService.getUserByName(userAuthenticatedUser.user.name)
            ?: return ResponseEntity.notFound().build()
        val userProfile = UserProfileOutputModel(
            id = user.id,
            name = user.name
        )
        return ResponseEntity.ok(userProfile)
    }
}
