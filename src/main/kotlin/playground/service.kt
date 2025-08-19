package playground

error object AccessDenied
error object CourseNotFound
error object InvalidRole

class LMSService(private val repo: LMSRepository, private val auth: AuthService) {

    // Admin only
    fun viewAllUsers(): List<User> | AccessDenied | NotAuthenticated {
        val user = auth.currentUser().onError { return it } // <- I do not really like it (because I assume that only NotAuthenticated might occur)
        if (user.role != Role.ADMIN) return AccessDenied
        return repo.allUsers()
    }

    fun viewAllTeachers(): List<Teacher> | NotAuthenticated {
        auth.currentUser().onError { return it }
        return repo.allTeachers()
    }

    fun viewAllStudents(): List<Student> | NotAuthenticated {
        val user = auth.currentUser().onError { return it }
        return when (user.role) {
            Role.ADMIN -> repo.allStudents()
            Role.TEACHER -> {
                // For teacher: show only students from their courses
                val courses = repo.coursesByTeacher(user.linkedId!!).map { it.id }.toSet()
                val studentIds = repo.enrollments().filter { it.courseId in courses }.map { it.studentId }.toSet()
                repo.allStudents().filter { it.id in studentIds }
            }
            Role.STUDENT -> listOf(repo.findStudentById(user.linkedId!!)!!)
        }
    }

    fun viewAllCourses(): List<Course> | NotAuthenticated {
        val user = auth.currentUser().onError { return it }
        return when (user.role) {
            Role.ADMIN -> repo.allCourses()
            Role.TEACHER -> repo.coursesByTeacher(user.linkedId!!)
            Role.STUDENT -> {
                val myEnrollments = repo.enrollmentsByStudent(user.linkedId!!)
                val ids = myEnrollments.map { it.courseId }.toSet()
                repo.allCourses().filter { it.id in ids }
            }
        }
    }

    fun viewCourseDetails(courseId: Int): Pair<Course, List<Pair<Student, Progress?>>> | CourseNotFound | AccessDenied | NotAuthenticated {
        val user = auth.currentUser().onError { return it }
        val course = repo.findCourseById(courseId).onError { return CourseNotFound }
        when (user.role) {
            Role.ADMIN -> {}
            Role.TEACHER -> if (course.teacherId != user.linkedId) return AccessDenied
            Role.STUDENT -> {
                val my = repo.enrollmentsByStudent(user.linkedId!!).any { it.courseId == courseId }
                if (!my) return AccessDenied
            }
        }
        val enrolls = repo.enrollmentsByCourse(courseId)
        val details = enrolls.map { e ->
            val st = repo.findStudentById(e.studentId)!!
            val pr = repo.progressByEnrollment(e.id)!!
            st to pr
        }
        return course to details
    }

    fun myProgress(): List<Triple<Course, Enrollment, Progress>> | InvalidRole | NotAuthenticated {
        val user = auth.currentUser().onError { return it }
        if (user.role != Role.STUDENT) return InvalidRole
        val enrolls = repo.enrollmentsByStudent(user.linkedId!!)
        return enrolls.map { e ->
            val course = repo.findCourseById(e.courseId)!!
            val pr = repo.progressByEnrollment(e.id)!!
            Triple(course, e, pr)
        }
    }

    fun teacherDashboard(): Pair<Teacher, List<Pair<Course, Int>>> | InvalidRole | NotAuthenticated {
        val user = auth.currentUser().onError { return it }
        if (user.role != Role.TEACHER) return InvalidRole
        val teacher = repo.findTeacherById(user.linkedId!!)!!
        val courses = repo.coursesByTeacher(teacher.id)
        val stats = courses.map { c -> c to repo.enrollmentsByCourse(c.id).size }
        return teacher to stats
    }
}
