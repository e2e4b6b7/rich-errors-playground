package playground

fun process(cmd: String, args: List<String>, auth: AuthService, service: LMSService, repo: LMSRepository) {
    try {
        when (cmd) {
            "help" -> printHelp()

            "login" -> {
                if (auth.currentUser() != null) {
                    println("Already logged in as ${auth.currentUser()!!.username}")
                    return
                }
                val username = args.getOrNull(0) ?: run {
                    print("Username: ")
                    readLine()?.trim().orEmpty()
                }
                print("Password: ")
                val password = readLine()?.trim().orEmpty()
                val user = auth.login(username, password)
                if (user != null) {
                    println("Logged in as ${user.username} [${user.role}]")
                } else {
                    println("Invalid credentials")
                }
            }

            "logout" -> {
                if (auth.currentUser() == null) {
                    println("Not logged in")
                    return
                }
                println("Logged out ${auth.currentUser()!!.username}")
                auth.logout()
            }

            "whoami" -> {
                val u = auth.currentUser()
                if (u == null) {
                    println("Not logged in")
                } else {
                    println("${u.username} [${u.role}]")
                }
            }

            "list" -> {
                if (args.isEmpty()) {
                    println("Usage: list teachers|students|courses")
                    return
                }
                when (args[0].lowercase()) {
                    "teachers" -> service.viewAllTeachers()
                        .forEach { t -> println("#${t.id} ${t.name} <${t.email}>") }

                    "students" -> service.viewAllStudents()
                        .forEach { s -> println("#${s.id} ${s.name} <${s.email}>") }

                    "courses" -> service.viewAllCourses()
                        .forEach { c -> println("#${c.id} ${c.title} (teacherId=${c.teacherId})") }

                    else -> println("Unknown list target: ${args[0]}")
                }
            }

            "show" -> {
                if (args.size < 2) {
                    println("Usage: show course <id>")
                    return
                }
                when (args[0].lowercase()) {
                    "course" -> {
                        val id = args.getOrNull(1)?.toIntOrNull()
                        if (id == null) {
                            println("Invalid id")
                            return
                        }
                        val (course, details) = service.viewCourseDetails(id)
                        println(
                            "Course #${course.id}: ${course.title}\n  ${course.description}\n  Teacher: ${
                                repo.findTeacherById(course.teacherId)!!.name
                            }"
                        )
                        if (details.isEmpty()) {
                            println("  No enrollments")
                            return
                        }
                        println("  Enrollments:")
                        details.forEach { (st, pr) ->
                            println("    - ${st.name} [progress: ${pr.completedPercent}%]")
                        }
                    }

                    else -> println("Unknown show target: ${args[0]}")
                }
            }

            "my" -> {
                if (args.isEmpty()) {
                    println("Usage: my progress")
                    return
                }
                when (args[0].lowercase()) {
                    "progress" -> {
                        service.myProgress().forEach { (course, e, pr) ->
                            println("${course.title}: ${pr.completedPercent}% (enrolled ${e.enrolledOn})")
                        }
                    }

                    else -> println("Unknown 'my' target: ${args[0]}")
                }
            }

            "teacher" -> {
                if (args.isEmpty()) {
                    println("Usage: my progress")
                    return
                }
                when (args[0].lowercase()) {
                    "dashboard" -> {
                        val (teacher, stats) = service.teacherDashboard()
                        println("Teacher: ${teacher.name}")
                        if (stats.isEmpty()) {
                            println("No courses yet")
                        } else {
                            println("Courses:")
                            stats.forEach { (c, cnt) ->
                                println("- ${c.title} [enrolled: ${cnt}]")
                            }
                        }
                    }

                    else -> println("Unknown 'teacher' target: ${args[0]}")
                }
            }

            "users" -> {
                service.viewAllUsers().forEach { u ->
                    println("#${u.id} ${u.username} role=${u.role} linkedId=${u.linkedId}")
                }
            }

            else -> println("Unknown command. Type 'help'.")
        }
    } catch (e: Exception) {
        println("Error: ${e.message}")
    }
}

fun main() {
    val repo = InMemoryLMSRepository()
    val auth = AuthService(repo)
    val service = LMSService(repo, auth)

    println("Welcome to LMS CLI API Viewer")
    println("Type 'help' for commands. You must 'login' first.")

    fun prompt() = if (auth.currentUser() != null) {
        "${auth.currentUser()!!.username}> "
    } else {
        "> "
    }

    loop@ while (true) {
        print(prompt())
        val input = readLine()?.trim() ?: break@loop
        if (input.isBlank()) continue
        val parts = input.split(" ")
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)
        process(cmd, args, auth, service, repo)
    }
}

private fun printHelp() {
    println(
        """
        Commands:
          help                          - show this help
          login [username]              - login (will prompt for password)
          logout                        - logout
          whoami                        - show current user
          list teachers|students|courses- list entities (access depends on role)
          show course <id>              - show course details and enrollments
          my progress                   - show current student's progress
          teacher dashboard             - show current teacher dashboard
          users                         - admin only: list all users
          exit|quit                     - exit CLI

        Demo users (username/password):
          admin/admin
          ada/ada, alan/alan, grace/grace (teachers)
          charlie/charlie, sam/sam, alex/alex (students)
        """.trimIndent()
    )
}