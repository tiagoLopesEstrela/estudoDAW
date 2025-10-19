package poker.controllers
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController
import poker.Routes
import poker.TokenCreationError
import poker.TokenExternalInfo
import poker.UserError
import poker.UsersServices
import poker.model.InviteOutputModel
import poker.model.LogoutOutputModel
import poker.model.Problem
import poker.model.UserLoginInputModel
import poker.model.UserLoginOutputModel
import poker.model.UserProfileOutputModel
import poker.model.UserRegisterInputModel
import poker.user.AuthenticatedUser
import poker.utils.Either

@RestController
class UserController(
    private val userService: UsersServices,
) {
    companion object {
        private val logger = LoggerFactory.getLogger(UserController::class.java)
    }

    @PostMapping(Routes.User.REGISTER)
    fun register(
        @RequestBody input: UserRegisterInputModel,
    ): ResponseEntity<*> {
        val res = userService.register(input.name, input.password)
        return when (res) {
            is Either.Right<*> ->
                ResponseEntity
                    .status(201)
                    .header(
                        "Location",
                        Routes.User.LOGIN,
                    ).build<Unit>()
            is Either.Left<*> -> {
                val error = res.value as UserError
                when (error) {
                    UserError.InsecurePassword -> Problem.response(400, Problem.insecurePassword)
                    UserError.UserAlreadyExists -> Problem.response(400, Problem.userAlreadyExists)
                    UserError.InvitationDontExist -> Problem.response(400, Problem.invitationDontExist)
                    UserError.InvitationExpired -> Problem.response(400, Problem.invitationExpired)
                    UserError.InvitationUsed -> Problem.response(400, Problem.invitationUsed)
                }
            }
        }
    }

    @PostMapping(Routes.User.LOGIN)
    fun login(
        @RequestBody input: UserLoginInputModel,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.name, input.password)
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
    fun getUserByName(
        @PathVariable name: String,
    ): ResponseEntity<UserProfileOutputModel> {
        val user =
            userService.getUserByName(name)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            UserProfileOutputModel(
                id = user.id,
                name = user.name,
            ),
        )
    }

    @PostMapping(Routes.User.INVITE)
    fun createInvite(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<InviteOutputModel> {
        val inviteCode = userService.createInvite(userAuthenticatedUser.user.id)
        return ResponseEntity.status(201).body(InviteOutputModel(inviteCode))
    }

    @PostMapping(Routes.User.TOKEN_REFRESH)
    fun refreshToken(
        @RequestHeader("Authorization") authorizationHeader: String,
    ): ResponseEntity<TokenExternalInfo> {
        val oldToken = authorizationHeader.removePrefix("Bearer ").trim()
        val newTokenInfo =
            userService.refreshToken(oldToken)
                ?: return ResponseEntity.status(401).build()
        return ResponseEntity.ok(newTokenInfo)
    }

    @PostMapping(Routes.User.LOGOUT)
    fun logout(
        @RequestHeader("Authorization") authorizationHeader: String,
    ): ResponseEntity<LogoutOutputModel> {
        val token = authorizationHeader.removePrefix("Bearer ").trim()
        userService.revokeToken(token)
        return ResponseEntity.ok(
            LogoutOutputModel(token = token),
        )
    }

    @GetMapping(Routes.User.PROFILE)
    fun getMyProfile(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<UserProfileOutputModel> {
        val user =
            userService.getUserByName(userAuthenticatedUser.user.name)
                ?: return ResponseEntity.notFound().build()
        val userProfile = UserProfileOutputModel(id = user.id, name = user.name)
        return ResponseEntity.ok(userProfile)
    }
}
