package playground

error object UserNotFound
error object IncorrectPassword
error object NotAuthenticated

class AuthService(private val repo: LMSRepository) {
    private var current: User | NotAuthenticated = NotAuthenticated

    fun login(username: String, password: String): User | UserNotFound | IncorrectPassword {
        val user = repo.findUserByUsername(username).ifError { return UserNotFound }
        if (user.password != password) return IncorrectPassword
        current = user
        return user
    }

    fun logout() {
        current = NotAuthenticated
    }

    fun currentUser(): User | NotAuthenticated = current

    fun requireLogin(): User {
        return current.ifError { throw IllegalStateException("Not authenticated. Please login first.") }
    }
}
