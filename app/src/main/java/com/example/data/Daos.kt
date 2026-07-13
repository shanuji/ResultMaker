package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY rollNo ASC")
    fun getAllStudentsFlow(): Flow<List<Student>>

    @Query("SELECT * FROM students ORDER BY rollNo ASC")
    suspend fun getAllStudents(): List<Student>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<Student>)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun getAllSubjectsFlow(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects ORDER BY name ASC")
    suspend fun getAllSubjects(): List<Subject>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: Subject): Long

    @Update
    suspend fun updateSubject(subject: Subject)

    @Delete
    suspend fun deleteSubject(subject: Subject)

    @Query("DELETE FROM subjects")
    suspend fun deleteAllSubjects()
}

@Dao
interface AssessmentComponentDao {
    @Query("SELECT * FROM assessment_components WHERE subjectId = :subjectId ORDER BY id ASC")
    fun getComponentsForSubjectFlow(subjectId: Int): Flow<List<AssessmentComponent>>

    @Query("SELECT * FROM assessment_components ORDER BY id ASC")
    fun getAllComponentsFlow(): Flow<List<AssessmentComponent>>

    @Query("SELECT * FROM assessment_components ORDER BY id ASC")
    suspend fun getAllComponents(): List<AssessmentComponent>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComponent(component: AssessmentComponent): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComponents(components: List<AssessmentComponent>)

    @Query("DELETE FROM assessment_components WHERE subjectId = :subjectId")
    suspend fun deleteComponentsForSubject(subjectId: Int)

    @Delete
    suspend fun deleteComponent(component: AssessmentComponent)
}

@Dao
interface StudentMarkDao {
    @Query("SELECT * FROM student_marks")
    fun getAllMarksFlow(): Flow<List<StudentMark>>

    @Query("SELECT * FROM student_marks")
    suspend fun getAllMarks(): List<StudentMark>

    @Query("SELECT * FROM student_marks WHERE studentId = :studentId AND subjectId = :subjectId")
    suspend fun getMarksForStudentAndSubject(studentId: Int, subjectId: Int): List<StudentMark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMark(mark: StudentMark)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarks(marks: List<StudentMark>)

    @Query("DELETE FROM student_marks WHERE studentId = :studentId")
    suspend fun deleteMarksForStudent(studentId: Int)

    @Query("DELETE FROM student_marks WHERE subjectId = :subjectId")
    suspend fun deleteMarksForSubject(subjectId: Int)

    @Query("DELETE FROM student_marks")
    suspend fun deleteAllMarks()
}

@Dao
interface RemarkRuleDao {
    @Query("SELECT * FROM remark_rules ORDER BY minPercentage DESC")
    fun getAllRemarkRulesFlow(): Flow<List<RemarkRule>>

    @Query("SELECT * FROM remark_rules ORDER BY minPercentage DESC")
    suspend fun getAllRemarkRules(): List<RemarkRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRemarkRule(rule: RemarkRule)

    @Delete
    suspend fun deleteRemarkRule(rule: RemarkRule)

    @Query("DELETE FROM remark_rules")
    suspend fun deleteAllRemarkRules()
}
