package com.skillup.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.skillup.adapters.CourseAdapter
import com.skillup.databinding.FragmentCoursesBinding
import com.skillup.models.Course
import com.skillup.models.Lesson
import com.skillup.utils.SharedPrefHelper

class CoursesFragment : Fragment() {
    
    private var _binding: FragmentCoursesBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPrefHelper: SharedPrefHelper
    private lateinit var courseAdapter: CourseAdapter
    private var allCourses: List<Course> = emptyList()
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCoursesBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        sharedPrefHelper = SharedPrefHelper.getInstance(requireContext())
        setupRecyclerView()
        setupClickListeners()
        loadCourses()
    }

    override fun onResume() {
        super.onResume()
        loadCourses()
    }
    
    private fun setupRecyclerView() {
        courseAdapter = CourseAdapter(emptyList()) { course ->
            (activity as? com.skillup.activities.DashboardActivity)?.navigateToCourseDetail(course.id)
        }
        
        binding.recyclerViewCourses.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = courseAdapter
        }
    }
    
    private fun setupClickListeners() {
        binding.btnAllCourses.setOnClickListener { filterCourses("All") }
        binding.btnProgramming.setOnClickListener { filterCourses("Programming") }
        binding.btnDesign.setOnClickListener { filterCourses("Design") }
        binding.btnBusiness.setOnClickListener { filterCourses("Business") }
        binding.btnDataScience.setOnClickListener { filterCourses("Data Science") }
        
        binding.searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                searchCourses(query ?: "")
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                searchCourses(newText ?: "")
                return true
            }
        })
    }
    
    private fun loadCourses() {
        val storedCourses = sharedPrefHelper.getCourses()
        val user = sharedPrefHelper.getUser()
        val enrolledCourseIds = user?.enrolledCourses ?: emptyList()

        // Sync local allCourses with user's enrollment status
        allCourses = storedCourses.map { course ->
            course.copy(isEnrolled = enrolledCourseIds.contains(course.id))
        }
        
        courseAdapter.updateCourses(allCourses)
        updateCourseCount()
        updateEmptyState()
    }
    
    private fun filterCourses(category: String) {
        val filteredCourses = if (category == "All") allCourses else allCourses.filter { it.category == category }
        courseAdapter.updateCourses(filteredCourses)
        updateFilterButtons(category)
        updateCourseCount(filteredCourses.size)
        updateEmptyState(filteredCourses.isEmpty())
    }
    
    private fun searchCourses(query: String) {
        val filteredCourses = if (query.isEmpty()) allCourses else allCourses.filter { 
            it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
        }
        courseAdapter.updateCourses(filteredCourses)
        updateCourseCount(filteredCourses.size)
        updateEmptyState(filteredCourses.isEmpty())
    }
    
    private fun updateFilterButtons(selectedCategory: String) {
        binding.btnAllCourses.isSelected = selectedCategory == "All"
        binding.btnProgramming.isSelected = selectedCategory == "Programming"
        binding.btnDesign.isSelected = selectedCategory == "Design"
        binding.btnBusiness.isSelected = selectedCategory == "Business"
        binding.btnDataScience.isSelected = selectedCategory == "Data Science"
    }
    
    private fun updateCourseCount(count: Int = allCourses.size) {
        binding.tvCourseCount.text = "$count courses available"
    }
    
    private fun updateEmptyState(isEmpty: Boolean = false) {
        binding.recyclerViewCourses.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.layoutEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
