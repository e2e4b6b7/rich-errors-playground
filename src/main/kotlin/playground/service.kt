package playground

class LMSService(private val repo: LMSRepository, private val auth: AuthService) {

    // Admin only
    fun viewAllUsers(): List<User> {
        val user = auth.requireLogin()
        if (user.role != Role.ADMIN) error("Access denied: admin only")
        return repo.allUsers()
    }

    fun viewAllTeachers(): List<Teacher> {
        auth.requireLogin()
        return repo.allTeachers()
    }

    fun viewAllStudents(): List<Student> {
        val user = auth.requireLogin()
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

    fun viewAllCourses(): List<Course> {
        val user = auth.requireLogin()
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

    fun viewCourseDetails(courseId: Int): Pair<Course, List<Pair<Student, Progress>>> {
        val user = auth.requireLogin()
        val course = repo.findCourseById(courseId) ?: error("Course not found")
        when (user.role) {
            Role.ADMIN -> {}
            Role.TEACHER -> if (course.teacherId != user.linkedId) error("Access denied: not your course")
            Role.STUDENT -> {
                val my = repo.enrollmentsByStudent(user.linkedId!!).any { it.courseId == courseId }
                if (!my) error("Access denied: you are not enrolled")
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

    fun myProgress(): List<Triple<Course, Enrollment, Progress>> {
        val user = auth.requireLogin()
        if (user.role != Role.STUDENT) error("Access denied: students only")
        val enrolls = repo.enrollmentsByStudent(user.linkedId!!)
        return enrolls.map { e ->
            val course = repo.findCourseById(e.courseId)!!
            val pr = repo.progressByEnrollment(e.id)!!
            Triple(course, e, pr)
        }
    }

    fun teacherDashboard(): Pair<Teacher, List<Pair<Course, Int>>> {
        val user = auth.requireLogin()
        if (user.role != Role.TEACHER) error("Access denied: teachers only")
        val teacher = repo.findTeacherById(user.linkedId!!)!!
        val courses = repo.coursesByTeacher(teacher.id)
        val stats = courses.map { c -> c to repo.enrollmentsByCourse(c.id).size }
        return teacher to stats
    }
}
