package playground

error object NotAuthenticated
error object InvalidCredentials

class AuthService(private val repo: LMSRepository) {
    private var current: User? = null

    fun login(username: String, password: String): User | InvalidCredentials {
        val user = repo.findUserByUsername(username)
        if (user !is NotFound && user.password == password) {
            current = user
            return user
        }
        return InvalidCredentials
    }

    fun logout() {
        current = null
    }

    fun currentUser(): User | NotAuthenticated = current ?: NotAuthenticated

    fun requireLogin(): User {
        return current ?: throw IllegalStateException("Not authenticated. Please login first.")
    }
}
