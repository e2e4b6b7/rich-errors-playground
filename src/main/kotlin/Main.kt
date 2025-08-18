package playground

fun main() {
    val repo = InMemoryLMSRepository()
    val auth = AuthService(repo)
    val service = LMSService(repo, auth)

    println("Welcome to LMS CLI API Viewer")
    println("Type 'help' for commands. You must 'login' first.")

    fun prompt() = if (auth.currentUser() != null) "${auth.currentUser()!!.username}> " else "> "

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
                    if (auth.currentUser() != null) {
                        println("Already logged in as ${auth.currentUser()!!.username}")
                    } else {
                        val username = args.getOrNull(0) ?: run {
                            print("Username: ")
                            readLine()?.trim().orEmpty()
                        }
                        print("Password: ")
                        val password = readLine()?.trim().orEmpty()
                        if (auth.login(username, password)) {
                            val u = auth.currentUser()!!
                            println("Logged in as ${u.username} [${u.role}]")
                        } else {
                            println("Invalid credentials")
                        }
                    }
                }
                "logout" -> {
                    if (auth.currentUser() == null) println("Not logged in") else {
                        println("Logged out ${auth.currentUser()!!.username}")
                        auth.logout()
                    }
                }
                "whoami" -> {
                    val u = auth.currentUser()
                    if (u == null) println("Not logged in") else println("${u.username} [${u.role}]")
                }
                "list" -> {
                    if (args.isEmpty()) {
                        println("Usage: list teachers|students|courses")
                    } else when (args[0].lowercase()) {
                        "teachers" -> service.viewAllTeachers().forEach { t -> println("#${t.id} ${t.name} <${t.email}>") }
                        "students" -> service.viewAllStudents().forEach { s -> println("#${s.id} ${s.name} <${s.email}>") }
                        "courses" -> service.viewAllCourses().forEach { c -> println("#${c.id} ${c.title} (teacherId=${c.teacherId})") }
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
                                    val (course, details) = service.viewCourseDetails(id)
                                    println("Course #${course.id}: ${course.title}\n  ${course.description}\n  Teacher: ${repo.findTeacherById(course.teacherId)?.name}")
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
                            service.myProgress().forEach { (course, e, pr) ->
                                val pct = pr?.completedPercent ?: 0
                                println("${course.title}: ${pct}% (enrolled ${e.enrolledOn})")
                            }
                        }
                        else -> println("Unknown 'my' target: ${args[0]}")
                    }
                }
                "teacher" -> {
                    if (args.firstOrNull()?.lowercase() == "dashboard") {
                        val (teacher, stats) = service.teacherDashboard()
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