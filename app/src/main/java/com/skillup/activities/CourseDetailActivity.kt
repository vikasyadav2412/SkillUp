package com.skillup.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.skillup.adapters.LessonAdapter
import com.skillup.databinding.ActivityCourseDetailBinding
import com.skillup.models.Course
import com.skillup.models.Lesson
import com.skillup.utils.AIManager
import com.skillup.utils.Constants
import com.skillup.utils.SharedPrefHelper
import kotlinx.coroutines.launch

class CourseDetailActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityCourseDetailBinding
    private lateinit var sharedPrefHelper: SharedPrefHelper
    private lateinit var course: Course
    private lateinit var lessonAdapter: LessonAdapter

    // Register for result to refresh data when returning from VideoPlayer
    private val videoPlayerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            refreshCourseData()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCourseDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPrefHelper = SharedPrefHelper.getInstance(this)
        
        setupToolbar()
        getCourseData()
        setupRecyclerView()
        setupClickListeners()
        populateCourseData()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        
        binding.toolbar.setNavigationOnClickListener {
            onBackPressed()
        }
    }
    
    private fun getCourseData() {
        val courseId = intent.getStringExtra(Constants.EXTRA_COURSE_ID)
        val allCourses = sharedPrefHelper.getCourses()
        course = allCourses.find { it.id == courseId } ?: getSampleCourse(courseId ?: "1")
    }

    private fun refreshCourseData() {
        getCourseData()
        lessonAdapter.updateLessons(course.lessons)
        populateCourseData()
    }
    
    private fun setupRecyclerView() {
        lessonAdapter = LessonAdapter(course.lessons) { lesson ->
            navigateToVideoPlayer(lesson)
        }
        
        binding.recyclerViewLessons.apply {
            layoutManager = LinearLayoutManager(this@CourseDetailActivity)
            adapter = lessonAdapter
        }
    }
    
    private fun setupClickListeners() {
        binding.btnEnroll.setOnClickListener {
            enrollInCourse()
        }
        
        binding.btnStartQuiz.setOnClickListener {
            startQuiz()
        }

        binding.btnAiQuiz.setOnClickListener {
            generateAiQuiz()
        }
    }
    
    private fun populateCourseData() {
        binding.apply {
            tvCourseTitle.text = course.title
            tvCourseDescription.text = course.description
            tvInstructor.text = "Instructor: ${course.instructor}"
            tvDuration.text = "Duration: ${course.duration}"
            tvDifficulty.text = "Difficulty: ${course.difficulty}"
            tvRating.text = "Rating: ${course.rating}/5.0"
            tvTotalLessons.text = "${course.totalLessons} Lessons"
            
            // Update progress
            val progressPercentage = if (course.totalLessons > 0) {
                (course.completedLessons * 100) / course.totalLessons
            } else 0
            
            progressBar.progress = progressPercentage
            tvProgress.text = "$progressPercentage% Complete"
            
            // Update button state based on user enrollment
            val user = sharedPrefHelper.getUser()
            val isEnrolled = user?.enrolledCourses?.contains(course.id) ?: false
            
            if (isEnrolled) {
                btnEnroll.text = "Enrolled"
                btnEnroll.isEnabled = false
                btnStartQuiz.visibility = View.VISIBLE
                btnAiQuiz.visibility = View.VISIBLE
            } else {
                btnEnroll.text = "Enroll Now"
                btnEnroll.isEnabled = true
                btnStartQuiz.visibility = View.GONE
                btnAiQuiz.visibility = View.GONE
            }
        }
    }

    private fun enrollInCourse() {
        sharedPrefHelper.enrollInCourse(course.id)

        // Refresh local course object state
        val user = sharedPrefHelper.getUser()
        val isEnrolledNow = user?.enrolledCourses?.contains(course.id) ?: false

        if (isEnrolledNow) {
            binding.btnEnroll.text = "Enrolled"
            binding.btnEnroll.isEnabled = false
            binding.btnStartQuiz.visibility = View.VISIBLE
            binding.btnAiQuiz.visibility = View.VISIBLE
            Toast.makeText(this, "Enrolled Successfully!", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun generateAiQuiz() {
        binding.aiLoadingProgress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val quizJson = AIManager.generateQuiz(course.title, course.description)
            binding.aiLoadingProgress.visibility = View.GONE
            
            if (quizJson != null) {
                val intent = Intent(this@CourseDetailActivity, QuizActivity::class.java)
                intent.putExtra(Constants.EXTRA_QUIZ_ID, "ai_quiz_${course.id}")
                intent.putExtra("AI_QUIZ_DATA", quizJson)
                startActivity(intent)
            } else {
                Toast.makeText(this@CourseDetailActivity, "Failed to generate AI Quiz", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startQuiz() {
        val intent = Intent(this, QuizActivity::class.java)
        intent.putExtra(Constants.EXTRA_QUIZ_ID, "quiz_${course.id}")
        startActivity(intent)
    }
    
    private fun navigateToVideoPlayer(lesson: Lesson) {
        val intent = Intent(this, VideoPlayerActivity::class.java)
        intent.putExtra(Constants.EXTRA_VIDEO_URL, lesson.videoUrl)
        intent.putExtra(Constants.EXTRA_LESSON_TITLE, lesson.title)
        intent.putExtra(Constants.EXTRA_LESSON_ID, lesson.id)
        intent.putExtra(Constants.EXTRA_COURSE_ID, course.id)
        videoPlayerLauncher.launch(intent)
    }
    
    private fun getSampleCourse(courseId: String): Course {
        return Course(
            id = courseId,
            title = "Complete Android Development",
            description = "Learn Android development from scratch with this comprehensive course covering all essential topics.",
            instructor = "John Doe",
            duration = "8 weeks",
            difficulty = "Intermediate",
            rating = 4.5f,
            totalLessons = 5,
            completedLessons = 0,
            category = "Programming",
            price = 99.99,
            isEnrolled = false,
            lessons = getSampleLessons()
        )
    }

    private fun getSampleLessons(): List<Lesson> {
        val video = "https://res.cloudinary.com/dbmb4nbhp/video/upload/v1774546304/Recording_2026-03-26_225446_v3merq.mp4"

        return listOf(
            Lesson("1", "Introduction to Android", "Basics", video, "15:30", false, 1),
            Lesson("2", "Setup Environment", "Android Studio setup", video, "22:15", false, 2),
            Lesson("3", "First App", "Hello World", video, "18:45", false, 3),
            Lesson("4", "UI Design", "Layouts & UI", video, "25:20", false, 4),
            Lesson("5", "Data Storage", "Room DB", video, "32:10", false, 5)
        )
    }
}