package playground

fun main() {
    val repo = InMemoryLMSRepository()
    val auth = AuthService(repo)
    val service = LMSService(repo, auth)

    println("Welcome to LMS CLI API Viewer")
    println("Type 'help' for commands. You must 'login' first.")

    fun prompt() = when (val u = auth.currentUser()) {
        is User -> "${u.username}> "
        is NotAuthenticated -> "> "
    }

    loop@ while (true) {
        print(prompt())
        val input = readLine()?.trim().orEmpty()
        if (input.isBlank()) continue
        val parts = input.split(" ")
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)
        try {
            when (cmd) {
                "help" -> printHelp()
                "exit", "quit" -> {
                    println("Bye!")
                    break@loop
                }

                "login" -> {
                    auth.currentUser()?.let { u ->
                        println("Already logged in as ${u.username} [${u.role}]")
                        continue@loop
                    }
                    val username = args.getOrNull(0) ?: run {
                        print("Username: ")
                        readLine()?.trim().orEmpty()
                    }
                    print("Password: ")
                    val password = readLine()?.trim().orEmpty()
                    when (val u = auth.login(username, password)) {
                        is InvalidCredentials -> println("Invalid credentials")
                        is User -> println("Logged in as ${u.username} [${u.role}]")
                    }
                }

                "logout" -> {
                    when (val u = auth.currentUser()) {
                        is NotAuthenticated -> println("Not logged in")
                        is User -> {
                            println("Logged out ${u.username}")
                            auth.logout()
                        }
                    }
                }

                "whoami" -> {
                    when (val u = auth.currentUser()) {
                        is NotAuthenticated -> println("Not logged in")
                        is User -> println("${u.username} [${u.role}]")
                    }
                }

                "list" -> {
                    if (args.isEmpty()) {
                        println("Usage: list teachers|students|courses")
                        continue@loop
                    }
                    when (args[0].lowercase()) {
                        "teachers" -> {
                            val teachers = service.viewAllTeachers().onError {
                                println("Not logged in") // here is a problem
                                continue@loop
                            }
                            teachers.forEach { t -> println("#${t.id} ${t.name} <${t.email}>") }
                        }

                        "students" -> {
                            val students = service.viewAllStudents().onError {
                                println("Not logged in") // here is a problem
                                continue@loop
                            }
                            students.forEach { s -> println("#${s.id} ${s.name} <${s.email}>") }
                        }

                        "courses" -> {
                            val courses = service.viewAllCourses().onError {
                                println("Not logged in")
                                continue@loop
                            }
                            courses.forEach { c -> println("#${c.id} ${c.title} (teacherId=${c.teacherId})") }
                        }

                        else -> println("Unknown list target: ${args[0]}")
                    }
                }

                "show" -> {
                    if (args.size < 2) {
                        println("Usage: show course <id>")
                    } else {
                        when (args[0].lowercase()) {
                            "course" -> {
                                val id = args.getOrNull(1)?.toIntOrNull()
                                if (id == null) println("Invalid id") else {
                                    val (course, details) = when (val result = service.viewCourseDetails(id)) {
                                        is CourseNotFound -> {
                                            println("Course not found")
                                            continue@loop
                                        }

                                        is NotAuthenticated -> {
                                            println("Not logged in")
                                            continue@loop
                                        }

                                        is AccessDenied -> {
                                            println("Access denied")
                                            continue@loop
                                        }

                                        else -> result
                                    }
                                    println(
                                        "Course #${course.id}: ${course.title}\n  ${course.description}\n  Teacher: ${
                                            repo.findTeacherById(
                                                course.teacherId
                                            )!!.name
                                        }"
                                    )
                                    if (details.isEmpty()) {
                                        println("  No enrollments")
                                    } else {
                                        println("  Enrollments:")
                                        details.forEach { (st, pr) ->
                                            val prog = pr?.completedPercent?.toString() ?: "N/A"
                                            println("    - ${st.name} [progress: ${prog}%]")
                                        }
                                    }
                                }
                            }

                            else -> println("Unknown show target: ${args[0]}")
                        }
                    }
                }

                "my" -> {
                    if (args.isEmpty()) {
                        println("Usage: my progress")
                    } else when (args[0].lowercase()) {
                        "progress" -> {
                            val progress = when (val result = service.myProgress()) {
                                is InvalidRole -> {
                                    println("Invalid role")
                                    continue@loop
                                }

                                is NotAuthenticated -> {
                                    println("Not logged in")
                                    continue@loop
                                }

                                else -> result
                            }
                            progress.forEach { (course, e, pr) ->
                                println("${course.title}: ${pr.completedPercent}% (enrolled ${e.enrolledOn})")
                            }
                        }

                        else -> println("Unknown 'my' target: ${args[0]}")
                    }
                }

                "teacher" -> {
                    if (args.firstOrNull()?.lowercase() == "dashboard") {
                        val (teacher, stats) = when (val result = service.teacherDashboard()) {
                            is InvalidRole -> {
                                println("Invalid role")
                                continue@loop
                            }

                            is NotAuthenticated -> {
                                println("Not logged in")
                                continue@loop
                            }

                            else -> result
                        }
                        println("Teacher: ${teacher.name}")
                        if (stats.isEmpty()) println("No courses yet") else {
                            println("Courses:")
                            stats.forEach { (c, cnt) -> println("- ${c.title} [enrolled: ${cnt}]") }
                        }
                    } else {
                        println("Usage: teacher dashboard")
                    }
                }

                "users" -> {
                    val users = when (val result = service.viewAllUsers()) {
                        is AccessDenied -> {
                            println("Access denied")
                            continue@loop
                        }

                        is NotAuthenticated -> {
                            println("Not logged in")
                            continue@loop
                        }

                        else -> result // is Any for release version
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