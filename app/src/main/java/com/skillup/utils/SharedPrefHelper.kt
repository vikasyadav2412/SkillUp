package com.skillup.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.skillup.models.User
import com.skillup.models.Course
import com.skillup.models.QuizResult

class SharedPrefHelper private constructor(private val context: Context) {
    
    private val globalPrefs: SharedPreferences = context.getSharedPreferences(GLOBAL_PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    private fun getUserPrefs(): SharedPreferences? {
        val userId = getLoggedInUserId()
        return if (userId != null) {
            context.getSharedPreferences("${PREFS_NAME}_$userId", Context.MODE_PRIVATE)
        } else null
    }

    private fun getLoggedInUserId(): String? {
        val userJson = globalPrefs.getString(KEY_USER, null)
        return if (userJson != null) {
            gson.fromJson(userJson, User::class.java).id
        } else null
    }
    
    companion object {
        private const val GLOBAL_PREFS_NAME = "skillup_global_prefs"
        private const val PREFS_NAME = "skillup_user_prefs"
        private const val KEY_USER = "user"
        private const val KEY_COURSES = "courses"
        private const val KEY_QUIZ_RESULTS = "quiz_results"
        private const val KEY_IS_FIRST_LAUNCH = "is_first_launch"
        private const val KEY_LAST_LOGIN = "last_login"
        
        @Volatile
        private var INSTANCE: SharedPrefHelper? = null
        
        fun getInstance(context: Context): SharedPrefHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SharedPrefHelper(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    // User Management (Stored Globally to identify who is logged in)
    fun saveUser(user: User) {
        val userJson = gson.toJson(user)
        globalPrefs.edit().putString(KEY_USER, userJson).apply()
    }
    
    fun getUser(): User? {
        val userJson = globalPrefs.getString(KEY_USER, null)
        return if (userJson != null) {
            gson.fromJson(userJson, User::class.java)
        } else null
    }
    
    fun isUserLoggedIn(): Boolean {
        return getUser()?.isLoggedIn ?: false
    }
    
    fun logout() {
        // We keep the user object but set loggedIn to false globally
        // User-specific data remains in their specific pref file but won't be accessed
        val user = getUser()
        user?.let {
            saveUser(it.copy(isLoggedIn = false))
        }
    }
    
    // Course Management (User-Specific)
    fun saveCourses(courses: List<Course>) {
        val prefs = getUserPrefs() ?: return
        val coursesJson = gson.toJson(courses)
        prefs.edit().putString(KEY_COURSES, coursesJson).apply()
    }
    
    fun getCourses(): List<Course> {
        val prefs = getUserPrefs() ?: return emptyList()
        val coursesJson = prefs.getString(KEY_COURSES, null)
        return if (coursesJson != null) {
            val type = object : TypeToken<List<Course>>() {}.type
            gson.fromJson(coursesJson, type)
        } else emptyList()
    }
    
    fun updateCourse(course: Course) {
        val courses = getCourses().toMutableList()
        val index = courses.indexOfFirst { it.id == course.id }
        if (index != -1) {
            courses[index] = course
            saveCourses(courses)
        }
    }

    fun markLessonComplete(courseId: String, lessonId: String) {
        // Update Course Data
        val courses = getCourses().toMutableList()
        val courseIndex = courses.indexOfFirst { it.id == courseId }
        
        if (courseIndex != -1) {
            val course = courses[courseIndex]
            val lessons = course.lessons.toMutableList()
            val lessonIndex = lessons.indexOfFirst { it.id == lessonId }
            
            if (lessonIndex != -1 && !lessons[lessonIndex].isCompleted) {
                // Mark lesson as completed in course
                lessons[lessonIndex] = lessons[lessonIndex].copy(isCompleted = true)
                val updatedCourse = course.copy(
                    lessons = lessons,
                    completedLessons = lessons.count { it.isCompleted }
                )
                courses[courseIndex] = updatedCourse
                saveCourses(courses)
                
                // Update User data
                val user = getUser()
                user?.let {
                    val completedLessonsList = it.completedLessons.toMutableList()
                    if (!completedLessonsList.contains(lessonId)) {
                        completedLessonsList.add(lessonId)
                        saveUser(it.copy(completedLessons = completedLessonsList))
                    }
                }
            }
        }
    }

    fun initializeUserIfFirstLaunch() {
        if (isFirstLaunch()) {
            // This is problematic as it creates a default user. 
            // In a real app, registration/login handles this.
            // Keeping it for now but it should ideally be handled in Auth.
        }
    }
    
    fun enrollInCourse(courseId: String) {
        val user = getUser()
        user?.let {
            val enrolledCourses = it.enrolledCourses.toMutableList()
            if (!enrolledCourses.contains(courseId)) {
                enrolledCourses.add(courseId)
                saveUser(it.copy(enrolledCourses = enrolledCourses))
            }
        }
    }
    
    // Quiz Results (User-Specific)
    fun saveQuizResult(result: QuizResult) {
        val results = getQuizResults().toMutableList()
        results.add(result)
        saveQuizResults(results)
    }
    
    fun getQuizResults(): List<QuizResult> {
        val prefs = getUserPrefs() ?: return emptyList()
        val resultsJson = prefs.getString(KEY_QUIZ_RESULTS, null)
        return if (resultsJson != null) {
            val type = object : TypeToken<List<QuizResult>>() {}.type
            gson.fromJson(resultsJson, type)
        } else emptyList()
    }
    
    private fun saveQuizResults(results: List<QuizResult>) {
        val prefs = getUserPrefs() ?: return
        val resultsJson = gson.toJson(results)
        prefs.edit().putString(KEY_QUIZ_RESULTS, resultsJson).apply()
    }
    
    // App Settings (Global)
    fun isFirstLaunch(): Boolean {
        return globalPrefs.getBoolean(KEY_IS_FIRST_LAUNCH, true)
    }
    
    fun setFirstLaunchCompleted() {
        globalPrefs.edit().putBoolean(KEY_IS_FIRST_LAUNCH, false).apply()
    }
    
    fun setLastLoginTime() {
        globalPrefs.edit().putLong(KEY_LAST_LOGIN, System.currentTimeMillis()).apply()
    }
    
    fun getLastLoginTime(): Long {
        return globalPrefs.getLong(KEY_LAST_LOGIN, 0)
    }
    
    // Clear all data (For specific user or all)
    fun clearAllData() {
        getUserPrefs()?.edit()?.clear()?.apply()
        globalPrefs.edit().clear().apply()
    }
}
