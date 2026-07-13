package com.example.repository

import com.example.data.*
import kotlinx.coroutines.flow.Flow

class ResultRepository(private val db: AppDatabase) {
    private val studentDao = db.studentDao()
    private val subjectDao = db.subjectDao()
    private val componentDao = db.assessmentComponentDao()
    private val markDao = db.studentMarkDao()
    private val remarkRuleDao = db.remarkRuleDao()

    val allStudentsFlow: Flow<List<Student>> = studentDao.getAllStudentsFlow()
    val allSubjectsFlow: Flow<List<Subject>> = subjectDao.getAllSubjectsFlow()
    val allComponentsFlow: Flow<List<AssessmentComponent>> = componentDao.getAllComponentsFlow()
    val allMarksFlow: Flow<List<StudentMark>> = markDao.getAllMarksFlow()
    val allRemarkRulesFlow: Flow<List<RemarkRule>> = remarkRuleDao.getAllRemarkRulesFlow()

    suspend fun getAllStudents(): List<Student> = studentDao.getAllStudents()
    suspend fun getAllSubjects(): List<Subject> = subjectDao.getAllSubjects()
    suspend fun getAllComponents(): List<AssessmentComponent> = componentDao.getAllComponents()
    suspend fun getAllMarks(): List<StudentMark> = markDao.getAllMarks()
    suspend fun getAllRemarkRules(): List<RemarkRule> = remarkRuleDao.getAllRemarkRules()

    suspend fun insertStudent(student: Student): Long = studentDao.insertStudent(student)
    suspend fun updateStudent(student: Student) = studentDao.updateStudent(student)
    suspend fun deleteStudent(student: Student) {
        studentDao.deleteStudent(student)
        markDao.deleteMarksForStudent(student.id)
    }

    suspend fun insertSubject(subject: Subject): Long = subjectDao.insertSubject(subject)
    suspend fun updateSubject(subject: Subject) = subjectDao.updateSubject(subject)
    suspend fun deleteSubject(subject: Subject) {
        subjectDao.deleteSubject(subject)
        componentDao.deleteComponentsForSubject(subject.id)
        markDao.deleteMarksForSubject(subject.id)
    }

    suspend fun insertComponent(component: AssessmentComponent): Long = componentDao.insertComponent(component)
    suspend fun deleteComponent(component: AssessmentComponent) = componentDao.deleteComponent(component)

    suspend fun saveMark(mark: StudentMark) = markDao.insertMark(mark)
    suspend fun saveMarks(marks: List<StudentMark>) = markDao.insertMarks(marks)

    suspend fun insertRemarkRule(rule: RemarkRule) = remarkRuleDao.insertRemarkRule(rule)
    suspend fun deleteRemarkRule(rule: RemarkRule) = remarkRuleDao.deleteRemarkRule(rule)

    suspend fun prepopulateDefaults() {
        // Only run if students are empty
        if (studentDao.getAllStudents().isNotEmpty()) return

        // 1. Add Default Remark Rules
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 95.0, remark = "Outstanding Performance"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 90.0, remark = "Excellent (A1)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 80.0, remark = "Very Good (A2)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 70.0, remark = "Good (B1)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 60.0, remark = "Above Average (B2)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 50.0, remark = "Average (C1)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 33.0, remark = "Pass (D)"))
        remarkRuleDao.insertRemarkRule(RemarkRule(minPercentage = 0.0, remark = "Needs Improvement / Fail"))

        // 2. Add Default Subjects
        val subjects = listOf(
            Subject(name = "ENG.", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "HINDI", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "MATH", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "SCIENCE", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "S.ST.", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "FMM", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true),
            Subject(name = "S.K.T.", maxMarks = 100.0, passingMarks = 33.0, includeInPassFail = true, includeInPercentage = true)
        )

        for (subj in subjects) {
            val subjId = subjectDao.insertSubject(subj).toInt()
            // Add default Theory and Practical components
            componentDao.insertComponent(AssessmentComponent(subjectId = subjId, name = "Theory", maxMarks = 80.0))
            componentDao.insertComponent(AssessmentComponent(subjectId = subjId, name = "Practical", maxMarks = 20.0))
        }

        // 3. Add Default Students (approx 45 students as in Excel screenshots)
        val defaultStudents = listOf(
            "Aarav Sharma", "Aditya Patel", "Ananya Iyer", "Arjun Rao", "Chaitanya Joshi",
            "Diya Nair", "Ganesh Kulkarni", "Ishaan Kapoor", "Karan Malhotra", "Kavya Reddy",
            "Meera Krishnan", "Nikhil Verma", "Pranav Deshmukh", "Rohan Mehta", "Siddharth Sen",
            "Sneha Choudhury", "Tanvi Bhat", "Varun Gupta", "Abhay Singh", "Akansha Roy",
            "Amit Mishra", "Ayush Saxena", "Bhavna Mishra", "Devendra Yadav", "Harish Kumar",
            "Jyoti Ranjan", "Kunal Goswami", "Manish Tiwari", "Neha Sharma", "Pankaj Pandey",
            "Piyush Soni", "Rajesh Rathore", "Sandeep Kumar", "Sanjay Dutt", "Saurabh Dwivedi",
            "Shalini Dubey", "Shivam Tiwari", "Sumit Rawat", "Tarun Bhal", "Vijay Pratap",
            "Vikram Rathore", "Vineet Pandey", "Yogesh Kumar", "Aniket Dixit", "Deepak Verma"
        )

        val studentsToInsert = defaultStudents.mapIndexed { idx, name ->
            val rollStr = String.format("%04d", idx + 1)
            Student(rollNo = rollStr, name = name)
        }
        studentDao.insertStudents(studentsToInsert)
    }

    suspend fun clearAllData() {
        db.clearAllTables()
    }
}
