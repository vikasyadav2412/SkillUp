package com.skillup.utils

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.skillup.models.Course
import com.skillup.models.QuizResult

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "SkillUp.db"
        private const val DATABASE_VERSION = 2 // Incremented version

        // Table Courses
        private const val TABLE_COURSES = "courses"
        private const val COLUMN_USER_ID = "user_id" // New column
        private const val COLUMN_ID = "id"
        private const val COLUMN_TITLE = "title"
        private const val COLUMN_DESCRIPTION = "description"
        private const val COLUMN_INSTRUCTOR = "instructor"
        private const val COLUMN_DURATION = "duration"
        private const val COLUMN_DIFFICULTY = "difficulty"
        private const val COLUMN_RATING = "rating"
        private const val COLUMN_TOTAL_LESSONS = "total_lessons"
        private const val COLUMN_COMPLETED_LESSONS = "completed_lessons"
        private const val COLUMN_CATEGORY = "category"
        private const val COLUMN_PRICE = "price"
        private const val COLUMN_IS_ENROLLED = "is_enrolled"
        private const val COLUMN_THUMBNAIL = "thumbnail"

        // Table Quiz Results
        private const val TABLE_QUIZ_RESULTS = "quiz_results"
        private const val COLUMN_QUIZ_USER_ID = "user_id" // New column
        private const val COLUMN_QUIZ_ID = "quiz_id"
        private const val COLUMN_SCORE = "score"
        private const val COLUMN_TOTAL_QUESTIONS = "total_questions"
        private const val COLUMN_DATE = "date"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createCourseTable = ("CREATE TABLE " + TABLE_COURSES + "("
                + COLUMN_USER_ID + " TEXT," // Added userId
                + COLUMN_ID + " TEXT,"
                + COLUMN_TITLE + " TEXT,"
                + COLUMN_DESCRIPTION + " TEXT,"
                + COLUMN_INSTRUCTOR + " TEXT,"
                + COLUMN_DURATION + " TEXT,"
                + COLUMN_DIFFICULTY + " TEXT,"
                + COLUMN_RATING + " REAL,"
                + COLUMN_TOTAL_LESSONS + " INTEGER,"
                + COLUMN_COMPLETED_LESSONS + " INTEGER,"
                + COLUMN_CATEGORY + " TEXT,"
                + COLUMN_PRICE + " REAL,"
                + COLUMN_IS_ENROLLED + " INTEGER,"
                + COLUMN_THUMBNAIL + " TEXT,"
                + "PRIMARY KEY (" + COLUMN_USER_ID + ", " + COLUMN_ID + ")" + ")")
        db.execSQL(createCourseTable)

        val createQuizTable = ("CREATE TABLE " + TABLE_QUIZ_RESULTS + "("
                + COLUMN_QUIZ_USER_ID + " TEXT," // Added userId
                + COLUMN_QUIZ_ID + " TEXT,"
                + COLUMN_SCORE + " INTEGER,"
                + COLUMN_TOTAL_QUESTIONS + " INTEGER,"
                + COLUMN_DATE + " INTEGER" + ")")
        db.execSQL(createQuizTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_COURSES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_QUIZ_RESULTS")
        onCreate(db)
    }

    // Course Methods
    fun saveCourses(userId: String, courses: List<Course>) {
        val db = this.writableDatabase
        db.beginTransaction()
        try {
            for (course in courses) {
                val values = ContentValues().apply {
                    put(COLUMN_USER_ID, userId)
                    put(COLUMN_ID, course.id)
                    put(COLUMN_TITLE, course.title)
                    put(COLUMN_DESCRIPTION, course.description)
                    put(COLUMN_INSTRUCTOR, course.instructor)
                    put(COLUMN_DURATION, course.duration)
                    put(COLUMN_DIFFICULTY, course.difficulty)
                    put(COLUMN_RATING, course.rating)
                    put(COLUMN_TOTAL_LESSONS, course.totalLessons)
                    put(COLUMN_COMPLETED_LESSONS, course.completedLessons)
                    put(COLUMN_CATEGORY, course.category)
                    put(COLUMN_PRICE, course.price)
                    put(COLUMN_IS_ENROLLED, if (course.isEnrolled) 1 else 0)
                    put(COLUMN_THUMBNAIL, course.thumbnail)
                }
                db.insertWithOnConflict(TABLE_COURSES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllCourses(userId: String): List<Course> {
        val courseList = mutableListOf<Course>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_COURSES WHERE $COLUMN_USER_ID = ?", arrayOf(userId))
        if (cursor.moveToFirst()) {
            do {
                val course = Course(
                    id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)),
                    instructor = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_INSTRUCTOR)),
                    duration = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DURATION)),
                    difficulty = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DIFFICULTY)),
                    rating = cursor.getFloat(cursor.getColumnIndexOrThrow(COLUMN_RATING)),
                    totalLessons = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_LESSONS)),
                    completedLessons = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_COMPLETED_LESSONS)),
                    category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)),
                    price = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_PRICE)),
                    isEnrolled = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ENROLLED)) == 1,
                    thumbnail = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_THUMBNAIL))
                )
                courseList.add(course)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return courseList
    }

    fun enrollInCourse(userId: String, courseId: String) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IS_ENROLLED, 1)
        }
        db.update(TABLE_COURSES, values, "$COLUMN_USER_ID = ? AND $COLUMN_ID = ?", arrayOf(userId, courseId))
    }

    fun updateCourseProgress(userId: String, courseId: String, completedLessons: Int) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_COMPLETED_LESSONS, completedLessons)
        }
        db.update(TABLE_COURSES, values, "$COLUMN_USER_ID = ? AND $COLUMN_ID = ?", arrayOf(userId, courseId))
    }

    fun getEnrolledCourses(userId: String): List<Course> {
        return getAllCourses(userId).filter { it.isEnrolled }
    }

    // Quiz Result Methods
    fun saveQuizResult(userId: String, result: QuizResult) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_QUIZ_USER_ID, userId)
            put(COLUMN_QUIZ_ID, result.quizId)
            put(COLUMN_SCORE, result.score)
            put(COLUMN_TOTAL_QUESTIONS, result.totalQuestions)
            put(COLUMN_DATE, result.completedAt)
        }
        db.insert(TABLE_QUIZ_RESULTS, null, values)
    }

    fun getQuizResults(userId: String): List<QuizResult> {
        val results = mutableListOf<QuizResult>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_QUIZ_RESULTS WHERE $COLUMN_QUIZ_USER_ID = ?", arrayOf(userId))
        if (cursor.moveToFirst()) {
            do {
                results.add(QuizResult(
                    quizId = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QUIZ_ID)),
                    score = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SCORE)),
                    totalQuestions = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_QUESTIONS)),
                    completedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE))
                ))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return results
    }
}
