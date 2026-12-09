package com.example.data

data class Student(
    val usn: String,
    val name: String,
    val dob: String, // Date of Birth acts as password
    val rollNo: String,
    val semester: String,
    val branch: String,
    val email: String,
    val phone: String,
    val attendance: String, // Overall attendance %
    val cieMarks: String, // Overall CIE Marks
    val subjectMarks: List<SubjectMarks> = emptyList(),
    val sgpaList: List<Double> = emptyList(),
    val cgpa: Double = 0.0
)

data class SubjectMarks(
    val subjectCode: String,
    val subjectName: String,
    val credits: Int,
    val ia1: Int,
    val ia2: Int,
    val ia3: Int,
    val cta: Int,
    val cieTotal: Int,
    val see: Int,
    val total: Double,
    val grade: String,
    val gp: Double,
    val attendance: Int
)

data class TimetableEntry(
    val day: String,
    val time: String,
    val subject: String,
    val room: String,
    val faculty: String = "",
    val subjectCode: String = "",
    val facultyEmail: String = "",
    val credits: Int = 3,
    val cabinNumber: String = "",
    val lectureType: String = "Theory" // Theory or Lab
)

data class EventPoster(
    val imageUrl: String,
    val name: String,
    val date: String
)

