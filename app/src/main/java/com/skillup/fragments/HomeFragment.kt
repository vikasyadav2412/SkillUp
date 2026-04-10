package com.skillup.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.skillup.R
import com.skillup.activities.DashboardActivity
import com.skillup.adapters.CourseAdapter
import com.skillup.databinding.FragmentHomeBinding
import com.skillup.models.Course
import com.skillup.models.Lesson
import com.skillup.utils.AIManager
import com.skillup.utils.SharedPrefHelper
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPrefHelper: SharedPrefHelper
    private lateinit var courseAdapter: CourseAdapter
    
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sharedPrefHelper = SharedPrefHelper.getInstance(requireContext())
        sharedPrefHelper.initializeUserIfFirstLaunch()
        
        setupRecyclerView()
        loadUserData()
        ensureCoursesInitialized()
        loadFeaturedCourses()
        updateQuickStats()
        fetchAiRecommendations()
        setupClickListeners()
    }

    override fun onResume() {
        super.onResume()
        // Refresh everything when user returns to this tab
        loadUserData()
        updateQuickStats()
        loadFeaturedCourses()
    }

    private fun setupRecyclerView() {
        courseAdapter = CourseAdapter(emptyList()) { course ->
            (activity as? DashboardActivity)?.navigateToCourseDetail(course.id)
        }
        binding.recyclerViewFeaturedCourses.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = courseAdapter
        }
    }

    private fun setupClickListeners() {
        binding.tvViewAll.setOnClickListener {
            // Redirect to the Courses tab in DashboardActivity
            (activity as? DashboardActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)?.selectedItemId = R.id.nav_courses
        }
    }
    
    private fun loadUserData() {
        val user = sharedPrefHelper.getUser()
        user?.let {
            binding.tvWelcomeMessage.text = "Welcome back, ${it.name}!"
            binding.tvUserEmail.text = it.email
        }
    }

    private fun updateQuickStats() {
        val user = sharedPrefHelper.getUser()
        val allCourses = sharedPrefHelper.getCourses()
        val enrolledCourseIds = user?.enrolledCourses ?: emptyList()
        
        // Count only courses that are actually in the user's enrolled list
        val enrolledCourses = allCourses.filter { enrolledCourseIds.contains(it.id) }
        
        // Update the Enrollment Tab count
        binding.tvEnrolledCount.text = enrolledCourses.size.toString()
        
        // Update Completed and Average Progress
        val completedCount = enrolledCourses.count { 
            it.totalLessons > 0 && it.completedLessons >= it.totalLessons 
        }
        binding.tvCompletedCount.text = completedCount.toString()
        
        val averageProgress = if (enrolledCourses.isNotEmpty()) {
            enrolledCourses.sumOf { 
                if (it.totalLessons > 0) (it.completedLessons * 100) / it.totalLessons else 0 
            } / enrolledCourses.size
        } else 0
        binding.tvAverageProgress.text = "$averageProgress%"
    }

    private fun loadFeaturedCourses() {
        val allCourses = sharedPrefHelper.getCourses()
        val user = sharedPrefHelper.getUser()
        val enrolledCourseIds = user?.enrolledCourses ?: emptyList()

        // Important: Force isEnrolled to false unless the ID is in user's profile
        val coursesWithStatus = allCourses.map { course ->
            course.copy(isEnrolled = enrolledCourseIds.contains(course.id))
        }

        courseAdapter.updateCourses(coursesWithStatus.take(4))
        binding.tvNoCourses.visibility = if (coursesWithStatus.isEmpty()) View.VISIBLE else View.GONE
        binding.recyclerViewFeaturedCourses.visibility = if (coursesWithStatus.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun fetchAiRecommendations() {
        val user = sharedPrefHelper.getUser()
        val enrolledCourses = user?.enrolledCourses ?: emptyList()
        
        if (enrolledCourses.isNotEmpty()) {
            lifecycleScope.launch {
                val recommendation = AIManager.getRecommendations(listOf("Android", "Kotlin"), enrolledCourses)
                if (recommendation != null) {
                    binding.cardAiRecommendation.visibility = View.VISIBLE
                    binding.tvAiRecommendation.text = recommendation
                }
            }
        }
    }

    private fun ensureCoursesInitialized() {
        val existingCourses = sharedPrefHelper.getCourses()
        // Initialize with exactly 8 courses if data is missing or broken
        if (existingCourses.size != 8 || existingCourses.any { it.lessons.isEmpty() }) {
            sharedPrefHelper.saveCourses(getSampleCourses())
        }
    }
    
    private fun getSampleCourses(): List<Course> {
        val video = "https://res.cloudinary.com/dbmb4nbhp/video/upload/v1774546304/Recording_2026-03-26_225446_v3merq.mp4"
        
        fun getLessons(courseId: String) = listOf(
            Lesson("${courseId}_1", "Introduction", "Overview", video, "08:30", false, 1),
            Lesson("${courseId}_2", "Key Concepts", "Core fundamentals", video, "12:45", false, 2),
            Lesson("${courseId}_3", "Lab", "Practice", video, "15:20", false, 3)
        )

        return listOf(
            Course("1", "Complete Android Development", "Learn Kotlin", "John Doe", "8 weeks", "Intermediate", 4.5f, 3, 0, "course_android", "Programming", 99.99, false, getLessons("1")),
            Course("2", "UI/UX Design Fundamentals", "Master Figma", "Jane Smith", "6 weeks", "Beginner", 4.8f, 3, 0, "course_ui_ux", "Design", 79.99, false, getLessons("2")),
            Course("3", "Data Science with Python", "Analyze data", "Mike Johnson", "10 weeks", "Advanced", 4.7f, 3, 0, "course_data_science", "Data Science", 149.99, false, getLessons("3")),
            Course("4", "Web Development Bootcamp", "Full-stack web", "Sarah Wilson", "12 weeks", "Beginner", 4.6f, 3, 0, "course_web", "Programming", 129.99, false, getLessons("4")),
            Course("5", "Artificial Intelligence & ML", "Neural Networks", "Dr. Alex Chen", "14 weeks", "Advanced", 4.9f, 3, 0, "course_ai", "Data Science", 199.99, false, getLessons("5")),
            Course("6", "Digital Marketing Mastery", "SEO and SEM", "Lisa Chen", "5 weeks", "Beginner", 4.3f, 3, 0, "course_ui_ux", "Business", 69.99, false, getLessons("6")),
            Course("7", "iOS App Development", "Build iOS apps", "David Brown", "9 weeks", "Intermediate", 4.6f, 3, 0, "course_android", "Programming", 119.99, false, getLessons("7")),
            Course("8", "Web Design with Figma", "layouts with Figma", "Robert Taylor", "4 weeks", "Beginner", 4.4f, 3, 0, "course_ui_ux", "Design", 59.99, false, getLessons("8"))
        )
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

    }
}