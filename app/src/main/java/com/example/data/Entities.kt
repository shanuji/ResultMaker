package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import androidx.room.ForeignKey

@Entity(
    tableName = "students",
    indices = [Index(value = ["rollNo"], unique = true)]
)
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val rollNo: String,
    val name: String
)

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["name"], unique = true)]
)
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val maxMarks: Double,
    val passingMarks: Double,
    val includeInPassFail: Boolean = true,
    val includeInPercentage: Boolean = true
)

@Entity(
    tableName = "assessment_components",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["subjectId"])]
)
data class AssessmentComponent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subjectId: Int,
    val name: String,
    val maxMarks: Double
)

@Entity(
    tableName = "student_marks",
    indices = [Index(value = ["studentId", "subjectId", "componentId"], unique = true)]
)
data class StudentMark(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val subjectId: Int,
    val componentId: Int,
    val marks: String // e.g., "75", "AB", or ""
)

@Entity(tableName = "remark_rules")
data class RemarkRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val minPercentage: Double,
    val remark: String
)
