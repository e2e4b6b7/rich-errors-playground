package playground

import java.time.LocalDate

// A simple DB-like interface mimicking basic query operations.
interface LMSRepository {
    // Users
    fun findUserByUsername(username: String): User | NotFound
    fun allUsers(): List<User>

    // Teachers
    fun allTeachers(): List<Teacher>
    fun findTeacherById(id: Int): Teacher | NotFound

    // Students
    fun allStudents(): List<Student>
    fun findStudentById(id: Int): Student | NotFound

    // Courses
    fun allCourses(): List<Course>
    fun findCourseById(id: Int): Course | NotFound
    fun coursesByTeacher(teacherId: Int): List<Course>

    // Enrollments
    fun enrollments(): List<Enrollment>
    fun enrollmentsByStudent(studentId: Int): List<Enrollment>
    fun enrollmentsByCourse(courseId: Int): List<Enrollment>

    // Progress
    fun progressByEnrollment(enrollmentId: Int): Progress | NotFound
}

// In-memory static repository implementation
class InMemoryLMSRepository : LMSRepository {
    private val teachers = listOf(
        Teacher(1, "Dr. Ada Lovelace", "ada@uni.edu"),
        Teacher(2, "Prof. Alan Turing", "alan@uni.edu"),
        Teacher(3, "Grace Hopper", "grace@uni.edu")
    )

    private val students = listOf(
        Student(1, "Charlie", "charlie@student.edu"),
        Student(2, "Sam", "sam@student.edu"),
        Student(3, "Alex", "alex@student.edu")
    )

    private val courses = listOf(
        Course(1, "Kotlin 101", "Intro to Kotlin programming", teacherId = 1),
        Course(2, "Algorithms", "Classic algorithms and complexity", teacherId = 2),
        Course(3, "Compilers", "Parsing and code generation", teacherId = 3)
    )

    private val enrollments = listOf(
        Enrollment(1, studentId = 1, courseId = 1, enrolledOn = LocalDate.now().minusDays(21)),
        Enrollment(2, studentId = 1, courseId = 2, enrolledOn = LocalDate.now().minusDays(10)),
        Enrollment(3, studentId = 2, courseId = 1, enrolledOn = LocalDate.now().minusDays(8)),
        Enrollment(4, studentId = 3, courseId = 3, enrolledOn = LocalDate.now().minusDays(3))
    )

    private val progresses = listOf(
        Progress(1, 65, LocalDate.now().minusDays(1)),
        Progress(2, 20, LocalDate.now().minusDays(2)),
        Progress(3, 40, LocalDate.now().minusDays(1)),
        Progress(4, 5, LocalDate.now())
    )

    private val users = listOf(
        User(1, username = "admin", password = "admin", role = Role.ADMIN, linkedId = null),
        User(2, username = "ada", password = "ada", role = Role.TEACHER, linkedId = 1),
        User(3, username = "alan", password = "alan", role = Role.TEACHER, linkedId = 2),
        User(4, username = "grace", password = "grace", role = Role.TEACHER, linkedId = 3),
        User(5, username = "charlie", password = "charlie", role = Role.STUDENT, linkedId = 1),
        User(6, username = "sam", password = "sam", role = Role.STUDENT, linkedId = 2),
        User(7, username = "alex", password = "alex", role = Role.STUDENT, linkedId = 3)
    )

    override fun findUserByUsername(username: String): User | NotFound = users.findOrError { it.username.equals(username, ignoreCase = true) }
    override fun allUsers(): List<User> = users

    override fun allTeachers(): List<Teacher> = teachers
    override fun findTeacherById(id: Int): Teacher | NotFound = teachers.findOrError { it.id == id }

    override fun allStudents(): List<Student> = students
    override fun findStudentById(id: Int): Student | NotFound = students.findOrError { it.id == id }

    override fun allCourses(): List<Course> = courses
    override fun findCourseById(id: Int): Course | NotFound = courses.findOrError { it.id == id }
    override fun coursesByTeacher(teacherId: Int): List<Course> = courses.filter { it.teacherId == teacherId }

    override fun enrollments(): List<Enrollment> = enrollments
    override fun enrollmentsByStudent(studentId: Int): List<Enrollment> = enrollments.filter { it.studentId == studentId }
    override fun enrollmentsByCourse(courseId: Int): List<Enrollment> = enrollments.filter { it.courseId == courseId }

    override fun progressByEnrollment(enrollmentId: Int): Progress | NotFound = progresses.findOrError { it.enrollmentId == enrollmentId }
}
