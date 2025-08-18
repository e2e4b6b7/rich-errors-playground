package playground

import java.time.LocalDate

// Basic roles for access management
enum class Role { ADMIN, TEACHER, STUDENT }

// System user for authentication
data class User(
    val id: Int,
    val username: String,
    val password: String, // plain for demo
    val role: Role,
    val linkedId: Int? = null // maps TEACHER->teacherId, STUDENT->studentId; ADMIN->null
)

// Domain entities
data class Teacher(
    val id: Int,
    val name: String,
    val email: String
)

data class Student(
    val id: Int,
    val name: String,
    val email: String
)

data class Course(
    val id: Int,
    val title: String,
    val description: String,
    val teacherId: Int
)

// Enrollment and progress tracking
// enrollmentId uniquely identifies a student-course pair

data class Enrollment(
    val id: Int,
    val studentId: Int,
    val courseId: Int,
    val enrolledOn: LocalDate
)

data class Progress(
    val enrollmentId: Int,
    val completedPercent: Int,
    val lastActivity: LocalDate
)
