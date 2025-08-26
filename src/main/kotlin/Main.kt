package playground

fun process(cmd: String, args: List<String>, auth: AuthService, service: LMSService, repo: LMSRepository) {
    try {
        when (cmd) {
            "help" -> printHelp()

            "login" -> {
                val currentUser = auth.currentUser()
                if (currentUser !is KError) {
                    println("Already logged in as ${currentUser.username}")
                    return
                }
                val username = when (val arg = args.firstOrError()) {
                    is Empty -> {
                        print("Username: ")
                        readLine()?.trim().orEmpty()
                    }
                    is String -> arg
                }
                print("Password: ")
                val password = readLine()?.trim().orEmpty()
                when (val user = auth.login(username, password)) {
                    is User -> {
                        println("Logged in as ${user.username} [${user.role}]")
                    }
                    is UserNotFound -> {
                        println("User not found")
                    }
                    is IncorrectPassword -> {
                        println("Invalid credentials")
                    }
                }
            }

            "logout" -> {
                when (val user = auth.currentUser()) {
                    is NotAuthenticated -> println("Not logged in")
                    is User -> {
                        println("Logged out ${user.username}")
                        auth.logout()
                    }
                }
            }

            "whoami" -> {
                when (val user = auth.currentUser()) {
                    is NotAuthenticated -> println("Not logged in")
                    is User -> println("${user.username} [${user.role}]")
                }
            }

            "list" -> {
                if (args.isEmpty()) {
                    println("Usage: list teachers|students|courses")
                    return
                }
                when (args[0].lowercase()) {
                    "teachers" -> {
                        auth.currentUser().ifError {
                            println("Not logged in")
                            return
                        }
                        service.viewAllTeachers().forEach { t -> println("#${t.id} ${t.name} <${t.email}>") }
                    }

                    "students" -> {
                        auth.currentUser().ifError {
                            println("Not logged in")
                            return
                        }
                        service.viewAllStudents().forEach { s -> println("#${s.id} ${s.name} <${s.email}>") }
                    }

                    "courses" -> {
                        auth.currentUser().ifError {
                            println("Not logged in")
                            return
                        }
                        service.viewAllCourses().forEach { c -> println("#${c.id} ${c.title} (teacherId=${c.teacherId})") }
                    }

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
                        val id = args.getOrError(1)?.toIntOrError().ifError {
                            when (it) {
                                is IndexOutOfBounds -> {
                                    println("Usage: show course <id>")
                                }
                                is InvalidNumberFormat -> {
                                    println("Invalid id")
                                }
                            }
                            return
                        }
                        val result = service.viewCourseDetails(id)
                        if (result is KError) {
                            when (result) {
                                is CourseNotFound -> {
                                    println("Course not found")
                                }
                                is AccessDenied -> {
                                    println("Access denied: ${result.reason}")
                                }
                            }
                            return
                        }
                        val (course, details) = result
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
                        val progress = service.myProgress().ifError {
                            println("Access denied: ${it.reason}")
                            return
                        }
                        progress.forEach { (course, e, pr) ->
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
                        val result = service.teacherDashboard()
                        if (result is AccessDenied) {
                            println("Access denied: ${result.reason}")
                            return
                        }
                        val (teacher, stats) = result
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
                val users = service.viewAllUsers()
                if (users is KError) {
                    when (users) {
                        is AccessDenied -> {
                            println("Access denied: ${users.reason}")
                        }
                    }
                    return
                }
                users.forEach { u ->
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

    fun prompt() = when (val user = auth.currentUser()) {
        is User -> "${user.username}> "
        is NotAuthenticated -> "> "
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