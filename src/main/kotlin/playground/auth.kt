package playground

class AuthService(private val repo: LMSRepository) {
    private var current: User? = null

    fun login(username: String, password: String): User? {
        val user = repo.findUserByUsername(username)
        if (user != null && user.password == password) {
            current = user
            return user
        }
        return null
    }

    fun logout() {
        current = null
    }

    fun currentUser(): User? = current

    fun requireLogin(): User {
        return current ?: throw IllegalStateException("Not authenticated. Please login first.")
    }
}
